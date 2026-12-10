package app.bazilo.games.wordcategories

import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable data class Player(val id: String, val name: String, val color: String = "")

@Serializable
data class Rules(
    val rounds: Int = 3,
    val categoryCount: Int = 6,
    val timerSec: Int = 60,
    val stopEarly: Boolean = true,
    val easyLetters: Boolean = true,
)

@Serializable
enum class Move {
    OPEN,
    STOP,
    TIMER_END,
    SET_ANSWER,
    NEXT,
    REJECT,
    CONFIRM,
}

enum class Stage { ROUND, COLLECT, JUDGE, RESULTS }

enum class Step { HANDOFF, WRITING, PRIVATE, JUDGE, FEEDBACK, FINISHED, COVERED }

data class Standing(val player: Player, val score: Int)

data class AnswerRow(val playerId: String, val text: String, val rejected: Boolean)

data class View(
    val stage: Stage,
    val step: Step,
    val revision: Int,
    val actor: String?,
    val choices: List<Move>,
    val round: Int,
    val rounds: Int,
    val letter: Char?,
    val categories: List<Category>,
    val remainingMs: Int,
    val categoryIndex: Int,
    val myAnswers: List<String>,
    val judgeRows: List<AnswerRow>,
    val standings: List<Standing>,
    val roundDelta: List<Standing>,
    val winners: List<String>,
)

@Serializable private data class Event(
    val actor: String?,
    val move: Move,
    val categoryIndex: Int = -1,
    val text: String = "",
    val targetId: String = "",
)

@Serializable private data class Save(
    val version: Int,
    val game: String,
    val players: List<Player>,
    val rules: Rules,
    val seed: Int,
    val remainingMs: Int,
    val events: List<Event>,
)

private val wire = Json { encodeDefaults = true }

/** V1 replay contract: Park–Miller 16807 (Bussen pattern). */
private class Rng(seed: Int) {
    private var state = ((seed.toLong() - Int.MIN_VALUE) % 2147483646L) + 1

    fun draw(bound: Int): Int {
        require(bound > 0)
        state = (state * 16807L) % 2147483647L
        return ((state - 1) % bound).toInt()
    }

    fun <T> shuffleInPlace(list: MutableList<T>) {
        for (i in list.lastIndex downTo 1) {
            val j = draw(i + 1)
            val tmp = list[i]
            list[i] = list[j]
            list[j] = tmp
        }
    }
}

/** Immutable session. Retain the returned successor only after its checkpoint was saved. */
class WordCategories private constructor(
    private val machine: Machine,
    private val lastMs: Long? = null,
) {
    val rules get() = machine.rules
    val roster get() = machine.roster()
    fun view(): View = machine.view()
    fun checkpoint(nowMs: Long): String = pause(nowMs).machine.checkpoint()

    fun act(
        revision: Int,
        actor: String?,
        move: Move,
        nowMs: Long = 0,
        categoryIndex: Int = -1,
        text: String = "",
        targetId: String = "",
    ): WordCategories {
        val settled = settleWriting(nowMs)
        val nextMachine = settled.machine.fork().apply {
            act(revision, actor, move, categoryIndex, text, targetId)
        }
        val armed = if (nextMachine.view().step == Step.WRITING && !nextMachine.isCovered()) nowMs else null
        return WordCategories(nextMachine, armed)
    }

    fun tick(nowMs: Long): WordCategories = settleWriting(nowMs)

    fun pause(nowMs: Long): WordCategories {
        val settled = settleWriting(nowMs)
        return WordCategories(settled.machine.fork().apply { pause() }, null)
    }

    fun resume(actor: String?): WordCategories =
        WordCategories(machine.fork().apply { resume(actor) }, null)

    private fun settleWriting(nowMs: Long): WordCategories {
        if (machine.view().step != Step.WRITING || machine.isCovered()) return this
        val last = lastMs ?: return WordCategories(machine, nowMs)
        require(nowMs >= last) { "Clock moved backwards." }
        val elapsed = nowMs - last
        if (elapsed <= 0L) return WordCategories(machine, nowMs)
        val remaining = machine.remainingMs()
        return if (elapsed >= remaining) {
            WordCategories(
                machine.fork().apply { act(eventsSize(), null, Move.TIMER_END) },
                null,
            )
        } else {
            WordCategories(machine.fork().apply { shrinkWriting(elapsed.toInt()) }, nowMs)
        }
    }

    companion object {
        fun start(players: List<Player>, rules: Rules = Rules(), seed: Int): WordCategories =
            WordCategories(Machine.start(players, rules, seed))

        fun restore(json: String): WordCategories = WordCategories(Machine.restore(json))
    }
}

private class Machine private constructor(
    private val players: List<Player>,
    val rules: Rules,
    private val seed: Int,
) {
    companion object {
        private const val VERSION = 1
        private const val MAX_EVENTS = 2_000
        private const val MAX_ANSWER = 48

        fun start(players: List<Player>, rules: Rules = Rules(), seed: Int): Machine {
            require(players.size in 2..12) { "Choose 2 to 12 players." }
            require(
                players.all {
                    it.id.isNotBlank() && it.id.length <= 64 &&
                        it.name.isNotBlank() && it.name.length <= 64 &&
                        it.color.length <= 48
                },
            )
            require(players.distinctBy { it.id }.size == players.size) { "Duplicate player ID." }
            require(players.distinctBy { it.name.trim().lowercase() }.size == players.size) {
                "Give each seat a distinct name."
            }
            require(rules.rounds in 1..5) { "Choose 1–5 rounds." }
            require(rules.categoryCount in 4..8) { "Choose 4–8 categories." }
            require(rules.timerSec in 30..180) { "Choose a 30–180 second timer." }
            require(rules.categoryCount <= EnglishContent.classic.size)
            return Machine(players.map { it.copy(name = it.name.trim()) }, rules, seed)
        }

        fun restore(json: String): Machine {
            require(json.length <= 128_000) { "Checkpoint is too large." }
            val s = wire.decodeFromString<Save>(json)
            require(s.version == VERSION && s.game == "word-categories") {
                "Unsupported Word Categories checkpoint."
            }
            require(s.events.size <= MAX_EVENTS)
            require(s.remainingMs >= 0)
            val engine = start(s.players, s.rules, s.seed)
            for (event in s.events) {
                engine.act(
                    engine.events.size,
                    event.actor,
                    event.move,
                    event.categoryIndex,
                    event.text,
                    event.targetId,
                )
            }
            if (engine.step == Step.WRITING) {
                require(s.remainingMs in 0..(s.rules.timerSec * 1_000))
                engine.remainingMs = s.remainingMs
            } else {
                require(s.remainingMs == 0) { "Non-writing checkpoint must not carry a timer." }
            }
            engine.pause()
            return engine
        }
    }

    private val rng = Rng(seed)
    private val events = mutableListOf<Event>()
    private val scores = IntArray(players.size)
    private val roundScores = IntArray(players.size)
    private val usedLetters = mutableSetOf<Char>()

    private var stage = Stage.ROUND
    private var step = Step.HANDOFF
    private var covered = false
    private var roundIndex = 0
    private var letter: Char? = null
    private var categories: List<Category> = emptyList()
    private var remainingMs = 0
    private var collectSeat = 0
    private var answers: Array<Array<String>> = emptyArray()
    private var rejected: Array<BooleanArray> = emptyArray()
    private var judgeCategory = 0
    private var scoredCategories = 0

    fun roster() = players.toList()
    fun remainingMs() = remainingMs
    fun isCovered() = covered
    fun eventsSize() = events.size

    fun fork(): Machine = Machine(players, rules, seed).also { next ->
        for ((i, event) in events.withIndex()) {
            next.act(i, event.actor, event.move, event.categoryIndex, event.text, event.targetId)
        }
        next.remainingMs = remainingMs
        next.covered = covered
    }

    fun shrinkWriting(byMs: Int) {
        require(step == Step.WRITING && !covered)
        remainingMs = (remainingMs - byMs).coerceAtLeast(0)
    }

    private fun letterPool(): List<Char> =
        if (rules.easyLetters) EnglishContent.easyLetters else EnglishContent.allLetters

    private fun drawRound() {
        val pool = letterPool()
        if (usedLetters.containsAll(pool)) usedLetters.clear()
        val available = pool.filter { it !in usedLetters }
        val pick = available[rng.draw(available.size)]
        usedLetters += pick
        letter = pick
        val deck = EnglishContent.classic.toMutableList()
        rng.shuffleInPlace(deck)
        categories = deck.take(rules.categoryCount)
        answers = Array(players.size) { Array(rules.categoryCount) { "" } }
        rejected = Array(rules.categoryCount) { BooleanArray(players.size) }
        roundScores.fill(0)
        scoredCategories = 0
        judgeCategory = 0
        collectSeat = 0
        remainingMs = rules.timerSec * 1_000
    }

    private fun actor(): String? = when {
        stage == Stage.RESULTS || step == Step.FEEDBACK || step == Step.WRITING ||
            step == Step.JUDGE || (step == Step.HANDOFF && stage == Stage.ROUND) -> null
        step == Step.HANDOFF && stage == Stage.COLLECT -> players[collectSeat].id
        step == Step.PRIVATE -> players[collectSeat].id
        else -> null
    }

    private fun choices(): List<Move> = when {
        covered || step == Step.FINISHED -> emptyList()
        step == Step.HANDOFF -> listOf(Move.OPEN)
        step == Step.WRITING -> if (rules.stopEarly) listOf(Move.STOP) else emptyList()
        step == Step.PRIVATE -> listOf(Move.SET_ANSWER, Move.NEXT)
        step == Step.JUDGE -> listOf(Move.REJECT, Move.CONFIRM)
        step == Step.FEEDBACK -> listOf(Move.NEXT)
        else -> emptyList()
    }

    fun view(): View {
        val privateOpen = !covered && step == Step.PRIVATE
        val judgeOpen = !covered && step == Step.JUDGE
        val writingOpen = !covered && step == Step.WRITING
        val feedbackOpen = !covered && step == Step.FEEDBACK
        val publicLetter = when {
            covered -> null
            step == Step.HANDOFF && stage == Stage.ROUND -> null
            letter == null -> null
            else -> letter
        }
        val publicCategories = when {
            covered -> emptyList()
            step == Step.HANDOFF && stage == Stage.ROUND -> emptyList()
            else -> categories
        }
        val winners = if (stage == Stage.RESULTS && !covered) {
            val best = scores.maxOrNull() ?: 0
            players.indices.filter { scores[it] == best }.map { players[it].id }
        } else {
            emptyList()
        }
        return View(
            stage = stage,
            step = if (covered) Step.COVERED else step,
            revision = events.size,
            actor = actor(),
            choices = choices(),
            round = roundIndex + 1,
            rounds = rules.rounds,
            letter = publicLetter,
            categories = publicCategories,
            remainingMs = if (writingOpen || (covered && step == Step.WRITING)) remainingMs else 0,
            categoryIndex = if (judgeOpen) judgeCategory else -1,
            myAnswers = if (privateOpen) answers[collectSeat].toList() else emptyList(),
            judgeRows = if (judgeOpen) {
                players.indices.map { i ->
                    AnswerRow(players[i].id, answers[i][judgeCategory], rejected[judgeCategory][i])
                }
            } else {
                emptyList()
            },
            standings = if (covered) {
                emptyList()
            } else {
                players.indices.map { Standing(players[it], scores[it]) }
            },
            roundDelta = if (feedbackOpen) {
                players.indices.map { Standing(players[it], roundScores[it]) }
            } else {
                emptyList()
            },
            winners = winners,
        )
    }

    fun checkpoint(): String =
        wire.encodeToString(
            Save(VERSION, "word-categories", players, rules, seed, remainingMs, events.toList()),
        )

    fun pause() {
        covered = stage != Stage.RESULTS
    }

    fun resume(actor: String?) {
        require(covered && actor == this.actor()) { "Confirm the current seat before resuming." }
        covered = false
    }

    fun act(
        revision: Int,
        actor: String?,
        move: Move,
        categoryIndex: Int = -1,
        text: String = "",
        targetId: String = "",
    ) {
        val allowed = when (move) {
            Move.TIMER_END -> step == Step.WRITING && !covered && actor == null
            else -> revision == events.size && actor == this.actor() && move in choices()
        }
        require(allowed) { "Stale, out-of-turn or unsupported action." }
        when (move) {
            Move.OPEN -> open()
            Move.STOP -> endWriting()
            Move.TIMER_END -> endWriting()
            Move.SET_ANSWER -> setAnswer(categoryIndex, text)
            Move.NEXT -> advance()
            Move.REJECT -> reject(targetId)
            Move.CONFIRM -> confirmJudge()
        }
        events.add(Event(actor, move, categoryIndex, text, targetId))
    }

    private fun open() {
        require(step == Step.HANDOFF)
        when (stage) {
            Stage.ROUND -> {
                drawRound()
                step = Step.WRITING
            }
            Stage.COLLECT -> {
                step = Step.PRIVATE
            }
            else -> error("No OPEN here")
        }
    }

    private fun endWriting() {
        require(step == Step.WRITING)
        remainingMs = 0
        stage = Stage.COLLECT
        step = Step.HANDOFF
        collectSeat = 0
    }

    private fun setAnswer(categoryIndex: Int, text: String) {
        require(step == Step.PRIVATE)
        require(categoryIndex in categories.indices) { "Unknown category." }
        val cleaned = text.trim()
        require(cleaned.length <= MAX_ANSWER) { "Answer is too long." }
        require(cleaned.none(Char::isISOControl)) { "Answer has control characters." }
        if (cleaned.isNotEmpty()) {
            val expected = letter!!
            require(cleaned.first().uppercaseChar() == expected) {
                "Answer must start with $expected."
            }
        }
        answers[collectSeat][categoryIndex] = cleaned
    }

    private fun reject(targetId: String) {
        require(step == Step.JUDGE)
        val seat = players.indexOfFirst { it.id == targetId }
        require(seat >= 0) { "Unknown player." }
        val answer = answers[seat][judgeCategory]
        require(answer.isNotEmpty()) { "Cannot reject a blank." }
        rejected[judgeCategory][seat] = !rejected[judgeCategory][seat]
    }

    private fun confirmJudge() {
        require(step == Step.JUDGE)
        scoreCategory(judgeCategory)
        scoredCategories++
        if (judgeCategory + 1 < categories.size) {
            judgeCategory++
        } else {
            for (i in players.indices) scores[i] += roundScores[i]
            if (roundIndex + 1 < rules.rounds) {
                stage = Stage.ROUND
                step = Step.FEEDBACK
            } else {
                stage = Stage.RESULTS
                step = Step.FINISHED
            }
        }
    }

    private fun scoreCategory(cat: Int) {
        val norms = players.indices.map { i ->
            val raw = answers[i][cat]
            if (raw.isEmpty() || rejected[cat][i]) null else raw.lowercase()
        }
        val counts = norms.filterNotNull().groupingBy { it }.eachCount()
        for (i in players.indices) {
            val key = norms[i]
            val points = when {
                key == null -> 0
                counts[key] == 1 -> 2
                else -> 1
            }
            roundScores[i] += points
        }
    }

    private fun advance() {
        when (step) {
            Step.PRIVATE -> {
                require(step == Step.PRIVATE)
                if (collectSeat + 1 < players.size) {
                    collectSeat++
                    stage = Stage.COLLECT
                    step = Step.HANDOFF
                } else {
                    stage = Stage.JUDGE
                    step = Step.JUDGE
                    judgeCategory = 0
                }
            }
            Step.FEEDBACK -> {
                roundIndex++
                letter = null
                categories = emptyList()
                remainingMs = 0
                stage = Stage.ROUND
                step = Step.HANDOFF
            }
            else -> error("No NEXT here")
        }
    }
}

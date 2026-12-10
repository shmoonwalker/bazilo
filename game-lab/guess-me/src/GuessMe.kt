package app.bazilo.games.guessme

import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable data class Player(val id: String, val name: String, val color: String = "")

@Serializable
data class Rules(
    val turnSeconds: Int = 60,
    val cycles: Int = 1,
)

@Serializable
enum class Move {
    OPEN,
    NEXT,
    CORRECT,
    PASS,
    EXPIRE,
}

enum class Stage { HANDOFF, PLAY, TURN, RESULTS }

enum class Step { HANDOFF, CHOICE, FEEDBACK, FINISHED, COVERED }

data class Standing(val player: Player, val points: Int)

data class View(
    val stage: Stage,
    val step: Step,
    val revision: Int,
    val actor: String?,
    val cycle: Int,
    val cycles: Int,
    val turnSeconds: Int,
    val remainingMs: Int,
    val choices: List<Move>,
    val prompt: String?,
    val turnScore: Int,
    val standings: List<Standing>,
    val winners: List<String>,
)

@Serializable private data class Event(val actor: String?, val move: Move)

@Serializable private data class Save(
    val version: Int,
    val game: String,
    val players: List<Player>,
    val rules: Rules,
    val seed: Int,
    val events: List<Event>,
    val remainingMs: Int,
)

private val wire = Json { encodeDefaults = true }

/** V1 replay contract: Park–Miller 16807 and descending Fisher–Yates (Bussen pattern). */
private class Shuffle(seed: Int) {
    private var state = ((seed.toLong() - Int.MIN_VALUE) % 2147483646L) + 1

    fun <T> shuffle(items: MutableList<T>) {
        for (i in items.lastIndex downTo 1) {
            state = (state * 16807L) % 2147483647L
            val j = ((state - 1) % (i + 1)).toInt()
            val tmp = items[i]
            items[i] = items[j]
            items[j] = tmp
        }
    }
}

/** Immutable session. Retain the returned successor only after its checkpoint was saved. */
class GuessMe private constructor(private val machine: Machine) {
    val rules get() = machine.rules
    val roster get() = machine.roster()
    fun view(): View = machine.view()
    fun checkpoint(): String = machine.checkpoint()
    fun act(revision: Int, actor: String?, move: Move, nowMs: Long): GuessMe =
        GuessMe(machine.fork().apply { act(revision, actor, move, nowMs) })
    fun pause(nowMs: Long): GuessMe = GuessMe(machine.fork().apply { pause(nowMs) })
    fun resume(actor: String?, nowMs: Long): GuessMe =
        GuessMe(machine.fork().apply { resume(actor, nowMs) })

    companion object {
        fun start(players: List<Player>, rules: Rules = Rules(), seed: Int): GuessMe =
            GuessMe(Machine.start(players, rules, seed))

        fun restore(json: String): GuessMe = GuessMe(Machine.restore(json))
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

        fun start(players: List<Player>, rules: Rules = Rules(), seed: Int): Machine {
            require(players.size in 2..10) { "Choose 2 to 10 players." }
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
            require(rules.turnSeconds in 30..90) { "Choose a turn of 30–90 seconds." }
            require(rules.cycles in 1..3) { "Choose 1–3 cycles." }
            return Machine(players.map { it.copy(name = it.name.trim()) }, rules, seed)
        }

        fun restore(json: String): Machine {
            require(json.length <= 128_000) { "Checkpoint is too large." }
            val s = wire.decodeFromString<Save>(json)
            require(s.version == VERSION && s.game == "guess-me") { "Unsupported Guess Me checkpoint." }
            require(s.events.size <= MAX_EVENTS)
            require(s.remainingMs >= 0)
            val engine = start(s.players, s.rules, s.seed)
            for ((actor, move) in s.events) engine.act(engine.events.size, actor, move, nowMs = 0L, replaying = true)
            if (engine.stage == Stage.PLAY) {
                require(s.remainingMs <= engine.rules.turnSeconds * 1_000)
                engine.remainingMs = s.remainingMs
            } else {
                engine.remainingMs = 0
            }
            engine.lastMs = null
            engine.pause(0L)
            return engine
        }
    }

    private val shuffle = Shuffle(seed)
    private val events = mutableListOf<Event>()
    private val scores = IntArray(players.size)
    private val bag = mutableListOf<Prompt>()
    private var stage = Stage.HANDOFF
    private var step = Step.HANDOFF
    private var covered = false
    private var seat = 0
    private var cycle = 1
    private var turnScore = 0
    private var remainingMs = 0
    private var lastMs: Long? = null
    private var current: Prompt? = null

    init {
        refillBag()
    }

    fun roster() = players.toList()

    fun fork(): Machine = Machine(players, rules, seed).also { next ->
        for ((i, event) in events.withIndex()) next.act(i, event.actor, event.move, nowMs = 0L, replaying = true)
        next.remainingMs = remainingMs
        next.covered = covered
        next.lastMs = lastMs
    }

    private fun refillBag() {
        bag.clear()
        bag.addAll(EnglishContent.prompts)
        shuffle.shuffle(bag)
    }

    private fun drawPrompt(): Prompt {
        if (bag.isEmpty()) refillBag()
        return bag.removeAt(0)
    }

    private fun turnBudget() = rules.turnSeconds * 1_000

    fun view(): View {
        val hidePrompt = covered || stage != Stage.PLAY
        return View(
            stage = stage,
            step = if (covered && stage != Stage.RESULTS) Step.COVERED else step,
            revision = events.size,
            actor = currentActor(),
            cycle = cycle,
            cycles = rules.cycles,
            turnSeconds = rules.turnSeconds,
            remainingMs = if (stage == Stage.PLAY) remainingMs else 0,
            choices = if (covered || stage == Stage.RESULTS) emptyList() else choices(),
            prompt = if (hidePrompt) null else current?.text,
            turnScore = when {
                stage == Stage.TURN -> turnScore
                stage == Stage.PLAY && !covered -> turnScore
                else -> 0
            },
            standings = players.mapIndexed { i, p -> Standing(p, scores[i]) },
            winners = if (stage == Stage.RESULTS) {
                val best = scores.max()
                players.mapIndexedNotNull { i, p -> if (scores[i] == best) p.id else null }
            } else {
                emptyList()
            },
        )
    }

    private fun currentActor(): String? = when (stage) {
        Stage.HANDOFF, Stage.PLAY -> players[seat].id
        Stage.TURN -> null
        Stage.RESULTS -> null
    }

    private fun choices(): List<Move> = when (stage to step) {
        Stage.HANDOFF to Step.HANDOFF -> listOf(Move.OPEN)
        Stage.PLAY to Step.CHOICE -> listOf(Move.CORRECT, Move.PASS, Move.EXPIRE)
        Stage.TURN to Step.FEEDBACK -> listOf(Move.NEXT)
        else -> emptyList()
    }

    fun checkpoint(): String = wire.encodeToString(
        Save(VERSION, "guess-me", players, rules, seed, events.toList(), remainingMs),
    )

    fun pause(nowMs: Long) {
        if (stage == Stage.RESULTS) return
        if (!covered && stage == Stage.PLAY) {
            subtractClock(nowMs)
            if (remainingMs == 0) settleExpire()
        }
        covered = stage != Stage.RESULTS
        lastMs = null
    }

    fun resume(actor: String?, nowMs: Long) {
        require(covered) { "Nothing to resume." }
        require(nowMs >= 0)
        require(actor == currentActor()) { "Wrong player to resume." }
        covered = false
        lastMs = if (stage == Stage.PLAY) nowMs else null
    }

    fun act(revision: Int, actor: String?, move: Move, nowMs: Long, replaying: Boolean = false) {
        require(!covered || replaying) { "Resume before acting." }
        require(revision == events.size) { "Stale revision." }
        require(nowMs >= 0)

        var resolved = move
        if (!replaying && stage == Stage.PLAY && step == Step.CHOICE) {
            subtractClock(nowMs)
            if (remainingMs == 0) resolved = Move.EXPIRE
        }

        require(resolved in choices() || (stage == Stage.PLAY && resolved == Move.EXPIRE)) {
            "That move is not available."
        }
        val expected = when (resolved) {
            Move.NEXT -> null
            else -> players[seat].id
        }
        require(actor == expected) { "Wrong actor." }

        when (resolved) {
            Move.OPEN -> {
                require(stage == Stage.HANDOFF)
                turnScore = 0
                remainingMs = turnBudget()
                current = drawPrompt()
                stage = Stage.PLAY
                step = Step.CHOICE
                if (!replaying) lastMs = nowMs
            }
            Move.CORRECT -> {
                require(stage == Stage.PLAY && remainingMs > 0)
                scores[seat]++
                turnScore++
                current = drawPrompt()
                if (!replaying) lastMs = nowMs
            }
            Move.PASS -> {
                require(stage == Stage.PLAY && remainingMs > 0)
                current = drawPrompt()
                if (!replaying) lastMs = nowMs
            }
            Move.EXPIRE -> {
                require(stage == Stage.PLAY)
                endTurn()
            }
            Move.NEXT -> {
                require(stage == Stage.TURN)
                advanceSeat()
            }
        }
        events += Event(actor, resolved)
    }

    private fun subtractClock(nowMs: Long) {
        if (stage != Stage.PLAY || step != Step.CHOICE) {
            lastMs = nowMs
            return
        }
        val previous = lastMs
        if (previous != null && nowMs > previous) {
            val elapsed = (nowMs - previous).coerceAtMost(remainingMs.toLong()).toInt()
            remainingMs -= elapsed
        }
        lastMs = nowMs
    }

    private fun settleExpire() {
        if (stage != Stage.PLAY) return
        endTurn()
        events += Event(players[seat].id, Move.EXPIRE)
    }

    private fun endTurn() {
        remainingMs = 0
        current = null
        lastMs = null
        stage = Stage.TURN
        step = Step.FEEDBACK
    }

    private fun advanceSeat() {
        turnScore = 0
        if (seat == players.lastIndex) {
            if (cycle == rules.cycles) {
                stage = Stage.RESULTS
                step = Step.FINISHED
                return
            }
            cycle++
            seat = 0
        } else {
            seat++
        }
        stage = Stage.HANDOFF
        step = Step.HANDOFF
        current = null
        remainingMs = 0
    }
}

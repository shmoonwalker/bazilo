package app.bazilo.games.ridiculouscourt

import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable data class Player(val id: String, val name: String, val color: String = "")

@Serializable
data class Rules(
    val cases: Int = 6,
)

@Serializable
enum class Move {
    OPEN,
    NEXT,
    GUILTY,
    NOT_GUILTY,
}

enum class Stage { CASE, VERDICT, RESULTS }

enum class Step { BRIEF, PROSECUTION, DEFENCE, HANDOFF, BALLOT, FEEDBACK, FINISHED, COVERED }

data class Standing(val player: Player, val points: Int)

data class View(
    val stage: Stage,
    val step: Step,
    val revision: Int,
    val actor: String?,
    val caseNumber: Int,
    val cases: Int,
    val charge: String?,
    val defendantId: String?,
    val prosecutorId: String?,
    val choices: List<Move>,
    val guiltyCount: Int?,
    val notGuiltyCount: Int?,
    val awardedId: String?,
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
)

private val wire = Json { encodeDefaults = true }

/** V1 replay contract: Park–Miller 16807 and descending Fisher–Yates (Bussen pattern). */
private class Shuffle(seed: Int) {
    private var state = ((seed.toLong() - Int.MIN_VALUE) % 2147483646L) + 1

    fun nextBound(bound: Int): Int {
        require(bound > 0)
        state = (state * 16807L) % 2147483647L
        return ((state - 1) % bound).toInt()
    }

    fun <T> shuffle(items: MutableList<T>) {
        for (i in items.lastIndex downTo 1) {
            val j = nextBound(i + 1)
            val tmp = items[i]
            items[i] = items[j]
            items[j] = tmp
        }
    }
}

private data class CasePlan(
    val charge: Charge,
    val defendant: Int,
    val prosecutor: Int,
    val jurors: List<Int>,
)

private fun planCases(playerCount: Int, cases: Int, seed: Int): List<CasePlan> {
    val shuffle = Shuffle(seed)
    val deck = EnglishContent.charges.toMutableList()
    require(deck.size >= cases) { "Need at least $cases charges." }
    shuffle.shuffle(deck)
    val start = shuffle.nextBound(playerCount)
    return List(cases) { index ->
        val defendant = (start + index) % playerCount
        val prosecutor = (defendant + 1) % playerCount
        val jurors = (0 until playerCount).filter { it != defendant && it != prosecutor }
        CasePlan(deck[index], defendant, prosecutor, jurors)
    }
}

/** Immutable session. Retain the returned successor only after its checkpoint was saved. */
class RidiculousCourt private constructor(private val machine: Machine) {
    val rules get() = machine.rules
    val roster get() = machine.roster()
    fun view(): View = machine.view()
    fun checkpoint(): String = machine.checkpoint()
    fun act(revision: Int, actor: String?, move: Move): RidiculousCourt =
        RidiculousCourt(machine.fork().apply { act(revision, actor, move) })
    fun pause(): RidiculousCourt = RidiculousCourt(machine.fork().apply { pause() })
    fun resume(actor: String?): RidiculousCourt = RidiculousCourt(machine.fork().apply { resume(actor) })

    companion object {
        fun start(players: List<Player>, rules: Rules = Rules(), seed: Int): RidiculousCourt =
            RidiculousCourt(Machine.start(players, rules, seed))

        fun restore(json: String): RidiculousCourt = RidiculousCourt(Machine.restore(json))
    }
}

private class Machine private constructor(
    private val players: List<Player>,
    val rules: Rules,
    private val seed: Int,
) {
    companion object {
        private const val VERSION = 1
        private const val MAX_EVENTS = 800

        fun start(players: List<Player>, rules: Rules = Rules(), seed: Int): Machine {
            require(players.size in 3..12) { "Choose 3 to 12 players." }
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
            require(rules.cases in 3..12) { "Choose 3–12 cases." }
            require(EnglishContent.charges.size >= rules.cases) { "Not enough charges for the case count." }
            return Machine(players.map { it.copy(name = it.name.trim()) }, rules, seed)
        }

        fun restore(json: String): Machine {
            require(json.length <= 128_000) { "Checkpoint is too large." }
            val s = wire.decodeFromString<Save>(json)
            require(s.version == VERSION && s.game == "ridiculous-court") {
                "Unsupported Ridiculous Court checkpoint."
            }
            require(s.events.size <= MAX_EVENTS)
            val engine = start(s.players, s.rules, s.seed)
            for ((actor, move) in s.events) engine.act(engine.events.size, actor, move)
            engine.pause()
            return engine
        }
    }

    private val plan = planCases(players.size, rules.cases, seed)
    private val events = mutableListOf<Event>()
    private val scores = IntArray(players.size)
    private var caseIndex = 0
    private var stage = Stage.CASE
    private var step = Step.BRIEF
    private var covered = false
    private var jurorCursor = 0
    private val ballots = mutableListOf<Boolean>() // true = guilty
    private var awardedSeat: Int? = null

    fun roster() = players.toList()

    fun fork(): Machine = Machine(players, rules, seed).also { next ->
        for ((i, event) in events.withIndex()) next.act(i, event.actor, event.move)
        next.covered = covered
    }

    private fun current(): CasePlan = plan[caseIndex]

    private fun jurorSeat(): Int? =
        if (stage == Stage.CASE && (step == Step.HANDOFF || step == Step.BALLOT)) {
            current().jurors.getOrNull(jurorCursor)
        } else {
            null
        }

    private fun actor(): String? = when {
        covered -> when (step) {
            Step.BRIEF, Step.FEEDBACK -> null
            Step.PROSECUTION -> players[current().prosecutor].id
            Step.DEFENCE -> players[current().defendant].id
            Step.HANDOFF, Step.BALLOT -> jurorSeat()?.let { players[it].id }
            else -> null
        }
        stage == Stage.RESULTS || step == Step.FEEDBACK || step == Step.BRIEF -> null
        step == Step.PROSECUTION -> players[current().prosecutor].id
        step == Step.DEFENCE -> players[current().defendant].id
        step == Step.HANDOFF || step == Step.BALLOT -> jurorSeat()?.let { players[it].id }
        else -> null
    }

    private fun choices(): List<Move> = when {
        covered || step == Step.FINISHED -> emptyList()
        step == Step.BRIEF || step == Step.PROSECUTION || step == Step.DEFENCE || step == Step.FEEDBACK ->
            listOf(Move.NEXT)
        step == Step.HANDOFF -> listOf(Move.OPEN)
        step == Step.BALLOT -> listOf(Move.GUILTY, Move.NOT_GUILTY)
        else -> emptyList()
    }

    fun view(): View {
        val open = !covered
        val case = if (stage != Stage.RESULTS) current() else plan.last()
        val showMatter = open && stage != Stage.RESULTS
        val showVerdict = open && step == Step.FEEDBACK
        val winners = if (stage == Stage.RESULTS && open) {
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
            caseNumber = (caseIndex + 1).coerceAtMost(rules.cases),
            cases = rules.cases,
            charge = if (showMatter) case.charge.text else null,
            defendantId = if (showMatter) players[case.defendant].id else null,
            prosecutorId = if (showMatter) players[case.prosecutor].id else null,
            choices = choices(),
            guiltyCount = if (showVerdict) ballots.count { it } else null,
            notGuiltyCount = if (showVerdict) ballots.count { !it } else null,
            awardedId = if (showVerdict) awardedSeat?.let { players[it].id } else null,
            standings = if (covered) emptyList() else players.indices.map { Standing(players[it], scores[it]) },
            winners = winners,
        )
    }

    fun checkpoint(): String =
        wire.encodeToString(Save(VERSION, "ridiculous-court", players, rules, seed, events.toList()))

    fun pause() {
        covered = stage != Stage.RESULTS
    }

    fun resume(actor: String?) {
        require(covered && actor == this.actor()) { "Confirm the current seat before resuming." }
        covered = false
    }

    fun act(revision: Int, actor: String?, move: Move) {
        require(revision == events.size && actor == this.actor() && move in choices()) {
            "Stale, out-of-turn or unsupported action."
        }
        when (move) {
            Move.OPEN -> openBallot()
            Move.NEXT -> advance()
            Move.GUILTY -> cast(true)
            Move.NOT_GUILTY -> cast(false)
        }
        events.add(Event(actor, move))
    }

    private fun openBallot() {
        require(step == Step.HANDOFF && jurorSeat() != null)
        step = Step.BALLOT
    }

    private fun cast(guilty: Boolean) {
        require(step == Step.BALLOT && jurorSeat() != null)
        ballots += guilty
        jurorCursor++
        if (jurorCursor >= current().jurors.size) {
            settleVerdict()
        } else {
            step = Step.HANDOFF
        }
    }

    private fun settleVerdict() {
        val guilty = ballots.count { it }
        val notGuilty = ballots.size - guilty
        awardedSeat = when {
            guilty > notGuilty -> current().prosecutor
            notGuilty > guilty -> current().defendant
            else -> null
        }
        awardedSeat?.let { scores[it] += 1 }
        stage = Stage.VERDICT
        step = Step.FEEDBACK
    }

    private fun advance() {
        when (step) {
            Step.BRIEF -> {
                stage = Stage.CASE
                step = Step.PROSECUTION
            }
            Step.PROSECUTION -> step = Step.DEFENCE
            Step.DEFENCE -> {
                ballots.clear()
                jurorCursor = 0
                awardedSeat = null
                if (current().jurors.isEmpty()) {
                    // Impossible with 3+ players and two distinct roles, but keep a safe path.
                    settleVerdict()
                } else {
                    step = Step.HANDOFF
                }
            }
            Step.FEEDBACK -> {
                awardedSeat = null
                ballots.clear()
                jurorCursor = 0
                if (caseIndex + 1 >= rules.cases) {
                    stage = Stage.RESULTS
                    step = Step.FINISHED
                } else {
                    caseIndex++
                    stage = Stage.CASE
                    step = Step.BRIEF
                }
            }
            else -> error("No NEXT here")
        }
    }
}

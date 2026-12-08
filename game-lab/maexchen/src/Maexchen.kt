package app.bazilo.games.maexchen

import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable data class Player(val id: String, val name: String, val color: String = "")

@Serializable
data class Rules(
    val lives: Int = 3,
    val miaPenalty: Int = 2,
)

/** Canonical faces: higher die × 10 + lower die (21, 66…11, 65…31). */
val ROLL_ORDER: List<Int> = listOf(
    21,
    66, 55, 44, 33, 22, 11,
    65, 64, 63, 62, 61,
    54, 53, 52, 51,
    43, 42, 41,
    32, 31,
)

fun normalizeRoll(a: Int, b: Int): Int {
    require(a in 1..6 && b in 1..6)
    val hi = maxOf(a, b)
    val lo = minOf(a, b)
    return hi * 10 + lo
}

fun strength(value: Int): Int {
    val index = ROLL_ORDER.indexOf(value)
    require(index >= 0) { "Unknown roll $value." }
    return ROLL_ORDER.size - index
}

fun beats(candidate: Int, previous: Int): Boolean = strength(candidate) > strength(previous)

@Serializable
enum class Move {
    OPEN,
    NEXT,
    BELIEVE,
    CHALLENGE,
    SURRENDER,
    CLAIM,
}

enum class Stage { TURN, REVEAL, RESULTS }

enum class Step { HANDOFF, PRIVATE, DECIDE, FEEDBACK, FINISHED, COVERED }

enum class LifeReason { LOST_BLUFF, LOST_BAD_CHALLENGE, LOST_TRUE_MIA, SURRENDERED }

data class LifeChange(val playerId: String, val delta: Int, val reason: LifeReason)

data class Standing(val player: Player, val lives: Int)

data class View(
    val stage: Stage,
    val step: Step,
    val revision: Int,
    val actor: String?,
    val choices: List<Move>,
    val claimOptions: List<Int>,
    val mustBeat: Int?,
    val currentClaim: Int?,
    val myDice: Pair<Int, Int>?,
    val myRoll: Int?,
    val revealDice: Pair<Int, Int>?,
    val revealRoll: Int?,
    val lifeChange: LifeChange?,
    val standings: List<Standing>,
    val winners: List<String>,
)

@Serializable private data class Event(val actor: String?, val move: Move, val claim: Int = 0)

@Serializable private data class Save(
    val version: Int,
    val game: String,
    val players: List<Player>,
    val rules: Rules,
    val seed: Int,
    val events: List<Event>,
)

private val wire = Json { encodeDefaults = true }

/** V1 replay contract: Park–Miller 16807 (Bussen pattern). */
private class Rng(seed: Int) {
    private var state = ((seed.toLong() - Int.MIN_VALUE) % 2147483646L) + 1

    fun die(): Int {
        state = (state * 16807L) % 2147483647L
        return (((state - 1) % 6) + 1).toInt()
    }

    fun pair(): Pair<Int, Int> = die() to die()
}

/** Immutable session. Retain the returned successor only after its checkpoint was saved. */
class Maexchen private constructor(private val machine: Machine) {
    val rules get() = machine.rules
    val roster get() = machine.roster()
    fun view(): View = machine.view()
    fun checkpoint(): String = machine.checkpoint()
    fun act(revision: Int, actor: String?, move: Move, claim: Int = 0): Maexchen =
        Maexchen(machine.fork().apply { act(revision, actor, move, claim) })
    fun pause(): Maexchen = Maexchen(machine.fork().apply { pause() })
    fun resume(actor: String?): Maexchen = Maexchen(machine.fork().apply { resume(actor) })

    companion object {
        fun start(players: List<Player>, rules: Rules = Rules(), seed: Int): Maexchen =
            Maexchen(Machine.start(players, rules, seed))

        fun restore(json: String): Maexchen = Maexchen(Machine.restore(json))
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
            require(rules.lives in 2..6) { "Choose 2–6 lives." }
            require(rules.miaPenalty in 1..2) { "Choose a Mia penalty of 1 or 2." }
            return Machine(players.map { it.copy(name = it.name.trim()) }, rules, seed).also { m ->
                m.lives.fill(rules.lives)
            }
        }

        fun restore(json: String): Machine {
            require(json.length <= 128_000) { "Checkpoint is too large." }
            val s = wire.decodeFromString<Save>(json)
            require(s.version == VERSION && s.game == "maexchen") { "Unsupported Mäxchen checkpoint." }
            require(s.events.size <= MAX_EVENTS)
            val engine = start(s.players, s.rules, s.seed)
            for (event in s.events) engine.act(engine.events.size, event.actor, event.move, event.claim)
            engine.pause()
            return engine
        }
    }

    private enum class Gate { ROLL, DECIDE }

    private val rng = Rng(seed)
    private val events = mutableListOf<Event>()
    private val lives = IntArray(players.size)
    private var stage = Stage.TURN
    private var step = Step.HANDOFF
    private var gate = Gate.ROLL
    private var covered = false
    private var seat = 0
    private var dice: Pair<Int, Int>? = null
    private var rollValue: Int? = null
    private var mustBeat: Int? = null
    private var currentClaim: Int? = null
    private var claimantSeat: Int = -1
    private var awaitingNextAfterClaim = false
    private var lifeChange: LifeChange? = null
    private var nextStarter: Int = 0

    fun roster() = players.toList()

    fun fork(): Machine = Machine(players, rules, seed).also { next ->
        next.lives.fill(rules.lives)
        for ((i, event) in events.withIndex()) next.act(i, event.actor, event.move, event.claim)
        next.covered = covered
    }

    private fun livingIndices(): List<Int> = players.indices.filter { lives[it] > 0 }

    private fun nextLiving(from: Int): Int {
        val living = livingIndices()
        require(living.isNotEmpty())
        var i = (from + 1) % players.size
        while (lives[i] <= 0) i = (i + 1) % players.size
        return i
    }

    private fun survivorCount(): Int = livingIndices().size

    private fun actor(): String? = when {
        stage == Stage.RESULTS || step == Step.FEEDBACK -> null
        else -> players[seat].id
    }

    private fun legalClaims(): List<Int> {
        val bar = mustBeat
        return if (bar == null) ROLL_ORDER else ROLL_ORDER.filter { beats(it, bar) }
    }

    private fun choices(): List<Move> = when {
        covered || step == Step.FINISHED -> emptyList()
        step == Step.HANDOFF -> listOf(Move.OPEN)
        step == Step.PRIVATE && awaitingNextAfterClaim -> listOf(Move.NEXT)
        step == Step.PRIVATE -> listOf(Move.CLAIM)
        step == Step.DECIDE -> if (currentClaim == 21) {
            listOf(Move.CHALLENGE, Move.SURRENDER)
        } else {
            listOf(Move.BELIEVE, Move.CHALLENGE)
        }
        step == Step.FEEDBACK -> listOf(Move.NEXT)
        else -> emptyList()
    }

    fun view(): View {
        val privateOpen = !covered && step == Step.PRIVATE
        val revealOpen = !covered && step == Step.FEEDBACK
        val decideFacing = !covered && (
            step == Step.DECIDE || (step == Step.HANDOFF && gate == Gate.DECIDE)
            )
        val winners = if (stage == Stage.RESULTS && !covered) {
            livingIndices().map { players[it].id }
        } else {
            emptyList()
        }
        return View(
            stage = stage,
            step = if (covered) Step.COVERED else step,
            revision = events.size,
            actor = actor(),
            choices = choices(),
            claimOptions = if (privateOpen && !awaitingNextAfterClaim) legalClaims() else emptyList(),
            mustBeat = if (privateOpen && !awaitingNextAfterClaim) mustBeat else null,
            currentClaim = when {
                privateOpen && awaitingNextAfterClaim -> currentClaim
                revealOpen || decideFacing -> currentClaim
                else -> null
            },
            myDice = if (privateOpen) dice else null,
            myRoll = if (privateOpen) rollValue else null,
            revealDice = if (revealOpen && lifeChange?.reason != LifeReason.SURRENDERED) dice else null,
            revealRoll = if (revealOpen && lifeChange?.reason != LifeReason.SURRENDERED) rollValue else null,
            lifeChange = if (revealOpen) lifeChange else null,
            standings = if (covered) emptyList() else players.indices.map { Standing(players[it], lives[it]) },
            winners = winners,
        )
    }

    fun checkpoint(): String =
        wire.encodeToString(Save(VERSION, "maexchen", players, rules, seed, events.toList()))

    fun pause() {
        covered = stage != Stage.RESULTS
    }

    fun resume(actor: String?) {
        require(covered && actor == this.actor()) { "Confirm the current seat before resuming." }
        covered = false
    }

    fun act(revision: Int, actor: String?, move: Move, claimValue: Int = 0) {
        require(revision == events.size && actor == this.actor() && move in choices()) {
            "Stale, out-of-turn or unsupported action."
        }
        when (move) {
            Move.OPEN -> open()
            Move.CLAIM -> makeClaim(claimValue)
            Move.NEXT -> advance()
            Move.BELIEVE -> believe()
            Move.CHALLENGE -> challenge()
            Move.SURRENDER -> surrender()
        }
        events.add(Event(actor, move, if (move == Move.CLAIM) claimValue else 0))
    }

    private fun open() {
        require(step == Step.HANDOFF)
        when (gate) {
            Gate.ROLL -> {
                val pair = rng.pair()
                dice = pair
                rollValue = normalizeRoll(pair.first, pair.second)
                awaitingNextAfterClaim = false
                step = Step.PRIVATE
            }
            Gate.DECIDE -> {
                step = Step.DECIDE
            }
        }
    }

    private fun makeClaim(value: Int) {
        require(step == Step.PRIVATE && !awaitingNextAfterClaim)
        require(value in legalClaims()) { "Claim must be a legal higher roll." }
        currentClaim = value
        claimantSeat = seat
        awaitingNextAfterClaim = true
    }

    private fun believe() {
        require(step == Step.DECIDE && currentClaim != null && currentClaim != 21)
        mustBeat = currentClaim
        currentClaim = null
        claimantSeat = -1
        awaitingNextAfterClaim = false
        gate = Gate.ROLL
        val pair = rng.pair()
        dice = pair
        rollValue = normalizeRoll(pair.first, pair.second)
        step = Step.PRIVATE
        stage = Stage.TURN
    }

    private fun challenge() {
        require(step == Step.DECIDE && currentClaim != null && rollValue != null && claimantSeat >= 0)
        val actual = rollValue!!
        val announced = currentClaim!!
        when {
            strength(actual) < strength(announced) ->
                applyLoss(claimantSeat, 1, LifeReason.LOST_BLUFF)
            announced == 21 && actual == 21 ->
                applyLoss(seat, rules.miaPenalty, LifeReason.LOST_TRUE_MIA)
            else ->
                applyLoss(seat, 1, LifeReason.LOST_BAD_CHALLENGE)
        }
    }

    private fun surrender() {
        require(step == Step.DECIDE && currentClaim == 21)
        applyLoss(seat, 1, LifeReason.SURRENDERED)
    }

    private fun applyLoss(loser: Int, delta: Int, reason: LifeReason) {
        val applied = minOf(delta, lives[loser])
        lives[loser] -= applied
        lifeChange = LifeChange(players[loser].id, -applied, reason)
        stage = Stage.REVEAL
        step = Step.FEEDBACK
        awaitingNextAfterClaim = false
        nextStarter = if (survivorCount() <= 1) {
            livingIndices().firstOrNull() ?: loser
        } else {
            nextLiving(loser)
        }
    }

    private fun advance() {
        when (step) {
            Step.PRIVATE -> {
                require(awaitingNextAfterClaim && currentClaim != null && claimantSeat == seat)
                awaitingNextAfterClaim = false
                seat = nextLiving(seat)
                gate = Gate.DECIDE
                step = Step.HANDOFF
                stage = Stage.TURN
                // Keep dice/rollValue/currentClaim/claimantSeat for a later challenge.
            }
            Step.FEEDBACK -> {
                lifeChange = null
                if (survivorCount() <= 1) {
                    stage = Stage.RESULTS
                    step = Step.FINISHED
                    seat = livingIndices().firstOrNull() ?: 0
                    clearRound()
                } else {
                    seat = nextStarter
                    gate = Gate.ROLL
                    stage = Stage.TURN
                    step = Step.HANDOFF
                    clearRound()
                }
            }
            else -> error("No NEXT here")
        }
    }

    private fun clearRound() {
        dice = null
        rollValue = null
        mustBeat = null
        currentClaim = null
        claimantSeat = -1
        awaitingNextAfterClaim = false
    }
}

package app.bazilo.games.bussen

import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable data class Player(val id: String, val name: String, val color: String = "")

@Serializable enum class Fourth { FAMILIAR_SUIT, EXACT_SUIT }

@Serializable data class Rules(val pyramidRows: Int = 3, val stops: Int = 3, val fourth: Fourth = Fourth.FAMILIAR_SUIT)
enum class Suit { HEARTS, DIAMONDS, CLUBS, SPADES }
data class Card(
    val suit: Suit,
    val rank: Int,
)

// 2..14; ace high
@Serializable enum class Move {
    OPEN,
    RED,
    BLACK,
    HIGHER,
    LOWER,
    INSIDE,
    OUTSIDE,
    SEEN,
    NEW,
    HEARTS,
    DIAMONDS,
    CLUBS,
    SPADES,
    FLIP,
    NEXT,
}
enum class Stage { DEAL, PYRAMID, BUS, RESULTS }
enum class Step { HANDOFF, CHOICE, FEEDBACK, FINISHED, COVERED }
data class Standing(val player: Player, val predictions: Int, val pyramid: Int, val remaining: Int, val busHits: Int) {
    val points: Int get() = predictions + pyramid
}
data class View(
    val stage: Stage,
    val step: Step,
    val revision: Int,
    val actor: String?,
    val question: Int,
    val pyramidRow: Int,
    val stop: Int,
    val choices: List<Move>,
    val references: List<Card>,
    val reveal: Card?,
    val correct: Boolean?,
    val awards: Map<String, Int>,
    val standings: List<Standing>,
    val winners: List<String>,
    val riders: List<String>,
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

// V1 replay contract: Park–Miller 16807 and descending Fisher–Yates (no platform RNG).
private class Shuffle(seed: Int) {
    private var state = ((seed.toLong() - Int.MIN_VALUE) % 2147483646L) + 1
    fun deck(): MutableList<Card> {
        val deck = Suit.values().flatMap { suit -> (2..14).map { Card(suit, it) } }.toMutableList()
        for (i in deck.lastIndex downTo 1) {
            state = (state * 16807L) % 2147483647L
            val j = ((state - 1) % (i + 1)).toInt()
            val tmp = deck[i]; deck[i] = deck[j]; deck[j] = tmp
        }
        return deck
    }
}

/** Immutable session. Retain the returned successor only after its checkpoint was saved. */
class Bussen private constructor(private val machine: Machine) {
    val rules get() = machine.rules
    val roster get() = machine.roster()
    fun view(): View = machine.view()
    fun checkpoint(): String = machine.checkpoint()
    fun act(revision: Int, actor: String?, move: Move): Bussen =
        Bussen(machine.fork().apply { act(revision, actor, move) })
    fun pause(): Bussen = Bussen(machine.fork().apply { pause() })
    fun resume(actor: String?): Bussen = Bussen(machine.fork().apply { resume(actor) })
    companion object {
        fun start(players: List<Player>, rules: Rules = Rules(), seed: Int, teams: List<List<String>> = emptyList()): Bussen =
            Bussen(Machine.start(players, rules, seed, teams))
        fun restore(json: String): Bussen = Bussen(Machine.restore(json))
    }
}

private class Machine private constructor(private val players: List<Player>, val rules: Rules, private val seed: Int) {
    companion object {
        private const val VERSION = 1
        private const val MAX_EVENTS = 300 // 3*4*8 + 2*15 + 3*5*8 = 246
        fun start(players: List<Player>, rules: Rules = Rules(), seed: Int, teams: List<List<String>> = emptyList()): Machine {
            require(players.size in 2..8) { "Choose 2 to 8 players." }
            require(teams.isEmpty()) { "Bussen is played individually." }
            require(players.all { it.id.isNotBlank() && it.id.length <= 64 && it.name.isNotBlank() && it.name.length <= 64 && it.color.length <= 48 })
            require(players.distinctBy { it.id }.size == players.size) { "Duplicate player ID." }
            require(players.distinctBy { it.name.trim().lowercase() }.size == players.size) { "Give each seat a distinct name." }
            require(rules.pyramidRows in 2..5 && rules.stops in 1..5) { "Choose 2–5 rows and 1–5 stops." }
            return Machine(players.map { it.copy(name = it.name.trim()) }, rules, seed)
        }
        fun restore(json: String): Machine {
            require(json.length <= 128_000) { "Checkpoint is too large." }
            val s = Json.decodeFromString<Save>(json)
            require(s.version == VERSION && s.game == "bussen") { "Unsupported Bussen checkpoint." }
            require(s.events.size <= MAX_EVENTS)
            val engine = start(s.players, s.rules, s.seed)
            for ((actor, move) in s.events) engine.act(engine.events.size, actor, move)
            engine.pause()
            return engine
        }
    }

    private val shuffle = Shuffle(seed)
    private val deck = shuffle.deck()
    private val hands = List(players.size) { mutableListOf<Card>() }
    private val hits = IntArray(players.size)
    private val matches = IntArray(players.size)
    private val busHits = IntArray(players.size)
    private val events = mutableListOf<Event>()
    fun roster() = players.toList()
    fun fork(): Machine = Machine(players, rules, seed).also { next ->
        for ((i, event) in events.withIndex()) next.act(i, event.actor, event.move)
        next.covered = covered
    }
    private var stage = Stage.DEAL
    private var step = Step.HANDOFF
    private var covered = false
    private var seat = 0
    private var question = 1
    private var tile = 0
    private var stop = 1
    private var riderIndex = 0
    private var riders = emptyList<Int>()
    private var busDeck = mutableListOf<Card>()
    private var reference: Card? = null
    private var reveal: Card? = null
    private var correct: Boolean? = null
    private val awards = mutableMapOf<String, Int>()
    private val tiles get() = rules.pyramidRows * (rules.pyramidRows + 1) / 2
    private fun row(): Int {
        var index = tile
        for (r in 1..rules.pyramidRows) {
            val width = rules.pyramidRows - r + 1
            if (index < width) return r
            index -= width
        }
        error("Invalid tile")
    }
    private fun actor(): String? = if (stage == Stage.DEAL || stage == Stage.BUS) players[seat].id else null
    private fun choices(): List<Move> = when {
        covered || step == Step.FINISHED -> emptyList()
        step == Step.HANDOFF -> listOf(Move.OPEN)
        step == Step.FEEDBACK -> listOf(Move.NEXT)
        stage == Stage.PYRAMID -> listOf(Move.FLIP)
        stage == Stage.BUS || question == 2 -> listOf(Move.HIGHER, Move.LOWER)
        question == 1 -> listOf(Move.RED, Move.BLACK)
        question == 3 -> listOf(Move.INSIDE, Move.OUTSIDE)
        rules.fourth == Fourth.FAMILIAR_SUIT -> listOf(Move.SEEN, Move.NEW)
        else -> listOf(Move.HEARTS, Move.DIAMONDS, Move.CLUBS, Move.SPADES)
    }
    private fun refs(): List<Card> = when (stage) {
        Stage.DEAL -> hands[seat].take(question - 1)
        Stage.BUS -> listOf(checkNotNull(reference))
        else -> emptyList()
    }
    fun view(): View {
        val expose = !covered && (step == Step.CHOICE || step == Step.FEEDBACK)
        val showResult = stage == Stage.RESULTS
        val standings = if (covered) {
            emptyList()
        } else {
            players.indices.map {
                Standing(players[it], hits[it], matches[it], hands[it].size, busHits[it])
            }
        }
        return View(
            stage, if (covered) Step.COVERED else step, events.size, actor(),
            if (stage == Stage.DEAL) question else 0, if (stage == Stage.PYRAMID) row() else 0,
            if (stage == Stage.BUS) stop else 0, choices(), if (expose) refs() else emptyList(),
            if (expose) reveal else null, if (expose) correct else null, if (expose) awards.toMap() else emptyMap(),
            standings, if (showResult) standings.filter { it.points == standings.maxOf { p -> p.points } }.map { it.player.id } else emptyList(),
            if (covered) emptyList() else riders.map { players[it].id },
        )
    }
    fun checkpoint(): String = Json.encodeToString(Save(VERSION, "bussen", players, rules, seed, events.toList()))
    fun pause() { covered = stage != Stage.RESULTS }

    // At a privacy screen confirmation means "I am [name]"; null means the table is ready.
    fun resume(actor: String?) {
        require(covered && actor == this.actor()) { "Confirm the current seat before resuming." }
        covered = false
    }
    fun act(revision: Int, actor: String?, move: Move) {
        require(revision == events.size && actor == this.actor() && move in choices()) { "Stale, out-of-turn or unsupported action." }
        when (move) {
            Move.OPEN -> step = Step.CHOICE

            Move.NEXT -> advance()

            Move.FLIP -> {
                reveal = deck.removeAt(0)
                for (i in players.indices) {
                    val matched = hands[i].count { it.rank == reveal!!.rank }
                    hands[i].removeAll { it.rank == reveal!!.rank }
                    if (matched > 0) {
                        val score = matched * row()
                        awards[players[i].id] = score
                        matches[i] += score
                    }
                }
                step = Step.FEEDBACK
            }

            else -> {
                val refs = refs()
                val c = (if (stage == Stage.DEAL) deck else busDeck).removeAt(0)
                val pass = when (move) {
                    Move.RED -> c.suit == Suit.HEARTS || c.suit == Suit.DIAMONDS
                    Move.BLACK -> c.suit == Suit.CLUBS || c.suit == Suit.SPADES
                    Move.HIGHER -> c.rank > refs.first().rank
                    Move.LOWER -> c.rank < refs.first().rank
                    Move.INSIDE -> c.rank > refs.minOf { it.rank } && c.rank < refs.maxOf { it.rank }
                    Move.OUTSIDE -> c.rank < refs.minOf { it.rank } || c.rank > refs.maxOf { it.rank }
                    Move.SEEN -> refs.any { it.suit == c.suit }
                    Move.NEW -> refs.none { it.suit == c.suit }
                    else -> move.name == c.suit.name
                }
                if (stage == Stage.DEAL) {
                    hands[seat].add(c)
                    if (pass) { hits[seat]++; awards[players[seat].id] = 1 }
                } else if (pass) {
                    busHits[seat]++
                }
                correct = pass; reveal = c; step = Step.FEEDBACK
            }
        }
        events.add(Event(actor, move))
    }
    private fun enterRider() {
        seat = riders[riderIndex]
        stop = 1
        busDeck = shuffle.deck()
        reference = busDeck.removeAt(0)
        step = Step.HANDOFF
    }
    private fun advance() {
        val last = reveal
        reveal = null; correct = null; awards.clear()
        when (stage) {
            Stage.DEAL -> {
                seat = (seat + 1) % players.size
                if (seat == 0) question++
                if (question > 4) { stage = Stage.PYRAMID; step = Step.CHOICE } else step = Step.HANDOFF
            }

            Stage.PYRAMID -> {
                tile++
                if (tile == tiles) {
                    val most = hands.maxOf { it.size }
                    riders = if (most == 0) emptyList() else players.indices.filter { hands[it].size == most }
                    if (riders.isEmpty()) finish() else { stage = Stage.BUS; enterRider() }
                } else {
                    step = Step.CHOICE
                }
            }

            Stage.BUS -> {
                if (stop < rules.stops) { stop++; reference = last; step = Step.HANDOFF } else if (++riderIndex < riders.size) {
                    enterRider()
                } else {
                    finish()
                }
            }

            Stage.RESULTS -> error("Finished")
        }
    }
    private fun finish() { stage = Stage.RESULTS; step = Step.FINISHED; reference = null }
}

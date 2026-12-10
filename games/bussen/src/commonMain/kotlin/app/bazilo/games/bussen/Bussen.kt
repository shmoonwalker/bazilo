package app.bazilo.games.bussen

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable data class Player(val id: String, val name: String, val colorIndex: Int = 0)

/** Pyramid order: EASY turns the top card first, HARD the bottom row first. */
@Serializable enum class Order { EASY, HARD }

/** CLASSIC: higher/lower per bus card. HARD: the four deal questions in turn. */
@Serializable enum class BusMode { CLASSIC, HARD }

@Serializable data class Rules(
    val pyramidRows: Int = 4,
    val order: Order = Order.EASY,
    val busLength: Int = 4,
    val busMode: BusMode = BusMode.CLASSIC,
) {
    val pyramidCards: Int get() = pyramidRows * (pyramidRows + 1) / 2

    /** Pyramid slots are numbered top row first, left to right. */
    fun rowFromTop(slot: Int): Int {
        var r = 0
        while ((r + 1) * (r + 2) / 2 <= slot) r++
        return r
    }

    /** Row value = row number counted from the bottom; the bottom row is 1. */
    fun value(slot: Int): Int = pyramidRows - rowFromTop(slot)

    /** Slots in flip order. */
    fun flipOrder(): List<Int> = when (order) {
        Order.EASY -> List(pyramidCards) { it }
        Order.HARD -> (pyramidRows - 1 downTo 0).flatMap { r -> List(r + 1) { r * (r + 1) / 2 + it } }
    }
}

/** ceil((4 × players + pyramid cards) / 52). */
fun decksFor(players: Int, rules: Rules): Int = (4 * players + rules.pyramidCards + 51) / 52

enum class Suit {
    HEARTS,
    DIAMONDS,
    CLUBS,
    SPADES,
    ;

    val red: Boolean get() = this == HEARTS || this == DIAMONDS
    val guess: Move get() = Move.valueOf(name)
}

/** Rank 2..14, ace high. Equal cards from different decks are equal values. */
data class Card(val suit: Suit, val rank: Int)

/** Round 4 ("rainbow") is a suit guess: HEARTS..SPADES. PLAY/KEEP answer a pyramid match; PICK names a target. */
enum class Move { RED, BLACK, HIGHER, LOWER, INSIDE, OUTSIDE, HEARTS, DIAMONDS, CLUBS, SPADES, FLIP, NEXT, PLAY, KEEP, PICK }

enum class Stage { DEAL, PYRAMID, BUS, RESULTS }

/** The four questions, 1-based, as picture-button pairs. */
fun choicesFor(question: Int): List<Move> = when (question) {
    1 -> listOf(Move.RED, Move.BLACK)
    2 -> listOf(Move.HIGHER, Move.LOWER)
    3 -> listOf(Move.INSIDE, Move.OUTSIDE)
    else -> Suit.entries.map { it.guess }
}

/**
 * Is [move] right for [card] given the earlier cards [refs]? Equal rank is wrong on higher/lower and inside/outside.
 * Higher/lower compares with the last reference (deal: card 1; bus: the card before).
 */
fun judge(move: Move, card: Card, refs: List<Card>): Boolean = when (move) {
    Move.RED -> card.suit.red
    Move.BLACK -> !card.suit.red
    Move.HIGHER -> card.rank > refs.last().rank
    Move.LOWER -> card.rank < refs.last().rank
    Move.INSIDE -> card.rank > refs.minOf { it.rank } && card.rank < refs.maxOf { it.rank }
    Move.OUTSIDE -> card.rank < refs.minOf { it.rank } || card.rank > refs.maxOf { it.rank }
    Move.HEARTS, Move.DIAMONDS, Move.CLUBS, Move.SPADES -> card.suit.guess == move
    else -> error("$move is not a guess")
}

/** A deal or bus guess. [at] is the revision it was made at, so two equal guesses stay distinct. */
data class Guess(val at: Int, val player: String, val question: Int, val move: Move, val card: Card, val correct: Boolean)

/** [player] played [cards] onto the pyramid and gave [asks] (row value × cards) to [target]. */
data class Match(val player: String, val cards: List<Card>, val target: String, val asks: Int)

/** A turned pyramid card and the plays made on it so far, in seat order. */
data class Flip(val at: Int, val slot: Int, val card: Card, val value: Int, val matches: List<Match>)
data class Ride(val player: String, val tries: Int)

data class View(
    val stage: Stage,
    val revision: Int,
    /** Deal: whose turn. Pyramid: who chooses Play/Keep or a target. Bus: the rider. Otherwise null. */
    val turn: String?,
    /** The question being asked (deal or Hard bus), 1..4; 0 otherwise. */
    val question: Int,
    val choices: List<Move>,
    /** Every hand, face-up, in seat order. */
    val hands: List<List<Card>>,
    val decks: Int,
    val deckLeft: Int,
    /** Pyramid slots top row first; null = still face-down. */
    val pyramid: List<Card?>,
    val nextSlot: Int?,
    val lastGuess: Guess?,
    val lastFlip: Flip?,
    /** Pyramid: [turn] played these cards and now picks a target (choices = [Move.PICK]); empty otherwise. */
    val playing: List<Card>,
    /** Pyramid: players still to choose on the current flip, after [turn], in seat order. */
    val waiting: List<String>,
    val riders: List<String>,
    /** Classic bus: the face-up start card. */
    val busStart: Card?,
    /** The current attempt; null = face-down. */
    val bus: List<Card?>,
    /** The rider's try, 1-based; 0 outside the bus. */
    val attempt: Int,
    /** The last bus guess was wrong; NEXT reshuffles and starts over. */
    val crashed: Boolean,
    /** The rider got through; NEXT goes to the next rider or the end. */
    val arrived: Boolean,
    val rides: List<Ride>,
)

@Serializable private data class Save(
    val version: Int,
    val game: String,
    val players: List<Player>,
    val rules: Rules,
    val seed: Int,
    /** One char per accepted move, oldest first: 'a' + ordinal, or a PICK as [PICK_BASE] + target seat. */
    val moves: String,
)

// Replay contract: Park–Miller 16807 and descending Fisher–Yates (no platform RNG). Several decks are shuffled as one.
private class Shuffle(seed: Int) {
    private var state = ((seed.toLong() - Int.MIN_VALUE) % 2147483646L) + 1
    fun deck(decks: Int = 1): MutableList<Card> {
        val deck = MutableList(decks) { Suit.entries.flatMap { suit -> (2..14).map { Card(suit, it) } } }.flatten().toMutableList()
        for (i in deck.lastIndex downTo 1) {
            state = (state * 16807L) % 2147483647L
            val j = ((state - 1) % (i + 1)).toInt()
            val tmp = deck[i]
            deck[i] = deck[j]
            deck[j] = tmp
        }
        return deck
    }
}

/** Immutable session. Nothing is secret, so there is no cover or identity gate. */
class Bussen private constructor(private val machine: Machine) {
    val rules get() = machine.rules
    val roster get() = machine.roster()
    fun view(): View = machine.view()
    fun checkpoint(): String = machine.checkpoint()

    /** [target] is a player ID, required for [Move.PICK] only. */
    fun act(revision: Int, move: Move, target: String? = null): Bussen = Bussen(machine.fork().apply { act(revision, move, target) })

    companion object {
        fun start(players: List<Player>, rules: Rules = Rules(), seed: Int): Bussen = Bussen(Machine.start(players, rules, seed))
        fun restore(json: String): Bussen = Bussen(Machine.restore(json))
    }
}

private class Machine private constructor(private val players: List<Player>, val rules: Rules, private val seed: Int) {
    companion object {
        const val VERSION = 3
        private const val PICK_BASE = 0x100

        // shortcut: a Hard bus has no try limit, so the bound is generous; replay is O(moves) per tap.
        private const val MAX_MOVES = 200_000
        fun start(players: List<Player>, rules: Rules, seed: Int): Machine {
            require(players.size >= 2) { "Bussen needs at least 2 players." }
            require(players.all { it.id.isNotBlank() && it.id.length <= 64 && it.name.isNotBlank() && it.name.trim().length <= 64 })
            require(players.distinctBy { it.id }.size == players.size) { "Duplicate player ID." }
            require(players.distinctBy { it.name.trim().lowercase() }.size == players.size) { "Give each seat a distinct name." }
            require(rules.pyramidRows in 3..5 && rules.busLength in 3..5) { "Choose 3–5 pyramid rows and a bus of 3–5 cards." }
            return Machine(players.map { it.copy(name = it.name.trim()) }, rules, seed)
        }
        fun restore(json: String): Machine {
            require(json.length <= MAX_MOVES + 100_000) { "Checkpoint is too large." }
            val s = Json.decodeFromString<Save>(json)
            require(s.version == VERSION && s.game == "bussen") { "Unsupported Bussen checkpoint." }
            val machine = start(s.players, s.rules, s.seed)
            for (c in s.moves) machine.replay(c)
            return machine
        }
    }

    private val shuffle = Shuffle(seed)
    private val decks = decksFor(players.size, rules)
    private val deck = shuffle.deck(decks)
    private val hands = List(players.size) { mutableListOf<Card>() }
    private val pyramid = arrayOfNulls<Card>(rules.pyramidCards)
    private val flipOrder = rules.flipOrder()
    private val moves = StringBuilder()
    private var stage = Stage.DEAL
    private var seat = 0
    private var question = 1
    private var flipped = 0
    private var lastGuess: Guess? = null
    private var lastFlip: Flip? = null
    private var waiting = emptyList<Int>()
    private var playing = emptyList<Card>()
    private var riders = emptyList<Int>()
    private var rider = 0
    private var busDeck = mutableListOf<Card>()
    private var busStart: Card? = null
    private val busCards = mutableListOf<Card>()
    private var attempt = 0
    private var crashed = false
    private var arrived = false
    private val rides = mutableListOf<Ride>()

    fun roster() = players.toList()
    fun fork(): Machine = Machine(players, rules, seed).also { next -> for (c in moves) next.replay(c) }

    private fun replay(c: Char) = if (c.code >= PICK_BASE) {
        act(moves.length, Move.PICK, players.getOrNull(c.code - PICK_BASE)?.id ?: throw IllegalArgumentException("Unknown target."))
    } else {
        act(moves.length, Move.entries.getOrNull(c - 'a')?.takeIf { it != Move.PICK } ?: throw IllegalArgumentException("Unknown move."))
    }

    private fun busQuestion() = busCards.size % 4 + 1
    private fun choices(): List<Move> = when (stage) {
        Stage.DEAL -> choicesFor(question)

        Stage.PYRAMID -> when {
            playing.isNotEmpty() -> listOf(Move.PICK)
            waiting.isNotEmpty() -> listOf(Move.PLAY, Move.KEEP)
            else -> listOf(if (flipped < pyramid.size) Move.FLIP else Move.NEXT)
        }

        Stage.BUS -> when {
            crashed || arrived -> listOf(Move.NEXT)
            rules.busMode == BusMode.CLASSIC -> choicesFor(2)
            else -> choicesFor(busQuestion())
        }

        Stage.RESULTS -> emptyList()
    }

    fun view() = View(
        stage = stage,
        revision = moves.length,
        turn = when (stage) {
            Stage.DEAL -> players[seat].id
            Stage.PYRAMID -> waiting.firstOrNull()?.let { players[it].id }
            Stage.BUS -> players[riders[rider]].id
            else -> null
        },
        question = when {
            stage == Stage.DEAL -> question
            stage == Stage.BUS && rules.busMode == BusMode.HARD && !crashed && !arrived -> busQuestion()
            else -> 0
        },
        choices = choices(),
        hands = hands.map { it.toList() },
        decks = decks,
        deckLeft = deck.size,
        pyramid = pyramid.toList(),
        nextSlot = flipOrder.getOrNull(flipped),
        lastGuess = lastGuess,
        lastFlip = lastFlip,
        playing = playing,
        waiting = waiting.drop(1).map { players[it].id },
        riders = riders.map { players[it].id },
        busStart = busStart,
        bus = if (stage == Stage.BUS) busCards + List(rules.busLength - busCards.size) { null } else emptyList(),
        attempt = attempt,
        crashed = crashed,
        arrived = arrived,
        rides = rides.toList(),
    )

    fun checkpoint(): String = Json.encodeToString(Save(VERSION, "bussen", players, rules, seed, moves.toString()))

    fun act(revision: Int, move: Move, target: String? = null) {
        require(revision == moves.length && move in choices()) { "Stale or unsupported action." }
        require(moves.length < MAX_MOVES) { "This game is too long to save." }
        val to = players.indexOfFirst { it.id == target }
        require((move == Move.PICK) == (to >= 0) && (move == Move.PICK || target == null)) { "A target goes with PICK only." }
        when (stage) {
            Stage.DEAL -> {
                val card = deck.removeAt(0)
                val hand = hands[seat]
                lastGuess = Guess(moves.length, players[seat].id, question, move, card, judge(move, card, hand.take(question - 1)))
                hand += card
                if (++seat == players.size) {
                    seat = 0
                    if (++question > 4) stage = Stage.PYRAMID
                }
            }

            Stage.PYRAMID -> when (move) {
                Move.FLIP -> flip()

                Move.PLAY -> {
                    val hand = hands[waiting.first()]
                    playing = hand.filter { it.rank == lastFlip!!.card.rank }
                    hand.removeAll { it.rank == lastFlip!!.card.rank }
                }

                Move.KEEP -> waiting = waiting.drop(1)

                Move.PICK -> {
                    val f = lastFlip!!
                    lastFlip = f.copy(matches = f.matches + Match(players[waiting.first()].id, playing, players[to].id, f.value * playing.size))
                    playing = emptyList()
                    waiting = waiting.drop(1)
                }

                else -> boardBus()
            }

            Stage.BUS -> when {
                crashed -> {
                    attempt++
                    dealBus()
                }

                arrived -> if (++rider < riders.size) {
                    attempt = 1
                    dealBus()
                } else {
                    finish()
                }

                else -> {
                    val card = busDeck.removeAt(0)
                    val refs = if (rules.busMode == BusMode.CLASSIC) listOf(busCards.lastOrNull() ?: busStart!!) else busCards.takeLast(busQuestion() - 1)
                    val q = if (rules.busMode == BusMode.CLASSIC) 2 else busQuestion()
                    val right = judge(move, card, refs)
                    lastGuess = Guess(moves.length, players[riders[rider]].id, q, move, card, right)
                    busCards += card
                    if (!right) {
                        crashed = true
                    } else if (busCards.size == rules.busLength) {
                        arrived = true
                        rides += Ride(players[riders[rider]].id, attempt)
                    }
                }
            }

            Stage.RESULTS -> error("Finished")
        }
        moves.append(if (move == Move.PICK) (PICK_BASE + to).toChar() else 'a' + move.ordinal)
    }

    private fun flip() {
        val slot = flipOrder[flipped++]
        val card = deck.removeAt(0)
        pyramid[slot] = card
        // Each holder of the rank chooses in turn: Play (then pick a target) or Keep.
        waiting = players.indices.filter { i -> hands[i].any { it.rank == card.rank } }
        lastGuess = null
        lastFlip = Flip(moves.length, slot, card, rules.value(slot), emptyList())
    }

    private fun boardBus() {
        val most = hands.maxOf { it.size }
        riders = if (most == 0) emptyList() else players.indices.filter { hands[it].size == most }
        if (riders.isEmpty()) return finish()
        stage = Stage.BUS
        attempt = 1
        dealBus()
    }

    private fun dealBus() {
        busDeck = shuffle.deck()
        busStart = if (rules.busMode == BusMode.CLASSIC) busDeck.removeAt(0) else null
        busCards.clear()
        crashed = false
        arrived = false
        lastGuess = null
    }

    private fun finish() {
        stage = Stage.RESULTS
        busStart = null
        busCards.clear()
        attempt = 0
        crashed = false
        arrived = false
    }
}

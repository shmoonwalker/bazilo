package app.bazilo.games.horserace

import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable data class Player(val id: String, val name: String, val color: String = "")

@Serializable
data class Rules(
    val trackLength: Int = 7,
    val rounds: Int = 3,
    val falter: Boolean = true,
)

enum class Suit { HEARTS, DIAMONDS, CLUBS, SPADES }

data class Card(val suit: Suit, val rank: Int)

@Serializable
enum class Move {
    OPEN,
    NEXT,
    FLIP,
    HEARTS,
    DIAMONDS,
    CLUBS,
    SPADES,
}

enum class Stage { PICK, RACE, ROUND, RESULTS }

enum class Step { HANDOFF, CHOICE, FEEDBACK, FINISHED, COVERED }

data class Standing(val player: Player, val points: Int, val pick: Suit?)

data class View(
    val stage: Stage,
    val step: Step,
    val revision: Int,
    val actor: String?,
    val round: Int,
    val rounds: Int,
    val trackLength: Int,
    val falter: Boolean,
    val choices: List<Move>,
    val positions: Map<Suit, Int>,
    val track: List<Card?>,
    val reveal: Card?,
    val setback: Suit?,
    val winner: Suit?,
    val finishingOrder: List<Suit>,
    val awards: Map<String, Int>,
    val standings: List<Standing>,
    val winners: List<String>,
    val myPick: Suit?,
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

/** V1 replay contract: Park–Miller 16807 and descending Fisher–Yates (Bussen pattern). */
private class Shuffle(seed: Int) {
    private var state = ((seed.toLong() - Int.MIN_VALUE) % 2147483646L) + 1

    fun deck(): MutableList<Card> {
        val deck = Suit.values().flatMap { suit -> (2..14).map { Card(suit, it) } }.toMutableList()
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

/** Immutable session. Retain the returned successor only after its checkpoint was saved. */
class HorseRace private constructor(private val machine: Machine) {
    val rules get() = machine.rules
    val roster get() = machine.roster()
    fun view(): View = machine.view()
    fun checkpoint(): String = machine.checkpoint()
    fun act(revision: Int, actor: String?, move: Move): HorseRace =
        HorseRace(machine.fork().apply { act(revision, actor, move) })
    fun pause(): HorseRace = HorseRace(machine.fork().apply { pause() })
    fun resume(actor: String?): HorseRace = HorseRace(machine.fork().apply { resume(actor) })

    companion object {
        fun start(players: List<Player>, rules: Rules = Rules(), seed: Int): HorseRace =
            HorseRace(Machine.start(players, rules, seed))

        fun restore(json: String): HorseRace = HorseRace(Machine.restore(json))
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
            require(rules.trackLength in 5..9) { "Choose a track of 5–9 links." }
            require(rules.rounds in 1..5) { "Choose 1–5 rounds." }
            return Machine(players.map { it.copy(name = it.name.trim()) }, rules, seed)
        }

        fun restore(json: String): Machine {
            require(json.length <= 128_000) { "Checkpoint is too large." }
            val s = Json.decodeFromString<Save>(json)
            require(s.version == VERSION && s.game == "horse-race") { "Unsupported Horse Race checkpoint." }
            require(s.events.size <= MAX_EVENTS)
            val engine = start(s.players, s.rules, s.seed)
            for ((actor, move) in s.events) engine.act(engine.events.size, actor, move)
            engine.pause()
            return engine
        }
    }

    private val shuffle = Shuffle(seed)
    private val events = mutableListOf<Event>()
    private val scores = IntArray(players.size)
    private val picks = arrayOfNulls<Suit>(players.size)
    private val positions = Suit.values().associateWith { 0 }.toMutableMap()
    private val trackRevealed = BooleanArray(rules.trackLength)
    private var track: List<Card> = emptyList()
    private var stock: MutableList<Card> = mutableListOf()
    private var stage = Stage.PICK
    private var step = Step.HANDOFF
    private var covered = false
    private var seat = 0
    private var round = 1
    private var reveal: Card? = null
    private var setback: Suit? = null
    private var winner: Suit? = null
    private var finishingOrder: List<Suit> = emptyList()
    private val awards = mutableMapOf<String, Int>()
    private val arrival = mutableMapOf<Suit, Int>()
    private var arrivalTick = 0

    init {
        dealRound()
    }

    fun roster() = players.toList()

    fun fork(): Machine = Machine(players, rules, seed).also { next ->
        for ((i, event) in events.withIndex()) next.act(i, event.actor, event.move)
        next.covered = covered
    }

    private fun dealRound() {
        picks.fill(null)
        Suit.values().forEach { positions[it] = 0 }
        trackRevealed.fill(false)
        reveal = null
        setback = null
        winner = null
        finishingOrder = emptyList()
        awards.clear()
        arrival.clear()
        arrivalTick = 0
        var attempts = 0
        while (true) {
            require(++attempts <= 64) { "Could not deal a fair track." }
            val deck = shuffle.deck()
            val raceCards = deck.filter { it.rank != 14 }.toMutableList()
            val candidate = raceCards.take(rules.trackLength)
            val rest = raceCards.drop(rules.trackLength).toMutableList()
            if (!rules.falter && !trackPossible(candidate)) continue
            track = candidate
            stock = rest
            break
        }
        stage = Stage.PICK
        step = Step.HANDOFF
        seat = 0
    }

    /** Face-up odds mode needs enough remaining cards of each suit to reach the finish. */
    private fun trackPossible(links: List<Card>): Boolean {
        val counts = Suit.values().associateWith { suit -> links.count { it.suit == suit } }
        return counts.values.all { it <= 12 - (rules.trackLength + 1) }
    }

    private fun actor(): String? = when (stage) {
        Stage.PICK -> players[seat].id
        Stage.RACE, Stage.ROUND -> null
        Stage.RESULTS -> null
    }

    private fun choices(): List<Move> = when {
        covered || step == Step.FINISHED -> emptyList()
        step == Step.HANDOFF -> listOf(Move.OPEN)
        step == Step.FEEDBACK -> listOf(Move.NEXT)
        stage == Stage.PICK && step == Step.CHOICE ->
            listOf(Move.HEARTS, Move.DIAMONDS, Move.CLUBS, Move.SPADES)
        stage == Stage.RACE && step == Step.CHOICE -> listOf(Move.FLIP)
        stage == Stage.ROUND && step == Step.CHOICE -> listOf(Move.NEXT)
        else -> emptyList()
    }

    private fun publicTrack(): List<Card?> = List(rules.trackLength) { i ->
        when {
            !rules.falter -> track[i]
            trackRevealed[i] -> track[i]
            else -> null
        }
    }

    private fun placeOrder(): List<Suit> {
        val byPlace = Suit.values().sortedWith(
            compareByDescending<Suit> { positions.getValue(it) }
                .thenBy { arrival[it] ?: Int.MAX_VALUE }
                .thenBy { it.ordinal },
        )
        return byPlace
    }

    private fun standingList(exposePicks: Boolean): List<Standing> {
        if (covered) return emptyList()
        return players.indices.map { i ->
            Standing(
                players[i],
                scores[i],
                if (exposePicks) picks[i] else null,
            )
        }
    }

    fun view(): View {
        val exposeRace = !covered && stage != Stage.PICK
        val exposePick = !covered && stage == Stage.PICK && (step == Step.CHOICE || step == Step.FEEDBACK)
        val exposeResult = !covered && (stage == Stage.ROUND || stage == Stage.RESULTS)
        val myPick = if (exposePick && actor() != null) picks[seat] else null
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
            round = round,
            rounds = rules.rounds,
            trackLength = rules.trackLength,
            falter = rules.falter,
            choices = choices(),
            positions = if (covered) emptyMap() else positions.toMap(),
            track = if (covered) emptyList() else publicTrack(),
            reveal = if (!covered && step == Step.FEEDBACK) reveal else null,
            setback = if (!covered && step == Step.FEEDBACK) setback else null,
            winner = if (exposeResult || (exposeRace && winner != null && step == Step.FEEDBACK)) winner else null,
            finishingOrder = if (exposeResult) finishingOrder else emptyList(),
            awards = if (exposeResult) awards.toMap() else emptyMap(),
            standings = standingList(exposeResult),
            winners = winners,
            myPick = myPick,
        )
    }

    fun checkpoint(): String =
        Json.encodeToString(Save(VERSION, "horse-race", players, rules, seed, events.toList()))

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
            Move.OPEN -> step = Step.CHOICE
            Move.NEXT -> advance()
            Move.FLIP -> flip()
            Move.HEARTS, Move.DIAMONDS, Move.CLUBS, Move.SPADES -> {
                require(stage == Stage.PICK && step == Step.CHOICE)
                picks[seat] = Suit.valueOf(move.name)
                step = Step.FEEDBACK
            }
        }
        events.add(Event(actor, move))
    }

    private fun flip() {
        require(stage == Stage.RACE && step == Step.CHOICE)
        setback = null
        if (stock.isEmpty()) {
            settleRace(forced = true)
            return
        }
        val card = stock.removeAt(0)
        reveal = card
        val suit = card.suit
        val nextPos = positions.getValue(suit) + 1
        positions[suit] = nextPos
        arrivalTick++
        arrival[suit] = arrivalTick
        if (rules.falter) {
            val link = nextPos
            if (link in 1..rules.trackLength && !trackRevealed[link - 1]) {
                trackRevealed[link - 1] = true
                val stumble = track[link - 1].suit
                positions[stumble] = (positions.getValue(stumble) - 1).coerceAtLeast(0)
                setback = stumble
            }
        }
        if (positions.values.any { it > rules.trackLength }) {
            settleRace(forced = false)
        } else {
            step = Step.FEEDBACK
        }
    }

    private fun settleRace(forced: Boolean) {
        val order = if (!forced && positions.values.any { it > rules.trackLength }) {
            val crossed = Suit.values().filter { positions.getValue(it) > rules.trackLength }
            val winnerSuit = crossed.minBy { arrival.getValue(it) }
            winner = winnerSuit
            listOf(winnerSuit) + placeOrder().filter { it != winnerSuit }
        } else {
            val order = placeOrder()
            winner = order.first()
            order
        }
        finishingOrder = order
        awards.clear()
        val first = order[0]
        val second = order.getOrNull(1)
        for (i in players.indices) {
            val pick = picks[i] ?: continue
            val gain = when (pick) {
                first -> 3
                second -> 1
                else -> 0
            }
            if (gain > 0) {
                awards[players[i].id] = gain
                scores[i] += gain
            }
        }
        step = Step.FEEDBACK
    }

    private fun advance() {
        reveal = null
        setback = null
        when (stage) {
            Stage.PICK -> {
                require(picks[seat] != null)
                seat++
                if (seat >= players.size) {
                    stage = Stage.RACE
                    step = Step.CHOICE
                    seat = 0
                } else {
                    step = Step.HANDOFF
                }
            }
            Stage.RACE -> {
                if (winner != null) {
                    stage = Stage.ROUND
                    step = Step.CHOICE
                } else {
                    step = Step.CHOICE
                }
            }
            Stage.ROUND -> {
                if (round >= rules.rounds) {
                    stage = Stage.RESULTS
                    step = Step.FINISHED
                } else {
                    round++
                    dealRound()
                }
            }
            Stage.RESULTS -> error("Finished")
        }
    }
}

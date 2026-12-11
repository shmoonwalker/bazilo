package app.bazilo.games.pantomime

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** How a turn's card is chosen: by the opposing team from three, at random (experts), or word after word (Speed). */
enum class Kind { CHOOSE, RANDOM, SPEED }

@Serializable data class TeamSpec(val id: String, val name: String, val colorIndex: Int)

@Serializable data class Config(
    val teams: List<TeamSpec>,
    val kind: Kind = Kind.CHOOSE,
    val rounds: Int = 3,
    val speedMinutes: Int = 2,
)
const val EXTRA_MS = 30_000
const val MAX_EXTRA = 3
private const val MAX_CHANGES = 50

private fun validLabels(labels: List<String>) = labels.all { it.isNotBlank() && it == it.trim() && it.length <= 40 } &&
    labels.map { it.lowercase() }.distinct().size == labels.size

fun Config.validate() {
    require(teams.size in PantomimeTeamCount) { "Choose 2–6 teams." }
    require(validLabels(teams.map { it.id }) && validLabels(teams.map { it.name })) { "Give every team a distinct name." }
    require(rounds in 1..12) { "Choose 1–12 rounds." }
    require(speedMinutes in 1..3) { "Choose 1–3 minutes for Speed." }
}

enum class Phase { PICK, HANDOFF, PEEK, ACTING, RESULT, FINISHED }
enum class End { GOT, TIME, FOUL }

/** A settled turn: [guessed] score their points, [open] is the card on screen when it ended (unscored). */
@Serializable data class Turn(
    val team: Int,
    val guessed: List<String>,
    val missed: List<String>,
    val open: String?,
    val penalty: Int,
    val end: End,
) {
    val points get() = guessed.sumOf { cardsById.getValue(it).level.points } - penalty
}

/** The turn in progress. Helpers cost one point each; the first word change is free. */
@Serializable data class Live(
    val offers: List<String> = emptyList(),
    val card: String? = null,
    val guessed: List<String> = emptyList(),
    val missed: List<String> = emptyList(),
    val changes: Int = 0,
    val topic: Boolean = false,
    val extra: Int = 0,
    val ms: Int = 0,
) {
    val penalty get() = maxOf(0, changes - 1) + (if (topic) 1 else 0) + extra
}

@Serializable data class State(
    val turn: Int,
    val phase: Phase,
    val live: Live,
    val cursor: List<Int> = listOf(0, 0, 0),
    val draws: Int = 0,
    val log: List<Turn> = emptyList(),
)

data class View(
    val phase: Phase,
    val paused: Boolean,
    val kind: Kind,
    /** One-based. */
    val turn: Int,
    val turns: Int,
    val round: Int,
    val rounds: Int,
    val actor: Int,
    val picker: Int,
    /** The three choices, only while picking. */
    val offers: List<Prompt>,
    /** The actor's card, only while peeking or acting. */
    val card: Prompt?,
    val topicShown: Boolean,
    val remainingMs: Int,
    val totalMs: Int,
    val changeIsFree: Boolean,
    val canAddTime: Boolean,
    val guessed: List<Prompt>,
    val missed: Int,
    val penalty: Int,
    val scores: List<Int>,
    /** Scores before the last settled turn, for the race track. */
    val before: List<Int>,
    val last: Turn?,
    val winners: List<Int>,
)

@Serializable private data class Save(val game: String, val version: Int, val config: Config, val seed: Int, val state: State)

private val wire = Json { encodeDefaults = true }

/** A fixed integer mix, so the same seed always deals the same cards (replay, not secrecy). */
private fun mix(seed: Int, salt: Int): Int {
    var x = seed * -0x61c88647 + salt * -0x7a143595
    x = x xor (x ushr 16)
    x *= 0x45d9f3b
    x = x xor (x ushr 16)
    return x and Int.MAX_VALUE
}

private fun pools(seed: Int): List<List<String>> = Level.entries.map { level ->
    val bag = cards.filter { it.level == level }.map { it.id }.toMutableList()
    for (i in bag.lastIndex downTo 1) {
        val j = mix(seed, level.ordinal * 1000 + i) % (i + 1)
        val t = bag[i]
        bag[i] = bag[j]
        bag[j] = t
    }
    bag
}

/**
 * Immutable session; every move returns its successor. Moves carry the visible one-based turn and throw
 * IllegalArgumentException when stale or illegal. Time comes only from [elapse] (foreground host milliseconds).
 */
class Pantomime private constructor(
    val config: Config,
    private val seed: Int,
    private val pools: List<List<String>>,
    private val s: State,
    private val paused: Boolean,
) {
    private val teams get() = config.teams.size
    private val turns get() = config.rounds * teams
    private fun at(state: State, paused: Boolean = this.paused) = Pantomime(config, seed, pools, state, paused)

    private fun baseMs(card: String?) = if (config.kind == Kind.SPEED) config.speedMinutes * 60_000 else (card?.let { cardsById.getValue(it).level.seconds } ?: 0) * 1000

    private fun State.deal(level: Level): Pair<String, State> {
        val pool = pools[level.ordinal]
        val id = pool[cursor[level.ordinal] % pool.size]
        return id to copy(cursor = cursor.mapIndexed { i, c -> if (i == level.ordinal) c + 1 else c })
    }

    private fun State.dealRandom(): Pair<String, State> = copy(draws = draws + 1).deal(Level.entries[mix(seed, -1 - draws) % 3])

    /** A fresh turn [n]: three offers (one per level, shuffled) to pick from, or a random card at the gate. */
    private fun State.begin(n: Int): State {
        if (config.kind == Kind.CHOOSE) {
            var st = this
            val offers = Level.entries.map { level -> st.deal(level).also { st = it.second }.first }.toMutableList()
            val r = mix(seed, 5000 + n)
            val first = offers.removeAt(r % 3)
            offers.add((r / 3) % 3, first)
            return st.copy(turn = n, phase = Phase.PICK, live = Live(offers = offers))
        }
        val (card, st) = dealRandom()
        return st.copy(turn = n, phase = Phase.HANDOFF, live = Live(card = card, ms = baseMs(card)))
    }

    fun view(): View {
        val scores = MutableList(teams) { 0 }
        s.log.forEach { scores[it.team] += it.points }
        val before = scores.toMutableList()
        val last = s.log.lastOrNull()?.takeIf { s.phase == Phase.RESULT || s.phase == Phase.FINISHED }
        last?.let { before[it.team] -= it.points }
        val l = s.live
        val secret = !paused && (s.phase == Phase.PEEK || s.phase == Phase.ACTING)
        val top = scores.maxOrNull()
        return View(
            phase = s.phase,
            paused = paused,
            kind = config.kind,
            turn = s.turn + 1,
            turns = turns,
            round = s.turn / teams + 1,
            rounds = config.rounds,
            actor = s.turn % teams,
            picker = (s.turn + teams - 1) % teams,
            offers = if (!paused && s.phase == Phase.PICK) l.offers.map(cardsById::getValue) else emptyList(),
            card = if (secret) l.card?.let(cardsById::getValue) else null,
            topicShown = l.topic,
            remainingMs = l.ms,
            totalMs = baseMs(l.card) + l.extra * EXTRA_MS,
            changeIsFree = l.changes == 0,
            canAddTime = l.extra < MAX_EXTRA,
            guessed = l.guessed.map(cardsById::getValue),
            missed = l.missed.size,
            penalty = l.penalty,
            scores = scores,
            before = before,
            last = last,
            winners = if (s.phase == Phase.FINISHED) scores.indices.filter { scores[it] == top } else emptyList(),
        )
    }

    private fun expect(turn: Int, vararg phases: Phase) {
        require(!paused && s.phase in phases && turn == s.turn + 1) { "Action does not match the live turn or phase." }
    }
    private fun live(l: Live) = at(s.copy(live = l))
    private fun helpers() = require(config.kind != Kind.SPEED) { "Helpers are off in Speed." }

    /** The picking team hands this offer to the actor. */
    fun choose(turn: Int, id: String): Pantomime {
        expect(turn, Phase.PICK)
        require(id in s.live.offers) { "Pick one of the three cards." }
        return at(s.copy(phase = Phase.HANDOFF, live = Live(card = id, ms = baseMs(id))))
    }

    /** The actor has the phone: show their card privately. */
    fun ready(turn: Int): Pantomime { expect(turn, Phase.HANDOFF); return at(s.copy(phase = Phase.PEEK)) }

    /** "Let's go": the clock runs. */
    fun go(turn: Int): Pantomime { expect(turn, Phase.PEEK); return at(s.copy(phase = Phase.ACTING)) }

    /** The actor's team guessed it. Speed scores it and shows the next word; otherwise the turn ends. */
    fun got(turn: Int): Pantomime {
        expect(turn, Phase.ACTING)
        val l = s.live
        val guessed = l.guessed + l.card!!
        if (config.kind != Kind.SPEED) return settle(End.GOT, l.copy(guessed = guessed, card = null))
        val (next, st) = s.dealRandom()
        return at(st.copy(live = l.copy(guessed = guessed, card = next)))
    }

    /** Speed only: too hard, next word, no points. */
    fun miss(turn: Int): Pantomime {
        expect(turn, Phase.ACTING)
        require(config.kind == Kind.SPEED) { "Only Speed moves on without a guess." }
        val (next, st) = s.dealRandom()
        return at(st.copy(live = s.live.copy(missed = s.live.missed + s.live.card!!, card = next)))
    }

    /** A different word of the same level; the first change in a turn is free, later ones cost a point. */
    fun change(turn: Int): Pantomime {
        expect(turn, Phase.PEEK, Phase.ACTING)
        helpers()
        require(s.live.changes < MAX_CHANGES)
        val (next, st) = s.deal(cardsById.getValue(s.live.card!!).level)
        return at(st.copy(live = s.live.copy(card = next, changes = s.live.changes + 1)))
    }

    /** Show the category so the actor can tell their team (−1). */
    fun topic(turn: Int): Pantomime {
        expect(turn, Phase.PEEK, Phase.ACTING)
        helpers()
        require(!s.live.topic) { "The topic is already shown." }
        return live(s.live.copy(topic = true))
    }

    /** Thirty more seconds (−1), at most [MAX_EXTRA] times a turn. */
    fun extraTime(turn: Int): Pantomime {
        expect(turn, Phase.ACTING)
        helpers()
        require(s.live.extra < MAX_EXTRA) { "No more extra time this turn." }
        return live(s.live.copy(extra = s.live.extra + 1, ms = s.live.ms + EXTRA_MS))
    }

    /** The opposing team saw a word, a sound, mouthing or pointing: the turn ends and the open card scores 0. */
    fun foul(turn: Int): Pantomime { expect(turn, Phase.ACTING); return settle(End.FOUL, s.live) }

    fun elapse(turn: Int, elapsedMs: Long): Pantomime {
        expect(turn, Phase.ACTING)
        require(elapsedMs >= 0)
        return if (elapsedMs >= s.live.ms) settle(End.TIME, s.live.copy(ms = 0)) else live(s.live.copy(ms = s.live.ms - elapsedMs.toInt()))
    }

    private fun settle(end: End, l: Live) =
        at(s.copy(phase = Phase.RESULT, live = Live(), log = s.log + Turn(s.turn % teams, l.guessed, l.missed, l.card, l.penalty, end)))

    /** From the turn result to the next team, or to the end. */
    fun next(turn: Int): Pantomime {
        expect(turn, Phase.RESULT)
        return if (s.turn + 1 == turns) at(s.copy(phase = Phase.FINISHED)) else at(s.begin(s.turn + 1))
    }

    private fun safe() = if (s.phase == Phase.PEEK || s.phase == Phase.ACTING) s.copy(phase = Phase.HANDOFF) else s

    /** Covers the card: a running turn goes back to the hand-off gate with its time, word and helpers kept. */
    fun pause(): Pantomime {
        require(s.phase != Phase.FINISHED)
        return at(safe(), paused = true)
    }
    fun resume(): Pantomime { require(paused); return at(s, paused = false) }
    fun checkpoint(): String = wire.encodeToString(Save.serializer(), Save(ID, VERSION, config, seed, safe()))

    companion object {
        const val ID = "pantomime"
        const val VERSION = 2

        fun start(config: Config, seed: Int): Pantomime {
            config.validate()
            val p = Pantomime(config, seed, pools(seed), State(0, Phase.PICK, Live()), false)
            return p.at(with(p) { p.s.begin(0) })
        }

        /** Rejects anything but a well-formed v2 save; v1 saves (players, cycles) fail here and in the shell's version check. */
        fun restore(json: String): Pantomime {
            require(json.length <= 65_536) { "Checkpoint is too large." }
            val save = runCatching { wire.decodeFromString(Save.serializer(), json) }.getOrElse { throw IllegalArgumentException("Unreadable Pantomime checkpoint.", it) }
            require(save.game == ID && save.version == VERSION) { "Unsupported Pantomime checkpoint." }
            val game = start(save.config, save.seed)
            val st = save.state
            val l = st.live
            val n = game.teams
            val known = { id: String? -> id == null || id in cardsById }
            val turns = game.turns
            val settled = when (st.phase) {
                Phase.PICK, Phase.HANDOFF -> st.turn
                Phase.RESULT, Phase.FINISHED -> st.turn + 1
                else -> -1
            }
            require(
                st.turn in 0 until turns && st.log.size == settled && (st.phase != Phase.FINISHED || settled == turns) &&
                    st.log.withIndex().all { (i, t) -> t.team == i % n && t.penalty >= 0 && (t.guessed + t.missed + listOfNotNull(t.open)).all(known) } &&
                    st.cursor.size == 3 && st.cursor.all { it >= 0 } && st.draws >= 0 &&
                    (l.offers + l.guessed + l.missed + listOfNotNull(l.card)).all(known) &&
                    l.changes in 0..MAX_CHANGES && l.extra in 0..MAX_EXTRA &&
                    when (st.phase) {
                        Phase.PICK -> save.config.kind == Kind.CHOOSE && l.offers.size == 3 && l == Live(offers = l.offers)
                        Phase.HANDOFF -> l.card != null && l.offers.isEmpty() && l.ms in 1..(game.baseMs(l.card) + l.extra * EXTRA_MS)
                        else -> l == Live()
                    },
            ) { "Invalid Pantomime checkpoint." }
            return game.at(st, paused = st.phase != Phase.FINISHED)
        }
    }
}

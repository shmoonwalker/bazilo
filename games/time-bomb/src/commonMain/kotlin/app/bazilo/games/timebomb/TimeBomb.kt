package app.bazilo.games.timebomb

import kotlinx.serialization.Required
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable data class Player(val id: String, val name: String, @Required val colorIndex: Int = 0)

@Serializable data class Team(val id: String, val name: String, val members: List<String>, @Required val colorIndex: Int = 0)

@Serializable enum class Pace(val lowMs: Int, val highMs: Int) {
    STANDARD(20_000, 45_000),
    RELAXED(45_000, 75_000),
}

@Serializable data class Config(
    val players: List<Player>,
    @Required val teams: List<Team> = emptyList(),
    @Required val rounds: Int = 5,
    @Required val pace: Pace = Pace.STANDARD,
    /** One prompt kind, or null for the mix. */
    @Required val prompts: Kind? = null,
) {
    fun validate() {
        fun named(entries: List<Pair<String, String>>) {
            require(
                entries.all { (id, name) ->
                    listOf(id, name).all { it.isNotBlank() && it == it.trim() && it.length <= 64 && it.none(Char::isISOControl) }
                },
            ) { "Use a nonblank ID and name of at most 64 characters." }
            require(
                entries.distinctBy { it.first }.size == entries.size &&
                    entries.distinctBy { it.second.lowercase() }.size == entries.size,
            ) { "IDs and display names must be distinct." }
        }
        require(players.size in 2..12) { "Choose 2–12 players." }
        require(rounds in 1..12) { "Choose 1–12 rounds." }
        named(players.map { it.id to it.name })
        if (teams.isNotEmpty()) {
            require(teams.size in 2..4) { "Choose 2–4 teams or play individually." }
            named(teams.map { it.id to it.name })
            require(teams.all { it.members.size == teams.first().members.size && it.members.size >= 2 }) {
                "Each team needs the same number of players, at least two."
            }
            val roster = players.map { it.id }.toSet()
            val assignments = teams.flatMap { it.members }
            require(assignments.size == players.size && assignments.toSet() == roster) { "Assign every player exactly once." }
        }
    }

    internal fun detached() = copy(players = players.toList(), teams = teams.map { it.copy(members = it.members.toList()) })
}

@Serializable enum class Phase { READY, LIVE, PAUSED, RECAP, FINISHED }
data class Turn(val round: Int, val passes: Int)
data class Standing(val id: String, val label: String, val marks: Int)

/**
 * [heat] is 0 at the start of a live round and grows with *elapsed* time (1 at the pace's longest fuse); it drives
 * the bomb's tick and wobble. The fuse length is random, so heat never tells how much time is left.
 * In RECAP and FINISHED [holder] is the player the bomb went off on.
 */
data class View(
    val phase: Phase,
    val turn: Turn,
    val holder: Player,
    val prompt: Prompt?,
    val standings: List<Standing>,
    val winnerIds: List<String>,
    val heat: Float = 0f,
    /** Marks per player ID (the sooty faces), also in team mode. */
    val playerMarks: Map<String, Int> = emptyMap(),
)

// Private storage wire format, never a screen model. Final pass counts reconstruct all penalties.
@Serializable private data class Save(
    val game: String,
    val version: Int,
    val config: Config,
    val seed: Int,
    val phase: Phase,
    val completed: List<Int>,
    val passes: Int,
    val remainingMs: Int,
)

private data class Deal(val prompt: Prompt, val fuseMs: Int)
private fun plan(c: Config, seed: Int): List<Deal> {
    // Deliberate 32-bit wraparound. No dependency on platform RNG or Kotlin's shuffle algorithm.
    var state = seed
    fun draw(bound: Int): Int {
        state = state * 1664525 + 1013904223
        return (state.toUInt().toLong() * bound / 4294967296L).toInt()
    }
    val pool = EnglishContent.prompts.filter { c.prompts == null || it.kind == c.prompts }
    val deck = mutableListOf<Prompt>()
    var previous: Prompt? = null
    return List(c.rounds) {
        if (deck.isEmpty()) {
            deck.addAll(pool)
            for (i in deck.lastIndex downTo 1) {
                val j = draw(i + 1)
                val tmp = deck[i]; deck[i] = deck[j]; deck[j] = tmp
            }
            if (deck.last() == previous) {
                val tmp = deck[0]; deck[0] = deck.last(); deck[deck.lastIndex] = tmp
            }
        }
        val card = deck.removeAt(deck.lastIndex)
        previous = card
        Deal(card, c.pace.lowMs + draw(c.pace.highMs - c.pace.lowMs + 1))
    }
}

/** Private, never mutated or exposed. Build once per start/restore; share across all successors. */
private class Match(c: Config, seed: Int) {
    val deals = plan(c, seed)
    val byId = c.players.associateBy { it.id }
    val order = if (c.teams.isEmpty()) {
        c.players.map { it.id }
    } else {
        c.teams.first().members.indices.flatMap { seat -> c.teams.map { it.members[seat] } }
    }
}

/** Persistent state value. Commands return successors; a clock sample is never obtained implicitly. */
class TimeBomb private constructor(
    private val s: Save,
    private val match: Match,
    // never saved: the next process has a different clock origin
    private val lastMs: Long? = null,
) {
    private val c get() = s.config
    private val order get() = match.order
    private fun successor(save: Save, clock: Long? = lastMs) = TimeBomb(save, match, clock)
    private fun ended() = s.phase == Phase.RECAP || s.phase == Phase.FINISHED
    private fun index() = s.completed.size - if (ended()) 1 else 0
    private fun holderAt(roundIndex: Int, passes: Int) = order[(roundIndex + passes % order.size) % order.size]
    private fun turn() = Turn(index() + 1, if (ended()) s.completed.last() else s.passes)
    val settings: Config get() = c.detached()

    /** The relay order around the table: setup order, or team members interleaved. */
    val seats: List<Player> get() = order.map { match.byId.getValue(it) }

    fun view(): View {
        val turn = turn()
        val hit = s.completed.mapIndexed { i, passes -> holderAt(i, passes) }
        val marks = if (c.teams.isEmpty()) hit else hit.map { id -> c.teams.first { id in it.members }.id }
        val entries = if (c.teams.isEmpty()) c.players.map { it.id to it.name } else c.teams.map { it.id to it.name }
        val scores = entries.map { (id, name) -> Standing(id, name, marks.count { it == id }) }
        return View(
            s.phase,
            turn,
            match.byId.getValue(holderAt(index(), turn.passes)),
            if (s.phase == Phase.LIVE) match.deals[index()].prompt else null,
            scores,
            if (s.phase == Phase.FINISHED) scores.filter { it.marks == scores.minOf { score -> score.marks } }.map { it.id } else emptyList(),
            if (s.phase == Phase.LIVE || s.phase == Phase.PAUSED) (match.deals[index()].fuseMs - s.remainingMs).toFloat() / c.pace.highMs else 0f,
            hit.groupingBy { it }.eachCount(),
        )
    }

    fun arm(round: Int, now: Long): TimeBomb {
        require(s.phase == Phase.READY && round == turn().round && now >= 0)
        return successor(s.copy(phase = Phase.LIVE, remainingMs = match.deals[index()].fuseMs), now)
    }
    fun resume(round: Int, now: Long): TimeBomb {
        require(s.phase == Phase.PAUSED && round == turn().round && now >= 0)
        return successor(s.copy(phase = Phase.LIVE), now)
    }

    /** Expiry wins equality and always shows a recap (the BOOM), even after the last round. */
    private fun settle(now: Long): TimeBomb {
        val last = checkNotNull(lastMs)
        require(now >= last) { "Clock moved backwards." }
        val elapsed = now - last
        if (elapsed >= s.remainingMs) {
            val completed = s.completed + s.passes
            return successor(
                s.copy(
                    phase = Phase.RECAP,
                    completed = completed,
                    passes = 0,
                    remainingMs = 0,
                ),
                null,
            )
        }
        return if (elapsed == 0L) this else successor(s.copy(remainingMs = s.remainingMs - elapsed.toInt()), now)
    }

    /** Call on the same serialized host loop. Stale/late timer notifications are harmless. */
    fun tick(round: Int, now: Long): TimeBomb =
        if (s.phase == Phase.LIVE && round == turn().round && now >= checkNotNull(lastMs)) settle(now) else this

    /** Bind token to the rendered button; a duplicate tap cannot transfer twice. */
    fun pass(expected: Turn, now: Long): TimeBomb {
        require(s.phase == Phase.LIVE && expected == turn())
        val at = settle(now)
        if (at.s.phase != Phase.LIVE) return at
        require(at.s.passes < Int.MAX_VALUE)
        return at.successor(at.s.copy(passes = at.s.passes + 1))
    }
    fun pause(now: Long): TimeBomb {
        if (s.phase != Phase.LIVE) return this
        val at = settle(now)
        return if (at.s.phase == Phase.LIVE) at.successor(at.s.copy(phase = Phase.PAUSED), null) else at
    }
    fun next(roundJustEnded: Int): TimeBomb {
        require(s.phase == Phase.RECAP && roundJustEnded == turn().round)
        return successor(s.copy(phase = if (s.completed.size == c.rounds) Phase.FINISHED else Phase.READY))
    }

    /** Project a covered save at now. Even expiry during sampling cannot change the receiver. */
    fun checkpoint(now: Long): String = codec.encodeToString(pause(now).s)

    companion object {
        /** 2: prompt kinds replace themes/difficulty, seat colours, a recap after the last round. v1 saves are refused. */
        const val VERSION = 2
        private val codec = Json { encodeDefaults = true }
        fun start(config: Config, seed: Int): TimeBomb {
            config.validate()
            val c = config.detached()
            return TimeBomb(Save("time-bomb", VERSION, c, seed, Phase.READY, emptyList(), 0, 0), Match(c, seed))
        }

        /** Throws IllegalArgumentException on incompatible, corrupt, or unreachable stored state. */
        fun restore(json: String): TimeBomb {
            require(json.length <= 65536) { "Checkpoint too large." }
            val save = codec.decodeFromString<Save>(json)
            require(save.game == "time-bomb" && save.version == VERSION) { "Incompatible checkpoint." }
            save.config.validate()
            require(save.completed.size <= save.config.rounds && save.completed.all { it >= 0 } && save.passes >= 0)
            val n = save.completed.size
            val rounds = save.config.rounds
            val match = Match(save.config, save.seed)
            when (save.phase) {
                Phase.LIVE -> throw IllegalArgumentException("Uncovered live checkpoint.")

                Phase.READY -> require(n < rounds && save.passes == 0 && save.remainingMs == 0)

                Phase.PAUSED -> {
                    require(n < rounds)
                    require(save.remainingMs in 1..match.deals[n].fuseMs)
                }

                Phase.RECAP -> require(n in 1..rounds && save.passes == 0 && save.remainingMs == 0)

                Phase.FINISHED -> require(n == rounds && save.passes == 0 && save.remainingMs == 0)
            }
            return TimeBomb(save, match)
        }
    }
}

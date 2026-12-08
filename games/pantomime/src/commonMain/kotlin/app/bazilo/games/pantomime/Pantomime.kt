package app.bazilo.games.pantomime

import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable data class Player(val id: String, val name: String)

@Serializable data class Team(val id: String, val name: String, val members: List<String>)
enum class Mode { INDIVIDUAL, TEAMS }

@Serializable data class Config(
    val players: List<Player>,
    val mode: Mode = Mode.INDIVIDUAL,
    val teams: List<Team> = emptyList(),
    val cycles: Int = 1,
    val seconds: Int = 60,
    val theme: Theme? = null,
    val difficulty: Difficulty? = null,
)

private fun validLabels(labels: List<String>) = labels.all { it.isNotBlank() && it == it.trim() && it.length <= 80 } &&
    labels.map { it.lowercase() }.distinct().size == labels.size

fun Config.validate() {
    require(players.size in 2..12) { "Choose 2–12 players." }
    require(validLabels(players.map { it.id }) && validLabels(players.map { it.name })) { "Give every player a distinct ID and name." }
    require(cycles in 1..3 && seconds in listOf(30, 60, 90)) { "Choose 1–3 cycles and a 30, 60 or 90 second clock." }
    if (mode == Mode.INDIVIDUAL) {
        require(teams.isEmpty()) { "Individual mode does not use teams." }
        return
    }
    require(teams.size in 2..4 && teams.all { it.members.size >= 2 }) { "Choose 2–4 teams of at least two." }
    require(validLabels(teams.map { it.id }) && validLabels(teams.map { it.name })) { "Give every team a distinct ID and name." }
    val members = teams.flatMap { it.members }
    require(members.size == players.size && members.toSet() == players.map { it.id }.toSet()) { "Assign every player exactly once." }
    require(teams.maxOf { it.members.size } - teams.minOf { it.members.size } <= 1) { "Balance team sizes to within one." }
}

private fun Config.snapshot() = copy(players = players.toList(), teams = teams.map { it.copy(members = it.members.toList()) })

enum class Phase { HANDOFF, PRIVATE, ACTING, RECAP, FINISHED }
enum class Outcome { CORRECT, PASS, TIMEOUT }
data class Seat(val actor: String, val guesser: String, val scoringId: String)
data class View(
    val phase: Phase,
    val paused: Boolean,
    val turn: Int,
    val turns: Int,
    val seat: Seat?,
    val remainingMs: Int,
    val prompt: Prompt?,
    val outcome: Outcome?,
    val scores: Map<String, Int>,
    val winners: List<String>,
)

// The persisted phases themselves never grant private visibility or start the clock.
@Serializable private data class Save(
    val game: String,
    val version: Int,
    val config: Config,
    val seed: Int,
    val phase: Phase,
    val remainingMs: Int,
    val outcomes: List<Outcome>,
)
private val wire = Json { encodeDefaults = true }

// Fixed unsigned 32-bit LCG and Fisher-Yates. This is a replay mechanism, not a secret key.
private fun deal(config: Config, seed: Int, count: Int): List<Prompt> {
    val pool = cards.filter { (config.theme == null || config.theme == it.theme) && (config.difficulty == null || config.difficulty == it.difficulty) }
    var rng = seed.toUInt()
    val dealt = mutableListOf<Prompt>()
    while (dealt.size < count) {
        val bag = pool.toMutableList()
        for (i in bag.lastIndex downTo 1) {
            rng = rng * 1664525u + 1013904223u
            val j = ((rng.toULong() * (i + 1).toULong()) shr 32).toInt()
            val temp = bag[i]; bag[i] = bag[j]; bag[j] = temp
        }
        if (bag.size > 1 && bag.first() == dealt.lastOrNull()) {
            val first = bag[0]; bag[0] = bag[1]; bag[1] = first
        }
        dealt.addAll(bag.take(count - dealt.size))
    }
    return dealt
}

private fun Config.schedule(): List<Seat> {
    if (mode == Mode.INDIVIDUAL) {
        return List(cycles * players.size) { turn ->
            val actor = players[turn % players.size].id
            Seat(actor, players[(turn + 1) % players.size].id, actor)
        }
    }
    return List(cycles * teams.maxOf { it.members.size } * teams.size) { turn ->
        val team = teams[turn % teams.size]
        val lap = turn / teams.size
        Seat(team.members[lap % team.members.size], team.members[(lap + 1) % team.members.size], team.id)
    }
}

/** Immutable session. Retain the returned successor to apply a legal action.
 * Illegal arguments/checkpoints throw IllegalArgumentException. Clock input is foreground time only. */
class Pantomime private constructor(
    private val config: Config,
    private val seed: Int,
    private val schedule: List<Seat>,
    private val deck: List<Prompt>,
    private val outcomes: List<Outcome>,
    private val phase: Phase,
    private val paused: Boolean,
    private val ms: Int,
) {
    private fun next(
        phase: Phase = this.phase,
        paused: Boolean = this.paused,
        ms: Int = this.ms,
        outcomes: List<Outcome> = this.outcomes,
    ) =
        Pantomime(config, seed, schedule, deck, outcomes, phase, paused, ms)
    private val index get() = if (phase == Phase.RECAP || phase == Phase.FINISHED) outcomes.size - 1 else outcomes.size

    fun settings() = config.snapshot()
    fun view(): View {
        val scores = schedule.associate { it.scoringId to 0 }.toMutableMap()
        outcomes.forEachIndexed { i, o ->
            if (o == Outcome.CORRECT) {
                val key = schedule[i].scoringId
                scores[key] = scores.getValue(key) + 1
            }
        }
        return View(
            phase, paused, index + 1, schedule.size, if (phase == Phase.FINISHED) null else schedule[index],
            ms, if (!paused && phase == Phase.PRIVATE) deck[index] else null,
            if (phase == Phase.RECAP) outcomes.last() else null, scores,
            if (phase == Phase.FINISHED) scores.filterValues { it == scores.values.maxOrNull() }.keys.toList() else emptyList(),
        )
    }

    private fun expect(p: Phase, turn: Int) {
        require(!paused && phase == p && turn == index + 1) { "Action does not match the live turn or phase." }
    }

    fun reveal(turn: Int, actor: String): Pantomime {
        expect(Phase.HANDOFF, turn)
        require(actor == schedule[index].actor) { "Hand the phone to the named actor." }
        return next(phase = Phase.PRIVATE)
    }
    fun startActing(turn: Int): Pantomime { expect(Phase.PRIVATE, turn); return next(phase = Phase.ACTING) }
    fun correct(turn: Int): Pantomime { expect(Phase.ACTING, turn); return finish(Outcome.CORRECT) }
    fun pass(turn: Int): Pantomime {
        require(phase == Phase.PRIVATE || phase == Phase.ACTING)
        expect(phase, turn)
        return finish(Outcome.PASS)
    }
    fun elapse(turn: Int, elapsedMs: Long): Pantomime {
        expect(Phase.ACTING, turn)
        require(elapsedMs >= 0)
        return if (elapsedMs >= ms.toLong()) finish(Outcome.TIMEOUT) else next(ms = ms - elapsedMs.toInt())
    }
    private fun finish(result: Outcome) = next(phase = Phase.RECAP, ms = 0, outcomes = outcomes + result)
    fun advance(turn: Int): Pantomime {
        expect(Phase.RECAP, turn)
        return if (outcomes.size == schedule.size) {
            next(phase = Phase.FINISHED)
        } else {
            next(phase = Phase.HANDOFF, ms = config.seconds * 1000)
        }
    }
    private fun safePhase() = if (phase == Phase.PRIVATE || phase == Phase.ACTING) Phase.HANDOFF else phase
    fun pause(): Pantomime {
        require(phase != Phase.FINISHED)
        return next(phase = safePhase(), paused = true)
    }
    fun resume(): Pantomime { require(paused); return next(paused = false) }
    fun checkpoint(): String = wire.encodeToString(Save("pantomime", 1, config, seed, safePhase(), ms, outcomes))

    companion object {
        fun start(config: Config, seed: Int): Pantomime {
            val owned = config.snapshot()
            owned.validate()
            val schedule = owned.schedule()
            return Pantomime(
                owned,
                seed,
                schedule,
                deal(owned, seed, schedule.size),
                emptyList(),
                Phase.HANDOFF,
                false,
                owned.seconds * 1000,
            )
        }
        fun restore(json: String): Pantomime {
            require(json.length <= 65_536) { "Checkpoint is too large." }
            val s = wire.decodeFromString<Save>(json)
            require(s.game == "pantomime" && s.version == 1) { "Unsupported Pantomime checkpoint." }
            val game = start(s.config, s.seed)
            val n = game.schedule.size
            require(
                when (s.phase) {
                    Phase.HANDOFF -> s.outcomes.size < n && s.remainingMs in 1..(s.config.seconds * 1000)
                    Phase.RECAP -> s.outcomes.size in 1..n && s.remainingMs == 0
                    Phase.FINISHED -> s.outcomes.size == n && s.remainingMs == 0
                    else -> false
                },
            ) { "Invalid checkpoint phase, timer or turn history." }
            return game.next(s.phase, paused = s.phase != Phase.FINISHED, ms = s.remainingMs, outcomes = s.outcomes)
        }
    }
}

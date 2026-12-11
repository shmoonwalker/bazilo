package app.bazilo.games.pantomime

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.random.Random

enum class Kind { CLASSIC, SPEED }
enum class Phase { PICK, LEVEL, HANDOFF, PEEK, ACTING, RESULT, FINISHED }
enum class End { GOT, TIME, FOUL }

@Serializable data class TeamSpec(val id: String, val name: String, val colorIndex: Int)

@Serializable data class Config(
    val teams: List<TeamSpec>,
    val kind: Kind = Kind.CLASSIC,
    val rounds: Int = 3,
    val speedMinutes: Int = 2,
)

private fun Config.validate() {
    fun distinctLabels(values: List<String>) = values.all { it.isNotBlank() && it == it.trim() && it.length <= 40 } &&
        values.map(String::lowercase).toSet().size == values.size
    require(teams.size in PantomimeTeamCount && teams.size <= Int.MAX_VALUE / 12)
    require(distinctLabels(teams.map { it.id }) && distinctLabels(teams.map { it.name }))
    require(teams.all { it.colorIndex >= 0 })
    require(rounds in 1..12 && speedMinutes in 1..3)
}

@Serializable internal data class Turn(
    val team: Int,
    val guessed: List<String>,
    val open: String?,
    val penalty: Int,
    val bonus: Int,
    val end: End,
) {
    val base get() = guessed.sumOf { wordsById.getValue(it).level.points }
    val points get() = base + bonus - penalty
}

@Serializable private data class Live(
    val category: WordCategory? = null,
    val level: WordLevel? = null,
    val card: String? = null,
    val guessed: List<String> = emptyList(),
    val missed: Int = 0,
    val fouls: Int = 0,
    val changed: Boolean = false,
    val hardRun: Int = 0,
    val remainingMs: Int = 0,
    val started: Boolean = false,
)

@Serializable private data class State(
    val turn: Int = 0,
    val phase: Phase = Phase.PICK,
    val live: Live = Live(),
    val lastShown: Map<String, Long> = emptyMap(),
    val log: List<Turn> = emptyList(),
)

@Serializable private data class Save(val game: String, val version: Int, val config: Config, val seed: Int, val state: State)

internal data class View(
    val phase: Phase,
    val paused: Boolean,
    val kind: Kind,
    val turn: Int,
    val turns: Int,
    val round: Int,
    val rounds: Int,
    val actor: Int,
    val category: WordCategory?,
    val card: WordPrompt?,
    val remainingMs: Int,
    val totalMs: Int,
    val canChange: Boolean,
    val guessed: List<String>,
    val missed: Int,
    val fouls: Int,
    val scores: List<Int>,
    val before: List<Int>,
    val last: Turn?,
    val winners: List<Int>,
)

internal val wordsById = wordBank.associateBy { it.id }

class Pantomime private constructor(
    val config: Config,
    private val seed: Int,
    private val deck: List<WordPrompt>,
    private val s: State,
    private val paused: Boolean,
) {
    private val turns get() = config.teams.size * config.rounds
    private val actor get() = s.turn % config.teams.size
    private val live get() = s.live
    private fun totalMs(l: Live) = (if (config.kind == Kind.SPEED) config.speedMinutes * 60 else l.level?.seconds ?: 0) * 1000
    private fun at(state: State, paused: Boolean = this.paused) = Pantomime(config, seed, deck, state, paused)

    internal fun view(): View {
        val scores = MutableList(config.teams.size) { 0 }
        s.log.forEach { scores[it.team] += it.points }
        val last = s.log.lastOrNull()?.takeIf { s.phase == Phase.RESULT || s.phase == Phase.FINISHED }
        val before = scores.toMutableList()
        last?.let { before[it.team] -= it.points }
        val leadingScore = scores.max()
        return View(
            s.phase, paused, config.kind, s.turn + 1, turns, s.turn / scores.size + 1, config.rounds, actor, live.category,
            live.card?.takeIf { !paused && (s.phase == Phase.PEEK || s.phase == Phase.ACTING) }?.let(wordsById::getValue),
            live.remainingMs, totalMs(live), config.kind == Kind.CLASSIC && !live.changed,
            live.guessed, live.missed, live.fouls, scores, before, last, scores.indices.filter { scores[it] == leadingScore },
        )
    }

    private fun expect(turn: Int, vararg phases: Phase) {
        require(!paused && turn == s.turn + 1 && s.phase in phases) { "That move is unavailable now." }
    }

    fun pickCategory(turn: Int, category: WordCategory?): Pantomime {
        expect(turn, Phase.PICK)
        if (config.kind == Kind.CLASSIC) {
            requireNotNull(category)
            return at(s.copy(phase = Phase.LEVEL, live = Live(category = category)))
        }
        val l = Live(category = category, remainingMs = totalMs(Live()))
        return at(s.copy(phase = Phase.HANDOFF).draw(l, WordLevel.EASY))
    }

    fun pickLevel(turn: Int, level: WordLevel): Pantomime {
        expect(turn, Phase.LEVEL)
        val l = live.copy(level = level, remainingMs = level.seconds * 1000)
        return at(s.copy(phase = Phase.HANDOFF).draw(l, level))
    }

    fun pickAnotherCategory(turn: Int): Pantomime {
        expect(turn, Phase.LEVEL)
        return at(s.copy(phase = Phase.PICK, live = Live()))
    }

    fun ready(turn: Int): Pantomime {
        expect(turn, Phase.HANDOFF)
        return at(s.copy(phase = if (live.started) Phase.ACTING else Phase.PEEK))
    }

    fun go(turn: Int): Pantomime {
        expect(turn, Phase.PEEK)
        return at(s.copy(phase = Phase.ACTING, live = live.copy(started = true)))
    }

    fun change(turn: Int): Pantomime {
        expect(turn, Phase.PEEK, Phase.ACTING)
        require(config.kind == Kind.CLASSIC && !live.changed)
        return at(s.draw(live.copy(changed = true), requireNotNull(live.level)))
    }

    fun got(turn: Int): Pantomime {
        expect(turn, Phase.ACTING)
        val card = requireNotNull(live.card)
        val l = live.copy(guessed = live.guessed + card)
        if (config.kind == Kind.SPEED) return advanceSpeed(l)
        val base = wordsById.getValue(card).level.points
        val turnSeconds = totalMs(l) / 1000
        val secondsLeft = (l.remainingMs + 999) / 1000
        val bonus = (base * secondsLeft + turnSeconds - 1) / turnSeconds
        return settle(End.GOT, l.copy(card = null), penalty = if (l.changed) 2 else 0, bonus = bonus)
    }

    fun miss(turn: Int): Pantomime {
        expect(turn, Phase.ACTING)
        require(config.kind == Kind.SPEED)
        return advanceSpeed(live.copy(missed = live.missed + 1))
    }

    fun foul(turn: Int): Pantomime {
        expect(turn, Phase.ACTING)
        if (config.kind == Kind.SPEED) return advanceSpeed(live.copy(fouls = live.fouls + 1))
        return settle(End.FOUL, live, penalty = 1)
    }

    private fun advanceSpeed(l: Live): Pantomime {
        val elapsed = totalMs(l) - l.remainingMs
        val reset = l.hardRun == 3
        val next = when {
            reset || elapsed * 3 < totalMs(l) -> WordLevel.EASY
            elapsed * 3 < totalMs(l) * 2 -> WordLevel.MEDIUM
            (s.lastShown.values.maxOrNull() ?: 0L) % 2 == 0L -> WordLevel.HARD
            else -> WordLevel.EXPERT
        }
        return at(s.draw(if (reset) l.copy(hardRun = 0) else l, next))
    }

    private fun State.draw(l: Live, level: WordLevel): State {
        val next = nextPrompt(deck, lastShown, l.category, level)
        val run = if (next.level >= WordLevel.HARD) (l.hardRun + 1).coerceAtMost(3) else 0
        val draw = (lastShown.values.maxOrNull() ?: 0L) + 1
        return copy(live = l.copy(card = next.id, hardRun = run), lastShown = lastShown + (next.id to draw))
    }

    fun elapse(turn: Int, elapsedMs: Long): Pantomime {
        expect(turn, Phase.ACTING)
        require(elapsedMs >= 0)
        if (elapsedMs == 0L) return this
        return if (elapsedMs >= live.remainingMs) {
            settle(End.TIME, live, penalty = live.fouls)
        } else {
            at(s.copy(live = live.copy(remainingMs = live.remainingMs - elapsedMs.toInt())))
        }
    }

    private fun settle(end: End, l: Live, penalty: Int, bonus: Int = 0): Pantomime =
        at(s.copy(phase = Phase.RESULT, live = Live(), log = s.log + Turn(actor, l.guessed, l.card, penalty, bonus, end)))

    fun next(turn: Int): Pantomime {
        expect(turn, Phase.RESULT)
        return if (turn == turns) at(s.copy(phase = Phase.FINISHED)) else at(s.copy(turn = turn, phase = Phase.PICK))
    }

    private fun covered() = when (s.phase) {
        Phase.PEEK, Phase.ACTING -> s.copy(phase = Phase.HANDOFF)
        else -> s
    }

    fun pause(): Pantomime = at(covered(), s.phase != Phase.FINISHED)
    fun resume(): Pantomime = at(s, paused = false)
    fun checkpoint(): String = Json.encodeToString(Save.serializer(), Save(ID, VERSION, config, seed, covered()))

    private fun validateState() {
        require(s.turn in 0 until turns)
        val settled = s.phase == Phase.RESULT || s.phase == Phase.FINISHED
        require(s.log.size == s.turn + if (settled) 1 else 0)
        require(s.phase != Phase.FINISHED || s.turn + 1 == turns)
        require(s.lastShown.keys.all { it in wordsById })
        require(s.lastShown.values.all { it in 1 until Long.MAX_VALUE } && s.lastShown.values.toSet().size == s.lastShown.size)
        fun known(id: String?) = id == null || id in s.lastShown
        require(
            s.log.withIndex().all { (i, t) ->
                t.team == i % config.teams.size && t.penalty >= 0 && t.bonus in 0..12 && t.guessed.all(::known) && known(t.open) &&
                    if (config.kind == Kind.SPEED) {
                        t.end == End.TIME && t.bonus == 0 && t.open != null
                    } else {
                        when (t.end) {
                            End.GOT -> t.guessed.size == 1 && t.open == null && t.penalty in setOf(0, 2) && t.bonus in 1..t.base
                            End.FOUL -> t.guessed.isEmpty() && t.open != null && t.penalty == 1 && t.bonus == 0
                            End.TIME -> t.guessed.isEmpty() && t.open != null && t.penalty == 0 && t.bonus == 0
                        }
                    }
            },
        )
        require(
            when (s.phase) {
                Phase.PICK, Phase.RESULT, Phase.FINISHED -> live == Live()

                Phase.LEVEL -> config.kind == Kind.CLASSIC && live.category != null && live == Live(category = live.category)

                Phase.HANDOFF -> live.card != null && known(live.card) && live.guessed.all(::known) &&
                    live.remainingMs in 1..totalMs(live) && live.hardRun in 0..3 && live.missed >= 0 && live.fouls >= 0 &&
                    (live.started || (live.remainingMs == totalMs(live) && live.guessed.isEmpty() && live.missed == 0 && live.fouls == 0)) &&
                    if (config.kind == Kind.CLASSIC) {
                        live.category != null && live.level != null && live.guessed.isEmpty() && live.missed == 0 && live.fouls == 0
                    } else {
                        live.level == null && !live.changed
                    }

                Phase.PEEK, Phase.ACTING -> false
            },
        )
    }

    companion object {
        const val ID = "pantomime"
        const val VERSION = 3

        fun start(config: Config, seed: Int): Pantomime {
            config.validate()
            return Pantomime(config, seed, wordBank.shuffled(Random(seed)), State(), false)
        }

        fun restore(json: String): Pantomime {
            val save = runCatching { Json.decodeFromString(Save.serializer(), json) }
                .getOrElse { throw IllegalArgumentException("Unreadable Pantomime checkpoint.", it) }
            require(save.game == ID && save.version == VERSION) { "Unsupported Pantomime checkpoint." }
            save.config.validate()
            return Pantomime(save.config, save.seed, wordBank.shuffled(Random(save.seed)), save.state, save.state.phase != Phase.FINISHED)
                .also { it.validateState() }
        }
    }
}

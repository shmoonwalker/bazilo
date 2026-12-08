package app.bazilo.games.codecrackers

import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable data class Player(val id: String, val name: String)
@Serializable data class Team(val id: String, val name: String, val members: List<String>)

@Serializable
enum class Difficulty(val codeLength: Int, val guessLimit: Int) {
    EASY(3, 8),
    HARD(4, 5),
}

@Serializable
enum class CodeSource { SETTER, APP }

@Serializable
data class Config(
    val players: List<Player>,
    val teams: List<Team> = emptyList(),
    val rounds: Int = 3,
    val difficulty: Difficulty = Difficulty.EASY,
    val codeSource: CodeSource = CodeSource.SETTER,
) {
    fun validate() {
        require(players.size in 2..12) { "Choose 2–12 players." }
        require(rounds in 1..5) { "Choose 1–5 rounds." }
        named(players.map { it.id to it.name })
        when (teams.size) {
            0 -> Unit
            1, 2 -> {
                named(teams.map { it.id to it.name })
                require(teams.all { it.members.isNotEmpty() }) { "Each team needs at least one player." }
                val assigned = teams.flatMap { it.members }
                require(assigned.size == players.size && assigned.toSet() == players.map { it.id }.toSet()) {
                    "Put every player on exactly one team."
                }
                require(teams.none { it.id in players.map { p -> p.id } }) { "Team IDs must differ from player IDs." }
            }
            else -> throw IllegalArgumentException("Use at most two teams.")
        }
        if (codeSource == CodeSource.SETTER) {
            require(players.size >= 2) { "Setter mode needs at least two players." }
        }
    }

    internal fun detached() = copy(
        players = players.toList(),
        teams = teams.map { it.copy(members = it.members.toList()) },
    )
}

private fun named(entries: List<Pair<String, String>>) {
    require(entries.all { (id, name) ->
        listOf(id, name).all { it.isNotBlank() && it == it.trim() && it.length <= 64 && it.none(Char::isISOControl) }
    }) { "Use a nonblank ID and name of at most 64 characters." }
    require(
        entries.distinctBy { it.first }.size == entries.size &&
            entries.distinctBy { it.second.lowercase() }.size == entries.size,
    ) { "IDs and display names must be distinct." }
}

enum class Phase { SETTER_PASS, GUESSING, ROUND_RESULT, FINISHED }

data class Clue(
    val sideId: String,
    val guess: List<Int>,
    val exact: Int,
    val close: Int,
)

data class RoundResult(
    val code: List<Int>,
    val crackedBy: String?,
    val points: Map<String, Int>,
)

data class PublicView(
    val players: List<Player>,
    val teams: List<Team>,
    val round: Int,
    val rounds: Int,
    val phase: Phase,
    val difficulty: Difficulty,
    val codeSource: CodeSource,
    val setterId: String?,
    val actorSideId: String?,
    val guessesLeft: Int,
    val clueLog: List<Clue>,
    val scores: Map<String, Int>,
    val last: RoundResult?,
    val ranking: List<Pair<String, Int>>,
    val paused: Boolean,
    val secretOpen: Boolean,
)

/** Successful private open has two outputs; the covered source is unchanged. */
class Opened internal constructor(val session: CodeCrackers, val setterId: String)

private enum class Kind { SET_CODE, GUESS, NEXT }

@Serializable
private data class Move(
    val kind: Kind,
    val round: Int,
    val actor: String?,
    val digits: List<Int> = emptyList(),
)

@Serializable
private data class Save(
    val game: String,
    val version: Int,
    val config: Config,
    val seed: Int,
    val moves: List<Move>,
    val paused: Boolean,
)

private val wire = Json { encodeDefaults = true }

/** Park–Miller LCG. Return the draw and the advanced stream. */
private data class Draw(val index: Int, val next: Long)

private fun draw(initial: Long, size: Int): Draw {
    val ceiling = 2147483646L - 2147483646L % size
    var value = initial
    while (true) {
        value = (value * 48271L) % 2147483647L
        if (value - 1 < ceiling) return Draw(((value - 1) % size).toInt(), value)
    }
}

private fun seedStream(seed: Int): Long = ((seed.toLong() - Int.MIN_VALUE.toLong()) % 2147483646L) + 1

internal fun scoreCode(code: List<Int>, guess: List<Int>): Pair<Int, Int> {
    var exact = 0
    val codeLeft = mutableListOf<Int>()
    val guessLeft = mutableListOf<Int>()
    for (i in code.indices) {
        if (code[i] == guess[i]) exact++
        else {
            codeLeft += code[i]
            guessLeft += guess[i]
        }
    }
    var close = 0
    for (digit in guessLeft) {
        val at = codeLeft.indexOf(digit)
        if (at >= 0) {
            close++
            codeLeft.removeAt(at)
        }
    }
    return exact to close
}

internal fun requireCode(digits: List<Int>, length: Int) {
    require(digits.size == length) { "Enter exactly $length digits." }
    require(digits.all { it in 0..9 }) { "Digits must be 0–9." }
    require(digits.distinct().size == digits.size) { "Digits must all be different." }
}

private fun generateCode(stream: Long, length: Int): Pair<List<Int>, Long> {
    val pool = (0..9).toMutableList()
    var rng = stream
    val code = MutableList(length) { 0 }
    for (i in 0 until length) {
        val pick = draw(rng, pool.size)
        code[i] = pool.removeAt(pick.index)
        rng = pick.next
    }
    return code to rng
}

private data class State(
    val rng: Long,
    val scores: Map<String, Int>,
    val history: List<Move> = emptyList(),
    val round: Int = 0,
    val phase: Phase = Phase.SETTER_PASS,
    val code: List<Int> = emptyList(),
    val clues: List<Clue> = emptyList(),
    val open: Boolean = false,
    val paused: Boolean = false,
    val last: RoundResult? = null,
)

class CodeCrackers private constructor(
    private val config: Config,
    private val seed: Int,
    private val s: State,
) {
    companion object {
        fun start(config: Config, seed: Int): CodeCrackers {
            config.validate()
            val frozen = config.detached()
            val initial = State(
                rng = seedStream(seed),
                scores = scoringIds(frozen).associateWith { 0 },
            )
            val base = CodeCrackers(frozen, seed, initial)
            return base.withState(base.deal())
        }

        fun restore(json: String): CodeCrackers {
            require(json.length <= 200_000) { "Checkpoint too large." }
            val saved = wire.decodeFromString<Save>(json)
            require(saved.game == "code-crackers" && saved.version == 1) { "Unsupported Code Crackers checkpoint." }
            var game = start(saved.config, saved.seed)
            val maxMoves = saved.config.rounds * (2 + saved.config.difficulty.guessLimit)
            require(saved.moves.size <= maxMoves)
            for (move in saved.moves) {
                if (move.kind == Kind.SET_CODE) {
                    require(game.s.phase == Phase.SETTER_PASS && !game.s.open)
                    game = game.openSetter().session
                }
                game = game.apply(move)
            }
            return if (saved.paused) game.pause() else game
        }

        private fun scoringIds(config: Config): List<String> {
            val sides = crackerSideIds(config)
            return if (config.codeSource == CodeSource.SETTER) {
                config.players.map { it.id } + sides.filter { it !in config.players.map { p -> p.id } }
            } else {
                sides.ifEmpty { listOf("crackers") }
            }
        }

        internal fun crackerSideIds(config: Config): List<String> = when (config.teams.size) {
            0 -> listOf("crackers")
            1 -> listOf(config.teams.single().id)
            else -> config.teams.map { it.id }
        }
    }

    private val ids = config.players.map { it.id }
    private val sides = crackerSideIds(config)
    private fun withState(next: State) = CodeCrackers(config, seed, next)

    private fun setterFor(round: Int): String? =
        if (config.codeSource == CodeSource.SETTER) ids[(round - 1) % ids.size] else null

    private fun deal(): State {
        val nextRound = s.round + 1
        return if (config.codeSource == CodeSource.APP) {
            val (code, rng) = generateCode(s.rng, config.difficulty.codeLength)
            s.copy(
                round = nextRound,
                rng = rng,
                code = code,
                clues = emptyList(),
                last = null,
                phase = Phase.GUESSING,
                open = false,
            )
        } else {
            s.copy(
                round = nextRound,
                code = emptyList(),
                clues = emptyList(),
                last = null,
                phase = Phase.SETTER_PASS,
                open = false,
            )
        }
    }

    private fun actorSide(): String? {
        if (s.phase != Phase.GUESSING) return null
        return sides[s.clues.size % sides.size]
    }

    fun publicView(): PublicView {
        val limit = config.difficulty.guessLimit
        val ranking = if (s.phase == Phase.FINISHED) {
            s.scores.entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
                .map { it.key to it.value }
        } else {
            emptyList()
        }
        return PublicView(
            players = config.players.toList(),
            teams = config.teams.map { it.copy(members = it.members.toList()) },
            round = s.round,
            rounds = config.rounds,
            phase = s.phase,
            difficulty = config.difficulty,
            codeSource = config.codeSource,
            setterId = setterFor(s.round).takeUnless { s.phase == Phase.FINISHED && s.round == 0 },
            actorSideId = actorSide(),
            guessesLeft = if (s.phase == Phase.GUESSING) limit - s.clues.size else 0,
            clueLog = s.clues.toList(),
            scores = s.scores.toMap(),
            last = s.last?.let { it.copy(code = it.code.toList(), points = it.points.toMap()) },
            ranking = ranking,
            paused = s.paused,
            secretOpen = s.open,
        )
    }

    fun openSetter(): Opened {
        require(!s.paused && !s.open && s.phase == Phase.SETTER_PASS && config.codeSource == CodeSource.SETTER)
        val setter = requireNotNull(setterFor(s.round))
        return Opened(withState(s.copy(open = true)), setter)
    }

    fun cover() = withState(s.copy(open = false))
    fun pause() = withState(s.copy(open = false, paused = true))
    fun resume() = withState(s.copy(open = false, paused = false))
    fun checkpoint(): String = wire.encodeToString(Save("code-crackers", 1, config, seed, s.history, s.paused))

    fun setCode(setterId: String, digits: List<Int>) =
        apply(Move(Kind.SET_CODE, s.round, setterId, digits))

    fun guess(sideId: String, digits: List<Int>) =
        apply(Move(Kind.GUESS, s.round, sideId, digits))

    fun nextRound() = apply(Move(Kind.NEXT, s.round, null))

    private fun apply(move: Move): CodeCrackers {
        require(!s.paused && move.round == s.round)
        val next = when (move.kind) {
            Kind.SET_CODE -> {
                require(s.phase == Phase.SETTER_PASS && s.open)
                require(move.actor == setterFor(s.round))
                requireCode(move.digits, config.difficulty.codeLength)
                s.copy(code = move.digits.toList(), phase = Phase.GUESSING, open = false, clues = emptyList())
            }
            Kind.GUESS -> {
                require(s.phase == Phase.GUESSING)
                require(move.actor == actorSide())
                requireCode(move.digits, config.difficulty.codeLength)
                val (exact, close) = scoreCode(s.code, move.digits)
                val clues = s.clues + Clue(move.actor!!, move.digits.toList(), exact, close)
                when {
                    exact == config.difficulty.codeLength -> resolve(clues, crackedBy = move.actor)
                    clues.size == config.difficulty.guessLimit -> resolve(clues, crackedBy = null)
                    else -> s.copy(clues = clues)
                }
            }
            Kind.NEXT -> {
                require(s.phase == Phase.ROUND_RESULT)
                deal()
            }
        }
        return withState(next.copy(history = s.history + move))
    }

    private fun resolve(clues: List<Clue>, crackedBy: String?): State {
        val limit = config.difficulty.guessLimit
        val points = s.scores.keys.associateWith { 0 }.toMutableMap()
        if (crackedBy != null) {
            val award = limit - clues.size + 1
            points[crackedBy] = award
        } else if (config.codeSource == CodeSource.SETTER) {
            val setter = requireNotNull(setterFor(s.round))
            points[setter] = limit
        }
        // App-set failure awards nobody; success awards the cracking side only.
        val scores = s.scores.mapValues { (id, old) -> old + (points[id] ?: 0) }
        val phase = if (s.round == config.rounds) Phase.FINISHED else Phase.ROUND_RESULT
        return s.copy(
            clues = clues,
            scores = scores,
            last = RoundResult(s.code.toList(), crackedBy, points.filterValues { it > 0 }),
            phase = phase,
            open = false,
        )
    }
}

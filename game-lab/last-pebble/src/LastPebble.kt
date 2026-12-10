package app.bazilo.games.lastpebble

import kotlinx.serialization.Required
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable data class Player(val id: String, val name: String)
@Serializable data class Team(val id: String, val name: String, val members: List<String>)
@Serializable enum class Board { TAKE_THREE, TAKE_FOUR, TWO_PILES, NO_REPEAT }
@Serializable data class Config(
    val players: List<Player>,
    @Required val teams: List<Team> = emptyList(),
    @Required val bestOf: Int = 5,
    @Required val boards: List<Board> = Board.entries.toList(),
    @Required val advisorRound: Boolean = false,
) {
    fun validate() {
        require(players.size in 2..12 && bestOf in listOf(1, 3, 5, 7))
        require(boards.isNotEmpty() && boards.size <= 4 && boards.distinct().size == boards.size)
        named(players.map { it.id to it.name })
        if (teams.isEmpty()) require(players.size == 2) { "Use two teams for more than two players." }
        else {
            require(teams.size == 2 && teams.all { it.members.isNotEmpty() })
            named(teams.map { it.id to it.name })
            val ids = players.map { it.id }
            val members = teams.flatMap { it.members }
            require(members.size == ids.size && members.toSet() == ids.toSet())
            require(teams.none { it.id in ids })
        }
    }
    internal fun detached() = copy(players = players.toList(), teams = teams.map { it.copy(members = it.members.toList()) }, boards = boards.toList())
}
private fun named(entries: List<Pair<String, String>>) {
    require(entries.all { (id, name) -> listOf(id, name).all { it.isNotBlank() && it == it.trim() && it.length <= 64 && it.none(Char::isISOControl) } })
    require(entries.distinctBy { it.first }.size == entries.size && entries.distinctBy { it.second.lowercase() }.size == entries.size)
}

enum class Phase { PLAYING, ROUND_RESULT, FINISHED }
data class Take(val pile: Int, val count: Int)
data class View(
    val phase: Phase,
    val round: Int,
    val board: Board,
    val piles: List<Int>,
    val lastTake: Int?,
    val sideId: String?,
    val actorId: String?,
    val legalTakes: List<Take>,
    val scores: Map<String, Int>,
    val loserId: String?,
    val winnerIds: List<String>,
    val advisor: Boolean,
    val paused: Boolean,
)
@Serializable private enum class Kind { TAKE, NEXT }
@Serializable private data class Move(val kind: Kind, val round: Int, val turn: Int, val actor: String?, val pile: Int, val count: Int)
@Serializable private data class Save(val game: String, val version: Int, val config: Config, val seed: Int, val moves: List<Move>, val paused: Boolean)
private val codec = Json { encodeDefaults = true }
private data class State(
    val round: Int = 1,
    val turn: Int = 0,
    val piles: List<Int>,
    val previous: Int? = null,
    val scores: List<Int> = listOf(0, 0),
    val phase: Phase = Phase.PLAYING,
    val loser: Int? = null,
    val moves: List<Move> = emptyList(),
    val paused: Boolean = false,
)

/** Immutable take-away session. All durable state is reconstructed from validated moves. */
class LastPebble private constructor(private val c: Config, private val seed: Int, private val s: State) {
    val settings get() = c.detached()
    private val sides get() = if (c.teams.isEmpty()) c.players.map { it.id } else c.teams.map { it.id }
    private fun board(round: Int = s.round) = c.boards[(round - 1) % c.boards.size]
    private fun side() = (s.round - 1 + s.turn) % 2
    private fun actor(): String = if (c.teams.isEmpty()) sides[side()] else c.teams[side()].members.let { it[((s.round - 1) + s.turn / 2) % it.size] }
    private fun withState(next: State) = LastPebble(c, seed, next)
    private fun legal(piles: List<Int> = s.piles, previous: Int? = s.previous): List<Take> {
        val max = if (board() == Board.TAKE_FOUR) 4 else 3
        val all = piles.flatMapIndexed { index, count -> (1..minOf(count, max)).map { Take(index, it) } }
        val filtered = if (board() == Board.NO_REPEAT) all.filter { it.count != previous } else all
        // Only one pebble after a take of one: waive the repeat ban, never waive last-take-loses.
        return filtered.ifEmpty { all }
    }
    fun view(): View = View(
        s.phase, s.round, board(), s.piles.toList(), s.previous,
        sides[side()].takeIf { s.phase == Phase.PLAYING }, actor().takeIf { s.phase == Phase.PLAYING },
        if (s.phase == Phase.PLAYING) legal() else emptyList(), sides.zip(s.scores).toMap(),
        s.loser?.let { sides[it] }, if (s.phase == Phase.FINISHED) listOf(sides[s.scores.indexOf(s.scores.max())]) else emptyList(),
        c.advisorRound && s.round == 2, s.paused,
    )
    fun secretOnScreen() = false
    fun pause() = withState(s.copy(paused = true))
    fun resume() = withState(s.copy(paused = false))
    fun checkpoint() = codec.encodeToString(Save("last-pebble", 1, c, seed, s.moves, s.paused))
    fun take(round: Int, turn: Int, actorId: String, pile: Int, count: Int) = apply(Move(Kind.TAKE, round, turn, actorId, pile, count))
    val turn: Int get() = s.turn
    fun nextRound() = apply(Move(Kind.NEXT, s.round, s.turn, null, 0, 0))
    private fun apply(move: Move): LastPebble {
        require(!s.paused && move.round == s.round && move.turn == s.turn)
        val next = when (move.kind) {
            Kind.TAKE -> {
                require(s.phase == Phase.PLAYING && move.actor == actor())
                require(Take(move.pile, move.count) in legal())
                val piles = s.piles.mapIndexed { i, n -> if (i == move.pile) n - move.count else n }
                if (piles.sum() == 0) {
                    val winner = 1 - side()
                    val scores = s.scores.mapIndexed { i, n -> n + if (i == winner) 1 else 0 }
                    s.copy(piles = piles, previous = move.count, scores = scores, loser = side(), phase = if (scores[winner] > c.bestOf / 2) Phase.FINISHED else Phase.ROUND_RESULT)
                } else s.copy(piles = piles, previous = move.count, turn = s.turn + 1)
            }
            Kind.NEXT -> {
                require(s.phase == Phase.ROUND_RESULT && move.actor == null && move.pile == 0 && move.count == 0)
                s.copy(round = s.round + 1, turn = 0, piles = deal(c, seed, s.round + 1), previous = null, loser = null, phase = Phase.PLAYING)
            }
        }
        return withState(next.copy(moves = s.moves + move))
    }
    companion object {
        private fun deal(c: Config, seed: Int, round: Int): List<Int> {
            var rng = seed
            fun draw(): Int { rng = rng * 1664525 + 1013904223; return (rng.toUInt().toLong() * 17 / 4294967296L).toInt() }
            var total = 0
            repeat(round) { total = 15 + draw() }
            return if (c.boards[(round - 1) % c.boards.size] == Board.TWO_PILES) listOf(total / 2, total - total / 2) else listOf(total)
        }
        fun start(config: Config, seed: Int): LastPebble {
            config.validate()
            val c = config.detached()
            return LastPebble(c, seed, State(piles = deal(c, seed, 1)))
        }
        fun restore(json: String): LastPebble {
            require(json.length <= 65536)
            val save = codec.decodeFromString<Save>(json)
            require(save.game == "last-pebble" && save.version == 1)
            var game = start(save.config, save.seed)
            require(save.moves.size <= save.config.bestOf * 32)
            for (move in save.moves) game = game.apply(move)
            return if (save.paused) game.pause() else game
        }
    }
}

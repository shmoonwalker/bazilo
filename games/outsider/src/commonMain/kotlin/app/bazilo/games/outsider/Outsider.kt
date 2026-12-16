package app.bazilo.games.outsider

import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable data class Player(val id: String, val name: String)

@Serializable data class Config(
    val players: List<Player>,
    val rounds: Int = 3,
    val clueLaps: Int = 1,
    val theme: Theme = Theme.EVERYDAY,
    val difficulty: Difficulty = Difficulty.EASY,
    /** Discussion countdown shown on the table; 0 is off. Display only: it never ends a phase. */
    val timerSeconds: Int = 120,
    /** A caught outsider names the word for a chance to steal the round (docs: "Last chance"). */
    val lastChance: Boolean = true,
    val teams: List<List<String>> = emptyList(),
) {
    fun validate() {
        require(players.size in 3..10) { "Choose 3–10 players." }
        require(players.all { it.id.isNotBlank() && it.id.length <= 64 && it.id == it.id.trim() })
        require(players.map { it.id }.distinct().size == players.size) { "IDs must be unique." }
        require(players.all { it.name.isNotBlank() && it.name == it.name.trim() && it.name.length <= 48 })
        require(players.map { it.name.lowercase() }.distinct().size == players.size) { "Use distinct names." }
        require(teams.isEmpty()) { "Outsider does not use setup teams." }
        require(rounds in 1..5 && clueLaps in 1..2) { "Choose 1–5 rounds and 1–2 clue laps." }
        require(timerSeconds in TIMER_CHOICES) { "Choose a timer of off, 1, 2 or 3 minutes." }
    }
}

val TIMER_CHOICES = listOf(0, 60, 120, 180)

/** +30s can be tapped often, but a saved clock beyond a day is not a real table. */
private const val MAX_DISCUSS_SECONDS = 86_400
internal const val SAVE_VERSION = 3

enum class Phase { ROLE_PASS, CLUES, DISCUSS, VOTE_PASS, GUESS, ROUND_RESULT, FINISHED }

/** GUESSED: caught, then named the word on the last chance. While [Phase.GUESS] is open the verdict is CAUGHT and no points are given yet. */
enum class Verdict { CAUGHT, GUESSED, WRONG_SUSPECT, SPLIT }
data class Result(
    val word: String,
    val outsider: String,
    val tally: Map<String, Int>,
    val verdict: Verdict,
    val points: Map<String, Int>,
)
data class PublicView(
    val players: List<Player>,
    val round: Int,
    val rounds: Int,
    val phase: Phase,
    val actor: String?,
    val lap: Int?,
    val clueLaps: Int,
    val timerSeconds: Int,
    val lastChance: Boolean,
    val theme: Theme,
    val difficulty: Difficulty,
    val paused: Boolean,
    val scores: Map<String, Int>,
    val result: Result?,
    val winners: List<String>,
    /** Discussion countdown: seconds left and the ring's full length (grows with +30s). */
    val discussLeft: Int,
    val discussFull: Int,
)
sealed class PrivateView {
    data class Role(val actor: String, val word: String?) : PrivateView() // null: outsider
    data class Ballot(val actor: String, val candidates: List<String>) : PrivateView()
}

private enum class Kind { HIDE_ROLE, CLUE_DONE, START_VOTE, VOTE, JUDGE, NEXT }

@Serializable private data class Move(val kind: Kind, val round: Int, val actor: String?, val target: String?, val guessed: Boolean? = null)

@Serializable private data class Save(
    val game: String,
    val version: Int,
    val config: Config,
    val seed: Int,
    val moves: List<Move>,
    val paused: Boolean,
    val discussLeft: Int? = null,
    val discussFull: Int? = null,
)
private val wire = Json { encodeDefaults = true }

// Park–Miller. Return the new stream position with the draw; sibling deals share no cursor.
private data class Draw(val index: Int, val next: Long)
private fun draw(initial: Long, size: Int): Draw {
    val ceiling = 2147483646L - 2147483646L % size
    var value = initial
    while (true) {
        value = (value * 48271L) % 2147483647L
        if (value - 1 < ceiling) return Draw(((value - 1) % size).toInt(), value)
    }
}

private data class State(
    val rng: Long,
    val deck: List<String>,
    val scores: Map<String, Int>,
    val history: List<Move> = emptyList(),
    val round: Int = 0,
    val phase: Phase = Phase.ROLE_PASS,
    val cursor: Int = 0,
    val starter: Int = 0,
    val outsider: String = "",
    val word: String = "",
    val open: Boolean = false,
    val paused: Boolean = false,
    val votes: List<String> = emptyList(),
    val last: Result? = null,
    val discussLeft: Int? = null,
    val discussFull: Int? = null,
)

/** Successful reveal has two distinct outputs. Neither changes the covered source. */
class Opened internal constructor(val session: Outsider, val view: PrivateView)

class Outsider private constructor(private val config: Config, private val seed: Int, private val s: State) {
    companion object {
        fun start(config: Config, seed: Int): Outsider {
            config.validate()
            val frozen = config.copy(players = config.players.toList(), teams = emptyList())
            val initial = State(
                rng = ((seed.toLong() - Int.MIN_VALUE.toLong()) % 2147483646L) + 1,
                deck = englishDeck().filter { it.theme == frozen.theme && it.difficulty == frozen.difficulty }
                    .map { it.word },
                scores = frozen.players.associate { it.id to 0 },
            )
            val base = Outsider(frozen, seed, initial)
            return base.withState(base.deal())
        }

        /** Untrusted/incompatible input throws IllegalArgumentException; no existing session is touched. */
        fun restore(json: String): Outsider {
            require(json.length <= 200_000) { "Checkpoint too large." }
            val saved = wire.decodeFromString<Save>(json)
            // v1 saves (no last chance, finish on the last ballot) are not migrated; the host reports them as incompatible.
            require(saved.game == "outsider" && saved.version == SAVE_VERSION) { "Unsupported Outsider checkpoint." }
            var game = start(saved.config, saved.seed)
            val maxMoves = saved.config.rounds * (saved.config.players.size * (2 + saved.config.clueLaps) + 3)
            require(saved.moves.size <= maxMoves)
            // Recompute deals, cursors, results and scores; never trust persisted aggregates.
            for (move in saved.moves) {
                if (game.s.phase == Phase.ROLE_PASS || game.s.phase == Phase.VOTE_PASS) {
                    game = game.openPrivate(requireNotNull(move.actor)).session
                }
                game = game.apply(move)
            }
            if (saved.discussLeft != null && saved.discussFull != null) game = game.discussClock(saved.discussLeft, saved.discussFull)
            return if (saved.paused) game.pause() else game
        }
    }

    private val ids = config.players.map { it.id }
    private fun withState(next: State) = Outsider(config, seed, next)
    private fun deal(): State {
        val card = draw(s.rng, s.deck.size)
        val role = draw(card.next, ids.size)
        val seat = draw(role.next, ids.size)
        return s.copy(
            round = s.round + 1, rng = seat.next, word = s.deck[card.index],
            deck = s.deck.filterIndexed { i, _ -> i != card.index }, outsider = ids[role.index],
            starter = seat.index, cursor = 0, votes = emptyList(), last = null, phase = Phase.ROLE_PASS,
            open = false,
        )
    }
    private fun actor(): String? = when (s.phase) {
        Phase.ROLE_PASS, Phase.VOTE_PASS -> ids[s.cursor]
        Phase.CLUES -> ids[(s.starter + s.cursor) % ids.size]
        else -> null
    }
    fun publicView(): PublicView = PublicView(
        config.players.toList(), s.round, config.rounds, s.phase,
        actor(), if (s.phase == Phase.CLUES) s.cursor / ids.size + 1 else null, config.clueLaps, config.timerSeconds, config.lastChance,
        config.theme, config.difficulty, s.paused, s.scores.toMap(),
        s.last?.let { it.copy(tally = it.tally.toMap(), points = it.points.toMap()) },
        if (s.phase == Phase.FINISHED) ids.filter { s.scores.getValue(it) == s.scores.values.maxOrNull() } else emptyList(),
        s.discussLeft ?: config.timerSeconds,
        s.discussFull ?: config.timerSeconds,
    )

    fun openPrivate(player: String): Opened {
        require(!s.paused && !s.open && player == actor())
        val card = when (s.phase) {
            Phase.ROLE_PASS -> PrivateView.Role(player, s.word.takeUnless { player == s.outsider })
            Phase.VOTE_PASS -> PrivateView.Ballot(player, ids.filter { it != player })
            else -> throw IllegalArgumentException("No private handoff in this phase.")
        }
        return Opened(withState(s.copy(open = true)), card)
    }

    fun cover() = withState(s.copy(open = false))
    fun pause() = withState(s.copy(open = false, paused = true))
    fun resume() = withState(s.copy(open = false, paused = false))
    fun checkpoint(): String = wire.encodeToString(Save("outsider", SAVE_VERSION, config, seed, s.history, s.paused, s.discussLeft, s.discussFull))
    fun hideAndPass(player: String) = apply(Move(Kind.HIDE_ROLE, s.round, player, null))
    fun finishClue(player: String) = apply(Move(Kind.CLUE_DONE, s.round, player, null))
    fun startVote() = apply(Move(Kind.START_VOTE, s.round, null, null))

    /** The table's countdown, kept so pause and save-and-exit resume it. Ignored outside a running discussion. */
    fun discussClock(left: Int, full: Int): Outsider {
        if (s.phase != Phase.DISCUSS || s.paused || config.timerSeconds == 0) return this
        // Clamped, not trusted: the values also come back from a saved file.
        val f = full.coerceIn(config.timerSeconds, MAX_DISCUSS_SECONDS)
        return withState(s.copy(discussLeft = left.coerceIn(0, f), discussFull = f))
    }
    fun castVote(player: String, target: String) = apply(Move(Kind.VOTE, s.round, player, target))

    /** The table's call on a caught outsider's spoken guess. */
    fun judgeGuess(guessed: Boolean) = apply(Move(Kind.JUDGE, s.round, null, null, guessed))

    /** After the reveal: deal the next round, or finish after the last one so the final reveal is seen on the table. */
    fun nextRound() = apply(Move(Kind.NEXT, s.round, null, null))

    private fun apply(move: Move): Outsider {
        require(!s.paused && move.round == s.round && move.actor == actor())
        require(move.target == null || move.kind == Kind.VOTE)
        require((move.guessed != null) == (move.kind == Kind.JUDGE))
        val next = when (move.kind) {
            Kind.HIDE_ROLE -> {
                require(s.phase == Phase.ROLE_PASS && s.open)
                if (s.cursor + 1 == ids.size) {
                    s.copy(cursor = 0, open = false, phase = Phase.CLUES)
                } else {
                    s.copy(cursor = s.cursor + 1, open = false)
                }
            }

            Kind.CLUE_DONE -> {
                require(s.phase == Phase.CLUES)
                if (s.cursor + 1 == ids.size * config.clueLaps) {
                    s.copy(cursor = 0, phase = Phase.DISCUSS)
                } else {
                    s.copy(cursor = s.cursor + 1)
                }
            }

            Kind.START_VOTE -> {
                require(s.phase == Phase.DISCUSS)
                s.copy(phase = Phase.VOTE_PASS, discussLeft = null, discussFull = null)
            }

            Kind.VOTE -> {
                require(s.phase == Phase.VOTE_PASS && s.open)
                val target = requireNotNull(move.target)
                require(target in ids && target != move.actor)
                val ballot = s.copy(votes = s.votes + target, cursor = s.cursor + 1, open = false)
                if (ballot.cursor == ids.size) resolve(ballot) else ballot
            }

            Kind.JUDGE -> {
                require(s.phase == Phase.GUESS)
                score(s, if (move.guessed == true) Verdict.GUESSED else Verdict.CAUGHT)
            }

            Kind.NEXT -> {
                require(s.phase == Phase.ROUND_RESULT)
                if (s.round == config.rounds) s.copy(phase = Phase.FINISHED) else deal()
            }
        }
        return withState(next.copy(history = s.history + move))
    }
    private fun resolve(ballot: State): State {
        val tally = ids.associateWith { id -> ballot.votes.count { it == id } }
        val leaders = ids.filter { tally[it] == tally.values.maxOrNull() }
        val verdict = when {
            leaders.size != 1 -> Verdict.SPLIT
            leaders.single() == ballot.outsider -> Verdict.CAUGHT
            else -> Verdict.WRONG_SUSPECT
        }
        val pending = Result(ballot.word, ballot.outsider, tally, verdict, ids.associateWith { 0 })
        return if (verdict == Verdict.CAUGHT && config.lastChance) {
            ballot.copy(last = pending, phase = Phase.GUESS)
        } else {
            score(ballot.copy(last = pending), verdict)
        }
    }

    /** Caught: every word-holder +1. Otherwise (escaped, tie or a right last-chance guess) the outsider +2. */
    private fun score(state: State, verdict: Verdict): State {
        val outsider = state.outsider
        val points = ids.associateWith { id ->
            when {
                verdict == Verdict.CAUGHT && id != outsider -> 1
                verdict != Verdict.CAUGHT && id == outsider -> 2
                else -> 0
            }
        }
        return state.copy(
            scores = state.scores.mapValues { (id, old) -> old + points.getValue(id) },
            last = state.last!!.copy(verdict = verdict, points = points),
            phase = Phase.ROUND_RESULT,
        )
    }
}

package app.bazilo.game

import app.bazilo.core.ActiveGame
import app.bazilo.core.GameDefinition
import app.bazilo.core.GameId
import app.bazilo.core.GameResult
import app.bazilo.core.GameSession
import app.bazilo.core.GameSetup
import app.bazilo.core.GameStatus
import app.bazilo.core.Party
import app.bazilo.core.SessionLoad
import app.bazilo.core.SessionService
import app.bazilo.core.Settings
import app.bazilo.core.StartResult
import app.bazilo.core.Team
import app.bazilo.core.TeamMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.random.Random

/**
 * The game in play, shared by gameplay, pause and results (S11–S13). There is one saved session,
 * so routes need no session ID. [nowMs] is the host's monotonic foreground clock.
 */
class GameFlow(
    private val sessions: SessionService,
    private val nowMs: () -> Long,
    private val newSeed: () -> Long = { Random.nextLong() },
) {
    private val state = MutableStateFlow<ActiveGame?>(null)
    val active: StateFlow<ActiveGame?> = state

    /** Game and setup of the last finished game, for Play again. */
    var lastPlayed: Pair<GameId, GameSetup>? = null
        private set

    suspend fun start(definition: GameDefinition, setup: GameSetup, replace: Boolean = false): StartResult =
        sessions.start(definition, setup, newSeed(), nowMs(), replace).also { if (it is StartResult.Started) state.value = it.game }

    /** A move from the game's UI. True only for the move that completes the game; that outcome is saved. */
    suspend fun play(session: GameSession): Boolean {
        val game = state.value ?: return false
        val wasCompleted = game.session.isCompleted
        val next = game.copy(session = session)
        state.value = next
        if (wasCompleted || !session.isCompleted) return false
        sessions.checkpoint(next, nowMs())
        return true
    }

    /** Before the pause screen and when the app leaves the foreground: freeze timers, hide secrets, save. */
    suspend fun pause() {
        val game = state.value ?: return
        if (game.session.isCompleted) return
        val paused = game.copy(session = game.session.pause(nowMs()))
        state.value = paused
        sessions.checkpoint(paused, nowMs())
    }

    /** Resume on the pause screen. Not saved: the next pause or background saves again. */
    fun resume() {
        val game = state.value ?: return
        if (!game.session.isCompleted) state.value = game.copy(session = game.session.resume(nowMs()))
    }

    /** Same setup, new seed. Replaces the saved game (the user confirmed). */
    suspend fun restart(): StartResult {
        val game = checkNotNull(state.value) { "No game to restart" }
        return start(game.definition, game.setup, replace = true)
    }

    /** Save and exit; a non-resumable game was never saved, so it is simply dropped. */
    suspend fun exit() {
        pause()
        state.value = null
    }

    /** Exit without saving: the game and any save of it are dropped (the user confirmed). */
    suspend fun quit() {
        // Discard first: clearing the game shows RestoreScreen, which would reload a save still on disk.
        sessions.discard()
        state.value = null
    }

    /** Leaving results clears the saved outcome (session lifecycle: Completed -> None). */
    suspend fun finish() {
        state.value?.let { lastPlayed = it.definition.metadata.id to it.setup }
        // Discard first, as in quit(): clearing the game shows RestoreScreen, which would reload the finished save.
        sessions.discard()
        state.value = null
    }

    suspend fun load(): SessionLoad = sessions.load().also { if (it is SessionLoad.Ready) state.value = it.game }

    suspend fun discard() = sessions.discard()
}

val GameSession.isCompleted: Boolean get() = status() is GameStatus.Completed

/** Defaults ("Reset" passes no [previous]), overlaid with any still-valid value from a previous game (Play again). */
fun GameDefinition.initialSettings(previous: Settings? = null): Settings =
    settings.associate { spec -> spec.key to (previous?.get(spec.key)?.takeIf(spec::accepts) ?: spec.default) }

/**
 * The setup snapshot from the current group. Teams are left out for games played without them, and a teams-only
 * game never takes the shared group at all: its own named [teams] come from its setup screen (issue #118: Bussen's
 * players used to show up in Pantomime because every game read this one shared group).
 */
fun GameDefinition.setupFrom(party: Party, settings: Settings, teams: List<Team> = emptyList()): GameSetup = when {
    metadata.players.teamsOnly -> GameSetup(emptyList(), teams, settings)
    else -> GameSetup(party.players, if (metadata.players.teams.mode == TeamMode.NONE) emptyList() else party.teams, settings)
}

/** The teams a teams-only game's setup starts with: this game's own last teams, else fresh fun names. */
fun GameDefinition.initialTeams(lastPlayed: Pair<GameId, GameSetup>?, newId: () -> String): List<Team> {
    if (!metadata.players.teamsOnly) return emptyList()
    val own = lastPlayed?.takeIf { it.first == metadata.id }?.second?.teams.orEmpty().takeIf { it.size in metadata.players.teams.teamCount }
    return own ?: app.bazilo.party.funTeams(emptyList(), metadata.players.teams.teamCount.first, newId)
}

/** What the resume screen says for a save that cannot be played; null when it can. */
data class ResumeProblem(val title: String, val message: String, val canDiscard: Boolean)

fun SessionLoad.problem(gameName: (GameId) -> String?): ResumeProblem? = when (this) {
    is SessionLoad.Ready -> null

    SessionLoad.None -> ResumeProblem("No saved game", "There is no game to continue. Pick a game to start a new one.", canDiscard = false)

    SessionLoad.Corrupt -> ResumeProblem(
        "This saved game can't be opened",
        "The save is damaged, so it can't be resumed. Discard it to start fresh.",
        canDiscard = true,
    )

    is SessionLoad.Incompatible -> ResumeProblem(
        "This saved game is out of date",
        "${gameName(gameId) ?: "This game"} was updated and can't continue an older save. Discard it to start a new game.",
        canDiscard = true,
    )

    is SessionLoad.UnknownGame -> ResumeProblem(
        "This game isn't available",
        "The saved game is no longer in Bazilo. Discard the save to continue.",
        canDiscard = true,
    )
}

/** Results text (S13): a headline and optional ranked lines, with player/team IDs resolved to names. */
data class ResultSummary(val headline: String, val lines: List<String>)

/** Places for [sorted] scores, best first: equal scores share a place and the next one skips (1, 1, 3). */
fun competitionRanks(sorted: List<Int>): List<Int> = sorted.map { score -> sorted.indexOf(score) + 1 }

fun GameResult.summary(setup: GameSetup): ResultSummary {
    val names = setup.players.associate { it.id to it.name } + setup.teams.associate { it.id to it.name }
    fun name(id: String) = names[id] ?: "Unknown player"
    return when (this) {
        is GameResult.Winners -> when (playerOrTeamIds.size) {
            0 -> ResultSummary("No winner this time", emptyList())
            1 -> ResultSummary("${name(playerOrTeamIds.single())} wins!", emptyList())
            else -> ResultSummary("It's a tie!", playerOrTeamIds.map(::name))
        }

        is GameResult.Ranking -> {
            val sorted = scores.sortedByDescending { it.second }
            val top = sorted.firstOrNull()?.second
            val leaders = sorted.filter { it.second == top }
            val ranks = competitionRanks(sorted.map { it.second })
            ResultSummary(
                if (leaders.size == 1) "${name(leaders.single().first)} wins!" else "It's a tie!",
                sorted.mapIndexed { i, (id, score) -> "${ranks[i]}. ${name(id)} — $score" },
            )
        }

        is GameResult.Cooperative -> ResultSummary(if (success) "You did it together!" else "Not this time", emptyList())

        GameResult.NoScore -> ResultSummary("Game over", emptyList())
    }
}

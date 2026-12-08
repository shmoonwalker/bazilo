package app.bazilo.core

import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** What is persisted for the single saved game. [checkpoint] is the game's own private JSON. */
@Serializable
data class SessionEnvelope(
    val gameId: GameId,
    val stateVersion: Int,
    val setup: GameSetup,
    val checkpoint: String,
    val completed: Boolean,
    val updatedAtMs: Long,
)

/** A running game as the host holds it. [setup] is kept for Restart and Play again. */
data class ActiveGame(val definition: GameDefinition, val setup: GameSetup, val session: GameSession)

sealed interface SessionLoad {
    data object None : SessionLoad
    data class Ready(val game: ActiveGame) : SessionLoad

    /** Unreadable save. Never discarded automatically: the UI explains and the user discards. */
    data object Corrupt : SessionLoad

    /** Saved by an older version of the game after an app update; discard with an explanation. */
    data class Incompatible(val gameId: GameId) : SessionLoad

    /** The saved game is no longer bundled. */
    data class UnknownGame(val gameId: GameId) : SessionLoad
}

sealed interface StartResult {
    data class Started(val game: ActiveGame) : StartResult

    /** A saved game exists; ask "Start a new game? This replaces your saved game." then start with replace = true. */
    data object ReplaceRequired : StartResult
    data class Invalid(val errors: List<SetupError>) : StartResult
}

/**
 * The single active saved game (FR-13). [store] holds the raw envelope JSON so a corrupt file is
 * detected here and reported, not silently replaced.
 */
class SessionService(
    private val store: Store<String?>,
    private val registry: GameRegistry,
    private val history: HistoryService,
    private val wallClockMs: () -> Long,
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun hasSavedGame(): Boolean = store.data.first() != null

    /** Validates, snapshots the setup, records history and saves. Restart and Play again also come here. */
    suspend fun start(definition: GameDefinition, setup: GameSetup, seed: Long, nowMs: Long, replace: Boolean = false): StartResult {
        val errors = definition.validateSetup(setup)
        if (errors.isNotEmpty()) return StartResult.Invalid(errors)
        if (!replace && hasSavedGame()) return StartResult.ReplaceRequired
        val game = ActiveGame(definition, setup, definition.start(setup, seed))
        history.record(definition.metadata.id)
        if (definition.metadata.resumable) save(game, nowMs) else store.update { null }
        return StartResult.Started(game)
    }

    /** Call at the game's safe points, on pause and when the app goes to the background. */
    suspend fun checkpoint(game: ActiveGame, nowMs: Long) {
        if (game.definition.metadata.resumable) save(game, nowMs)
    }

    suspend fun load(): SessionLoad {
        val raw = store.data.first() ?: return SessionLoad.None
        val envelope = runCatching { json.decodeFromString<SessionEnvelope>(raw) }.getOrNull() ?: return SessionLoad.Corrupt
        val definition = registry.find(envelope.gameId) ?: return SessionLoad.UnknownGame(envelope.gameId)
        if (envelope.stateVersion != definition.metadata.stateVersion) return SessionLoad.Incompatible(envelope.gameId)
        val session = runCatching { definition.restore(envelope.checkpoint) }.getOrNull() ?: return SessionLoad.Corrupt
        return SessionLoad.Ready(ActiveGame(definition, envelope.setup, session))
    }

    /** Explicit discard: after results are left, a confirmed exit, or an unreadable save. */
    suspend fun discard() {
        store.update { null }
    }

    private suspend fun save(game: ActiveGame, nowMs: Long) {
        val envelope = SessionEnvelope(
            gameId = game.definition.metadata.id,
            stateVersion = game.definition.metadata.stateVersion,
            setup = game.setup,
            checkpoint = game.session.checkpoint(nowMs),
            completed = game.session.status() is GameStatus.Completed,
            updatedAtMs = wallClockMs(),
        )
        store.update { json.encodeToString(SessionEnvelope.serializer(), envelope) }
    }
}

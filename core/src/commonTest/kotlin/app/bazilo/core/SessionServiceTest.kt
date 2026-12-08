package app.bazilo.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class SessionServiceTest {
    private val game = CountingGame()
    private val transient = CountingGame("transient", resumable = false)
    private val registry = GameRegistry(listOf(game, transient))
    private val library = InMemoryStore(Library())
    private val history = HistoryService(library, registry) { 1L }
    private val store = InMemoryStore<String?>(null)
    private val sessions = SessionService(store, registry, history) { 42L }

    private suspend fun startCounting(replace: Boolean = false) = sessions.start(game, game.validSetup(), seed = 1, nowMs = 0, replace = replace)

    @Test
    fun startSavesAndRecordsHistory() = runTest {
        assertIs<StartResult.Started>(startCounting())
        assertTrue(sessions.hasSavedGame())
        assertEquals(listOf(game.metadata.id), history.recent.first().map { it.gameId })
    }

    @Test
    fun invalidSetupCannotStart() = runTest {
        val result = sessions.start(game, game.validSetup(1), seed = 1, nowMs = 0)
        assertIs<StartResult.Invalid>(result)
        assertNull(store.data.first())
        assertTrue(history.recent.first().isEmpty(), "no history without an actual start")
    }

    @Test
    fun startingAnotherGameAsksBeforeReplacing() = runTest {
        startCounting()
        assertIs<StartResult.ReplaceRequired>(startCounting())
        assertIs<StartResult.Started>(startCounting(replace = true))
    }

    @Test
    fun checkpointRoundTripsThroughLoad() = runTest {
        val started = (startCounting() as StartResult.Started).game
        val played = started.copy(session = (started.session as CountingGame.Session).tap().tap().reveal())
        sessions.checkpoint(played, nowMs = 5)
        val loaded = assertIs<SessionLoad.Ready>(sessions.load()).game
        assertEquals(2, (loaded.session as CountingGame.Session).count)
        assertEquals(game.validSetup(), loaded.setup)
        assertTrue(!loaded.session.secretOnScreen(), "a restored game never shows a secret")
    }

    @Test
    fun completedGameSurvivesUntilDiscarded() = runTest {
        val started = (startCounting() as StartResult.Started).game
        val finished = started.copy(session = (started.session as CountingGame.Session).tap().tap().tap())
        sessions.checkpoint(finished, nowMs = 9)
        assertTrue(store.data.first()!!.contains("\"completed\":true"))
        assertIs<GameStatus.Completed>(assertIs<SessionLoad.Ready>(sessions.load()).game.session.status())
        sessions.discard()
        assertEquals(SessionLoad.None, sessions.load())
    }

    @Test
    fun unreadableSavesAreReportedNotDiscarded() = runTest {
        store.update { "not json" }
        assertEquals(SessionLoad.Corrupt, sessions.load())
        assertEquals("not json", store.data.first())

        startCounting(replace = true)
        store.update { it!!.replace("\"checkpoint\":\"1:0\"", "\"checkpoint\":\"9:0\"") }
        assertEquals(SessionLoad.Corrupt, sessions.load(), "game rejects its own checkpoint")
    }

    @Test
    fun gameUpdatesAndRemovedGamesAreDetected() = runTest {
        startCounting()
        val newer = CountingGame(stateVersion = 2)
        val updated = SessionService(store, GameRegistry(listOf(newer)), history) { 0L }
        assertEquals(SessionLoad.Incompatible(game.metadata.id), updated.load())
        val removed = SessionService(store, GameRegistry(listOf(transient)), history) { 0L }
        assertEquals(SessionLoad.UnknownGame(game.metadata.id), removed.load())
    }

    @Test
    fun nonResumableGamesAreNotSaved() = runTest {
        startCounting()
        val result = sessions.start(transient, transient.validSetup(), seed = 1, nowMs = 0, replace = true)
        sessions.checkpoint(assertIs<StartResult.Started>(result).game, nowMs = 1)
        assertNull(store.data.first())
    }
}

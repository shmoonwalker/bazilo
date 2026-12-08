package app.bazilo.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class LibraryTest {
    private val ids = (0 until 25).map { "game-$it" }
    private val registry = GameRegistry(ids.map { CountingGame(it) })
    private val store = InMemoryStore(Library())
    private var clock = 0L
    private val history = HistoryService(store, registry) { clock++ }
    private val favorites = FavoritesService(store, registry)

    @Test
    fun historyIsUniqueNewestFirstAndCappedAt20() = runTest {
        ids.forEach { history.record(GameId(it)) }
        history.record(GameId("game-10"))
        val recent = history.recent.first().map { it.gameId.value }
        assertEquals(HistoryService.MAX, recent.size)
        assertEquals("game-10", recent.first())
        assertEquals(recent.toSet().size, recent.size)
        history.clear()
        assertTrue(history.recent.first().isEmpty())
    }

    @Test
    fun favoritesToggleAndIgnoreRemovedGames() = runTest {
        favorites.toggle(GameId("game-1"))
        favorites.toggle(GameId("gone"))
        favorites.toggle(GameId("game-2"))
        favorites.toggle(GameId("game-2"))
        assertEquals(listOf(GameId("game-1")), favorites.favorites.first())
        assertEquals(2, store.data.first().favorites.size, "unknown ids are kept in storage")
    }

    @Test
    fun resetClearsEverything() = runTest {
        val prefs = InMemoryStore(Preferences(theme = ThemeMode.DARK))
        val party = InMemoryStore(Party(players(2)))
        val session = InMemoryStore<String?>("{}")
        history.record(GameId("game-1"))
        resetAllLocalData(prefs, store, party, session)
        assertEquals(Preferences(), prefs.data.first())
        assertEquals(Library(), store.data.first())
        assertEquals(Party(), party.data.first())
        assertEquals(null, session.data.first())
    }
}

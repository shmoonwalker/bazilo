package app.bazilo.library

import app.bazilo.core.FavoritesService
import app.bazilo.core.GameId
import app.bazilo.core.HistoryEntry
import app.bazilo.core.HistoryService
import app.bazilo.core.InMemoryStore
import app.bazilo.core.Library
import app.bazilo.fakeRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class LibraryTest {
    private val registry = fakeRegistry()
    private val quick = GameId("quick-cards")
    private val big = GameId("big-party")

    @Test
    fun sectionsKeepServiceOrderAndSkipUnknownGames() {
        val sections = librarySections(
            favorites = listOf(big, GameId("gone"), quick),
            recent = listOf(HistoryEntry(quick, 2), HistoryEntry(GameId("gone"), 1), HistoryEntry(big, 0)),
            registry = registry,
        )
        assertEquals(listOf("Big-party", "Quick-cards"), sections.favorites.map { it.name })
        assertEquals(listOf("Quick-cards", "Big-party"), sections.recent.map { it.name })
    }

    @Test
    fun favoritesAndHistorySurviveRecreatingServicesOnTheSameStore() = runTest {
        val store = InMemoryStore(Library())
        var now = 0L
        FavoritesService(store, registry).toggle(quick)
        HistoryService(store, registry) { now++ }.apply {
            record(quick)
            record(big)
            record(quick)
        }

        // A restart builds new services over the same persisted store.
        val favorites = FavoritesService(store, registry)
        val history = HistoryService(store, registry) { now }
        assertEquals(listOf(quick), favorites.favorites.first())
        assertEquals(listOf(quick, big), history.recent.first().map { it.gameId })

        history.clear()
        assertEquals(emptyList(), HistoryService(store, registry) { now }.recent.first())
        assertEquals(listOf(quick), FavoritesService(store, registry).favorites.first())
    }
}

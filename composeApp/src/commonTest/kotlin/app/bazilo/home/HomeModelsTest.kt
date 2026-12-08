package app.bazilo.home

import app.bazilo.FakeGame
import app.bazilo.core.Category
import app.bazilo.core.GameId
import app.bazilo.core.GameRegistry
import app.bazilo.core.HistoryEntry
import app.bazilo.core.HistoryService
import app.bazilo.core.InMemoryStore
import app.bazilo.core.Library
import app.bazilo.core.SessionLoad
import app.bazilo.core.SessionService
import app.bazilo.core.StartResult
import app.bazilo.fakeRegistry
import app.bazilo.validSetup
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class HomeModelsTest {
    private val registry = fakeRegistry()
    private val cards = registry.find(GameId("quick-cards"))!!
    private val party = registry.find(GameId("big-party"))!!

    @Test
    fun resumeHiddenWhenNoSave() {
        assertEquals(ResumeBanner.Hidden, resolveResumeBanner(SessionLoad.None))
    }

    @Test
    fun resumeReadyUsesGameName() = runTest {
        val sessions = sessionService()
        val started = assertIs<StartResult.Started>(
            sessions.start(cards, (cards as FakeGame).validSetup(), seed = 1, nowMs = 0),
        )
        val banner = resolveResumeBanner(SessionLoad.Ready(started.game))
        assertEquals(ResumeBanner.Ready(cards.metadata.name), banner)
    }

    @Test
    fun corruptAndIncompatibleExplainAndAreUnreadable() {
        val message = "This saved game can't be resumed. It may be damaged or from an older version of the app."
        assertEquals(ResumeBanner.Unreadable(message), resolveResumeBanner(SessionLoad.Corrupt))
        assertEquals(
            ResumeBanner.Unreadable(message),
            resolveResumeBanner(SessionLoad.Incompatible(GameId("quick-cards"))),
        )
        assertEquals(
            ResumeBanner.Unreadable(message),
            resolveResumeBanner(SessionLoad.UnknownGame(GameId("gone-game"))),
        )
    }

    @Test
    fun emptySectionsStayEmptyAndCategoriesHideUnused() {
        val empty = buildHomeContent(GameRegistry(emptyList()), featuredIds = listOf(GameId("quick-cards")), history = emptyList())
        assertTrue(empty.featured.isEmpty())
        assertTrue(empty.categories.isEmpty())
        assertTrue(empty.recent.isEmpty())

        val content = buildHomeContent(
            registry,
            featuredIds = listOf(GameId("big-party"), GameId("missing"), GameId("quick-cards")),
            history = listOf(
                HistoryEntry(GameId("quick-cards"), 2),
                HistoryEntry(GameId("big-party"), 1),
            ),
        )
        assertEquals(listOf(party.metadata, cards.metadata), content.featured)
        assertEquals(
            listOf(Category.CARDS, Category.ACTING_GUESSING, Category.SOCIAL_CREATIVE),
            content.categories.map { it.category },
        )
        assertEquals(1, content.categories.single { it.category == Category.CARDS }.count)
        assertEquals(listOf(cards.metadata, party.metadata), content.recent)
    }

    @Test
    fun loadResumeBannerReadsSessionService() = runTest {
        val sessions = sessionService()
        assertEquals(ResumeBanner.Hidden, sessions.loadResumeBanner())
        sessions.start(cards, (cards as FakeGame).validSetup(), seed = 1, nowMs = 0)
        assertEquals(ResumeBanner.Ready(cards.metadata.name), sessions.loadResumeBanner())
        sessions.discard()
        assertEquals(ResumeBanner.Hidden, sessions.loadResumeBanner())
    }

    private fun sessionService(): SessionService {
        val library = InMemoryStore(Library())
        val history = HistoryService(library, registry) { 0L }
        return SessionService(InMemoryStore(null), registry, history) { 0L }
    }
}

package app.bazilo.ads

import app.bazilo.AppContainer
import app.bazilo.BundledGame
import app.bazilo.core.InMemoryStore
import app.bazilo.core.Library
import app.bazilo.core.Party
import app.bazilo.core.Player
import app.bazilo.core.Preferences
import app.bazilo.core.StartResult
import app.bazilo.game.initialSettings
import app.bazilo.game.setupFrom
import app.bazilo.testgame.PracticeCounter
import app.bazilo.testgame.PracticeCounterUi
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Ads are requested only when results are left, never from setup, play, pause, exit or resume. */
class AdsHostTest {
    private var now = 0L
    private val ads = FakeAdService()
    private val app = AppContainer(
        InMemoryStore(Preferences(launches = 5)),
        InMemoryStore(Library()),
        InMemoryStore(Party()),
        InMemoryStore<String?>(null),
        listOf(BundledGame(PracticeCounter, PracticeCounterUi)),
        adService = ads,
        nowMs = { now },
    )
    private val setup = PracticeCounter.setupFrom(Party(listOf(Player("a", "Ann", 0), Player("b", "Bo", 1))), PracticeCounter.initialSettings())

    private suspend fun playToResults() {
        assertIs<StartResult.Started>(app.flow.start(PracticeCounter, setup, replace = true))
        app.flow.pause()
        now += AdPolicy.MIN_GAP_MS
        while (!app.flow.play((app.flow.active.value!!.session as PracticeCounter.Session).reveal().score())) Unit
    }

    @Test
    fun onlyLeavingResultsRequestsAnAd() = runTest {
        app.ads.countLaunch()
        var navigated = 0
        playToResults()
        app.leaveResults { navigated++ }
        assertEquals(0, ads.requests, "first finished game")

        // Everything except leaving results, with an ad due all along.
        assertIs<StartResult.Started>(app.flow.start(PracticeCounter, setup))
        app.flow.pause()
        app.flow.exit()
        app.flow.load()
        app.flow.restart()
        playToResults()
        assertEquals(0, ads.requests)

        var resultsUnderAd = false
        ads.onShow = { resultsUnderAd = app.flow.active.value != null }
        app.leaveResults { navigated++ }
        assertEquals(1, ads.requests)
        assertTrue(resultsUnderAd, "the outcome is cleared only after the ad closes")
        assertEquals(2, navigated, "navigation continues after every results exit")
        assertNull(app.flow.active.value)
        assertTrue(app.flow.lastPlayed != null)
    }
}

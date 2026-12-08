package app.bazilo.ads

import app.bazilo.core.InMemoryStore
import app.bazilo.core.Preferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Records requests; [loaded] false behaves like offline or no fill. */
class FakeAdService(var loaded: Boolean = true) : AdService {
    var requests = 0
    var onShow: () -> Unit = {}
    override fun showInterstitial(onDone: (shown: Boolean) -> Unit) {
        requests++
        onShow()
        onDone(loaded)
    }
    override val privacyOptionsRequired: StateFlow<Boolean> = MutableStateFlow(false)
    override fun showPrivacyOptions() = Unit
}

class AdPolicyTest {
    private val gap = AdPolicy.MIN_GAP_MS

    @Test
    fun dueOnlyFromTheSecondLaunchAfterTwoGamesAndFourMinutes() {
        assertTrue(AdPolicy.isDue(launch = 2, finishedSinceAd = 2, msSinceAdOrLaunch = gap))
        assertFalse(AdPolicy.isDue(launch = 1, finishedSinceAd = 9, msSinceAdOrLaunch = 99 * gap), "never in the first session")
        assertFalse(AdPolicy.isDue(launch = 0, finishedSinceAd = 9, msSinceAdOrLaunch = 99 * gap), "launch not counted yet")
        assertFalse(AdPolicy.isDue(launch = 2, finishedSinceAd = 1, msSinceAdOrLaunch = 99 * gap), "at most every 2nd game")
        assertFalse(AdPolicy.isDue(launch = 2, finishedSinceAd = 9, msSinceAdOrLaunch = gap - 1), "at least 4 minutes apart")
    }

    private var now = 1_000L
    private val preferences = InMemoryStore(Preferences(launches = 1))
    private val ads = FakeAdService()
    private val gate = AdGate(ads, preferences) { now }

    /** Leaves results once; returns whether navigation continued. */
    private fun leave(): Boolean {
        var continued = false
        gate.afterResults { continued = true }
        return continued
    }

    @Test
    fun launchIsCountedOncePerProcess() = runTest {
        gate.countLaunch()
        gate.countLaunch()
        assertEquals(2, preferences.data.first().launches)
    }

    @Test
    fun firstSessionNeverShowsAnAd() = runTest {
        val first = AdGate(ads, InMemoryStore(Preferences())) { now }
        first.countLaunch()
        now += 99 * gap
        repeat(5) { first.afterResults {} }
        assertEquals(0, ads.requests)
    }

    @Test
    fun coldStartShowsNothingForFourMinutes() = runTest {
        gate.countLaunch()
        assertTrue(leave())
        now += gap - 1
        assertTrue(leave())
        assertEquals(0, ads.requests, "two games, but too soon after launch")
        now += 1
        assertTrue(leave())
        assertEquals(1, ads.requests)
    }

    @Test
    fun atMostEverySecondGameAndFourMinutesApart() = runTest {
        gate.countLaunch()
        now += gap
        leave()
        assertEquals(0, ads.requests, "first finished game")
        leave()
        assertEquals(1, ads.requests, "second finished game")
        now += gap
        leave()
        assertEquals(1, ads.requests, "only one game since the ad")
        now -= 1
        leave()
        assertEquals(1, ads.requests, "two games, but under 4 minutes since the ad")
        now += 1
        leave()
        assertEquals(2, ads.requests)
    }

    @Test
    fun offlineOrNotLoadedContinuesAndTriesAgainNextTime() = runTest {
        gate.countLaunch()
        now += gap
        ads.loaded = false
        leave()
        assertTrue(leave(), "navigation is never blocked")
        assertEquals(1, ads.requests)
        ads.loaded = true
        assertTrue(leave(), "still due: nothing was shown")
        assertEquals(2, ads.requests)
        leave()
        assertEquals(2, ads.requests, "pacing restarts after a shown ad")
    }
}

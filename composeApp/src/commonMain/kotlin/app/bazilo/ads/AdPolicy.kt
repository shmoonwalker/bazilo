package app.bazilo.ads

import app.bazilo.core.Preferences
import app.bazilo.core.Store

/** When a full-screen ad may follow results (docs/product/decisions.md, "Ads — 2026-12-08"). */
object AdPolicy {
    const val GAMES_PER_AD = 2
    const val MIN_GAP_MS = 4 * 60 * 1000L

    /**
     * [launch]: this app launch's number (1 = first session, 0 = not known yet).
     * [finishedSinceAd]: finished games since the last ad in this launch, the one being left included.
     * [msSinceAdOrLaunch]: time since the last ad or, before any ad this launch, since the cold start.
     */
    fun isDue(launch: Int, finishedSinceAd: Int, msSinceAdOrLaunch: Long): Boolean =
        launch > 1 && finishedSinceAd >= GAMES_PER_AD && msSinceAdOrLaunch >= MIN_GAP_MS
}

/**
 * Host-side pacing around [service]: counts launches (persisted in [preferences]) and finished games,
 * and asks [AdPolicy] when results are left. [nowMs] is the host monotonic clock.
 */
class AdGate(val service: AdService, private val preferences: Store<Preferences>, private val nowMs: () -> Long) {
    private var counted = false
    private var launch = 0
    private var finishedSinceAd = 0

    // The cold start counts as the last ad, so none shows in the first minutes after launch.
    private var lastAdMs = nowMs()

    /** Once per process, at app start; later calls do nothing. */
    suspend fun countLaunch() {
        if (counted) return
        counted = true
        launch = preferences.update { it.copy(launches = it.launches + 1) }.launches
    }

    /** Leaving results: maybe a full-screen ad first. [then] always runs, whether an ad showed or not. */
    fun afterResults(then: () -> Unit) {
        finishedSinceAd++
        if (!AdPolicy.isDue(launch, finishedSinceAd, nowMs() - lastAdMs)) return then()
        service.showInterstitial { shown ->
            // Not loaded or offline: keep the count, so the next results exit tries again.
            if (shown) {
                finishedSinceAd = 0
                lastAdMs = nowMs()
            }
            then()
        }
    }
}

package app.bazilo

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import app.bazilo.ads.AdContentRating
import app.bazilo.ads.AdService
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.lang.ref.WeakReference
import kotlin.concurrent.thread

/**
 * AdMob full-screen ads behind UMP consent (docs/product/decisions.md, "Ads — 2026-12-08").
 * Google's public test IDs only; real IDs come after #44/#45. Main thread only.
 */
object AdMobAdService : AdService {
    private const val INTERSTITIAL_TEST_UNIT = "ca-app-pub-3940256099942544/1033173712"

    private var activity = WeakReference<Activity>(null)
    private var consentGathered = false
    private var initStarted = false
    private var ready = false
    private var loading = false
    private var ad: InterstitialAd? = null
    private val privacy = MutableStateFlow(false)
    override val privacyOptionsRequired: StateFlow<Boolean> = privacy

    /** Call from every Activity.onCreate. UMP runs once per launch and never blocks the UI; play continues without consent. */
    fun attach(activity: Activity) {
        this.activity = WeakReference(activity)
        if (consentGathered) return
        consentGathered = true
        val consent = UserMessagingPlatform.getConsentInformation(activity)
        consent.requestConsentInfoUpdate(
            activity,
            ConsentRequestParameters.Builder().build(),
            { UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { onConsent(activity, consent) } },
            { onConsent(activity, consent) }, // e.g. offline: keep the previous launch's consent
        )
        onConsent(activity, consent) // Consent from the previous launch may already allow ads.
    }

    private fun onConsent(context: Context, consent: ConsentInformation) {
        privacy.value = consent.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        if (!consent.canRequestAds() || initStarted) return
        initStarted = true
        MobileAds.setRequestConfiguration(
            RequestConfiguration.Builder()
                .setMaxAdContentRating(AdContentRating.MAX)
                .setTagForChildDirectedTreatment(RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_FALSE)
                .setTagForUnderAgeOfConsent(RequestConfiguration.TAG_FOR_UNDER_AGE_OF_CONSENT_FALSE)
                .build(),
        )
        val app = context.applicationContext
        // Google recommends initialising off the main thread; loading happens back on it.
        thread {
            MobileAds.initialize(app)
            Handler(Looper.getMainLooper()).post {
                ready = true
                load(app)
            }
        }
    }

    private fun load(context: Context) {
        if (!ready || loading || ad != null) return
        loading = true
        InterstitialAd.load(
            context,
            INTERSTITIAL_TEST_UNIT,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(loaded: InterstitialAd) {
                    loading = false
                    ad = loaded
                }

                // Offline or no fill: stay silent; the next results exit tries again.
                override fun onAdFailedToLoad(error: LoadAdError) {
                    loading = false
                }
            },
        )
    }

    override fun showInterstitial(onDone: (shown: Boolean) -> Unit) {
        val host = activity.get()?.takeUnless { it.isFinishing || it.isDestroyed }
        val loaded = ad
        if (host == null || loaded == null) {
            host?.let(::load)
            return onDone(false)
        }
        ad = null
        loaded.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() = finish(true)

            override fun onAdFailedToShowFullScreenContent(error: AdError) = finish(false)

            private fun finish(shown: Boolean) {
                load(host.applicationContext)
                onDone(shown)
            }
        }
        loaded.show(host)
    }

    override fun showPrivacyOptions() {
        val host = activity.get() ?: return
        UserMessagingPlatform.showPrivacyOptionsForm(host) { onConsent(host, UserMessagingPlatform.getConsentInformation(host)) }
    }
}

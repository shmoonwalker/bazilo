package app.bazilo.ads

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * The platform ad SDK, seen only by the host (architecture doc §9); game modules never see it.
 * Implementations load ads themselves once consent allows and after each show; offline they load nothing.
 */
interface AdService {
    /** Shows the loaded full-screen ad. [onDone] runs exactly once: after it closes, or at once with false when none is ready. */
    fun showInterstitial(onDone: (shown: Boolean) -> Unit)

    /** True when the consent SDK requires a "Privacy options" entry in Settings. */
    val privacyOptionsRequired: StateFlow<Boolean>

    /** Opens the consent SDK's privacy options form. */
    fun showPrivacyOptions()
}

/** No ads on either platform in v1. Tests and previews use this too. */
object NoOpAdService : AdService {
    override fun showInterstitial(onDone: (shown: Boolean) -> Unit) = onDone(false)
    override val privacyOptionsRequired: StateFlow<Boolean> = MutableStateFlow(false)
    override fun showPrivacyOptions() = Unit
}

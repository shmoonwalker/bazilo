package app.bazilo.ui.audio

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import app.bazilo.core.Preferences
import app.bazilo.ui.generated.resources.Res
import org.jetbrains.compose.resources.ExperimentalResourceApi

/**
 * The device player. [warmEffect] and [warmTrack] copy bytes into something the platform can play.
 * [play] never waits on disk and never throws when a clip was not warmed.
 */
interface PlatformEngine :
    Sfx,
    Music,
    Haptics {
    suspend fun warmEffect(sound: Sound, bytes: ByteArray)
    suspend fun warmTrack(track: Track, bytes: ByteArray)
}

@Composable
expect fun rememberPlatformEngine(): PlatformEngine

/** Silent until [App] provides the real gate. Previews and tests stay quiet. */
val LocalAudio = staticCompositionLocalOf {
    AudioGate(
        preferences = { Preferences(sound = false, music = false, vibration = false) },
        sfx = SilentSfx,
        music = SilentMusic,
        haptics = SilentHaptics,
    )
}

@OptIn(ExperimentalResourceApi::class)
@Composable
fun rememberBaziloAudio(preferences: Preferences): AudioGate {
    val engine = rememberPlatformEngine()
    val prefs = rememberUpdatedState(preferences)
    LaunchedEffect(engine) {
        Sound.entries.forEach { sound ->
            val bytes = try {
                Res.readBytes(sound.asset)
            } catch (error: Exception) {
                println("Bazilo audio: skip effect ${sound.name} (${error.message})")
                null
            } ?: return@forEach
            runCatching { engine.warmEffect(sound, bytes) }
                .onFailure { println("Bazilo audio: skip effect ${sound.name} (${it.message})") }
        }
        Track.entries.forEach { track ->
            val bytes = try {
                Res.readBytes(track.asset)
            } catch (error: Exception) {
                println("Bazilo audio: skip music ${track.name} (${error.message})")
                null
            } ?: return@forEach
            runCatching { engine.warmTrack(track, bytes) }
                .onFailure { println("Bazilo audio: skip music ${track.name} (${it.message})") }
        }
    }
    return remember(engine, prefs) {
        AudioGate({ prefs.value }, engine, engine, engine)
    }
}

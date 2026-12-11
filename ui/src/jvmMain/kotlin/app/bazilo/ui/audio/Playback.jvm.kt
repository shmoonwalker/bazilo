package app.bazilo.ui.audio

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
actual fun rememberPlatformEngine(): PlatformEngine = remember { JvmEngine }

/** Desktop recordings and JVM tests do not play audio or vibrate. */
private object JvmEngine : PlatformEngine {
    override suspend fun warmEffect(sound: Sound, bytes: ByteArray) = Unit
    override suspend fun warmTrack(track: Track, bytes: ByteArray) = Unit
    override fun play(sound: Sound) = Unit
    override fun play(track: Track) = Unit
    override fun stop() = Unit
    override fun duck() = Unit
    override fun setForeground(foreground: Boolean) = Unit
    override fun big() = Unit
}

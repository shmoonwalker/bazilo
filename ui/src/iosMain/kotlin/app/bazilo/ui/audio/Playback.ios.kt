package app.bazilo.ui.audio

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import platform.AVFAudio.AVAudioPlayer
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryAmbient
import platform.AVFAudio.setActive
import platform.Foundation.NSData
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.dataWithBytes
import platform.Foundation.writeToFile
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle

@Composable
actual fun rememberPlatformEngine(): PlatformEngine = remember { IosEngine() }

/**
 * [AVAudioSessionCategoryAmbient] follows the silent switch and mixes with other audio.
 * A heavy impact is the strong built-in vibration; Compose haptics are only a light tap.
 */
@OptIn(ExperimentalForeignApi::class)
private class IosEngine : PlatformEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val effects = mutableMapOf<Sound, AVAudioPlayer>()
    private val musicFiles = mutableMapOf<Track, String>()
    private val players = arrayOfNulls<AVAudioPlayer>(2)
    private var active = -1
    private var current: Track? = null
    private var foreground = true
    private var fadeJob: Job? = null
    private val buzz = UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleHeavy)

    init {
        val session = AVAudioSession.sharedInstance()
        runCatching {
            session.setCategory(AVAudioSessionCategoryAmbient, null)
            session.setActive(true, null)
        }.onFailure { println("Bazilo audio: session (${it.message})") }
    }

    override suspend fun warmEffect(sound: Sound, bytes: ByteArray) {
        val path = write("sfx-${sound.name}", bytes) ?: return
        player(path)?.let { clip ->
            clip.prepareToPlay()
            effects[sound] = clip
        }
    }

    override suspend fun warmTrack(track: Track, bytes: ByteArray) {
        write("music-${track.name}", bytes)?.let { musicFiles[track] = it }
    }

    override fun play(sound: Sound) {
        val clip = effects[sound] ?: return
        runCatching {
            clip.currentTime = 0.0
            clip.play()
        }.onFailure { println("Bazilo audio: skip effect ${sound.name} (${it.message})") }
    }

    override fun play(track: Track) {
        val path = musicFiles[track] ?: return
        if (!foreground) {
            current = track
            return
        }
        if (track == current) return
        val next = (active + 1) % players.size
        val player = player(path) ?: return
        player.numberOfLoops = -1L
        player.volume = 0f
        player.prepareToPlay()
        player.play()
        players[next] = player
        crossfade(from = active, to = next, target = track.gain)
        active = next
        current = track
    }

    override fun stop() {
        fadeJob?.cancel()
        current = null
        active = -1
        players.forEach { it?.pause() }
    }

    override fun duck() {
        val index = active
        val track = current
        val player = players.getOrNull(index) ?: return
        if (track == null) return
        val base = track.gain
        fadeJob?.cancel()
        fadeJob = scope.launch {
            player.volume = base * 0.35f
            delay(DUCK_HOLD_MS)
            if (current == track) player.volume = base
        }
    }

    override fun setForeground(foreground: Boolean) {
        this.foreground = foreground
        if (!foreground) {
            players.getOrNull(active)?.pause()
            return
        }
        val track = current ?: return
        val player = players.getOrNull(active)
        if (player == null) {
            current = null
            play(track)
        } else {
            player.play()
        }
    }

    override fun big() {
        buzz.prepare()
        buzz.impactOccurred()
        buzz.impactOccurred()
    }

    private fun crossfade(from: Int, to: Int, target: Float) {
        fadeJob?.cancel()
        val incoming = players[to] ?: return
        fadeJob = scope.launch {
            val steps = 10
            repeat(steps) { step ->
                val t = (step + 1) / steps.toFloat()
                incoming.volume = target * t
                if (from >= 0) players[from]?.volume = target * (1f - t)
                delay(CROSSFADE_MS / steps)
            }
            if (from >= 0 && from != to) players[from]?.pause()
        }
    }

    @OptIn(BetaInteropApi::class)
    private suspend fun write(name: String, bytes: ByteArray): String? = withContext(Dispatchers.IO) {
        val path = NSTemporaryDirectory() + "bazilo-$name.m4a"
        val data = bytes.usePinned { NSData.dataWithBytes(it.addressOf(0), bytes.size.toULong()) }
        if (data.writeToFile(path, atomically = true)) {
            path
        } else {
            println("Bazilo audio: could not store $name")
            null
        }
    }

    private fun player(path: String): AVAudioPlayer? = runCatching {
        AVAudioPlayer(contentsOfURL = NSURL.fileURLWithPath(path), error = null)
    }.getOrElse {
        println("Bazilo audio: could not open $path (${it.message})")
        null
    }
}

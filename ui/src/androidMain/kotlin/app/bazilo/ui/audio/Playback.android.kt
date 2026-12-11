package app.bazilo.ui.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
actual fun rememberPlatformEngine(): PlatformEngine {
    val context = LocalContext.current.applicationContext
    return remember(context) { AndroidEngine(context) }
}

/**
 * Effects go through [SoundPool] on the media stream. Music uses two [MediaPlayer]s so a screen
 * change can crossfade. Compose haptic feedback is only a light click, so a big moment uses the
 * platform vibrator.
 */
private class AndroidEngine(context: Context) : PlatformEngine {
    private val cache = context.cacheDir
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val effects = SoundPool.Builder().setMaxStreams(6).setAudioAttributes(media(sonification = true)).build()
    private val ready = mutableSetOf<Int>()
    private val effectIds = mutableMapOf<Sound, Int>()
    private val tracks = mutableMapOf<Track, File>()
    private val players = arrayOf(mediaPlayer(), mediaPlayer())
    private var active = -1
    private var current: Track? = null
    private var foreground = true
    private var fadeJob: Job? = null
    private var playGeneration = 0
    private val vibrator = vibrator(context)

    init {
        effects.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) ready += sampleId
        }
    }

    override suspend fun warmEffect(sound: Sound, bytes: ByteArray) {
        val file = write("sfx-${sound.name}", bytes)
        val id = effects.load(file.absolutePath, 1)
        if (id == 0) println("Bazilo audio: SoundPool rejected ${sound.name}") else effectIds[sound] = id
    }

    override suspend fun warmTrack(track: Track, bytes: ByteArray) {
        tracks[track] = write("music-${track.name}", bytes)
    }

    override fun play(sound: Sound) {
        val id = effectIds[sound] ?: return
        if (id !in ready) return
        safely("effect ${sound.name}") { effects.play(id, 1f, 1f, 1, 0, 1f) }
    }

    override fun play(track: Track) {
        val file = tracks[track] ?: return
        if (track == current) return
        current = track
        if (!foreground) return
        val next = (active + 1) % players.size
        val player = players[next]
        val generation = ++playGeneration
        val error = runCatching {
            player.reset()
            player.setAudioAttributes(media(sonification = false))
            player.setDataSource(file.absolutePath)
            player.isLooping = true
            player.setVolume(0f, 0f)
            player.setOnPreparedListener {
                if (generation != playGeneration) return@setOnPreparedListener
                player.start()
                crossfade(from = active, to = next, target = track.gain)
                active = next
            }
            player.prepareAsync()
        }.exceptionOrNull()
        if (error != null) {
            if (current == track) current = null
            println("Bazilo audio: skip music ${track.name} (${error.message})")
        }
    }

    override fun stop() {
        fadeJob?.cancel()
        current = null
        active = -1
        players.forEach { player -> safely("pause") { if (player.isPlaying) player.pause() } }
    }

    override fun duck() {
        val index = active
        val track = current
        if (index < 0 || track == null) return
        val base = track.gain
        fadeJob?.cancel()
        fadeJob = scope.launch {
            val player = players[index]
            safely("duck") { player.setVolume(base * 0.35f, base * 0.35f) }
            delay(DUCK_HOLD_MS)
            if (current == track) safely("duck") { player.setVolume(base, base) }
        }
    }

    override fun setForeground(foreground: Boolean) {
        this.foreground = foreground
        if (!foreground) {
            val player = players.getOrNull(active) ?: return
            safely("pause") { if (player.isPlaying) player.pause() }
            return
        }
        val track = current ?: return
        if (active < 0) {
            current = null
            play(track)
            return
        }
        safely("resume") { players[active].start() }
    }

    override fun big() {
        if (!vibrator.hasVibrator()) return
        // A short double pulse. LongPress haptic feedback is too small for a boom.
        vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 40, 50, 120), intArrayOf(0, 180, 0, 255), -1))
    }

    private fun crossfade(from: Int, to: Int, target: Float) {
        fadeJob?.cancel()
        fadeJob = scope.launch {
            val steps = 10
            repeat(steps) { step ->
                val t = (step + 1) / steps.toFloat()
                safely("crossfade") { players[to].setVolume(target * t, target * t) }
                if (from >= 0) {
                    val left = target * (1f - t)
                    safely("crossfade") { players[from].setVolume(left, left) }
                }
                delay(CROSSFADE_MS / steps)
            }
            if (from >= 0 && from != to) safely("pause") { players[from].pause() }
        }
    }

    private fun safely(what: String, block: () -> Unit) {
        val error = runCatching(block).exceptionOrNull()
        if (error != null) println("Bazilo audio: $what (${error.message})")
    }

    private suspend fun write(name: String, bytes: ByteArray): File = withContext(Dispatchers.IO) {
        File(cache, "bazilo-$name.m4a").apply { writeBytes(bytes) }
    }
}

private fun media(sonification: Boolean) = AudioAttributes.Builder()
    .setUsage(AudioAttributes.USAGE_MEDIA)
    .setContentType(if (sonification) AudioAttributes.CONTENT_TYPE_SONIFICATION else AudioAttributes.CONTENT_TYPE_MUSIC)
    .build()

private fun mediaPlayer() = MediaPlayer()

private fun vibrator(context: Context): Vibrator =
    if (Build.VERSION.SDK_INT >= 31) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }

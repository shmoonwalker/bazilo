package app.bazilo.ui.audio

import app.bazilo.core.Preferences

/**
 * Short effects. Playback maps each one to a file and skips it when the file is missing. [TAP], [TAP_SOFT] and [BACK]
 * are the quiet UI clicks; everything else is a game moment.
 */
enum class Sound {
    TAP,
    TAP_SOFT,
    BACK,
    SWOOSH,
    CHEER,
    POP,
    TICK,
    TIME_UP,
    FUSE,
    WHOOSH,
    BOOM,
    FLIP,
    SLIDE,
    DING,
    THUD,
    PYRAMID,
    HORN,
    DRUM_ROLL,
    CAUGHT,
    ESCAPED,
    JINGLE,
    BUZZER,
    ;

    /** Big moments dip the music for a moment: the explosion, a cheer, and a reveal. */
    val ducksMusic: Boolean
        get() = this == BOOM || this == CHEER || this == CAUGHT || this == ESCAPED
}

/** Looping tracks. [THEME] is the menus; the others belong to one game. */
enum class Track {
    THEME,
    BUSSEN,
    TIME_BOMB,
    OUTSIDER,
    PANTOMIME,
    ;

    /** Menus at full level. A game sits under the table talk. */
    val gain: Float
        get() = if (this == THEME) 1f else GAME_GAIN
}

/** Compose resource path. AAC so Android and iOS can both play it. */
val Sound.asset: String
    get() = "files/sounds/${name.lowercase()}.m4a"

val Track.asset: String
    get() = "files/music/${name.lowercase()}.m4a"

private const val GAME_GAIN = 0.4f

internal const val CROSSFADE_MS = 500L
internal const val DUCK_HOLD_MS = 400L

/** [read] throwing means the file is missing or unreadable. Playback must continue. */
internal fun bytesOrNull(read: () -> ByteArray): ByteArray? =
    try {
        read()
    } catch (error: Exception) {
        println("Bazilo audio: skip file (${error.message})")
        null
    }

interface Sfx {
    fun play(sound: Sound)
}

interface Music {
    fun play(track: Track)
    fun stop()

    /** Briefly lower the current track, then return to its level. */
    fun duck()

    /** Pause while the app is in the background, and resume the same place on return. */
    fun setForeground(foreground: Boolean)
}

interface Haptics {
    fun big()
}

object SilentSfx : Sfx {
    override fun play(sound: Sound) = Unit
}

object SilentMusic : Music {
    override fun play(track: Track) = Unit
    override fun stop() = Unit
    override fun duck() = Unit
    override fun setForeground(foreground: Boolean) = Unit
}

object SilentHaptics : Haptics {
    override fun big() = Unit
}

/**
 * The saved switches. Callers always ask; this drops what the player turned off and stops music
 * when Music is off, so a track cannot keep going after mute.
 */
class AudioGate(
    private val preferences: () -> Preferences,
    private val sfx: Sfx,
    private val music: Music,
    private val haptics: Haptics,
) : Sfx,
    Music,
    Haptics {
    override fun play(sound: Sound) {
        val prefs = preferences()
        if (!prefs.sound) return
        if (!runCatching { sfx.play(sound) }.onFailure { skip("effect ${sound.name}", it) }.isSuccess) return
        if (sound.ducksMusic && prefs.music) {
            runCatching { music.duck() }.onFailure { skip("duck", it) }
        }
    }

    override fun play(track: Track) {
        if (preferences().music) {
            runCatching { music.play(track) }.onFailure { skip("music ${track.name}", it) }
        } else {
            stop()
        }
    }

    override fun stop() {
        runCatching { music.stop() }.onFailure { skip("stop", it) }
    }

    override fun duck() {
        if (preferences().music) {
            runCatching { music.duck() }.onFailure { skip("duck", it) }
        }
    }

    override fun setForeground(foreground: Boolean) {
        if (!foreground || preferences().music) {
            runCatching { music.setForeground(foreground) }.onFailure { skip("foreground", it) }
        } else {
            stop()
        }
    }

    override fun big() {
        if (preferences().vibration) {
            runCatching { haptics.big() }.onFailure { skip("vibration", it) }
        }
    }

    private fun skip(what: String, error: Throwable) {
        println("Bazilo audio: skip $what (${error.message})")
    }
}

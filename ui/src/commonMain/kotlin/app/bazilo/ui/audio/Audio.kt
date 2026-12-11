package app.bazilo.ui.audio

import app.bazilo.core.Preferences

/** Short effects. Playback maps each one to a file and skips it when the file is missing. */
enum class Sound {
    TAP,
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
}

interface Sfx {
    fun play(sound: Sound)
}

interface Music {
    fun play(track: Track)
    fun stop()

    /** Briefly lower the current track, then return to its level. */
    fun duck()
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

    override fun big() {
        if (preferences().vibration) {
            runCatching { haptics.big() }.onFailure { skip("vibration", it) }
        }
    }

    private fun skip(what: String, error: Throwable) {
        println("Bazilo audio: skip $what (${error.message})")
    }
}

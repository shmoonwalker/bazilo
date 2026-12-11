package app.bazilo.ui.audio

import app.bazilo.core.Preferences
import app.bazilo.core.toggleMute
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AudioGateTest {
    @Test
    fun muteSilencesEffectsAndMusic() {
        var prefs = Preferences(sound = true, music = true, vibration = true)
        val sfx = FakeSfx()
        val music = FakeMusic()
        val haptics = FakeHaptics()
        val gate = AudioGate({ prefs }, sfx, music, haptics)

        gate.play(Sound.TAP)
        gate.play(Track.THEME)
        gate.big()
        assertEquals(listOf(Sound.TAP), sfx.played)
        assertEquals(listOf(Track.THEME), music.played)

        prefs = prefs.toggleMute()
        gate.play(Sound.BOOM)
        gate.play(Track.BUSSEN)
        gate.duck()
        assertEquals(listOf(Sound.TAP), sfx.played, "mute drops effects")
        assertEquals(listOf(Track.THEME), music.played, "mute drops music")
        assertTrue(music.stopped > 0, "turning music off stops the track")
        assertEquals(1, haptics.buzzes, "mute does not turn vibration off")
    }

    @Test
    fun musicOffStopsInsteadOfStarting() {
        val music = FakeMusic()
        val gate = AudioGate({ Preferences(music = false) }, SilentSfx, music, SilentHaptics)
        gate.play(Track.OUTSIDER)
        assertTrue(music.played.isEmpty())
        assertEquals(1, music.stopped)
    }
}

private class FakeSfx : Sfx {
    val played = mutableListOf<Sound>()
    override fun play(sound: Sound) {
        played += sound
    }
}

private class FakeMusic : Music {
    val played = mutableListOf<Track>()
    var stopped = 0
    override fun play(track: Track) {
        played += track
    }

    override fun stop() {
        stopped++
    }

    override fun duck() = Unit
    override fun setForeground(foreground: Boolean) = Unit
}

private class FakeHaptics : Haptics {
    var buzzes = 0
    override fun big() {
        buzzes++
    }
}

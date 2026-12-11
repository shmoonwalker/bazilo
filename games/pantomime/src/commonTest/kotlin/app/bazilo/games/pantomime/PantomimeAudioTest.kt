package app.bazilo.games.pantomime

import app.bazilo.core.Preferences
import app.bazilo.ui.audio.AudioGate
import app.bazilo.ui.audio.Sfx
import app.bazilo.ui.audio.SilentHaptics
import app.bazilo.ui.audio.SilentMusic
import app.bazilo.ui.audio.Sound
import app.bazilo.ui.game.GameEffects
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PantomimeAudioTest {
    @Test
    fun gotItSkipFoulAndChangeWordRequestTheirSounds() {
        val sfx = FakeSfx()
        val effects = RecordingEffects(sfx)
        assertEquals(Sound.CHEER to true, effects.request(gotIt(speed = false)))
        assertEquals(Sound.DING to false, effects.request(gotIt(speed = true)))
        assertEquals(Sound.WHOOSH to false, effects.request(MimeMoment.SKIP))
        assertEquals(Sound.BUZZER to true, effects.request(MimeMoment.FOUL))
        assertEquals(Sound.SWOOSH to false, effects.request(MimeMoment.CHANGE))
        assertEquals(Sound.FLIP, MimeMoment.FLIP.sound())
        assertEquals(Sound.TAP, MimeMoment.TAP.sound())
        assertEquals(Sound.DING, MimeMoment.START.sound())
    }

    @Test
    fun theClockTicksOnlyInTheLastTenSeconds() {
        val sfx = FakeSfx()
        val effects = RecordingEffects(sfx)
        listOf(120, 11, 10, 1, 0).forEach { left ->
            actingTick(left)?.let { effects.play(it) }
        }
        assertEquals(listOf(Sound.TICK, Sound.TICK, Sound.TIME_UP), sfx.played)
        assertNull(actingTick(11))
        assertEquals(MimeMoment.TICK, actingTick(10))
        assertEquals(MimeMoment.TIME_UP, actingTick(0))
        assertEquals(false, MimeMoment.TICK.vibrates)
        assertEquals(true, MimeMoment.TIME_UP.vibrates)
    }

    @Test
    fun nothingPlaysWhenSoundsAreOff() {
        val sfx = FakeSfx()
        val gate = AudioGate({ Preferences(sound = false, music = true, vibration = true) }, sfx, SilentMusic, SilentHaptics)
        val effects = RecordingEffects(gate)
        MimeMoment.entries.forEach { effects.play(it) }
        (0..120).mapNotNull(::actingTick).forEach { effects.play(it) }
        assertTrue(sfx.played.isEmpty())
    }
}

private class FakeSfx : Sfx {
    val played = mutableListOf<Sound>()

    override fun play(sound: Sound) {
        played += sound
    }
}

private class RecordingEffects(private val sfx: Sfx) : GameEffects {
    private var vibrations = 0

    override fun sound(cue: GameEffects.Cue) = Unit

    override fun play(sound: Sound) = sfx.play(sound)

    override fun vibrate() {
        vibrations++
    }

    fun request(moment: MimeMoment): Pair<Sound, Boolean> {
        val before = vibrations
        play(moment)
        val played = (sfx as FakeSfx).played.last()
        return played to (vibrations > before)
    }
}

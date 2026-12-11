package app.bazilo.games.outsider

import app.bazilo.ui.audio.Sfx
import app.bazilo.ui.audio.Sound
import app.bazilo.ui.game.GameEffects
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class OutsiderAudioTest {
    @Test
    fun theVisibleClockTicksOnlyInTheLastTenSeconds() {
        val sfx = FakeSfx()
        val effects = RecordingEffects(sfx)
        listOf(120, 11, 10, 1, 0).forEach { left ->
            discussTick(left)?.let { effects.play(it) }
        }
        assertEquals(listOf(Sound.TICK, Sound.TICK, Sound.TIME_UP), sfx.played)
        assertNull(discussTick(11))
        assertEquals(OutsiderMoment.TICK, discussTick(10))
        assertEquals(OutsiderMoment.TIME_UP, discussTick(0))
    }

    @Test
    fun caughtAndEscapedUseDifferentStings() {
        assertEquals(Sound.CAUGHT, Verdict.CAUGHT.sting().sound())
        assertEquals(Sound.CAUGHT, Verdict.GUESSED.sting().sound())
        assertEquals(Sound.ESCAPED, Verdict.WRONG_SUSPECT.sting().sound())
        assertEquals(Sound.ESCAPED, Verdict.SPLIT.sting().sound())
    }
}

private class FakeSfx : Sfx {
    val played = mutableListOf<Sound>()

    override fun play(sound: Sound) {
        played += sound
    }
}

private class RecordingEffects(private val sfx: Sfx) : GameEffects {
    override fun sound(cue: GameEffects.Cue) = Unit

    override fun play(sound: Sound) = sfx.play(sound)

    override fun vibrate() = Unit
}

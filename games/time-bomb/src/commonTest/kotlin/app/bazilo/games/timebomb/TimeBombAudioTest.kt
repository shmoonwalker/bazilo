package app.bazilo.games.timebomb

import app.bazilo.ui.audio.Sfx
import app.bazilo.ui.audio.Sound
import app.bazilo.ui.game.GameEffects
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class TimeBombAudioTest {
    @Test
    fun theSecretBeatNeverRequestsATick() {
        val sfx = FakeSfx()
        val effects = RecordingEffects(sfx)
        BombMoment.entries.forEach { effects.play(it) }
        assertFalse(Sound.TICK in sfx.played)
        assertEquals(listOf(Sound.FUSE, Sound.WHOOSH, Sound.BOOM), sfx.played)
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

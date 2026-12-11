package app.bazilo.games.bussen

import app.bazilo.ui.audio.Sound
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class BussenAudioTest {
    @Test
    fun dealsFlipAndSlideThenDingOrThud() {
        assertEquals(
            listOf(Sound.FLIP, Sound.SLIDE, Sound.DING),
            bussenSounds(Stage.DEAL, Move.RED, correct = true, justArrived = false),
        )
        assertEquals(
            listOf(Sound.FLIP, Sound.SLIDE, Sound.THUD),
            bussenSounds(Stage.DEAL, Move.BLACK, correct = false, justArrived = false),
        )
    }

    @Test
    fun thePyramidSpeaksOnlyWhenACardIsTurned() {
        assertEquals(listOf(Sound.PYRAMID), bussenSounds(Stage.PYRAMID, Move.FLIP, correct = null, justArrived = false))
        assertEquals(emptyList(), bussenSounds(Stage.PYRAMID, Move.PLAY, correct = null, justArrived = false))
        assertEquals(emptyList(), bussenSounds(Stage.PYRAMID, Move.KEEP, correct = null, justArrived = false))
    }

    @Test
    fun theBusHornsWhenARiderArrivesAndNeverTicks() {
        assertEquals(listOf(Sound.THUD), bussenSounds(Stage.BUS, Move.HIGHER, correct = false, justArrived = false))
        assertEquals(
            listOf(Sound.DING, Sound.HORN),
            bussenSounds(Stage.BUS, Move.LOWER, correct = true, justArrived = true),
        )
        val played = Stage.entries.flatMap { stage ->
            bussenSounds(stage, Move.NEXT, correct = null, justArrived = false)
        }
        assertFalse(Sound.TICK in played)
    }
}

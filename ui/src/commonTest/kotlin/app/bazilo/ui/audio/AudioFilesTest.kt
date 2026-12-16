package app.bazilo.ui.audio

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AudioFilesTest {
    @Test
    fun clipsAreAacSoBothPhonesCanPlayThem() {
        assertTrue(Sound.entries.all { it.asset.endsWith(".m4a") && it.asset.startsWith("files/sounds/") })
        assertTrue(Track.entries.all { it.asset.endsWith(".m4a") && it.asset.startsWith("files/music/") })
        assertEquals("files/sounds/drum_roll.m4a", Sound.DRUM_ROLL.asset)
        assertEquals("files/sounds/tap_soft.m4a", Sound.TAP_SOFT.asset)
        assertEquals("files/music/time_bomb.m4a", Track.TIME_BOMB.asset)
    }

    @Test
    fun aMissingFileIsSkipped() {
        assertNull(bytesOrNull { error("gone") })
        assertEquals(3, bytesOrNull { byteArrayOf(1, 2, 3) }?.size)
    }

    @Test
    fun gamesAreQuieterThanTheMenus() {
        assertEquals(1f, Track.THEME.gain)
        assertTrue(Track.entries.filter { it != Track.THEME }.all { it.gain < 1f })
    }
}

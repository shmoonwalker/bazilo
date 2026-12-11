package app.bazilo.core

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AudioPreferencesTest {
    @Test
    fun soundsOnMusicOffVibrationOn() {
        val fresh = Preferences()
        assertTrue(fresh.sound)
        assertFalse(fresh.music)
        assertTrue(fresh.vibration)
    }

    @Test
    fun togglesStayInTheStore() = runTest {
        val store = InMemoryStore(Preferences())
        store.update { it.copy(sound = false, music = true, vibration = false) }
        val saved = store.data.first()
        assertFalse(saved.sound)
        assertTrue(saved.music)
        assertFalse(saved.vibration)
    }

    @Test
    fun muteTurnsSoundsAndMusicOffTogether() {
        val hearing = Preferences(sound = true, music = false, vibration = true)
        val muted = hearing.toggleMute()
        assertFalse(muted.sound)
        assertFalse(muted.music)
        assertTrue(muted.vibration, "mute does not change vibration")
        val back = muted.toggleMute()
        assertTrue(back.sound)
        assertTrue(back.music)
        assertTrue(back.vibration)
    }
}

package app.bazilo.navigation

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import app.bazilo.core.Preferences
import app.bazilo.ui.audio.AudioGate
import app.bazilo.ui.audio.LocalAudio
import app.bazilo.ui.audio.Sfx
import app.bazilo.ui.audio.SilentHaptics
import app.bazilo.ui.audio.SilentMusic
import app.bazilo.ui.audio.Sound
import app.bazilo.ui.theme.BaziloTheme
import app.bazilo.ui.theme.BaziloThemeMode
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class UiSoundsTest {
    @Test
    fun backPlaysTheBackClickNotTheTap() = runSkikoComposeUiTest {
        val played = mutableListOf<Sound>()
        val sfx = object : Sfx {
            override fun play(sound: Sound) {
                played += sound
            }
        }
        var backs = 0
        setContent {
            CompositionLocalProvider(LocalAudio provides AudioGate({ Preferences(sound = true) }, sfx, SilentMusic, SilentHaptics)) {
                BaziloTheme(mode = BaziloThemeMode.Light, reducedMotion = true) {
                    Placeholder("Settings", onBack = { backs++ })
                }
            }
        }
        onNode(hasText("Back") and hasClickAction()).performClick()
        waitForIdle()
        assertEquals(1, backs)
        assertEquals(listOf(Sound.BACK), played)
    }

    @Test
    fun audioStaysUnderSixMegabytes() {
        val files = File("../ui/src/commonMain/composeResources/files").walk().filter { it.extension == "m4a" }.toList()
        assertTrue(files.size > 20, "found the clips")
        assertTrue(files.sumOf { it.length() } < 6_000_000, "total ${files.sumOf { it.length() }} bytes")
    }
}

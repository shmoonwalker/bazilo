package app.bazilo.playthrough

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import app.bazilo.ui.gallery.PartyTableGallery
import app.bazilo.ui.gallery.ShellGallery
import app.bazilo.ui.theme.BaziloTheme
import app.bazilo.ui.theme.BaziloThemeMode
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The shared party-table kit (issues #116, #117) on one tall screen, light and dark: every piece renders, speaks, and
 * reacts to a tap. With `:composeApp:recordPlaythroughs` it also writes `party-table-kit/keyframes/`.
 */
@OptIn(ExperimentalTestApi::class)
class PartyTableKitTest {
    private val out: File? = System.getProperty("bazilo.recordings")?.let { File(it, "party-table-kit/keyframes").apply { mkdirs() } }

    @Test fun light() = show(BaziloThemeMode.Light, "light")

    @Test fun dark() = show(BaziloThemeMode.Dark, "dark")

    private fun show(mode: BaziloThemeMode, name: String) = runSkikoComposeUiTest(size = Size(412 * 2f, 3400 * 2f), density = Density(2f)) {
        mainClock.autoAdvance = false
        setContent {
            BaziloTheme(mode = mode, reducedMotion = false) {
                Column(Modifier.fillMaxSize().background(BaziloTheme.colors.background).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    PartyTableGallery()
                    ShellGallery()
                }
            }
        }
        fun capture(step: String) {
            mainClock.advanceTimeBy(1200)
            waitForIdle()
            out?.let { ImageIO.write(captureToImage().toAwtImage(), "png", File(it, "$name-$step.png")) }
        }
        capture("table")
        for (spoken in listOf("Ace of hearts", "Face-down card", "Right", "Wrong", "Hearts", "Spades")) {
            assertTrue(onAllNodes(hasContentDescription(spoken), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty(), spoken)
        }
        for (spoken in listOf("3 to 8 players", "Add player")) {
            assertTrue(onAllNodes(hasContentDescription(spoken), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty(), spoken)
        }
        for (chip in listOf("Ada", "Bea", "Cy", "Dan")) {
            assertTrue(onAllNodes(hasText(chip) and hasClickAction()).fetchSemanticsNodes().isNotEmpty(), "chip $chip")
        }
        onAllNodes(hasText("Flip") and hasClickAction())[0].performClick()
        capture("flipped")
        assertTrue(onAllNodes(hasContentDescription("10 of clubs"), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty(), "flipped card speaks")
        onAllNodes(hasText("Right") and hasClickAction())[0].performClick()
        mainClock.advanceTimeBy(250)
        waitForIdle()
        out?.let { ImageIO.write(captureToImage().toAwtImage(), "png", File(it, "$name-right-burst.png")) }
    }
}

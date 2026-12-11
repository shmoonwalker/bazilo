package app.bazilo.playthrough

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import app.bazilo.games.timebomb.TimeBombGame
import app.bazilo.games.timebomb.TimeBombUi
import app.bazilo.ui.game.GameEffects
import app.bazilo.ui.theme.BaziloTheme
import app.bazilo.ui.theme.BaziloThemeMode
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertTrue

/** Time Bomb's BOOM with reduced motion: a calm reveal, the result on screen at once (no shake, flash or confetti). */
@OptIn(ExperimentalTestApi::class)
class TimeBombReducedMotionTest {
    private val out: File? = System.getProperty("bazilo.recordings")?.let { File(it, "time-bomb-reduced-motion/keyframes").apply { mkdirs() } }

    // A saved recap: round 1 of 3 went BOOM on Bea (one pass from Ada).
    private val recap = """{"game":"time-bomb","version":2,"config":{"players":[{"id":"a","name":"Ada","colorIndex":0},""" +
        """{"id":"b","name":"Bea","colorIndex":1},{"id":"c","name":"Cy","colorIndex":2}],"teams":[],"rounds":3,"pace":"STANDARD",""" +
        """"prompts":null},"seed":7,"phase":"RECAP","completed":[1],"passes":0,"remainingMs":0}"""

    @Test fun calmBoom() = runSkikoComposeUiTest(size = Size(412 * 2f, 915 * 2f), density = Density(2f)) {
        mainClock.autoAdvance = false
        val session = TimeBombGame.restore(recap)
        setContent {
            BaziloTheme(mode = BaziloThemeMode.Light, reducedMotion = true) {
                Box(Modifier.fillMaxSize().background(BaziloTheme.colors.background)) {
                    TimeBombUi.Play(session, {}, GameEffects.None)
                }
            }
        }
        mainClock.advanceTimeBy(50)
        waitForIdle()
        out?.let { ImageIO.write(captureToImage().toAwtImage(), "png", File(it, "01-calm-boom.png")) }
        assertTrue(
            onAllNodes(hasContentDescription("BOOM! Bea gets a mark"), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty(),
            "the result shows at once",
        )
    }
}

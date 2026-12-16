package app.bazilo.playthrough

import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import app.bazilo.App
import app.bazilo.AppContainer
import app.bazilo.core.InMemoryStore
import app.bazilo.core.Library
import app.bazilo.core.Party
import app.bazilo.core.Preferences
import app.bazilo.core.ThemeMode
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.fail

/** Phone-sized: 412 x 915 dp at 2x. */
private const val DENSITY = 2f
val PHONE = Size(412 * DENSITY, 915 * DENSITY)

/** One video frame per 50 ms of the test clock (20 fps). */
private const val FRAME_MS = 50L

/** Recording is on when `bazilo.recordings` is set (`./gradlew :composeApp:recordPlaythroughs`); otherwise the script only plays. */
private val recordingsRoot: File? = System.getProperty("bazilo.recordings")?.let(::File)

/**
 * Runs [script] against the real app with in-memory stores, a fixed game seed and the test clock as the
 * host clock, so every run is identical. Frames go to `<recordings>/<flow>/`, key steps to `keyframes/`.
 */
@OptIn(ExperimentalTestApi::class)
fun playthrough(
    flow: String,
    seed: Long = 7,
    theme: ThemeMode = ThemeMode.LIGHT,
    size: Size = PHONE,
    density: Float = DENSITY,
    party: Party = Party(),
    script: Playthrough.() -> Unit,
) = runSkikoComposeUiTest(size = size, density = Density(density)) {
    mainClock.autoAdvance = false
    val app = AppContainer(
        preferences = InMemoryStore(Preferences(theme = theme)),
        library = InMemoryStore(Library()),
        party = InMemoryStore(party),
        session = InMemoryStore(null),
        nowMs = { mainClock.currentTime },
        newSeed = { seed },
    )
    var focus: FocusManager? = null
    setContent {
        focus = LocalFocusManager.current
        App(app)
    }
    Playthrough(flow, this, clearFocus = { focus?.clearFocus() }).apply {
        hold(600)
        script()
        encode()
    }
}

@OptIn(ExperimentalTestApi::class)
class Playthrough(private val flow: String, private val ui: SkikoComposeUiTest, private val clearFocus: () -> Unit = {}) {
    private val dir = recordingsRoot?.resolve(flow)?.apply {
        deleteRecursively()
        resolve("keyframes").mkdirs()
    }
    private var frames = 0
    private var keys = 0

    /** Lets [ms] of app time pass, one frame every 50 ms, recording every [every]th frame. */
    fun hold(ms: Long = 900, every: Int = 1) {
        repeat((ms / FRAME_MS).toInt()) { i ->
            ui.mainClock.advanceTimeBy(FRAME_MS)
            if (i % every == 0) frame()
        }
    }

    /** A named key frame of the current screen, e.g. `keyframes/03-setup.png`. */
    fun key(step: String) {
        val file = frame() ?: return
        file.copyTo(dir!!.resolve("keyframes/%02d-%s.png".format(++keys, step)), overwrite = true)
    }

    /** Saves the current screen to [file], recording or not, without the focus ring of the last tap (store screenshots). */
    fun save(file: File) {
        ui.runOnIdle(clearFocus)
        hold(300)
        file.parentFile.mkdirs()
        ImageIO.write(ui.captureToImage().toAwtImage(), "png", file)
    }

    private fun frame(): File? {
        val out = dir ?: return null
        ui.waitForIdle()
        // The whole scene, so dialogs drawn above the root are in the picture too.
        return out.resolve("frame-%05d.png".format(++frames)).also { ImageIO.write(ui.captureToImage().toAwtImage(), "png", it) }
    }

    fun has(text: String) = ui.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty()

    /** Content descriptions on screen containing [text], in layout order (e.g. the cards a person can see). */
    fun descriptions(text: String): List<String> = ui.onAllNodes(hasContentDescription(text, substring = true), useUnmergedTree = true)
        .fetchSemanticsNodes().flatMap { it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() }
        .filter { text in it }

    /** Labels of the enabled clickables on screen, in layout order. */
    fun clickableLabels(): List<String> = ui.onAllNodes(hasClickAction()).fetchSemanticsNodes().filter { it.enabled }.map { it.label }

    /** Taps the first enabled clickable whose text or description matches [label], like a person reading the screen. */
    fun tap(label: String, then: Long = 900) {
        check(tapFirst(listOf(Regex(label)), then) != null) { "Nothing to tap matching \"$label\" in $flow:\n${tree()}" }
    }

    /**
     * Taps the first enabled clickable matching the earliest of [patterns] and returns its label, or null.
     * Order matters: put "confirm" style buttons before the choices that enable them.
     */
    fun tapFirst(patterns: List<Regex>, then: Long = 900): String? {
        val nodes = ui.onAllNodes(hasClickAction()).fetchSemanticsNodes()
        for (pattern in patterns) {
            val i = nodes.indexOfFirst { it.enabled && pattern.containsMatchIn(it.label) }
            if (i < 0) continue
            val label = nodes[i].label
            ui.onAllNodes(hasClickAction())[i].click()
            hold(then)
            return label
        }
        return null
    }

    /** Presses and holds the hold-to-peek card for [ms], with key frame [step] halfway, then lets go. */
    fun pressPeek(ms: Long, step: String) {
        val peek = SemanticsMatcher("peek card") { n ->
            n.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().any { "Hold to peek" in it || it.startsWith("Your card") }
        }
        val node = ui.onAllNodes(peek, useUnmergedTree = true)[0]
        node.performTouchInput { down(center) }
        hold(ms / 2)
        key(step)
        hold(ms / 2)
        node.performTouchInput { up() }
        hold(400)
    }

    /**
     * Presses and holds the clickable whose description contains [description] (open or closed, e.g. a
     * hold-to-peek card) for [ms], runs [whileHeld] (e.g. a key frame), then lets go.
     */
    fun press(description: String, ms: Long = 900, whileHeld: () -> Unit = {}) {
        val matcher = hasClickAction() and hasContentDescription(description, substring = true)
        ui.onAllNodes(matcher)[0].performTouchInput { down(center) }
        hold(ms)
        whileHeld()
        ui.onAllNodes(matcher)[0].performTouchInput { up() }
        hold(400)
    }

    /** Fills the [index]th text field (player names, in list order). */
    fun type(index: Int, text: String) {
        ui.onAllNodes(hasSetTextAction())[index].apply {
            scrollTo()
            performTextReplacement(text)
        }
        hold(300)
    }

    /** Plays by tapping the first match of [moves] each turn until the shared Results screen shows. */
    fun playUntilResults(moves: List<Regex>, maxMoves: Int = 400, hold: (String) -> Long = { 900 }, onMove: (Int, String) -> Unit = { _, _ -> }) {
        repeat(maxMoves) { n ->
            if (has("Play again")) return
            val nodes = ui.onAllNodes(hasClickAction()).fetchSemanticsNodes()
            val label = moves.firstNotNullOfOrNull { p -> nodes.firstOrNull { it.enabled && p.containsMatchIn(it.label) }?.label }
                ?: fail("$flow is stuck after $n moves:\n${tree()}")
            tapFirst(listOf(Regex("^" + Regex.escape(label) + "$")), then = hold(label))
            onMove(n, label)
        }
        if (!has("Play again")) fail("$flow did not reach Results in $maxMoves moves:\n${tree()}")
    }

    private fun tree() = ui.onRoot().printToString()

    private fun SemanticsNodeInteraction.click() {
        scrollTo()
        performClick()
    }

    /** Scrolls a node into view; scroll actions need the clock to run on its own while they animate. */
    private fun SemanticsNodeInteraction.scrollTo() {
        ui.mainClock.autoAdvance = true
        runCatching { performScrollTo() }
        ui.mainClock.autoAdvance = false
        hold(FRAME_MS)
    }

    /** Assembles `<flow>.mp4` and a small `<flow>.gif` next to the frames when ffmpeg is installed. */
    fun encode() {
        val out = dir ?: return
        val root = out.parentFile
        fun ffmpeg(vararg args: String) = runCatching {
            ProcessBuilder("ffmpeg", "-y", "-loglevel", "error", "-framerate", "${1000 / FRAME_MS}", "-i", "${out.path}/frame-%05d.png", *args)
                .inheritIO().start().waitFor() == 0
        }.getOrDefault(false)
        val mp4 = ffmpeg("-c:v", "libx264", "-pix_fmt", "yuv420p", "-crf", "23", root.resolve("$flow.mp4").path)
        val gif = ffmpeg("-vf", "fps=10,scale=270:-1:flags=lanczos,split[a][b];[a]palettegen[p];[b][p]paletteuse", root.resolve("$flow.gif").path)
        println("[$flow] $frames frames, $keys key frames in $out; mp4=$mp4 gif=$gif" + if (!mp4) " (install ffmpeg for videos)" else "")
    }
}

private val SemanticsNode.enabled get() = !config.contains(SemanticsProperties.Disabled)

private val SemanticsNode.label: String
    get() = listOfNotNull(
        config.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text },
        config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(" "),
    ).joinToString(" | ").trim()

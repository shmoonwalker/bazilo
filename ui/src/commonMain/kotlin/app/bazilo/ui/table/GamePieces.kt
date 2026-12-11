package app.bazilo.ui.table

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.bazilo.ui.theme.BaziloIllustration
import app.bazilo.ui.theme.BaziloTheme
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Any card that turns over in 3D: [faceUp] false shows [back], true shows [face]; a change flips it. Reduced motion
 * turns it at once. Semantics are left to the caller.
 */
@Composable
fun FlipCard(faceUp: Boolean, modifier: Modifier = Modifier, delayMs: Long = 0, back: @Composable () -> Unit, face: @Composable () -> Unit) {
    val reduced = reducedMotion()
    val rotation = remember { Animatable(if (faceUp) 0f else 180f) }
    LaunchedEffect(faceUp, reduced) {
        val target = if (faceUp) 0f else 180f
        if (reduced) {
            rotation.snapTo(target)
        } else {
            delay(delayMs)
            rotation.animateTo(target, tween(380, easing = FastOutSlowInEasing))
        }
    }
    val density = LocalDensity.current
    Box(
        modifier.graphicsLayer {
            rotationY = rotation.value
            cameraDistance = 14f * density.density
        },
        contentAlignment = Alignment.Center,
    ) {
        if (rotation.value > 90f) Box(Modifier.graphicsLayer { scaleX = -1f }) { back() } else face()
    }
}

private val Glass = Color(0xFFE8F4FA)
private val Sand = Color(0xFFF2B84B)
private val SandDark = Color(0xFFD48A1E)
private val Frame = Color(0xFF6B3F22)

/**
 * A sand timer drawn in code: [remaining] (1 full → 0 empty) is the sand left on top, the rest piles up below,
 * with a thin falling stream while time runs. When [urgent] the glass blushes red and [pulse] (0..1) swells it.
 */
@Composable
fun SandTimer(remaining: Float, modifier: Modifier, urgent: Boolean = false, pulse: Float = 0f, running: Boolean = true) {
    val danger = BaziloTheme.colors.error.foreground
    Canvas(
        modifier.graphicsLayer {
            val s = 1f + if (urgent) 0.06f * pulse else 0f
            scaleX = s
            scaleY = s
        },
    ) {
        val w = size.width
        val h = size.height
        val cap = h * 0.07f
        val top = cap
        val bottom = h - cap
        val mid = h / 2
        val neck = w * 0.05f
        val bulb = w * 0.42f
        val cx = w / 2
        fun glassPath() = Path().apply {
            moveTo(cx - bulb, top)
            lineTo(cx + bulb, top)
            cubicTo(cx + bulb, mid - h * 0.12f, cx + neck, mid - h * 0.05f, cx + neck, mid)
            cubicTo(cx + neck, mid + h * 0.05f, cx + bulb, mid + h * 0.12f, cx + bulb, bottom)
            lineTo(cx - bulb, bottom)
            cubicTo(cx - bulb, mid + h * 0.12f, cx - neck, mid + h * 0.05f, cx - neck, mid)
            cubicTo(cx - neck, mid - h * 0.05f, cx - bulb, mid - h * 0.12f, cx - bulb, top)
            close()
        }
        val glass = glassPath()
        drawPath(glass, if (urgent) danger.copy(alpha = 0.18f + 0.22f * pulse) else Glass.copy(alpha = 0.35f))
        val r = remaining.coerceIn(0f, 1f)
        // Top sand: a level that sinks toward the neck.
        clipPathSafe(glass) {
            val topLevel = mid - (mid - top) * 0.85f * r
            if (r > 0f) drawRect(Brush.verticalGradient(listOf(Sand, SandDark), topLevel, mid), Offset(0f, topLevel), androidx.compose.ui.geometry.Size(w, mid - topLevel))
            // Bottom pile: a mound that grows from the bottom.
            val pile = (bottom - mid) * 0.85f * (1 - r)
            if (pile > 0f) {
                val mound = Path().apply {
                    moveTo(0f, bottom)
                    lineTo(0f, bottom - pile * 0.7f)
                    quadraticTo(cx, bottom - pile * 1.3f, w, bottom - pile * 0.7f)
                    lineTo(w, bottom)
                    close()
                }
                drawPath(mound, Brush.verticalGradient(listOf(Sand, SandDark), bottom - pile * 1.3f, bottom))
            }
            if (running && r in 0.001f..0.999f) {
                drawLine(Sand, Offset(cx, mid), Offset(cx, bottom - pile * 1.0f), strokeWidth = w * 0.025f, cap = StrokeCap.Round)
            }
        }
        drawPath(glass, Color.White.copy(alpha = 0.9f), style = Stroke(w * 0.025f))
        // A shine on the glass.
        drawLine(Color.White.copy(alpha = 0.6f), Offset(cx - bulb * 0.7f, top + h * 0.05f), Offset(cx - bulb * 0.55f, mid - h * 0.15f), strokeWidth = w * 0.03f, cap = StrokeCap.Round)
        // Wooden caps and posts.
        val capW = bulb * 2 + w * 0.1f
        drawRoundRect(Frame, Offset(cx - capW / 2, 0f), androidx.compose.ui.geometry.Size(capW, cap), androidx.compose.ui.geometry.CornerRadius(cap / 2))
        drawRoundRect(Frame, Offset(cx - capW / 2, h - cap), androidx.compose.ui.geometry.Size(capW, cap), androidx.compose.ui.geometry.CornerRadius(cap / 2))
        for (x in listOf(cx - capW / 2 + cap * 0.3f, cx + capW / 2 - cap * 0.3f)) {
            drawLine(Frame, Offset(x, cap), Offset(x, h - cap), strokeWidth = w * 0.035f)
        }
    }
}

private inline fun DrawScope.clipPathSafe(path: Path, block: DrawScope.() -> Unit) =
    drawContext.canvas.let {
        it.save()
        it.clipPath(path)
        block()
        it.restore()
    }

/** One team on a [RaceTrack]: [from] is the score before this turn, [to] after it. */
class RaceLane(val name: String, val colorIndex: Int, val from: Int, val to: Int, val leading: Boolean = false)

/**
 * The scoreboard as a race: one lane per team on the felt, each token sliding from its old score to its new one.
 * The finish flag sits at [goal] (scores beyond it pin the token at the flag). Reduced motion: tokens jump.
 */
@Composable
fun RaceTrack(lanes: List<RaceLane>, goal: Int, key: Any, modifier: Modifier = Modifier, wrapNames: Boolean = false) {
    val reduced = reducedMotion()
    Column(modifier.fillMaxWidth().felt().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        lanes.forEachIndexed { i, lane ->
            val t = remember(key, i) { Animatable(if (reduced) 1f else 0f) }
            LaunchedEffect(key, i) {
                if (!reduced) {
                    delay(250L + 120L * minOf(i, 8))
                    t.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 120f))
                }
            }
            Row(
                Modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = "${lane.name}: ${lane.to} points" },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(Modifier.width(92.dp)) {
                    Text(
                        lane.name,
                        style = BaziloTheme.typography.label,
                        color = OnFelt,
                        maxLines = if (wrapNames) Int.MAX_VALUE else 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text("${lane.to}", style = BaziloTheme.typography.title.copy(fontWeight = FontWeight.ExtraBold), color = OnFelt)
                }
                BoxWithConstraints(Modifier.weight(1f).height(44.dp).clearAndSetSemantics {}) {
                    val token = 40.dp
                    val span = maxWidth - token
                    Canvas(Modifier.matchParentSize()) {
                        val y = size.height / 2
                        drawLine(Color.White.copy(alpha = 0.25f), Offset(0f, y), Offset(size.width, y), strokeWidth = 14.dp.toPx(), cap = StrokeCap.Round)
                        var x = 10.dp.toPx()
                        while (x < size.width - 10.dp.toPx()) {
                            drawLine(Color.White.copy(alpha = 0.55f), Offset(x, y), Offset(x + 6.dp.toPx(), y), strokeWidth = 2.dp.toPx())
                            x += 14.dp.toPx()
                        }
                        drawFlag(Offset(size.width - 10.dp.toPx(), y))
                    }
                    fun pos(score: Int) = (score.coerceIn(0, goal).toFloat() / goal.coerceAtLeast(1))
                    val p = pos(lane.from) + (pos(lane.to) - pos(lane.from)) * t.value
                    Box(
                        Modifier.offset(x = span * p).size(token).align(Alignment.CenterStart).graphicsLayer {
                            val hop = if (lane.from != lane.to) sin(t.value.coerceIn(0f, 1f) * PI.toFloat()) else 0f
                            translationY = -hop * 10.dp.toPx()
                        },
                    ) {
                        SeatAvatar(lane.name, lane.colorIndex, token)
                        if (lane.leading) {
                            Canvas(Modifier.size(16.dp).align(Alignment.TopEnd).offset(4.dp, (-6).dp)) { drawStar(center, size.minDimension / 2, BaziloIllustration.lime) }
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawFlag(at: Offset) {
    val pole = 22.dp.toPx()
    drawLine(Color.White, Offset(at.x, at.y + pole / 2), Offset(at.x, at.y - pole / 2), strokeWidth = 2.dp.toPx())
    val cell = 4.dp.toPx()
    for (row in 0 until 3) {
        for (col in 0 until 3) {
            val c = if ((row + col) % 2 == 0) Color.White else Color.Black
            drawRect(c, Offset(at.x - cell * 3 + col * cell, at.y - pole / 2 + row * cell), androidx.compose.ui.geometry.Size(cell, cell))
        }
    }
}

/** A five-point star of outer radius [radius] at [center]. */
fun DrawScope.drawStar(center: Offset, radius: Float, color: Color, outline: Color? = null) {
    val path = Path()
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) radius else radius * 0.45f
        val a = -PI / 2 + i * PI / 5
        val p = Offset(center.x + (r * cos(a)).toFloat(), center.y + (r * sin(a)).toFloat())
        if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
    }
    path.close()
    drawPath(path, color)
    outline?.let { drawPath(path, it, style = Stroke(radius * 0.12f)) }
}

/** [count] stars of [size] in a row, the first [filled] gold; speaks "[filled] stars". */
@Composable
fun StarRow(filled: Int, count: Int = 3, size: Dp = 18.dp, empty: Color = Color.Black.copy(alpha = 0.15f)) {
    Row(
        Modifier.semantics { contentDescription = if (filled == 1) "1 star" else "$filled stars" },
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        repeat(count) { i ->
            Canvas(Modifier.size(size)) { drawStar(center, this.size.minDimension / 2, if (i < filled) Color(0xFFFFC23D) else empty, if (i < filled) Color(0xFFB7791F) else null) }
        }
    }
}

/**
 * A burst of gold stars for [key] that bursts out from [from] and flies to [to] (both in this box's coordinates),
 * about 1.2 s. Nothing with reduced motion.
 */
@Composable
fun StarFlight(key: Any, from: Offset, to: Offset, modifier: Modifier, count: Int = 9) {
    if (reducedMotion()) return
    val t = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { t.animateTo(1f, tween(1250, easing = LinearEasing)) }
    Canvas(modifier) {
        val p = t.value
        if (p >= 1f) return@Canvas
        val burst = (p / 0.3f).coerceAtMost(1f)
        val fly = ((p - 0.3f) / 0.7f).coerceIn(0f, 1f)
        val ease = fly * fly * (3 - 2 * fly)
        repeat(count) { i ->
            val a = 2 * PI * i / count
            val spread = size.minDimension * 0.22f * burst
            val start = Offset(from.x + (cos(a) * spread).toFloat(), from.y + (sin(a) * spread).toFloat())
            val lag = (ease - i * 0.03f).coerceIn(0f, 1f)
            val pos = Offset(start.x + (to.x - start.x) * lag, start.y + (to.y - start.y) * lag)
            val r = 14.dp.toPx() * (1f - 0.5f * lag)
            drawStar(pos, r, Color(0xFFFFC23D).copy(alpha = 1f - 0.4f * lag), Color(0xFFB7791F))
        }
    }
}

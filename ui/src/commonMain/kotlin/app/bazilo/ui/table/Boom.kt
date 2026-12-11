package app.bazilo.ui.table

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.bazilo.ui.theme.BaziloShapes
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** The unit direction of seat [i] of [count] around a table, clockwise from the top (as [AroundTheTable] places them). */
fun seatDirection(i: Int, count: Int): Offset {
    val a = -PI / 2 + 2 * PI * i / count
    return Offset(cos(a).toFloat(), sin(a).toFloat())
}

/**
 * [count] seats spaced evenly on an oval around the edge, clockwise from the top, with [center] in the middle
 * (given the room inside the ring). Seats are composed in order, so screen readers go round the table.
 */
@Composable
fun AroundTheTable(count: Int, modifier: Modifier = Modifier, center: @Composable BoxScope.() -> Unit, seat: @Composable (Int) -> Unit) {
    Layout(
        content = {
            Box(contentAlignment = Alignment.Center, content = center)
            repeat(count) { seat(it) }
        },
        modifier = modifier,
    ) { measurables, constraints ->
        val w = constraints.maxWidth
        val h = constraints.maxHeight
        val seats = measurables.drop(1).map { it.measure(Constraints(maxWidth = w / 3, maxHeight = h / 3)) }
        val sw = seats.maxOfOrNull { it.width } ?: 0
        val sh = seats.maxOfOrNull { it.height } ?: 0
        val inner = measurables[0].measure(Constraints.fixed((w - 2 * sw).coerceAtLeast(0), (h - 2 * sh).coerceAtLeast(0)))
        layout(w, h) {
            inner.place(sw, sh)
            seats.forEachIndexed { i, p ->
                val d = seatDirection(i, count)
                val x = w / 2f + d.x * (w - sw) / 2f - p.width / 2f
                val y = h / 2f + d.y * (h - sh) / 2f - p.height / 2f
                p.place(x.roundToInt(), y.roundToInt())
            }
        }
    }
}

/** A seat avatar that took [soot] hits: smudges and a puff of hair-smoke, darker with each one. Decorative. */
@Composable
fun SootyAvatar(name: String, colorIndex: Int, size: Dp, soot: Int) {
    Box {
        SeatAvatar(name, colorIndex, size)
        if (soot > 0) {
            Canvas(Modifier.matchParentSize().clip(BaziloShapes.avatar(size)).clearAndSetSemantics {}) {
                val r = Random(name.hashCode())
                val smudge = Color(0xFF2B2230)
                val n = min(soot, 4)
                // Soft soot: a dark wash rising from the chin, plus a smear or two per hit.
                drawRect(Brush.verticalGradient(0.35f to Color.Transparent, 1f to smudge.copy(alpha = 0.35f + 0.1f * n)))
                repeat(1 + n) {
                    val c = Offset(this.size.width * (0.2f + r.nextFloat() * 0.6f), this.size.height * (0.45f + r.nextFloat() * 0.4f))
                    val rad = this.size.minDimension * (0.2f + r.nextFloat() * 0.1f)
                    drawCircle(Brush.radialGradient(listOf(smudge.copy(alpha = 0.55f), Color.Transparent), c, rad), rad, c)
                }
                // Cartoon frazzle on top: dark zig-zag hair.
                val zig = Path().apply {
                    moveTo(0f, this@Canvas.size.height * 0.18f)
                    val steps = 7
                    for (k in 1..steps) {
                        val x = this@Canvas.size.width * k / steps
                        lineTo(x, if (k % 2 == 1) 0f else this@Canvas.size.height * 0.18f)
                    }
                    lineTo(this@Canvas.size.width, 0f)
                    lineTo(0f, 0f)
                    close()
                }
                drawPath(zig, smudge.copy(alpha = 0.85f))
            }
        }
    }
}

private val BurstYellow = Color(0xFFFFD23F)
private val BurstOrange = Color(0xFFFF7A1A)
private val BurstRed = Color(0xFFE8403A)
private val Smoke = Color(0xFF8E8796)

/** Spiky cartoon star of [points] points, radius [r] (inner [inner]·r) around [c]. */
fun DrawScope.spikyStar(c: Offset, r: Float, inner: Float, points: Int, color: Color, wobble: Long = 1) {
    val rnd = Random(wobble)
    val path = Path()
    for (k in 0 until points * 2) {
        val a = -PI / 2 + PI * k / points
        val rr = if (k % 2 == 0) r * (0.88f + rnd.nextFloat() * 0.12f) else r * inner
        val p = Offset(c.x + cos(a).toFloat() * rr, c.y + sin(a).toFloat() * rr)
        if (k == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
    }
    path.close()
    drawPath(path, color)
}

/**
 * A cartoon "BOOM!" for one event ([key]): a spiky burst that pops and wobbles, puffs of smoke drifting out and
 * confetti. Reduced motion: the burst simply shows, still. [after] is drawn on top once it has settled (e.g. who got it).
 */
@Composable
fun BoomBurst(key: Any, modifier: Modifier = Modifier, word: String = "BOOM!", after: @Composable BoxScope.() -> Unit = {}) {
    val reduced = reducedMotion()
    val t = remember(key) { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(key) { if (!reduced) t.animateTo(1f, tween(1400, easing = LinearEasing)) }
    val puffs = remember(key) {
        val r = Random(key.hashCode())
        List(12) { Triple(r.nextFloat() * 2 * PI.toFloat(), 0.7f + r.nextFloat() * 0.5f, 0.10f + r.nextFloat() * 0.08f) }
    }
    Box(modifier.clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val p = t.value
            val grow = if (p < 0.18f) FastOutSlowInEasing.transform(p / 0.18f) * 1.12f else 1.12f - 0.12f * ((p - 0.18f) / 0.82f).coerceAtMost(0.3f) / 0.3f
            val r = size.minDimension * 0.46f * grow
            // Smoke puffs drift out and fade (they stay soft and grey with reduced motion).
            for ((a, dist, rad) in puffs) {
                val d = size.minDimension * 0.42f * dist * (0.7f + 0.3f * p)
                val c = Offset(center.x + cos(a) * d, center.y + sin(a) * d * 0.8f)
                drawCircle(Smoke.copy(alpha = 0.55f * (1 - p * 0.5f)), size.minDimension * rad * (0.8f + 0.4f * p), c)
            }
            val wob = if (reduced) 1L else (p * 6).toLong() + 1
            spikyStar(center, r, 0.62f, 13, BurstRed, wob)
            spikyStar(center, r * 0.82f, 0.64f, 11, BurstOrange, wob + 7)
            spikyStar(center, r * 0.6f, 0.7f, 9, BurstYellow, wob + 13)
            drawCircle(Color.White.copy(alpha = 0.35f), r * 0.28f, center)
        }
        val p = t.value
        val s = if (p < 0.12f) 0.4f + 0.9f * (p / 0.12f) else 1.3f - 0.3f * ((p - 0.12f) / 0.3f).coerceAtMost(1f)
        Text(
            word,
            Modifier.graphicsLayer {
                scaleX = s
                scaleY = s
                rotationZ = -8f
            },
            style = TextStyle(fontSize = 52.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center),
            color = Color(0xFF3A1020),
        )
        if (p >= 1f) after()
        Confetti(key, Modifier.matchParentSize())
    }
}

/** A one-off screen shake for [key]: a few hard jolts that die out. Nothing with reduced motion. */
@Composable
fun Modifier.shake(key: Any?, strength: Dp = 14.dp, durationMs: Int = 600): Modifier {
    if (key == null || reducedMotion()) return this
    val t = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { t.animateTo(1f, tween(durationMs, easing = LinearEasing)) }
    return graphicsLayer {
        val p = t.value
        val k = (1 - p) * strength.toPx()
        translationX = sin(p * 9 * PI.toFloat() * 2) * k
        translationY = cos(p * 7 * PI.toFloat() * 2) * k * 0.6f
        rotationZ = sin(p * 5 * PI.toFloat() * 2) * (1 - p) * 2f
    }
}

/** A white-hot flash that fades to orange and away, over the whole [modifier] area. Nothing with reduced motion. */
@Composable
fun Flash(key: Any, modifier: Modifier) {
    if (reducedMotion()) return
    val t = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { t.animateTo(1f, tween(500, easing = LinearEasing)) }
    Canvas(modifier.clearAndSetSemantics {}) {
        val p = t.value
        if (p >= 1f) return@Canvas
        val c = if (p < 0.3f) Color.White else BurstOrange
        drawRect(c.copy(alpha = (1 - p) * 0.85f))
    }
}

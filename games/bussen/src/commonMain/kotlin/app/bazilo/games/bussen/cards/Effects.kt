package app.bazilo.games.bussen.cards

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.bazilo.ui.theme.BaziloIllustration
import app.bazilo.ui.theme.BaziloTheme
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Right: a green glow. Wrong: a red glow and a short shake. Shown for one event ([key]) after [delayMs]
 * (so a dealt card lands first). Reduced motion: the glow appears at once and nothing moves.
 */
@Composable
fun Modifier.verdict(correct: Boolean?, key: Any?, corner: Dp, delayMs: Long = 0): Modifier {
    if (correct == null) return this
    val reduced = reducedMotion()
    val glow = remember(key) { Animatable(if (reduced) 1f else 0f) }
    val shake = remember(key) { Animatable(1f) }
    LaunchedEffect(key) {
        if (reduced) return@LaunchedEffect
        delay(delayMs)
        glow.animateTo(1f, tween(180))
        if (!correct) {
            shake.snapTo(0f)
            shake.animateTo(1f, tween(420, easing = LinearEasing))
        }
    }
    val color = if (correct) BaziloTheme.colors.success.foreground else BaziloTheme.colors.error.foreground
    return graphicsLayer {
        val t = shake.value
        translationX = sin(t * PI.toFloat() * 6) * (1 - t) * 10.dp.toPx()
    }.drawBehind {
        val a = glow.value
        if (a == 0f) return@drawBehind
        for (i in 1..3) {
            val grow = i * 3.dp.toPx()
            drawRoundRect(
                color.copy(alpha = a * listOf(0.95f, 0.45f, 0.2f)[i - 1]),
                topLeft = Offset(-grow, -grow),
                size = Size(size.width + 2 * grow, size.height + 2 * grow),
                cornerRadius = CornerRadius(corner.toPx() + grow),
                style = Stroke(3.dp.toPx()),
            )
        }
    }
}

/** A ✓ or ✗ in a circle, so colour is never the only signal. */
@Composable
fun VerdictBadge(correct: Boolean, modifier: Modifier, size: Dp = 22.dp) {
    val colors = BaziloTheme.colors
    val fill = if (correct) colors.success.foreground else colors.error.foreground
    val mark = if (colors.dark) colors.background else Color.White
    Canvas(modifier.semantics { contentDescription = if (correct) "Right" else "Wrong" }.size(size)) {
        drawCircle(mark, this.size.minDimension / 2)
        drawCircle(fill, this.size.minDimension / 2 - 1.5.dp.toPx())
        val w = this.size.width
        val stroke = Stroke(w * 0.13f, cap = StrokeCap.Round)
        if (correct) {
            val path = Path().apply {
                moveTo(w * 0.28f, w * 0.52f)
                lineTo(w * 0.44f, w * 0.68f)
                lineTo(w * 0.73f, w * 0.34f)
            }
            drawPath(path, mark, style = stroke)
        } else {
            drawLine(mark, Offset(w * 0.32f, w * 0.32f), Offset(w * 0.68f, w * 0.68f), stroke.width, StrokeCap.Round)
            drawLine(mark, Offset(w * 0.68f, w * 0.32f), Offset(w * 0.32f, w * 0.68f), stroke.width, StrokeCap.Round)
        }
    }
}

private class Piece(val x: Float, val vx: Float, val vy: Float, val spin: Float, val color: Color, val w: Float)

/** A short burst of paper confetti for [key] (about 1.8 s). Nothing with reduced motion. */
@Composable
fun Confetti(key: Any, modifier: Modifier) {
    if (reducedMotion()) return
    val progress = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { progress.animateTo(1f, tween(1800, easing = LinearEasing)) }
    val palette = listOf(BaziloIllustration.pink, BaziloIllustration.lime, BaziloIllustration.lavender, CardRed, Color(0xFFFFC94D), Color(0xFF4DB6E8))
    val pieces = remember(key) {
        val r = Random(key.hashCode())
        List(48) { Piece(0.3f + r.nextFloat() * 0.4f, r.nextFloat() * 1.4f - 0.7f, -(0.6f + r.nextFloat() * 0.7f), r.nextFloat() * 720f - 360f, palette[it % palette.size], 0.6f + r.nextFloat() * 0.6f) }
    }
    Canvas(modifier) {
        val t = progress.value
        if (t >= 1f) return@Canvas
        for (p in pieces) {
            val x = size.width * (p.x + p.vx * t * 0.6f)
            val y = size.height * (0.3f + p.vy * t * 0.8f + 1.1f * t * t)
            val alpha = 1f - t * t * t
            val w = 7.dp.toPx() * p.w
            rotate(p.spin * t, Offset(x, y)) {
                drawRect(p.color.copy(alpha = alpha), Offset(x - w / 2, y - w), Size(w, w * 1.8f))
            }
        }
    }
}

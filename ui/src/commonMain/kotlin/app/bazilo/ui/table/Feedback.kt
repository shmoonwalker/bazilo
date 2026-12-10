package app.bazilo.ui.table

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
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

private val FeltLight = Color(0xFF2E8A5E)
private val FeltDark = Color(0xFF15503A)
private val WoodLight = Color(0xFF8C5A34)
private val WoodDark = Color(0xFF4A2B17)

// The dark variant: a deeper felt and rim for screens that sit on the dark theme's background.
private val NightFeltLight = Color(0xFF1F6B49)
private val NightFeltDark = Color(0xFF0B3123)
private val NightWoodLight = Color(0xFF6A4227)
private val NightWoodDark = Color(0xFF2E1A0D)

/** Text and lines on the felt: white in both themes (the felt is dark in both). */
val OnFelt = Color.White
val OnFeltMuted = Color.White.copy(alpha = 0.72f)

/**
 * The card table: a wooden rim around green felt with a soft radial vignette, drawn in code. The felt is dark
 * enough for [OnFelt] text in both themes; [dark] picks a deeper variant.
 */
@Composable
fun Modifier.felt(corner: Dp = 28.dp, dark: Boolean = false): Modifier {
    val rim = 6.dp
    val felt = if (dark) listOf(NightFeltLight, NightFeltDark) else listOf(FeltLight, FeltDark)
    val wood = if (dark) listOf(NightWoodLight, NightWoodDark) else listOf(WoodLight, WoodDark)
    return shadow(8.dp, RoundedCornerShape(corner))
        .clip(RoundedCornerShape(corner))
        .background(Brush.verticalGradient(wood))
        .padding(rim)
        .clip(RoundedCornerShape(corner - rim))
        .drawBehind {
            val radius = size.maxDimension * 0.75f
            drawRect(Brush.radialGradient(felt, center, radius))
            drawRect(Brush.radialGradient(0.55f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.35f), center = center, radius = radius))
        }
}

/**
 * The whole-screen reaction to a guess ([key] = its revision): right is a green burst, confetti and a big ✓ that
 * pops and scales out; wrong is a short red flash and a big ✗. Nothing with reduced motion (the badges still show).
 */
@Composable
fun GuessBurst(correct: Boolean, key: Any, modifier: Modifier) {
    if (reducedMotion()) return
    val t = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { t.animateTo(1f, tween(900, easing = LinearEasing)) }
    val colors = BaziloTheme.colors
    val tone = if (correct) colors.success.foreground else colors.error.foreground
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val p = t.value
            if (p >= 1f) return@Canvas
            if (correct) {
                drawCircle(tone.copy(alpha = 0.35f * (1 - p)), size.minDimension * (0.1f + 0.7f * p), center, style = Stroke(24.dp.toPx() * (1 - p)))
            } else {
                drawRect(tone.copy(alpha = 0.28f * (1 - p) * (1 - p)))
            }
        }
        if (correct) Confetti(key, Modifier.matchParentSize())
        val p = t.value
        if (p < 1f) {
            val scale = if (p < 0.25f) 0.3f + 0.9f * (p / 0.25f) else 1.2f + 0.4f * (p - 0.25f)
            VerdictBadge(
                correct,
                Modifier.clearAndSetSemantics {}.graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    alpha = if (p < 0.6f) 1f else (1 - p) / 0.4f
                },
                96.dp,
            )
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

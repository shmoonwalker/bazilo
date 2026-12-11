package app.bazilo.games.timebomb

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.bazilo.ui.table.CardInk
import app.bazilo.ui.table.spikyStar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

internal val BombInk = Color(0xFF1E1928)
private val BombMid = Color(0xFF4A4060)
private val Fuse = Color(0xFFD9A86C)
private val SparkYellow = Color(0xFFFFE066)
private val SparkOrange = Color(0xFFFF8A1F)
internal val Hot = Color(0xFFE8403A)
private val Sweat = Color(0xFF8FD3FF)

/**
 * The cartoon bomb, drawn in code: a round body with a shine, a cap, a curly fuse and (when [lit]) a spark that
 * flickers with [flicker]. Its eyes look toward [look] (a unit-ish direction) and widen with [heat]; at high
 * heat it sweats. Unlit it is asleep. Decorative: the screen says who holds it.
 */
@Composable
internal fun Bomb(modifier: Modifier, lit: Boolean, heat: Float = 0f, flicker: Int = 0, look: Offset = Offset.Zero) {
    Canvas(modifier.clearAndSetSemantics {}) { drawBomb(lit, heat, flicker, look) }
}

internal fun DrawScope.drawBomb(lit: Boolean, heat: Float, flicker: Int, look: Offset) {
    val s = size.minDimension
    val c = Offset(size.width / 2f - s * 0.04f, size.height / 2f + s * 0.1f)
    val r = s * 0.34f
    // Shadow, body, shine.
    drawOval(Color.Black.copy(alpha = 0.25f), Offset(c.x - r * 0.9f, c.y + r * 0.82f), Size(r * 1.8f, r * 0.34f))
    drawCircle(Brush.radialGradient(listOf(BombMid, BombInk), Offset(c.x - r * 0.35f, c.y - r * 0.4f), r * 1.4f), r, c)
    if (lit && heat > 0f) {
        drawCircle(Brush.radialGradient(listOf(Hot.copy(alpha = 0.75f * heat.coerceAtMost(1f)), Color.Transparent), Offset(c.x, c.y + r * 0.3f), r * 1.1f), r, c)
    }
    drawOval(Color.White.copy(alpha = 0.28f), Offset(c.x - r * 0.62f, c.y - r * 0.7f), Size(r * 0.5f, r * 0.32f))
    // Cap on the upper right.
    val capAt = Offset(c.x + r * 0.58f, c.y - r * 0.74f)
    rotate(38f, capAt) {
        drawRoundRect(Color(0xFF6B6380), Offset(capAt.x - r * 0.22f, capAt.y - r * 0.2f), Size(r * 0.44f, r * 0.32f), CornerRadius(r * 0.08f))
    }
    // Curly fuse up and to the right.
    val start = Offset(capAt.x + r * 0.12f, capAt.y - r * 0.18f)
    val end = Offset(c.x + r * 1.18f, c.y - r * 1.42f)
    val fuse = Path().apply {
        moveTo(start.x, start.y)
        cubicTo(start.x + r * 0.05f, start.y - r * 0.45f, end.x - r * 0.55f, end.y + r * 0.05f, end.x, end.y)
    }
    drawPath(fuse, Fuse, style = Stroke(s * 0.032f, cap = StrokeCap.Round))
    drawPath(fuse, Color.Black.copy(alpha = 0.18f), style = Stroke(s * 0.012f, cap = StrokeCap.Round))
    if (lit) {
        val rnd = Random(flicker)
        spikyStar(end, s * (0.085f + rnd.nextFloat() * 0.025f), 0.42f, 8, SparkOrange, flicker.toLong())
        spikyStar(end, s * 0.05f, 0.5f, 6, SparkYellow, flicker.toLong() + 3)
        drawCircle(Color.White, s * 0.016f, end)
        repeat(7) {
            val a = rnd.nextFloat() * 2 * PI.toFloat()
            val d = s * (0.09f + rnd.nextFloat() * 0.08f)
            drawCircle(if (it % 2 == 0) SparkYellow else SparkOrange, s * (0.006f + rnd.nextFloat() * 0.008f), Offset(end.x + cos(a) * d, end.y + sin(a) * d))
        }
    }
    // Face.
    val eyeR = r * (0.17f + 0.07f * heat.coerceIn(0f, 1f))
    val eyeY = c.y - r * 0.05f
    for (side in listOf(-1, 1)) {
        val e = Offset(c.x + side * r * 0.3f, eyeY)
        if (!lit) {
            drawArc(Color.White, 10f, 160f, false, Offset(e.x - eyeR, e.y - eyeR * 0.6f), Size(eyeR * 2, eyeR * 1.2f), style = Stroke(s * 0.014f, cap = StrokeCap.Round))
        } else {
            drawOval(Color.White, Offset(e.x - eyeR, e.y - eyeR * 1.15f), Size(eyeR * 2, eyeR * 2.3f))
            drawCircle(CardInk, eyeR * 0.5f, Offset(e.x + look.x * eyeR * 0.45f, e.y + look.y * eyeR * 0.55f))
        }
    }
    if (lit) {
        // A wobbly, worried mouth that opens up as the heat rises.
        val m = Path().apply {
            val y = c.y + r * 0.42f
            moveTo(c.x - r * 0.28f, y)
            val n = 6
            for (k in 1..n) lineTo(c.x - r * 0.28f + r * 0.56f * k / n, y + (if (k % 2 == 0) -1 else 1) * r * (0.04f + 0.05f * heat))
        }
        drawPath(m, Color.White, style = Stroke(s * 0.014f, cap = StrokeCap.Round))
        if (heat > 0.45f) {
            val d = Offset(c.x + r * 0.78f, c.y - r * 0.2f)
            val drop = Path().apply {
                moveTo(d.x, d.y - r * 0.22f)
                cubicTo(d.x + r * 0.16f, d.y, d.x + r * 0.1f, d.y + r * 0.12f, d.x, d.y + r * 0.12f)
                cubicTo(d.x - r * 0.1f, d.y + r * 0.12f, d.x - r * 0.16f, d.y, d.x, d.y - r * 0.22f)
            }
            drawPath(drop, Sweat)
        }
    } else {
        drawArc(Color.White, 20f, 140f, false, Offset(c.x - r * 0.12f, c.y + r * 0.3f), Size(r * 0.24f, r * 0.14f), style = Stroke(s * 0.012f, cap = StrokeCap.Round))
    }
}

/** A little bomb for marks and headers. */
@Composable
internal fun MiniBomb(size: Dp, lit: Boolean = true) = Bomb(Modifier.size(size), lit, heat = 0.3f, flicker = 1)

private val tileColors = mapOf(
    Kind.CATEGORY to Color(0xFF4DB6E8),
    Kind.LETTER to Color(0xFFFFC94D),
    Kind.RHYME to Color(0xFFE8ABC8),
    Kind.SOMETHING to Color(0xFFB9E37A),
)

/** The prompt card's picture: the letters or word to rhyme in big, or the kind's own picture. Null [prompt] is a "?". */
@Composable
internal fun PromptTile(prompt: Prompt?, size: Dp) {
    val bg = prompt?.let { tileColors.getValue(it.kind) } ?: Color(0xFFD8D2E6)
    Box(Modifier.size(size).clip(RoundedCornerShape(size * 0.22f)).background(bg).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
        val cue = prompt?.cue
        when {
            prompt == null -> Text("?", style = TextStyle(fontSize = (size.value * 0.6f).sp, fontWeight = FontWeight.Black), color = CardInk)

            cue != null -> {
                val big = (
                    size.value * if (cue.length <= 1) {
                        0.62f
                    } else if (cue.length <= 2) {
                        0.46f
                    } else if (cue.length <= 3) {
                        0.32f
                    } else {
                        0.25f
                    }
                    ).sp
                Text(cue, style = TextStyle(fontSize = big, fontWeight = FontWeight.Black), color = CardInk, maxLines = 1)
                if (prompt.kind == Kind.RHYME) {
                    Canvas(Modifier.align(Alignment.TopEnd).padding(5.dp).size(size * 0.26f)) { drawNote() }
                }
            }

            else -> Canvas(Modifier.size(size * 0.62f)) { if (prompt.kind == Kind.CATEGORY) drawStack() else drawSomething() }
        }
    }
}

/** Music note: a rhyme. */
private fun DrawScope.drawNote() {
    val w = size.width
    drawCircle(CardInk, w * 0.2f, Offset(w * 0.3f, w * 0.78f))
    drawLine(CardInk, Offset(w * 0.48f, w * 0.78f), Offset(w * 0.48f, w * 0.1f), w * 0.1f)
    drawLine(CardInk, Offset(w * 0.48f, w * 0.12f), Offset(w * 0.85f, w * 0.3f), w * 0.12f, StrokeCap.Round)
}

/** Three things in a row on a shelf: a category. */
private fun DrawScope.drawStack() {
    val w = size.width
    val colors = listOf(Color(0xFFFFFCF6), Color(0xFFFFE066), Color(0xFFE8403A))
    drawCircle(colors[0], w * 0.16f, Offset(w * 0.2f, w * 0.58f))
    drawCircle(CardInk, w * 0.16f, Offset(w * 0.2f, w * 0.58f), style = Stroke(w * 0.04f))
    drawRoundRect(colors[1], Offset(w * 0.38f, w * 0.3f), Size(w * 0.26f, w * 0.44f), CornerRadius(w * 0.05f))
    drawRoundRect(CardInk, Offset(w * 0.38f, w * 0.3f), Size(w * 0.26f, w * 0.44f), CornerRadius(w * 0.05f), style = Stroke(w * 0.04f))
    val tri = Path().apply {
        moveTo(w * 0.84f, w * 0.38f)
        lineTo(w * 0.98f, w * 0.74f)
        lineTo(w * 0.7f, w * 0.74f)
        close()
    }
    drawPath(tri, colors[2])
    drawPath(tri, CardInk, style = Stroke(w * 0.04f))
    drawLine(CardInk, Offset(0f, w * 0.8f), Offset(w, w * 0.8f), w * 0.06f, StrokeCap.Round)
}

/** A magnifying glass: "something that…". */
private fun DrawScope.drawSomething() {
    val w = size.width
    drawCircle(Color(0xFFFFFCF6), w * 0.28f, Offset(w * 0.42f, w * 0.42f))
    drawCircle(CardInk, w * 0.28f, Offset(w * 0.42f, w * 0.42f), style = Stroke(w * 0.08f))
    drawLine(CardInk, Offset(w * 0.62f, w * 0.62f), Offset(w * 0.9f, w * 0.9f), w * 0.12f, StrokeCap.Round)
}

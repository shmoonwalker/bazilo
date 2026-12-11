package app.bazilo.games.outsider

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import app.bazilo.ui.table.CardInk
import app.bazilo.ui.table.CardPaper
import app.bazilo.ui.theme.BaziloIllustration

// Pictures drawn in code, all decorative (the text or description next to them speaks). Original shapes.

private fun Modifier.decorative() = clearAndSetSemantics {}

/** A unit grid: draw in 0..1 coordinates of the square. */
private inline fun DrawScope.unit(block: DrawScope.(u: Float, p: (Float, Float) -> Offset) -> Unit) {
    val u = size.minDimension
    val ox = (size.width - u) / 2
    val oy = (size.height - u) / 2
    block(u) { x, y -> Offset(ox + x * u, oy + y * u) }
}

/** The theme as a picture: a house (Everyday), a tree (Outdoors), a paintbrush (Making). */
@Composable
fun ThemePicture(theme: Theme, modifier: Modifier, ink: Color = CardInk) = Canvas(modifier.decorative()) {
    unit { u, p ->
        val line = Stroke(u * 0.08f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (theme) {
            Theme.EVERYDAY -> {
                val house = Path().apply {
                    moveTo(p(0.15f, 0.5f).x, p(0.15f, 0.5f).y)
                    lineTo(p(0.5f, 0.17f).x, p(0.5f, 0.17f).y)
                    lineTo(p(0.85f, 0.5f).x, p(0.85f, 0.5f).y)
                }
                drawRoundRect(BaziloIllustration.pink, p(0.25f, 0.45f), Size(u * 0.5f, u * 0.4f), CornerRadius(u * 0.05f))
                drawPath(house, ink, style = line)
                drawRoundRect(ink, p(0.25f, 0.45f), Size(u * 0.5f, u * 0.4f), CornerRadius(u * 0.05f), style = line)
                drawRoundRect(ink, p(0.43f, 0.62f), Size(u * 0.14f, u * 0.23f), CornerRadius(u * 0.04f))
            }

            Theme.OUTDOORS -> {
                drawRoundRect(ink, p(0.45f, 0.55f), Size(u * 0.1f, u * 0.33f), CornerRadius(u * 0.04f))
                drawCircle(BaziloIllustration.lime.copy(green = 0.75f), u * 0.27f, p(0.5f, 0.4f))
                drawCircle(ink, u * 0.27f, p(0.5f, 0.4f), style = line)
                drawLine(ink, p(0.12f, 0.88f), p(0.88f, 0.88f), u * 0.08f, StrokeCap.Round)
            }

            Theme.MAKING -> {
                drawLine(BaziloIllustration.plum, p(0.72f, 0.18f), p(0.42f, 0.55f), u * 0.12f, StrokeCap.Round)
                drawLine(ink, p(0.42f, 0.55f), p(0.36f, 0.62f), u * 0.16f, StrokeCap.Butt)
                val tip = Path().apply {
                    moveTo(p(0.3f, 0.58f).x, p(0.3f, 0.58f).y)
                    quadraticTo(p(0.4f, 0.68f).x, p(0.4f, 0.68f).y, p(0.4f, 0.68f).x, p(0.4f, 0.68f).y)
                    quadraticTo(p(0.3f, 0.9f).x, p(0.3f, 0.9f).y, p(0.14f, 0.86f).x, p(0.14f, 0.86f).y)
                    quadraticTo(p(0.2f, 0.7f).x, p(0.2f, 0.7f).y, p(0.3f, 0.58f).x, p(0.3f, 0.58f).y)
                    close()
                }
                drawPath(tip, BaziloIllustration.pink)
                drawPath(tip, ink, style = line)
                drawCircle(BaziloIllustration.lavender, u * 0.07f, p(0.72f, 0.78f))
                drawCircle(BaziloIllustration.lime, u * 0.05f, p(0.84f, 0.62f))
            }
        }
    }
}

/** A playful party mask with a "?" above: the outsider. */
@Composable
fun MaskPicture(modifier: Modifier, mask: Color = BaziloIllustration.pink, ink: Color = BaziloIllustration.eyeInk) = Canvas(modifier.decorative()) {
    unit { u, p ->
        val shape = Path().apply {
            val a = p(0.06f, 0.5f)
            moveTo(a.x, a.y)
            cubicTo(p(0.08f, 0.28f).x, p(0.08f, 0.28f).y, p(0.32f, 0.3f).x, p(0.32f, 0.3f).y, p(0.5f, 0.4f).x, p(0.5f, 0.4f).y)
            cubicTo(p(0.68f, 0.3f).x, p(0.68f, 0.3f).y, p(0.92f, 0.28f).x, p(0.92f, 0.28f).y, p(0.94f, 0.5f).x, p(0.94f, 0.5f).y)
            cubicTo(p(0.95f, 0.72f).x, p(0.95f, 0.72f).y, p(0.66f, 0.8f).x, p(0.66f, 0.8f).y, p(0.5f, 0.64f).x, p(0.5f, 0.64f).y)
            cubicTo(p(0.34f, 0.8f).x, p(0.34f, 0.8f).y, p(0.05f, 0.72f).x, p(0.05f, 0.72f).y, a.x, a.y)
            close()
        }
        drawPath(shape, mask)
        drawPath(shape, ink, style = Stroke(u * 0.035f, join = StrokeJoin.Round))
        // Eye holes.
        listOf(0.29f, 0.71f).forEach { x ->
            drawOval(ink, p(x - 0.11f, 0.45f), Size(u * 0.22f, u * 0.13f))
        }
        // Sparkles on the cheeks.
        drawCircle(BaziloIllustration.lime, u * 0.03f, p(0.2f, 0.66f))
        drawCircle(BaziloIllustration.lime, u * 0.03f, p(0.8f, 0.66f))
        // The "?" above.
        val q = Path().apply {
            moveTo(p(0.43f, 0.12f).x, p(0.43f, 0.12f).y)
            cubicTo(p(0.44f, 0.02f).x, p(0.44f, 0.02f).y, p(0.6f, 0.03f).x, p(0.6f, 0.03f).y, p(0.58f, 0.12f).x, p(0.58f, 0.12f).y)
            cubicTo(p(0.57f, 0.18f).x, p(0.57f, 0.18f).y, p(0.5f, 0.18f).x, p(0.5f, 0.18f).y, p(0.5f, 0.24f).x, p(0.5f, 0.24f).y)
        }
        drawPath(q, BaziloIllustration.lime, style = Stroke(u * 0.045f, cap = StrokeCap.Round))
        drawCircle(BaziloIllustration.lime, u * 0.028f, p(0.5f, 0.31f))
    }
}

/** A snare drum with two sticks, for the drum roll. */
@Composable
fun DrumPicture(modifier: Modifier, ink: Color = CardInk) = Canvas(modifier.decorative()) {
    unit { u, p ->
        val line = Stroke(u * 0.05f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(BaziloIllustration.lime, p(0.2f, 0.08f), p(0.46f, 0.4f), u * 0.05f, StrokeCap.Round)
        drawLine(BaziloIllustration.lime, p(0.8f, 0.08f), p(0.54f, 0.4f), u * 0.05f, StrokeCap.Round)
        drawRoundRect(BaziloIllustration.pink, p(0.14f, 0.46f), Size(u * 0.72f, u * 0.36f), CornerRadius(u * 0.06f))
        // Zigzag lacing.
        val zig = Path().apply {
            moveTo(p(0.16f, 0.5f).x, p(0.16f, 0.5f).y)
            for (i in 1..6) {
                val x = 0.16f + i * 0.113f
                val y = if (i % 2 == 1) 0.78f else 0.5f
                lineTo(p(x, y).x, p(x, y).y)
            }
        }
        drawPath(zig, ink, style = Stroke(u * 0.03f, join = StrokeJoin.Round))
        drawRoundRect(ink, p(0.14f, 0.46f), Size(u * 0.72f, u * 0.36f), CornerRadius(u * 0.06f), style = line)
        drawOval(CardPaper, p(0.14f, 0.38f), Size(u * 0.72f, u * 0.16f))
        drawOval(ink, p(0.14f, 0.38f), Size(u * 0.72f, u * 0.16f), style = line)
    }
}

/** A ballot box with a folded paper going in. */
@Composable
fun BallotPicture(modifier: Modifier, ink: Color = CardInk) = Canvas(modifier.decorative()) {
    unit { u, p ->
        val line = Stroke(u * 0.05f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(CardPaper, p(0.36f, 0.1f), Size(u * 0.28f, u * 0.34f), CornerRadius(u * 0.03f))
        drawRoundRect(ink, p(0.36f, 0.1f), Size(u * 0.28f, u * 0.34f), CornerRadius(u * 0.03f), style = line)
        drawLine(ink, p(0.43f, 0.2f), p(0.57f, 0.2f), u * 0.03f, StrokeCap.Round)
        drawRoundRect(BaziloIllustration.lavender, p(0.14f, 0.38f), Size(u * 0.72f, u * 0.5f), CornerRadius(u * 0.06f))
        drawRoundRect(ink, p(0.14f, 0.38f), Size(u * 0.72f, u * 0.5f), CornerRadius(u * 0.06f), style = line)
        drawLine(ink, p(0.3f, 0.38f), p(0.7f, 0.38f), u * 0.09f, StrokeCap.Round)
        drawCircle(BaziloIllustration.plum, u * 0.08f, p(0.5f, 0.64f))
    }
}

/** A hand with a finger pressing down, for "hold to peek". */
@Composable
fun HoldPicture(modifier: Modifier, ink: Color) = Canvas(modifier.decorative()) {
    unit { u, p ->
        drawCircle(ink.copy(alpha = 0.25f), u * 0.24f, p(0.5f, 0.3f))
        drawCircle(ink.copy(alpha = 0.5f), u * 0.14f, p(0.5f, 0.3f))
        drawLine(ink, p(0.5f, 0.32f), p(0.5f, 0.72f), u * 0.16f, StrokeCap.Round)
        drawRoundRect(ink, p(0.32f, 0.56f), Size(u * 0.42f, u * 0.38f), CornerRadius(u * 0.14f))
    }
}

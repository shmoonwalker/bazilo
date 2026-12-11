package app.bazilo.games.pantomime

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

/** Each category's own colour, behind its picture. */
internal val Category.tint: Color
    get() = when (this) {
        Category.ACTION -> Color(0xFFFF8A65)
        Category.OBJECT -> Color(0xFF9FA8F5)
        Category.ANIMAL -> Color(0xFF8BD17C)
        Category.JOB -> Color(0xFF5EC4E8)
        Category.STORY -> Color(0xFFFFC94D)
        Category.SAYING -> Color(0xFFE59AD0)
    }

private val Ink = Color(0xFF2A1E33)

/** The category's picture in a coloured disc, drawn in code. Decorative: the caller speaks the category. */
@Composable
internal fun CategoryIcon(category: Category, modifier: Modifier) = Canvas(modifier) {
    val r = size.minDimension / 2
    drawCircle(category.tint, r)
    drawCircle(Color.White.copy(alpha = 0.9f), r, style = Stroke(r * 0.08f))
    val u = r / 10 // a 20 x 20 grid around the centre
    fun p(x: Float, y: Float) = Offset(center.x + x * u, center.y + y * u)
    val line = Stroke(u * 1.3f, cap = StrokeCap.Round)
    when (category) {
        Category.ACTION -> runner(::p, u)

        Category.OBJECT -> {
            // A gift box.
            drawRect(Ink, p(-5f, -2f), Size(10 * u, 8 * u), style = line)
            drawRect(Ink, p(-6f, -4.5f), Size(12 * u, 2.5f * u))
            drawLine(Ink, p(0f, -4.5f), p(0f, 6f), u * 1.3f)
            drawCircle(Ink, u * 1.4f, p(-1.6f, -6f), style = Stroke(u))
            drawCircle(Ink, u * 1.4f, p(1.6f, -6f), style = Stroke(u))
        }

        Category.ANIMAL -> {
            // A paw print.
            drawOval(Ink, p(-3.5f, -0.5f), Size(7 * u, 6 * u))
            listOf(-5f to -3f, -2f to -6f, 2f to -6f, 5f to -3f).forEach { (x, y) -> drawCircle(Ink, u * 1.6f, p(x, y)) }
        }

        Category.JOB -> {
            // A briefcase.
            drawRoundRect(Ink, p(-6f, -3f), Size(12 * u, 9 * u), CornerRadius(u * 1.5f))
            drawRoundRect(Ink, p(-2.5f, -6f), Size(5 * u, 3.5f * u), CornerRadius(u), style = Stroke(u * 1.2f))
            drawLine(category.tint, p(-6f, 0.5f), p(6f, 0.5f), u)
        }

        Category.STORY -> {
            // A clapperboard.
            drawRect(Ink, p(-6f, -1f), Size(12 * u, 7 * u))
            val top = Path().apply {
                moveTo(p(-6f, -2.5f).x, p(-6f, -2.5f).y)
                lineTo(p(6f, -5.5f).x, p(6f, -5.5f).y)
                lineTo(p(6.4f, -3.6f).x, p(6.4f, -3.6f).y)
                lineTo(p(-5.6f, -0.6f).x, p(-5.6f, -0.6f).y)
                close()
            }
            drawPath(top, Ink)
            for (i in 0 until 3) drawLine(category.tint, p(-3.5f + i * 3.6f, -3.4f), p(-2.3f + i * 3.6f, -1.6f - 0.9f * i), u * 0.9f)
        }

        Category.SAYING -> {
            // A speech bubble with three dots.
            drawRoundRect(Ink, p(-7f, -5.5f), Size(14 * u, 9 * u), CornerRadius(u * 3f))
            val tail = Path().apply {
                moveTo(p(-3f, 3f).x, p(-3f, 3f).y)
                lineTo(p(-5f, 7f).x, p(-5f, 7f).y)
                lineTo(p(1f, 3f).x, p(1f, 3f).y)
                close()
            }
            drawPath(tail, Ink)
            for (i in -1..1) drawCircle(category.tint, u * 1.1f, p(i * 3.2f, -1f))
        }
    }
}

/** A stick figure mid-stride. */
private fun DrawScope.runner(p: (Float, Float) -> Offset, u: Float) {
    val w = u * 1.4f
    drawCircle(Ink, u * 1.7f, p(1.5f, -6f))
    drawLine(Ink, p(0.8f, -3.6f), p(-0.6f, 1.6f), w, StrokeCap.Round)
    drawLine(Ink, p(-0.6f, 1.6f), p(3.2f, 3.8f), w, StrokeCap.Round)
    drawLine(Ink, p(3.2f, 3.8f), p(2.4f, 7f), w, StrokeCap.Round)
    drawLine(Ink, p(-0.6f, 1.6f), p(-3.6f, 6.6f), w, StrokeCap.Round)
    drawLine(Ink, p(0.4f, -2.2f), p(4.4f, -0.6f), w, StrokeCap.Round)
    drawLine(Ink, p(0.4f, -2.2f), p(-3.6f, -3.6f), w, StrokeCap.Round)
}

/** Two hands miming, for the cover and the hand-off gate. */
@Composable
internal fun MimeMask(modifier: Modifier, face: Color = Color(0xFFFFF9F0), ink: Color = Ink) = Canvas(modifier) {
    val r = size.minDimension / 2
    drawCircle(face, r)
    drawCircle(ink, r, style = Stroke(r * 0.06f))
    // Closed eyes, a finger-on-lips "shh", the mime's tear-drop cheeks.
    val eye = Stroke(r * 0.07f, cap = StrokeCap.Round)
    drawArc(ink, 200f, 140f, false, Offset(center.x - r * 0.55f, center.y - r * 0.35f), Size(r * 0.4f, r * 0.3f), style = eye)
    drawArc(ink, 200f, 140f, false, Offset(center.x + r * 0.15f, center.y - r * 0.35f), Size(r * 0.4f, r * 0.3f), style = eye)
    drawOval(Color(0xFFE8536B), Offset(center.x - r * 0.25f, center.y + r * 0.3f), Size(r * 0.5f, r * 0.18f))
    drawRoundRect(ink, Offset(center.x - r * 0.06f, center.y + r * 0.05f), Size(r * 0.12f, r * 0.55f), CornerRadius(r * 0.06f))
    drawCircle(Color(0xFFF7A1B5), r * 0.1f, Offset(center.x - r * 0.55f, center.y + r * 0.2f))
    drawCircle(Color(0xFFF7A1B5), r * 0.1f, Offset(center.x + r * 0.55f, center.y + r * 0.2f))
}

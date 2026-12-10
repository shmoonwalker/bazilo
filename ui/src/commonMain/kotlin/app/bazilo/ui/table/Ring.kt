package app.bazilo.ui.table

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import app.bazilo.ui.theme.BaziloIllustration
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Seat [i] of [count] around a table, in degrees: the first at the top, then clockwise. */
fun seatAngle(i: Int, count: Int) = -90f + 360f * i / count

/** Where seat [i] of [count] sits from the ring's centre, [radius] out. */
fun seatOffset(i: Int, count: Int, radius: Dp): DpOffset {
    val a = seatAngle(i, count) * PI.toFloat() / 180f
    return DpOffset(radius * cos(a), radius * sin(a))
}

/**
 * [count] seats in a circle on a square, the first at the top and clockwise in seating order, with [center] in
 * the middle. [seat] draws seat i (about [seatSize] wide); [center] gets the ring's radius to aim things at seats
 * with [seatOffset].
 */
@Composable
fun SeatRing(
    count: Int,
    modifier: Modifier = Modifier,
    seatSize: Dp = 76.dp,
    center: @Composable BoxScope.(radius: Dp) -> Unit = {},
    seat: @Composable (Int) -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
        val radius = (minOf(maxWidth, maxHeight) - seatSize) / 2
        center(radius)
        repeat(count) { i ->
            val at = seatOffset(i, count, radius)
            Box(Modifier.offset(at.x, at.y)) { seat(i) }
        }
    }
}

/**
 * A fat arrow from the centre of a [SeatRing] to seat [toSeat] of [count]. It swings round (always forwards) when
 * the seat changes; reduced motion jumps. Decorative: the seat itself says whose turn it is.
 */
@Composable
fun TurnArrow(toSeat: Int, count: Int, length: Dp, modifier: Modifier = Modifier, color: Color = OnFelt) {
    val reduced = reducedMotion()
    val target = seatAngle(toSeat, count)
    val angle = remember { Animatable(target) }
    LaunchedEffect(toSeat, count) {
        // Turn forwards (clockwise) to the next seat, never back the long way.
        var goal = target
        while (goal < angle.value - 0.5f) goal += 360f
        if (reduced) angle.snapTo(goal) else angle.animateTo(goal, spring(dampingRatio = 0.55f, stiffness = 140f))
    }
    Canvas(modifier.size(length * 2).clearAndSetSemantics {}) {
        val l = length.toPx()
        rotate(angle.value, center) {
            val w = l * 0.16f
            val tip = Offset(center.x + l, center.y)
            drawLine(color.copy(alpha = 0.9f), center, Offset(tip.x - w * 1.6f, tip.y), strokeWidth = w, cap = StrokeCap.Round)
            val head = Path().apply {
                moveTo(tip.x, tip.y)
                lineTo(tip.x - w * 2.6f, tip.y - w * 1.6f)
                lineTo(tip.x - w * 2.6f, tip.y + w * 1.6f)
                close()
            }
            drawPath(head, color)
            drawCircle(color, w * 1.1f, center)
        }
    }
}

/**
 * A big countdown ring: the arc drains clockwise with [fraction] left (1..0) and [text] (e.g. "1:30") in the
 * middle. [urgent] turns it coral; numbers always show, so colour is never the only signal.
 */
@Composable
fun CountdownRing(fraction: Float, urgent: Boolean, size: Dp, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val arc = if (urgent) CardRed else BaziloIllustration.lime
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size).clearAndSetSemantics {}) {
            val stroke = this.size.minDimension * 0.09f
            val inset = stroke / 2
            val box = Size(this.size.width - stroke, this.size.height - stroke)
            drawCircle(Color.Black.copy(alpha = 0.25f), this.size.minDimension / 2 - inset)
            drawArc(Color.White.copy(alpha = 0.18f), 0f, 360f, false, Offset(inset, inset), box, style = Stroke(stroke))
            drawArc(arc, -90f, 360f * fraction.coerceIn(0f, 1f), false, Offset(inset, inset), box, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        content()
    }
}

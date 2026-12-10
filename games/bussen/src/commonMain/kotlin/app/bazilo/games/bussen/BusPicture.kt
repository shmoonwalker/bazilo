package app.bazilo.games.bussen

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.bazilo.games.bussen.cards.CardInk
import app.bazilo.games.bussen.cards.OnFeltMuted
import app.bazilo.games.bussen.cards.reducedMotion
import app.bazilo.ui.theme.BaziloIllustration
import kotlin.math.roundToInt

private val BusYellow = Color(0xFFFFC94D)
private val Glass = Color(0xFFBFE6F7)
private val BusW = 96.dp
private val BusH = 56.dp

/**
 * A cartoon bus on a road to a flag, with [rider] in the first window. It drives one step forward per right card
 * ([steps] of [length]) and rolls back to the start on a wrong one. Reduced motion: it jumps.
 */
@Composable
internal fun BusRoad(steps: Int, length: Int, rider: @Composable () -> Unit, modifier: Modifier = Modifier) {
    val reduced = reducedMotion()
    val fraction by animateFloatAsState(
        steps.toFloat() / length,
        if (reduced) snap() else spring(dampingRatio = 0.55f, stiffness = 120f),
        label = "bus",
    )
    BoxWithConstraints(modifier.fillMaxWidth().height(BusH + 8.dp).clearAndSetSemantics { contentDescription = "The bus: $steps of $length" }) {
        val travel = maxWidth - BusW - 18.dp
        Canvas(Modifier.matchParentSize()) {
            val y = BusH.toPx() + 2.dp.toPx()
            drawLine(OnFeltMuted, Offset(0f, y), Offset(size.width, y), 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 8.dp.toPx())))
            // The flag at the end of the road.
            val pole = size.width - 8.dp.toPx()
            drawLine(Color.White, Offset(pole, y), Offset(pole, y - 40.dp.toPx()), 3.dp.toPx(), StrokeCap.Round)
            drawRect(BaziloIllustration.lime, Offset(pole - 18.dp.toPx(), y - 40.dp.toPx()), Size(18.dp.toPx(), 12.dp.toPx()))
        }
        Box(Modifier.offset { IntOffset((travel.toPx() * fraction).roundToInt(), 0) }.size(BusW, BusH)) {
            Canvas(Modifier.matchParentSize()) { drawBus(wheelTurn = fraction * length * 180f) }
            Box(Modifier.offset(11.dp, 9.dp)) { rider() }
        }
    }
}

private fun DrawScope.drawBus(wheelTurn: Float) {
    fun d(v: Dp) = v.toPx()
    val outline = Stroke(d(2.5.dp))
    val body = Size(d(92.dp), d(40.dp))
    drawRoundRect(BusYellow, Offset(d(2.dp), d(4.dp)), body, CornerRadius(d(10.dp)))
    drawRoundRect(BaziloIllustration.pink, Offset(d(2.dp), d(31.dp)), Size(body.width, d(5.dp)))
    drawRoundRect(BaziloIllustration.plum, Offset(d(2.dp), d(4.dp)), body, CornerRadius(d(10.dp)), style = outline)
    for (x in listOf(8.dp, 34.dp, 58.dp)) {
        drawRoundRect(Glass, Offset(d(x), d(9.dp)), Size(d(22.dp), d(18.dp)), CornerRadius(d(4.dp)))
    }
    drawRoundRect(Glass, Offset(d(83.dp), d(9.dp)), Size(d(9.dp), d(18.dp)), CornerRadius(d(3.dp)))
    drawCircle(BaziloIllustration.lime, d(3.dp), Offset(d(90.dp), d(38.dp)))
    for (x in listOf(24.dp, 74.dp)) {
        val c = Offset(d(x), d(45.dp))
        drawCircle(CardInk, d(9.dp), c)
        drawCircle(Color(0xFFB9AFC0), d(4.dp), c)
        rotate(wheelTurn, c) { drawLine(CardInk, Offset(c.x - d(4.dp), c.y), Offset(c.x + d(4.dp), c.y), d(1.5.dp)) }
    }
}

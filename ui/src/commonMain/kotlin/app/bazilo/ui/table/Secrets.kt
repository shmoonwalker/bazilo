package app.bazilo.ui.table

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.bazilo.ui.theme.BaziloEasing

/**
 * Any card, [width] wide, that turns over in 3D: [faceUp] shows [face], otherwise [back] (the kit's [CardBack]).
 * Opening takes 300 ms, closing 180 ms (a secret should not linger); reduced motion is instant.
 * [description] is what a screen reader hears for the card as it is now.
 */
@Composable
fun FlipCard(
    faceUp: Boolean,
    width: Dp,
    description: String,
    modifier: Modifier = Modifier,
    back: @Composable () -> Unit = { CardBack(width) },
    face: @Composable () -> Unit,
) {
    val reduced = reducedMotion()
    val rotation = remember { Animatable(if (faceUp) 0f else 180f) }
    LaunchedEffect(faceUp) {
        val goal = if (faceUp) 0f else 180f
        if (reduced) rotation.snapTo(goal) else rotation.animateTo(goal, tween(if (faceUp) 300 else 180, easing = BaziloEasing.standard))
    }
    val density = LocalDensity.current
    Box(
        modifier
            .size(width, width * CARD_RATIO)
            .graphicsLayer {
                rotationY = rotation.value
                cameraDistance = 14f * density.density
            }
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.clearAndSetSemantics {}) {
            if (rotation.value > 90f) Box(Modifier.graphicsLayer { scaleX = -1f }) { back() } else face()
        }
    }
}

/**
 * Press and hold to peek: [onPeek] gets true on touch-down and false on release, so a secret closes when the
 * finger lifts. Screen readers, switches and tests get a plain tap action that toggles ([open] is the current
 * state), so holding is never the only way.
 */
@Composable
fun Modifier.holdToPeek(open: Boolean, onPeek: (Boolean) -> Unit): Modifier {
    val latest by rememberUpdatedState(onPeek)
    return semantics {
        role = Role.Button
        onClick(label = if (open) "Hide" else "Peek") {
            latest(!open)
            true
        }
    }.pointerInput(Unit) {
        detectTapGestures(
            onPress = {
                latest(true)
                tryAwaitRelease()
                latest(false)
            },
        )
    }
}

/**
 * A rubber stamp with a ✓ that slams down for [key]: big and tilted, then flat with a little bounce. Reduced
 * motion shows it at once. [label] is spoken (e.g. "Vote in").
 */
@Composable
fun StampMark(key: Any, label: String, modifier: Modifier = Modifier, size: Dp = 96.dp, color: Color = CardRed) {
    val reduced = reducedMotion()
    val t = remember(key) { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(key) { if (!reduced) t.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 500f)) }
    Canvas(
        modifier.size(size).semantics { contentDescription = label }.graphicsLayer {
            val p = t.value
            val s = 2.2f - 1.2f * p
            scaleX = s
            scaleY = s
            rotationZ = -14f + 4f * (1 - p)
            alpha = FastOutSlowInEasing.transform(p.coerceIn(0f, 1f))
        },
    ) {
        val r = this.size.minDimension / 2
        drawCircle(color, r - 3.dp.toPx(), style = Stroke(5.dp.toPx()))
        drawCircle(color, r - 11.dp.toPx(), style = Stroke(2.dp.toPx()))
        val w = this.size.width
        val tick = Path().apply {
            moveTo(w * 0.3f, w * 0.52f)
            lineTo(w * 0.45f, w * 0.67f)
            lineTo(w * 0.72f, w * 0.36f)
        }
        drawPath(tick, color, style = Stroke(w * 0.1f, cap = StrokeCap.Round))
        drawCircle(color.copy(alpha = 0.12f), r - 11.dp.toPx(), Offset(w / 2, w / 2))
    }
}

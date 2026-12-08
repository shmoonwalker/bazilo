package app.bazilo.ui.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import app.bazilo.ui.theme.BaziloBorder
import app.bazilo.ui.theme.BaziloEasing
import app.bazilo.ui.theme.BaziloTheme

@Composable
internal fun Modifier.baziloPressScale(interactionSource: InteractionSource): Modifier {
    val motion = BaziloTheme.motion
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) motion.pressScale else 1f,
        animationSpec = tween(
            durationMillis = motion.pressDuration,
            easing = BaziloEasing.standard,
        ),
        label = "press",
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
internal fun Modifier.baziloFocusRing(
    interactionSource: InteractionSource,
    shape: Shape,
): Modifier {
    val focused by interactionSource.collectIsFocusedAsState()
    val color = BaziloTheme.colors.focus
    val width = BaziloBorder.focus
    val gap = BaziloBorder.focusOffset
    return drawWithContent {
        drawContent()
        if (!focused) return@drawWithContent
        val stroke = width.toPx()
        val centerline = gap.toPx() + stroke / 2f
        val outline = shape.createOutline(
            size = androidx.compose.ui.geometry.Size(
                width = size.width + centerline * 2,
                height = size.height + centerline * 2,
            ),
            layoutDirection = layoutDirection,
            density = this,
        )
        translate(left = -centerline, top = -centerline) {
            drawOutline(outline, color = color, style = Stroke(width = stroke))
        }
    }
}

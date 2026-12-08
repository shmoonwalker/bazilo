package app.bazilo.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Spacing scale from design-tokens.json. No intermediate steps. */
object BaziloSpacing {
    val none = 0.dp
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 24.dp
    val xl = 32.dp
    val xxl = 40.dp
    val xxxl = 48.dp
}

object BaziloScreen {
    val paddingInline = 24.dp
    val compactPaddingInline = 16.dp
    val sectionGap = 24.dp
}

object BaziloBorder {
    val hairline = 1.dp
    val control = 1.dp
    val selected = 2.dp
    val focus = 3.dp
    val focusOffset = 3.dp
}

/**
 * Semantic depth. Compose shadow uses the token offset (`y`), not the CSS blur:
 * blur is not a native elevation value.
 */
object BaziloElevation {
    const val flatLevel = 0
    val flatY = 0.dp
    val flatBlur = 0.dp
    const val raisedLevel = 1
    val raisedY = 2.dp
    val raisedBlur = 8.dp
    const val overlayLevel = 3
    val overlayY = 8.dp
    val overlayBlur = 24.dp
}

object BaziloShapes {
    /** `radius.pill` is 999, a sentinel for fully rounded ends. */
    val pill: Shape = RoundedCornerShape(percent = 50)
    val small: Shape = RoundedCornerShape(8.dp)
    val input: Shape = RoundedCornerShape(16.dp)
    val card: Shape = RoundedCornerShape(24.dp)
    val gameCard: Shape = RoundedCornerShape(
        topStart = 24.dp,
        topEnd = 16.dp,
        bottomEnd = 24.dp,
        bottomStart = 16.dp,
    )
    val hero: Shape = RoundedCornerShape(
        topStart = 56.dp,
        topEnd = 24.dp,
        bottomEnd = 40.dp,
        bottomStart = 24.dp,
    )
    val navigation: Shape = RoundedCornerShape(24.dp)
    val navigationActive: Shape = RoundedCornerShape(16.dp)

    /** Avatar corners are specified at 40dp and scale with the avatar size. */
    fun avatar(size: Dp): Shape {
        val scale = size / BaziloComponents.avatarSize
        return RoundedCornerShape(
            topStart = 18.dp * scale,
            topEnd = 22.dp * scale,
            bottomEnd = 14.dp * scale,
            bottomStart = 22.dp * scale,
        )
    }
}

object BaziloComponents {
    val buttonMinHeight = 48.dp
    val buttonPaddingInline = 24.dp
    val iconButtonMinSize = 48.dp
    val iconSize = 24.dp
    const val iconStrokeUnits = 1.8f

    /**
     * Selected navigation uses a heavier stroke. Specified in brand-identity
     * iconography (2.5), not as a separate JSON token.
     */
    const val navigationSelectedStrokeUnits = 2.5f
    val inputMinHeight = 48.dp
    val inputPaddingInline = 16.dp
    val gameCardPadding = 16.dp
    val gameCardGap = 8.dp
    val categoryMinHeight = 72.dp
    val categoryPadding = 12.dp
    val avatarSize = 40.dp
    val avatarLargeSize = 48.dp
    val avatarRing = 2.dp
    val navigationItemMinHeight = 56.dp
    val navigationIconSize = 24.dp
    val navigationSurfaceRadius = 24.dp
    val navigationActiveRadius = 16.dp
    val minimumTouchTarget = 48.dp
    val feedbackPadding = 16.dp
    val feedbackGap = 8.dp
    val feedbackIconSize = 20.dp
    val feedbackRadius = 16.dp
    val switchTouchWidth = 56.dp
    val switchTouchHeight = 48.dp
    val switchTrackWidth = 44.dp
    val switchTrackHeight = 28.dp
    val switchThumb = 22.dp
}

object BaziloAccessibility {
    const val normalTextContrastMinimum = 4.5f
    const val essentialControlContrastMinimum = 3f
    const val textScaleTest = 2f
}

object BaziloEasing {
    val standard: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val enter: Easing = CubicBezierEasing(0f, 0f, 0.2f, 1f)
    val exit: Easing = CubicBezierEasing(0.4f, 0f, 1f, 1f)
}

data class BaziloMotion(
    val pressDuration: Int,
    val stateDuration: Int,
    val enterDuration: Int,
    val exitDuration: Int,
    val pressScale: Float,
    val maxTravel: Dp,
    val maxTiltDegrees: Float,
) {
    companion object {
        val Full = BaziloMotion(
            pressDuration = 120,
            stateDuration = 160,
            enterDuration = 220,
            exitDuration = 160,
            pressScale = 0.98f,
            maxTravel = 8.dp,
            maxTiltDegrees = 4f,
        )
        val Reduced = BaziloMotion(
            pressDuration = 0,
            stateDuration = 0,
            enterDuration = 0,
            exitDuration = 0,
            pressScale = 1f,
            maxTravel = 0.dp,
            maxTiltDegrees = 0f,
        )
    }
}

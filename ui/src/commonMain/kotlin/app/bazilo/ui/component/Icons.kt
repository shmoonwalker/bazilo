package app.bazilo.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.bazilo.ui.theme.BaziloComponents
import app.bazilo.ui.theme.BaziloTheme

enum class BaziloIcon {
    Home,
    Explore,
    Party,
    Library,
    Settings,
    Speaker,
    SpeakerOff,
    Check,
    Close,
    Warning,
    Error,
    Information,
}

/**
 * Original rounded line icon. 24-unit viewbox, round caps and joins.
 * Decorative icons pass a null [contentDescription] and are hidden from assistive tech.
 */
@Composable
fun BaziloIcon(
    icon: BaziloIcon,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = BaziloTheme.colors.text,
    size: androidx.compose.ui.unit.Dp = BaziloComponents.iconSize,
    strokeUnits: Float = BaziloComponents.iconStrokeUnits,
) {
    val description = if (contentDescription != null) {
        Modifier.semantics { this.contentDescription = contentDescription }
    } else {
        Modifier.clearAndSetSemantics {}
    }
    Canvas(modifier.size(size).then(description)) {
        drawBaziloIcon(icon, tint, strokeUnits)
    }
}

private fun DrawScope.drawBaziloIcon(icon: BaziloIcon, color: Color, strokeUnits: Float) {
    val unit = size.minDimension / 24f
    scale(unit, unit, pivot = Offset.Zero) {
        val stroke = Stroke(width = strokeUnits, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (icon) {
            BaziloIcon.Home -> {
                drawPath(path { moveTo(4f, 11f); lineTo(12f, 4f); lineTo(20f, 11f) }, color, style = stroke)
                drawPath(path { moveTo(7f, 10.5f); lineTo(7f, 20f); lineTo(17f, 20f); lineTo(17f, 10.5f) }, color, style = stroke)
            }

            BaziloIcon.Explore -> {
                drawCircle(color, radius = 5.5f, center = Offset(10.5f, 10.5f), style = stroke)
                drawPath(path { moveTo(15f, 15f); lineTo(20.5f, 20.5f) }, color, style = stroke)
            }

            BaziloIcon.Party -> {
                drawCircle(color, radius = 2.4f, center = Offset(8.5f, 8f), style = stroke)
                drawPath(
                    path {
                        moveTo(4f, 18.5f)
                        cubicTo(4f, 14.5f, 6f, 12.5f, 8.5f, 12.5f)
                        cubicTo(11f, 12.5f, 13f, 14.5f, 13f, 18.5f)
                    },
                    color,
                    style = stroke,
                )
                drawCircle(color, radius = 2.1f, center = Offset(16.5f, 9f), style = stroke)
                drawPath(
                    path {
                        moveTo(13.2f, 19.5f)
                        cubicTo(13.4f, 16f, 14.6f, 14.2f, 16.5f, 14.2f)
                        cubicTo(18.4f, 14.2f, 19.6f, 16f, 19.8f, 19.5f)
                    },
                    color,
                    style = stroke,
                )
            }

            BaziloIcon.Library -> {
                drawPath(
                    path {
                        moveTo(7f, 4f)
                        lineTo(17f, 4f)
                        lineTo(17f, 20f)
                        lineTo(12f, 16.5f)
                        lineTo(7f, 20f)
                        close()
                    },
                    color,
                    style = stroke,
                )
            }

            BaziloIcon.Settings -> {
                drawPath(path { moveTo(4f, 8f); lineTo(20f, 8f) }, color, style = stroke)
                drawCircle(color, radius = 2.2f, center = Offset(9f, 8f), style = stroke)
                drawPath(path { moveTo(4f, 16f); lineTo(20f, 16f) }, color, style = stroke)
                drawCircle(color, radius = 2.2f, center = Offset(15f, 16f), style = stroke)
            }

            BaziloIcon.Speaker -> {
                drawPath(
                    path {
                        moveTo(4f, 9f)
                        lineTo(8f, 9f)
                        lineTo(14f, 4.5f)
                        lineTo(14f, 19.5f)
                        lineTo(8f, 15f)
                        lineTo(4f, 15f)
                        close()
                    },
                    color,
                    style = stroke,
                )
                drawPath(path { moveTo(17f, 9.5f); cubicTo(19f, 10.8f, 19f, 13.2f, 17f, 14.5f) }, color, style = stroke)
                drawPath(path { moveTo(18.5f, 7f); cubicTo(22f, 9.2f, 22f, 14.8f, 18.5f, 17f) }, color, style = stroke)
            }

            BaziloIcon.SpeakerOff -> {
                drawPath(
                    path {
                        moveTo(4f, 9f)
                        lineTo(8f, 9f)
                        lineTo(14f, 4.5f)
                        lineTo(14f, 19.5f)
                        lineTo(8f, 15f)
                        lineTo(4f, 15f)
                        close()
                    },
                    color,
                    style = stroke,
                )
                drawPath(path { moveTo(17f, 8f); lineTo(22f, 16f) }, color, style = stroke)
                drawPath(path { moveTo(22f, 8f); lineTo(17f, 16f) }, color, style = stroke)
            }

            BaziloIcon.Check -> {
                drawPath(path { moveTo(5f, 12.5f); lineTo(10f, 17.5f); lineTo(19f, 7f) }, color, style = stroke)
            }

            BaziloIcon.Close -> {
                drawPath(path { moveTo(7f, 7f); lineTo(17f, 17f) }, color, style = stroke)
                drawPath(path { moveTo(17f, 7f); lineTo(7f, 17f) }, color, style = stroke)
            }

            BaziloIcon.Warning -> {
                drawPath(path { moveTo(12f, 3.5f); lineTo(21f, 20f); lineTo(3f, 20f); close() }, color, style = stroke)
                drawPath(path { moveTo(12f, 9f); lineTo(12f, 14f) }, color, style = stroke)
                drawCircle(color, radius = 0.9f, center = Offset(12f, 17f))
            }

            BaziloIcon.Error -> {
                drawCircle(color, radius = 8f, center = Offset(12f, 12f), style = stroke)
                drawPath(path { moveTo(9f, 9f); lineTo(15f, 15f) }, color, style = stroke)
                drawPath(path { moveTo(15f, 9f); lineTo(9f, 15f) }, color, style = stroke)
            }

            BaziloIcon.Information -> {
                drawCircle(color, radius = 8f, center = Offset(12f, 12f), style = stroke)
                drawCircle(color, radius = 0.9f, center = Offset(12f, 8f))
                drawPath(path { moveTo(12f, 11f); lineTo(12f, 16.5f) }, color, style = stroke)
            }
        }
    }
}

private fun path(block: Path.() -> Unit): Path = Path().apply(block)

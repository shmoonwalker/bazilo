package app.bazilo.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * `#RRGGBB` is opaque. `#RRGGBBAA` stores alpha in the last byte;
 * Compose expects alpha first, so it is moved before the color is built.
 */
internal fun tokenColor(hex: String): Color {
    val raw = hex.removePrefix("#")
    require(raw.length == 6 || raw.length == 8) { "Unsupported color token $hex" }
    val rgb = raw.substring(0, 6).toLong(16)
    val alpha = if (raw.length == 8) raw.substring(6, 8).toInt(16) else 255
    return Color(
        red = ((rgb shr 16) and 0xFF) / 255f,
        green = ((rgb shr 8) and 0xFF) / 255f,
        blue = (rgb and 0xFF) / 255f,
        alpha = alpha / 255f,
    )
}

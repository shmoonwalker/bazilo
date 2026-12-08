package app.bazilo.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

data class StatusColors(
    val foreground: Color,
    val container: Color,
    val onContainer: Color,
)

data class BaziloColors(
    val dark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceRaised: Color,
    val surfaceVariant: Color,
    val text: Color,
    val textMuted: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val accent: Color,
    val onAccent: Color,
    val outline: Color,
    val outlineSubtle: Color,
    val focus: Color,
    val scrim: Color,
    val disabledContainer: Color,
    val disabledContent: Color,
    val success: StatusColors,
    val warning: StatusColors,
    val error: StatusColors,
    val information: StatusColors,
    val pressedOverlay: Color,
    val shadowRaised: Color,
    val shadowOverlay: Color,
)

private fun status(foreground: String, container: String, onContainer: String) = StatusColors(
    foreground = tokenColor(foreground),
    container = tokenColor(container),
    onContainer = tokenColor(onContainer),
)

/** Light palette from design-tokens.json `color.light`. */
val BaziloLightColors = BaziloColors(
    dark = false,
    background = tokenColor("#F5EEF5"),
    surface = tokenColor("#FFFAFF"),
    surfaceRaised = tokenColor("#FFFFFF"),
    surfaceVariant = tokenColor("#EBE1EF"),
    text = tokenColor("#34233C"),
    textMuted = tokenColor("#746078"),
    primary = tokenColor("#92436E"),
    onPrimary = tokenColor("#FFFFFF"),
    primaryContainer = tokenColor("#F1D9E7"),
    onPrimaryContainer = tokenColor("#592A45"),
    secondary = tokenColor("#C2B4ED"),
    onSecondary = tokenColor("#34233C"),
    accent = tokenColor("#D3ECA2"),
    onAccent = tokenColor("#293426"),
    outline = tokenColor("#8D7395"),
    outlineSubtle = tokenColor("#A892AF"),
    focus = tokenColor("#75335B"),
    scrim = tokenColor("#21172999"),
    disabledContainer = tokenColor("#E3D8E5"),
    disabledContent = tokenColor("#78677D"),
    success = status("#216448", "#E4F2E8", "#1F5139"),
    warning = status("#805000", "#FFF1D2", "#684200"),
    error = status("#A32949", "#FBE5EC", "#85213C"),
    information = status("#295D91", "#E5EFFB", "#234F7B"),
    pressedOverlay = tokenColor("#34233C14"),
    shadowRaised = tokenColor("#34233C14"),
    shadowOverlay = tokenColor("#34233C29"),
)

/** Dark palette from design-tokens.json `color.dark`. Deep plum, not black. */
val BaziloDarkColors = BaziloColors(
    dark = true,
    background = tokenColor("#2C2031"),
    surface = tokenColor("#3B2B42"),
    surfaceRaised = tokenColor("#49364F"),
    surfaceVariant = tokenColor("#45314C"),
    text = tokenColor("#FFF2FF"),
    textMuted = tokenColor("#CEB6D2"),
    primary = tokenColor("#EFB1D1"),
    onPrimary = tokenColor("#322037"),
    primaryContainer = tokenColor("#57324B"),
    onPrimaryContainer = tokenColor("#F8D8E9"),
    secondary = tokenColor("#C2B4ED"),
    onSecondary = tokenColor("#34233C"),
    accent = tokenColor("#D3ECA2"),
    onAccent = tokenColor("#293426"),
    outline = tokenColor("#A68BAE"),
    outlineSubtle = tokenColor("#A68BAE"),
    focus = tokenColor("#F7C7E0"),
    scrim = tokenColor("#17121DAD"),
    disabledContainer = tokenColor("#4A394F"),
    disabledContent = tokenColor("#B19AB7"),
    success = status("#A7E8BA", "#203D31", "#C2F2CE"),
    warning = status("#F2D394", "#493A26", "#FFE3AF"),
    error = status("#FFB1C2", "#502B3A", "#FFD5DF"),
    information = status("#AFD1FF", "#273B53", "#D2E5FF"),
    pressedOverlay = tokenColor("#FFFFFF14"),
    shadowRaised = tokenColor("#17121D24"),
    shadowOverlay = tokenColor("#17121D52"),
)

/** Illustration colors are shared by both themes (`illustration` in the token file). */
object BaziloIllustration {
    val plum = tokenColor("#92436E")
    val lavender = tokenColor("#C2B4ED")
    val pink = tokenColor("#E8ABC8")
    val lime = tokenColor("#D3ECA2")
    val eyeWhite = tokenColor("#FFF9F0")
    val eyeInk = tokenColor("#34233C")
}

internal fun BaziloColors.toColorScheme(): ColorScheme {
    val inverseSurface = if (dark) BaziloLightColors.surface else BaziloDarkColors.surface
    val inverseOnSurface = if (dark) BaziloLightColors.text else BaziloDarkColors.text
    val inversePrimary = if (dark) BaziloLightColors.primary else BaziloDarkColors.primary
    return if (dark) {
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondary,
            onSecondaryContainer = onSecondary,
            tertiary = accent,
            onTertiary = onAccent,
            tertiaryContainer = accent,
            onTertiaryContainer = onAccent,
            background = background,
            onBackground = text,
            surface = surface,
            onSurface = text,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = textMuted,
            outline = outline,
            outlineVariant = outlineSubtle,
            error = error.foreground,
            onError = surfaceRaised,
            errorContainer = error.container,
            onErrorContainer = error.onContainer,
            scrim = scrim,
            inverseSurface = inverseSurface,
            inverseOnSurface = inverseOnSurface,
            inversePrimary = inversePrimary,
            surfaceTint = primary,
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondary,
            onSecondaryContainer = onSecondary,
            tertiary = accent,
            onTertiary = onAccent,
            tertiaryContainer = accent,
            onTertiaryContainer = onAccent,
            background = background,
            onBackground = text,
            surface = surface,
            onSurface = text,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = textMuted,
            outline = outline,
            outlineVariant = outlineSubtle,
            error = error.foreground,
            onError = surfaceRaised,
            errorContainer = error.container,
            onErrorContainer = error.onContainer,
            scrim = scrim,
            inverseSurface = inverseSurface,
            inverseOnSurface = inverseOnSurface,
            inversePrimary = inversePrimary,
            surfaceTint = primary,
        )
    }
}

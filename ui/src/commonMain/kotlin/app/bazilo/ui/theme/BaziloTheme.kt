package app.bazilo.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf

enum class BaziloThemeMode {
    Light,
    Dark,
    System,
}

private val LocalBaziloColors = staticCompositionLocalOf { BaziloLightColors }
private val LocalBaziloTypography = staticCompositionLocalOf<BaziloTypography> {
    error("BaziloTheme is not provided")
}
private val LocalBaziloMotion = staticCompositionLocalOf { BaziloMotion.Full }

object BaziloTheme {
    val colors: BaziloColors
        @Composable get() = LocalBaziloColors.current
    val typography: BaziloTypography
        @Composable get() = LocalBaziloTypography.current
    val motion: BaziloMotion
        @Composable get() = LocalBaziloMotion.current
    val spacing: BaziloSpacing
        get() = BaziloSpacing
}

/**
 * Light, dark, and system themes. Every color, type size, space, radius and
 * motion value is taken from design-tokens.json.
 *
 * [reducedMotion] overrides the platform preference when non-null, so the
 * gallery can preview reduced motion. Null follows the system setting.
 */
@Composable
fun BaziloTheme(
    mode: BaziloThemeMode = BaziloThemeMode.System,
    reducedMotion: Boolean? = null,
    content: @Composable () -> Unit,
) {
    val dark = when (mode) {
        BaziloThemeMode.Light -> false
        BaziloThemeMode.Dark -> true
        BaziloThemeMode.System -> isSystemInDarkTheme()
    }
    val colors = if (dark) BaziloDarkColors else BaziloLightColors
    val typography = baziloTypography()
    val motion = if (reducedMotion ?: rememberReducedMotion()) BaziloMotion.Reduced else BaziloMotion.Full
    BaziloSystemBars(darkTheme = dark)
    MaterialTheme(
        colorScheme = colors.toColorScheme(),
        typography = typography.toMaterialTypography(),
    ) {
        CompositionLocalProvider(
            LocalBaziloColors provides colors,
            LocalBaziloTypography provides typography,
            LocalBaziloMotion provides motion,
            content = content,
        )
    }
}

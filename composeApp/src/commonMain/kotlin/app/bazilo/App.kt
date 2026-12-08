package app.bazilo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.bazilo.navigation.AppShell
import app.bazilo.ui.gallery.DesignSystemGallery
import app.bazilo.ui.theme.BaziloTheme
import app.bazilo.ui.theme.BaziloThemeMode

/** Editorial featured order — empty until games are bundled. Unknown IDs are skipped. */
val FeaturedGameIds = emptyList<app.bazilo.core.GameId>()

@Composable
fun App(container: AppContainer) {
    var mode by remember { mutableStateOf(BaziloThemeMode.System) }
    var reducedMotionOverride by remember { mutableStateOf<Boolean?>(null) }
    BaziloTheme(mode = mode, reducedMotion = reducedMotionOverride) {
        AppShell(container) {
            // Settings placeholder hosts the design-system gallery until real settings exist.
            DesignSystemGallery(
                mode = mode,
                onModeChange = { mode = it },
                reducedMotionOverride = reducedMotionOverride,
                onReducedMotionOverrideChange = { reducedMotionOverride = it },
            )
        }
    }
}

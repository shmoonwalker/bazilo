package app.bazilo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.bazilo.core.GameRegistry
import app.bazilo.navigation.AppShell
import app.bazilo.ui.gallery.DesignSystemGallery
import app.bazilo.ui.theme.BaziloTheme
import app.bazilo.ui.theme.BaziloThemeMode

// shortcut: no games are bundled yet, so every game ID is unknown; replace with the bundled list when games land.
private val registry = GameRegistry(emptyList())

@Composable
fun App() {
    var mode by remember { mutableStateOf(BaziloThemeMode.System) }
    var reducedMotionOverride by remember { mutableStateOf<Boolean?>(null) }
    BaziloTheme(mode = mode, reducedMotion = reducedMotionOverride) {
        AppShell(registry) {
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

package app.bazilo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import app.bazilo.core.Preferences
import app.bazilo.navigation.AppShell
import app.bazilo.ui.theme.BaziloTheme

@Composable
fun App(container: AppContainer) {
    val preferences by container.stores.preferences.data.collectAsState(initial = Preferences())
    BaziloTheme(mode = preferences.theme.toBaziloThemeMode()) {
        AppShell(container)
    }
}

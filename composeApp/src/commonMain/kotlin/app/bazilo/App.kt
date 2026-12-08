package app.bazilo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import app.bazilo.core.Preferences
import app.bazilo.navigation.AppShell
import app.bazilo.ui.theme.BaziloTheme

@Composable
fun App(app: AppContainer) {
    val preferences by app.preferences.data.collectAsState(initial = Preferences())
    LaunchedEffect(Unit) { app.ads.countLaunch() }
    BaziloTheme(mode = preferences.theme.toBaziloThemeMode()) {
        AppShell(app)
    }
}

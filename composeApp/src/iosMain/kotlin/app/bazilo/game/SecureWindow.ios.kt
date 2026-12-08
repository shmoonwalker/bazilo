package app.bazilo.game

import androidx.compose.runtime.Composable

/** iOS has no window flag; the app-switcher snapshot is hidden by the shell's cover on will-resign-active. */
@Composable
actual fun SecureWindow(secure: Boolean) = Unit

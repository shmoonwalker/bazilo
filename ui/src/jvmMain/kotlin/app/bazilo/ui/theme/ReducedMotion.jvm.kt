package app.bazilo.ui.theme

import androidx.compose.runtime.Composable

/** Desktop is for tests and recordings only: full motion, so recordings show it. */
@Composable
actual fun rememberReducedMotion(): Boolean = false

package app.bazilo.game

import androidx.compose.runtime.Composable

/** Desktop is for tests and recordings only: no secure flag, so secret phases can be recorded. */
@Composable
actual fun SecureWindow(secure: Boolean) = Unit

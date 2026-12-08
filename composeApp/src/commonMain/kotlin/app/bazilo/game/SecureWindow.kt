package app.bazilo.game

import androidx.compose.runtime.Composable

/** While [secure], keep the window out of screenshots and the recent-apps preview where the platform allows it. */
@Composable
expect fun SecureWindow(secure: Boolean)

package app.bazilo.game

import android.app.Activity
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView

/** FLAG_SECURE during secret phases: blank recent-apps thumbnail, no screenshots. */
@Composable
actual fun SecureWindow(secure: Boolean) {
    val view = LocalView.current
    DisposableEffect(secure) {
        val window = (view.context as? Activity)?.window
        if (secure) window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose { if (secure) window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE) }
    }
}

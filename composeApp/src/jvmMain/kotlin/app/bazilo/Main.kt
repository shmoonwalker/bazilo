package app.bazilo

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import app.bazilo.data.BaziloStores
import okio.Path.Companion.toOkioPath
import java.nio.file.Files

/** Desktop preview for the team (`./gradlew :composeApp:run`): a phone-sized window with fresh data in a temp directory. */
fun main() {
    val container = AppContainer(BaziloStores(Files.createTempDirectory("bazilo").toOkioPath()))
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Bazilo (desktop preview)",
            state = rememberWindowState(width = 412.dp, height = 915.dp),
        ) {
            App(container)
        }
    }
}

package app.bazilo.data

import kotlinx.cinterop.ExperimentalForeignApi
import okio.Path.Companion.toPath
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

/** Stores in the user's Application Support directory (created if missing). Call once per process. */
@OptIn(ExperimentalForeignApi::class)
fun BaziloStores(): BaziloStores {
    val url = NSFileManager.defaultManager.URLForDirectory(NSApplicationSupportDirectory, NSUserDomainMask, null, true, null)
    return BaziloStores(requireNotNull(url?.path) { "No Application Support directory" }.toPath())
}

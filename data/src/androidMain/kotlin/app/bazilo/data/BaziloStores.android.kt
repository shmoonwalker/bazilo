package app.bazilo.data

import android.content.Context
import okio.Path.Companion.toOkioPath

/** Stores in the app's private files directory. Call once per process. */
fun BaziloStores(context: Context): BaziloStores = BaziloStores(context.filesDir.toOkioPath())

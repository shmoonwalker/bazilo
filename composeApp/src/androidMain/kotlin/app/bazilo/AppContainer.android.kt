package app.bazilo

import android.content.Context
import app.bazilo.data.BaziloStores

private var instance: AppContainer? = null

/** One per process, reused when the activity is recreated (main thread only). */
fun appContainer(context: Context): AppContainer =
    instance ?: AppContainer(BaziloStores(context.applicationContext)).also { instance = it }

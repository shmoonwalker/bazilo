package app.bazilo

import android.content.Context
import app.bazilo.ads.AdService
import app.bazilo.ads.NoOpAdService
import app.bazilo.data.BaziloStores

private var instance: AppContainer? = null

/** One per process, reused when the activity is recreated (main thread only); [ads] is used on first build. */
fun appContainer(context: Context, ads: AdService = NoOpAdService): AppContainer =
    instance ?: AppContainer(BaziloStores(context.applicationContext), ads).also { instance = it }

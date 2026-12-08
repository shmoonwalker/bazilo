package app.bazilo

import android.content.Context
import app.bazilo.core.GameRegistry
import app.bazilo.data.BaziloStores

/** Process-wide container; DataStore forbids two live instances on the same files. */
object AndroidAppContainer {
    @Volatile
    private var instance: AppContainer? = null

    fun get(context: Context): AppContainer {
        instance?.let { return it }
        return synchronized(this) {
            instance ?: AppContainer(
                stores = BaziloStores(context.applicationContext),
                registry = GameRegistry(emptyList()),
                featuredIds = FeaturedGameIds,
                nowMs = { System.currentTimeMillis() },
            ).also { instance = it }
        }
    }
}

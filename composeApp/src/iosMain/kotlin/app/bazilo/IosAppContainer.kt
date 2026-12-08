package app.bazilo

import app.bazilo.core.GameRegistry
import app.bazilo.data.BaziloStores
import platform.Foundation.NSDate
import platform.Foundation.timeIntervalSince1970

/** Process-wide container; DataStore forbids two live instances on the same files. */
object IosAppContainer {
    val instance: AppContainer by lazy {
        AppContainer(
            stores = BaziloStores(),
            registry = GameRegistry(emptyList()),
            featuredIds = FeaturedGameIds,
            nowMs = { (NSDate().timeIntervalSince1970 * 1000.0).toLong() },
        )
    }
}

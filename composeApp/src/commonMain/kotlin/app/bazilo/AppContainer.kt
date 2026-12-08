package app.bazilo

import app.bazilo.core.FavoritesService
import app.bazilo.core.GameRegistry
import app.bazilo.core.HistoryService
import app.bazilo.core.PartyService
import app.bazilo.core.SessionService
import app.bazilo.data.BaziloStores

/**
 * One process-wide graph: stores, registry and :core services.
 * Built once at app start (Android Context / iOS Application Support) and passed down — no DI framework.
 *
 * Note for merge with #39 (Home/Explore): that PR also introduces [AppContainer]. Prefer a single
 * shared definition when landing both; this #42 shape adds [party] and relies on [stores.preferences]
 * for Settings. Do not instantiate two BaziloStores on the same files.
 */
class AppContainer(
    val stores: BaziloStores,
    val registry: GameRegistry,
    nowMs: () -> Long,
) {
    val favorites = FavoritesService(stores.library, registry)
    val history = HistoryService(stores.library, registry, nowMs)
    val party = PartyService(stores.party)
    val sessions = SessionService(stores.session, registry, history, nowMs)
}

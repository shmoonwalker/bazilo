package app.bazilo

import app.bazilo.core.FavoritesService
import app.bazilo.core.GameId
import app.bazilo.core.GameRegistry
import app.bazilo.core.HistoryService
import app.bazilo.core.SessionService
import app.bazilo.data.BaziloStores

/**
 * One process-wide graph: stores, registry and :core services.
 * Built once at app start (Android Context / iOS Application Support) and passed down — no DI framework.
 */
class AppContainer(
    val stores: BaziloStores,
    val registry: GameRegistry,
    /** Editorial featured order; unknown or unpublished IDs are skipped. */
    val featuredIds: List<GameId> = emptyList(),
    nowMs: () -> Long,
) {
    val favorites = FavoritesService(stores.library, registry)
    val history = HistoryService(stores.library, registry, nowMs)
    val sessions = SessionService(stores.session, registry, history, nowMs)
}

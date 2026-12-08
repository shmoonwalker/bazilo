package app.bazilo.home

import app.bazilo.core.Category
import app.bazilo.core.GameId
import app.bazilo.core.GameMetadata
import app.bazilo.core.GameRegistry
import app.bazilo.core.HistoryEntry
import app.bazilo.core.SessionLoad
import app.bazilo.core.SessionService
import app.bazilo.core.categoriesInUse

/** Single saved-session id used by the resume route until sessions get real IDs. */
const val ACTIVE_SESSION_ID = "current"

/**
 * Resume strip on Home (FR-01 / FR-13). Built by [resolveResumeBanner] from [SessionService.load]
 * so Compose stays free of domain branching.
 */
sealed interface ResumeBanner {
    data object Hidden : ResumeBanner
    data class Ready(val gameName: String, val sessionId: String = ACTIVE_SESSION_ID) : ResumeBanner

    /** Corrupt, incompatible or unknown save — explain and discard explicitly. */
    data class Unreadable(val message: String) : ResumeBanner
}

data class HomeCategory(val category: Category, val count: Int)

data class HomeContent(
    val featured: List<GameMetadata>,
    val categories: List<HomeCategory>,
    val recent: List<GameMetadata>,
)

/** Maps a session load to Home resume UI. Unit-tested; no Compose. */
fun resolveResumeBanner(load: SessionLoad): ResumeBanner = when (load) {
    SessionLoad.None -> ResumeBanner.Hidden

    is SessionLoad.Ready -> ResumeBanner.Ready(load.game.definition.metadata.name)

    SessionLoad.Corrupt,
    is SessionLoad.Incompatible,
    is SessionLoad.UnknownGame,
    -> ResumeBanner.Unreadable(
        "This saved game can't be resumed. It may be damaged or from an older version of the app.",
    )
}

/** Featured (editorial order), categories in use, and recent history — empty lists stay hidden in UI. */
fun buildHomeContent(
    registry: GameRegistry,
    featuredIds: List<GameId>,
    history: List<HistoryEntry>,
): HomeContent {
    val featured = featuredIds.mapNotNull { registry.find(it)?.metadata }
    val categories = registry.games.categoriesInUse().map { category ->
        HomeCategory(category, registry.games.count { category in it.categories })
    }
    val recent = history.mapNotNull { registry.find(it.gameId)?.metadata }
    return HomeContent(featured = featured, categories = categories, recent = recent)
}

/** Loads resume once; call again after discard or when Home becomes visible. */
suspend fun SessionService.loadResumeBanner(): ResumeBanner = resolveResumeBanner(load())

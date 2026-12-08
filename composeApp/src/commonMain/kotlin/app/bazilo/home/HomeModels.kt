package app.bazilo.home

import app.bazilo.core.Category
import app.bazilo.core.GameId
import app.bazilo.core.GameMetadata
import app.bazilo.core.GameRegistry
import app.bazilo.core.HistoryEntry
import app.bazilo.core.SessionLoad
import app.bazilo.core.categoriesInUse
import app.bazilo.game.GameFlow
import app.bazilo.game.problem

/**
 * Resume strip on Home (FR-01 / FR-13). Built by [resolveResumeBanner] from [GameFlow.load]
 * so Compose stays free of domain branching; continuing opens [Route.Resume].
 */
sealed interface ResumeBanner {
    data object Hidden : ResumeBanner
    data class Ready(val gameName: String) : ResumeBanner

    /** Corrupt, incompatible or unknown save — explain and discard explicitly. */
    data class Unreadable(val title: String, val message: String) : ResumeBanner
}

data class HomeCategory(val category: Category, val count: Int)

data class HomeContent(
    val featured: List<GameMetadata>,
    val categories: List<HomeCategory>,
    val recent: List<GameMetadata>,
)

/** Maps a session load to Home resume UI via [SessionLoad.problem]. Unit-tested; no Compose. */
fun resolveResumeBanner(load: SessionLoad): ResumeBanner = when (load) {
    SessionLoad.None -> ResumeBanner.Hidden

    is SessionLoad.Ready -> ResumeBanner.Ready(load.game.definition.metadata.name)

    else -> {
        val problem = checkNotNull(load.problem { null }) { "Expected a resume problem for $load" }
        ResumeBanner.Unreadable(problem.title, problem.message)
    }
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

/** Loads resume once through [GameFlow]; call again after discard or when Home becomes visible. */
suspend fun GameFlow.loadResumeBanner(): ResumeBanner = resolveResumeBanner(load())

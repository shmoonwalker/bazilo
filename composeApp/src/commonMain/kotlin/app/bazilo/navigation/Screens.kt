package app.bazilo.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.bazilo.AppContainer
import app.bazilo.explore.CategoryScreen
import app.bazilo.explore.ExploreFilterState
import app.bazilo.explore.ExploreScreen
import app.bazilo.explore.FiltersScreen
import app.bazilo.explore.SearchScreen
import app.bazilo.explore.filterCategories
import app.bazilo.home.HomeScreen
import app.bazilo.ui.component.BaziloDestination
import app.bazilo.ui.component.BaziloPrimaryButton
import app.bazilo.ui.component.BaziloSecondaryButton
import app.bazilo.ui.theme.BaziloScreen
import app.bazilo.ui.theme.BaziloSpacing
import app.bazilo.ui.theme.BaziloTheme

// Placeholder IDs so every other route can be reached before remaining screens land.
private const val SAMPLE_GAME = "outsider"
private const val SAMPLE_SESSION = "current"

/** Real Home/Explore (S01–S05); other routes stay placeholders from #38. */
@Composable
internal fun RouteScreen(
    route: Route,
    container: AppContainer,
    nav: NavActions,
    exploreFilters: ExploreFilterState,
    onExploreFiltersChange: (ExploreFilterState) -> Unit,
    settingsContent: @Composable ColumnScope.() -> Unit,
) {
    val back = nav::back
    when (route) {
        Route.Home -> HomeScreen(
            container = container,
            onSettings = { nav.push(Route.Settings) },
            onFinder = { nav.push(Route.Finder) },
            onOpenGame = { nav.push(Route.GameDetails(it.value)) },
            onOpenCategory = { nav.push(Route.Category(it)) },
            onResume = { nav.push(Route.Resume(it)) },
        )

        Route.Explore -> ExploreScreen(
            container = container,
            filters = exploreFilters,
            onFiltersChange = onExploreFiltersChange,
            onOpenFilters = { nav.push(Route.Filters) },
            onOpenGame = { nav.push(Route.GameDetails(it.value)) },
        )

        Route.Party -> Placeholder(
            "Party",
            links = listOf(
                "Players" to { nav.push(Route.Players()) },
                "Teams" to { nav.push(Route.Teams()) },
                "Resume" to { nav.push(Route.Resume(SAMPLE_SESSION)) },
            ),
        )

        Route.Library -> Placeholder(
            "Library",
            links = listOf(
                "Game details" to { nav.push(Route.GameDetails(SAMPLE_GAME)) },
                "Resume" to { nav.push(Route.Resume(SAMPLE_SESSION)) },
            ),
        )

        Route.Settings -> Placeholder("Settings", onBack = back, content = settingsContent)

        is Route.Category -> CategoryScreen(
            container = container,
            categoryId = route.categoryId,
            filters = exploreFilters,
            onFiltersChange = onExploreFiltersChange,
            onOpenFilters = { nav.push(Route.Filters) },
            onOpenGame = { nav.push(Route.GameDetails(it.value)) },
            onBack = back,
        )

        is Route.Search -> {
            LaunchedEffect(route.query) {
                if (route.query.isNotEmpty() && exploreFilters.query != route.query) {
                    onExploreFiltersChange(exploreFilters.withQuery(route.query))
                }
            }
            SearchScreen(
                container = container,
                filters = exploreFilters,
                onFiltersChange = onExploreFiltersChange,
                onOpenFilters = { nav.push(Route.Filters) },
                onOpenGame = { nav.push(Route.GameDetails(it.value)) },
                onBack = back,
            )
        }

        Route.Filters -> FiltersScreen(
            filters = exploreFilters,
            categoriesInUse = container.filterCategories(),
            onFiltersChange = onExploreFiltersChange,
            onApply = back,
            onBack = back,
        )

        Route.Finder -> Placeholder(
            "Game finder",
            onBack = back,
            links = listOf("Recommendations" to { nav.push(Route.Recommendations) }),
        )

        Route.Recommendations -> Placeholder(
            "Recommendations",
            onBack = back,
            links = listOf("Game details" to { nav.push(Route.GameDetails(SAMPLE_GAME)) }),
        )

        is Route.GameDetails -> GameScreen(container, route.gameId, back) {
            Placeholder(
                "Game details",
                "gameId: ${route.gameId}",
                onBack = back,
                links = listOf(
                    "Instructions" to { nav.push(Route.Instructions(route.gameId)) },
                    "Set up" to { nav.push(Route.Setup(route.gameId)) },
                ),
            )
        }

        is Route.Instructions -> GameScreen(container, route.gameId, back) {
            Placeholder(
                "Instructions",
                "gameId: ${route.gameId}",
                onBack = back,
                links = if (route.fromPause) {
                    emptyList()
                } else {
                    listOf("Set up" to { nav.push(Route.Setup(route.gameId)) })
                },
            )
        }

        is Route.Setup -> GameScreen(container, route.gameId, back) {
            Placeholder(
                "Game setup",
                "gameId: ${route.gameId}, replay of: ${route.replayResultId ?: "none"}",
                onBack = back,
                links = listOf(
                    "Players" to { nav.push(Route.Players(route.gameId)) },
                    "Teams" to { nav.push(Route.Teams(route.gameId)) },
                    "Start" to { nav.push(Route.Gameplay(SAMPLE_SESSION)) },
                ),
            )
        }

        is Route.Players -> PlayersOrTeams("Players", route.gameId, container, back)

        is Route.Teams -> PlayersOrTeams("Teams", route.gameId, container, back)

        is Route.Gameplay -> {
            InterceptBack(back)
            Placeholder(
                "Gameplay",
                "sessionId: ${route.sessionId}",
                links = listOf(
                    "Pause" to back,
                    "Finish game" to { nav.replaceTop(Route.Results("result-${route.sessionId}")) },
                ),
            )
        }

        is Route.Pause -> Placeholder(
            "Paused",
            "sessionId: ${route.sessionId}",
            links = listOf(
                "Resume game" to back,
                "Exit to Home" to { nav.leaveGame(BaziloDestination.Home) },
            ),
        )

        is Route.Results -> Placeholder(
            "Results",
            "resultId: ${route.resultId}",
            links = listOf(
                "Play again" to back,
                "Another game" to { nav.leaveGame(BaziloDestination.Explore) },
                "Home" to { nav.leaveGame(BaziloDestination.Home) },
            ),
        )

        is Route.Resume -> Placeholder(
            "Resume game",
            "sessionId: ${route.sessionId}",
            onBack = back,
            links = listOf("Continue" to { nav.replaceTop(Route.Gameplay(route.sessionId)) }),
        )
    }
}

@Composable
private fun PlayersOrTeams(title: String, gameId: String?, container: AppContainer, onBack: () -> Unit) {
    if (gameId == null) {
        Placeholder(title, "from Party", onBack = onBack)
    } else {
        GameScreen(container, gameId, onBack) {
            Placeholder(title, "setup draft for gameId: $gameId", onBack = onBack)
        }
    }
}

/** Game routes resolve the ID first; unknown IDs get a safe message and a way back, never a crash. */
@Composable
private fun GameScreen(container: AppContainer, gameId: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    if (container.registry.findOrNull(gameId) == null) {
        Placeholder(
            "This game isn't available",
            "It may have been removed in an update. Go back to choose another game.",
            onBack = onBack,
        )
    } else {
        content()
    }
}

@Composable
private fun Placeholder(
    title: String,
    details: String? = null,
    onBack: (() -> Unit)? = null,
    links: List<Pair<String, () -> Unit>> = emptyList(),
    topBar: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(BaziloTheme.colors.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = BaziloScreen.paddingInline, vertical = BaziloSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(BaziloSpacing.md),
    ) {
        if (onBack != null) BaziloSecondaryButton("Back", onClick = onBack)
        if (topBar != null) {
            topBar()
        } else {
            Text(
                title,
                Modifier.semantics { heading() },
                style = BaziloTheme.typography.headline,
                color = BaziloTheme.colors.text,
            )
        }
        if (details != null) Text(details, style = BaziloTheme.typography.body, color = BaziloTheme.colors.textMuted)
        links.forEach { (label, onClick) ->
            BaziloPrimaryButton(label, onClick = onClick, modifier = Modifier.fillMaxWidth())
        }
        content()
    }
}

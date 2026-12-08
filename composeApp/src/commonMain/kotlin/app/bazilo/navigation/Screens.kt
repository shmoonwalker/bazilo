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
import app.bazilo.core.GameDefinition
import app.bazilo.core.GameRegistry
import app.bazilo.explore.CategoryScreen
import app.bazilo.explore.ExploreFilterState
import app.bazilo.explore.ExploreScreen
import app.bazilo.explore.FiltersScreen
import app.bazilo.explore.SearchScreen
import app.bazilo.explore.filterCategories
import app.bazilo.finder.FinderDraft
import app.bazilo.finder.FinderScreen
import app.bazilo.finder.RecommendationsScreen
import app.bazilo.game.CURRENT
import app.bazilo.game.GameDetailsScreen
import app.bazilo.game.GameplayScreen
import app.bazilo.game.InstructionsScreen
import app.bazilo.game.PauseScreen
import app.bazilo.game.ResultsScreen
import app.bazilo.game.ResumeScreen
import app.bazilo.game.SetupScreen
import app.bazilo.home.HomeScreen
import app.bazilo.settings.PrivacyPlaceholderScreen
import app.bazilo.settings.SettingsScreen
import app.bazilo.ui.component.BaziloPrimaryButton
import app.bazilo.ui.component.BaziloSecondaryButton
import app.bazilo.ui.theme.BaziloScreen
import app.bazilo.ui.theme.BaziloSpacing
import app.bazilo.ui.theme.BaziloTheme

/** Home/Explore (S01–S05), Finder/Settings (S16–S18), and game flow from #41. */
@Composable
internal fun RouteScreen(
    route: Route,
    app: AppContainer,
    nav: NavActions,
    finderDraft: FinderDraft,
    onFinderDraftChange: (FinderDraft) -> Unit,
    exploreFilters: ExploreFilterState,
    onExploreFiltersChange: (ExploreFilterState) -> Unit,
) {
    val back = nav::back
    val registry = app.registry
    // Placeholder link until remaining tabs list the catalogue: the first bundled game.
    val sampleGame = registry.games.firstOrNull()?.id?.value ?: "outsider"
    when (route) {
        Route.Home -> HomeScreen(
            app = app,
            onSettings = { nav.push(Route.Settings) },
            onFinder = { nav.push(Route.Finder) },
            onOpenGame = { nav.push(Route.GameDetails(it.value)) },
            onOpenCategory = { nav.push(Route.Category(it)) },
            onResume = { nav.push(Route.Resume(CURRENT)) },
        )

        Route.Explore -> ExploreScreen(
            app = app,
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
                "Continue saved game" to { nav.push(Route.Resume(CURRENT)) },
            ),
        )

        Route.Library -> Placeholder(
            "Library",
            links = listOf(
                "Game details" to { nav.push(Route.GameDetails(sampleGame)) },
                "Continue saved game" to { nav.push(Route.Resume(CURRENT)) },
            ),
        )

        Route.Settings -> SettingsScreen(
            app = app,
            onPrivacy = { nav.push(Route.Privacy) },
            onBack = back,
        )

        Route.Privacy -> PrivacyPlaceholderScreen(onBack = back)

        is Route.Category -> CategoryScreen(
            app = app,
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
                app = app,
                filters = exploreFilters,
                onFiltersChange = onExploreFiltersChange,
                onOpenFilters = { nav.push(Route.Filters) },
                onOpenGame = { nav.push(Route.GameDetails(it.value)) },
                onBack = back,
            )
        }

        Route.Filters -> FiltersScreen(
            filters = exploreFilters,
            categoriesInUse = app.filterCategories(),
            onFiltersChange = onExploreFiltersChange,
            onApply = back,
            onBack = back,
        )

        Route.Finder -> FinderScreen(
            app = app,
            draft = finderDraft,
            onDraftChange = onFinderDraftChange,
            onShowRecommendations = { nav.push(Route.Recommendations) },
            onSurprise = { gameId -> nav.push(Route.GameDetails(gameId.value)) },
            onBack = back,
        )

        Route.Recommendations -> RecommendationsScreen(
            app = app,
            draft = finderDraft,
            onEditPreferences = back,
            onOpenGame = { nav.push(Route.GameDetails(it.value)) },
            onBack = back,
        )

        is Route.GameDetails -> GameScreen(registry, route.gameId, back) { GameDetailsScreen(it, app, nav) }

        is Route.Instructions -> GameScreen(registry, route.gameId, back) { InstructionsScreen(it, route.fromPause, nav) }

        is Route.Setup -> GameScreen(registry, route.gameId, back) { SetupScreen(it, route.replayResultId != null, app, nav) }

        is Route.Players -> PlayersOrTeams("Players", route.gameId, registry, back)

        is Route.Teams -> PlayersOrTeams("Teams", route.gameId, registry, back)

        is Route.Gameplay -> GameplayScreen(app, nav)

        is Route.Pause -> PauseScreen(app, nav)

        is Route.Results -> ResultsScreen(app, nav)

        is Route.Resume -> ResumeScreen(app, nav)
    }
}

@Composable
private fun PlayersOrTeams(title: String, gameId: String?, registry: GameRegistry, onBack: () -> Unit) {
    if (gameId == null) {
        Placeholder(title, "from Party", onBack = onBack)
    } else {
        GameScreen(registry, gameId, onBack) { Placeholder(title, "setup draft for gameId: $gameId", onBack = onBack) }
    }
}

/** Game routes resolve the ID first; unknown IDs get a safe message and a way back, never a crash. */
@Composable
private fun GameScreen(registry: GameRegistry, gameId: String, onBack: () -> Unit, content: @Composable (GameDefinition) -> Unit) {
    val definition = registry.findOrNull(gameId)
    if (definition == null) {
        Placeholder(
            "This game isn't available",
            "It may have been removed in an update. Go back to choose another game.",
            onBack = onBack,
        )
    } else {
        content(definition)
    }
}

/** Simple scrolling screen: optional back, heading, details, links, then [content]. */
@Composable
internal fun Placeholder(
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
        links.forEach { (label, onClick) -> BaziloPrimaryButton(label, onClick = onClick, modifier = Modifier.fillMaxWidth()) }
        content()
    }
}

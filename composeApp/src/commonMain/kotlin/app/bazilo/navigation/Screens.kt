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
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.bazilo.AppContainer
import app.bazilo.finder.FinderDraft
import app.bazilo.finder.FinderScreen
import app.bazilo.finder.RecommendationsScreen
import app.bazilo.settings.PrivacyPlaceholderScreen
import app.bazilo.settings.SettingsScreen
import app.bazilo.ui.component.BaziloDestination
import app.bazilo.ui.component.BaziloPrimaryButton
import app.bazilo.ui.component.BaziloSecondaryButton
import app.bazilo.ui.component.BaziloTopBar
import app.bazilo.ui.theme.BaziloScreen
import app.bazilo.ui.theme.BaziloSpacing
import app.bazilo.ui.theme.BaziloTheme

// Placeholder IDs so every other route can be reached before remaining screens land.
private const val SAMPLE_GAME = "outsider"
private const val SAMPLE_SESSION = "current"

/** Finder/Settings (S16–S18) are real; other routes stay placeholders from #38. Home/Explore left for #39. */
@Composable
internal fun RouteScreen(
    route: Route,
    container: AppContainer,
    nav: NavActions,
    finderDraft: FinderDraft,
    onFinderDraftChange: (FinderDraft) -> Unit,
) {
    val back = nav::back
    when (route) {
        Route.Home -> Placeholder(
            "Home",
            links = listOf(
                "Find a game" to { nav.push(Route.Finder) },
                "Game details" to { nav.push(Route.GameDetails(SAMPLE_GAME)) },
                "Resume" to { nav.push(Route.Resume(SAMPLE_SESSION)) },
            ),
            topBar = { BaziloTopBar("Home", onSettings = { nav.push(Route.Settings) }) },
        )

        Route.Explore -> Placeholder(
            "Explore",
            links = listOf(
                "Search" to { nav.push(Route.Search()) },
                "Category" to { nav.push(Route.Category("party")) },
                "Game details" to { nav.push(Route.GameDetails(SAMPLE_GAME)) },
            ),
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

        Route.Settings -> SettingsScreen(
            container = container,
            onPrivacy = { nav.push(Route.Privacy) },
            onBack = back,
        )

        Route.Privacy -> PrivacyPlaceholderScreen(onBack = back)

        is Route.Category -> Placeholder(
            "Category",
            "categoryId: ${route.categoryId}",
            onBack = back,
            links = listOf("Game details" to { nav.push(Route.GameDetails(SAMPLE_GAME)) }),
        )

        is Route.Search -> Placeholder(
            "Search",
            "query: \"${route.query}\"",
            onBack = back,
            links = listOf("Filters" to { nav.push(Route.Filters) }),
        )

        Route.Filters -> Placeholder("Filters", onBack = back)

        Route.Finder -> FinderScreen(
            container = container,
            draft = finderDraft,
            onDraftChange = onFinderDraftChange,
            onShowRecommendations = { nav.push(Route.Recommendations) },
            onSurprise = { gameId -> nav.push(Route.GameDetails(gameId.value)) },
            onBack = back,
        )

        Route.Recommendations -> RecommendationsScreen(
            container = container,
            draft = finderDraft,
            onEditPreferences = back,
            onOpenGame = { nav.push(Route.GameDetails(it.value)) },
            onBack = back,
        )

        is Route.GameDetails -> GameScreen(container.registry, route.gameId, back) {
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

        is Route.Instructions -> GameScreen(container.registry, route.gameId, back) {
            Placeholder(
                "Instructions",
                "gameId: ${route.gameId}",
                onBack = back,
                links = if (route.fromPause) emptyList() else listOf("Set up" to { nav.push(Route.Setup(route.gameId)) }),
            )
        }

        is Route.Setup -> GameScreen(container.registry, route.gameId, back) {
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

        is Route.Players -> PlayersOrTeams("Players", route.gameId, container.registry, back)

        is Route.Teams -> PlayersOrTeams("Teams", route.gameId, container.registry, back)

        is Route.Gameplay -> {
            InterceptBack(back)
            Placeholder(
                "Gameplay",
                "sessionId: ${route.sessionId}",
                // Visible control too: the rules say not to rely on gestures alone.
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
private fun PlayersOrTeams(title: String, gameId: String?, registry: app.bazilo.core.GameRegistry, onBack: () -> Unit) {
    if (gameId == null) {
        Placeholder(title, "from Party", onBack = onBack)
    } else {
        GameScreen(registry, gameId, onBack) { Placeholder(title, "setup draft for gameId: $gameId", onBack = onBack) }
    }
}

/** Game routes resolve the ID first; unknown IDs get a safe message and a way back, never a crash. */
@Composable
private fun GameScreen(
    registry: app.bazilo.core.GameRegistry,
    gameId: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    if (registry.findOrNull(gameId) == null) {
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
        links.forEach { (label, onClick) -> BaziloPrimaryButton(label, onClick = onClick, modifier = Modifier.fillMaxWidth()) }
        content()
    }
}

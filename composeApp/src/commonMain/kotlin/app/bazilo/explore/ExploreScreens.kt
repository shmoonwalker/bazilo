package app.bazilo.explore

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.bazilo.AppContainer
import app.bazilo.core.GameFilter
import app.bazilo.core.GameId
import app.bazilo.core.search
import app.bazilo.ui.BaziloSearchField
import app.bazilo.ui.GameTileGrid
import app.bazilo.ui.ResultsCount
import app.bazilo.ui.component.BaziloEmptyState
import app.bazilo.ui.theme.BaziloScreen
import app.bazilo.ui.theme.BaziloSpacing
import app.bazilo.ui.theme.BaziloTheme

@Composable
fun ExploreScreen(
    app: AppContainer,
    onOpenGame: (GameId) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val games = remember(app.registry, query) { app.registry.games.search(GameFilter(query = query)) }
    Column(
        modifier
            .fillMaxSize()
            .background(BaziloTheme.colors.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = BaziloScreen.paddingInline, vertical = BaziloSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(BaziloSpacing.md),
    ) {
        Text(
            text = "Explore",
            modifier = Modifier.semantics { heading() },
            style = BaziloTheme.typography.headline,
            color = BaziloTheme.colors.text,
        )

        BaziloSearchField(value = query, onValueChange = { query = it })

        when {
            games.isNotEmpty() -> {
                ResultsCount(games.size)
                GameTileGrid(games, onOpen = { onOpenGame(it.id) })
            }

            app.registry.games.isNotEmpty() -> {
                BaziloEmptyState(
                    title = "No games match your search",
                    message = "Try searching for something else.",
                    actionLabel = "Clear search",
                    onAction = { query = "" },
                )
            }

            else -> {
                Text(
                    text = "Games will appear here when the catalogue is ready.",
                    style = BaziloTheme.typography.body,
                    color = BaziloTheme.colors.textMuted,
                )
            }
        }
    }
}

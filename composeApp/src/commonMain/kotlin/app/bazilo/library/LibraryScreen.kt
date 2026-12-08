package app.bazilo.library

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.bazilo.AppContainer
import app.bazilo.core.GameId
import app.bazilo.core.GameMetadata
import app.bazilo.core.GameRegistry
import app.bazilo.core.HistoryEntry
import app.bazilo.game.CURRENT
import app.bazilo.game.facts
import app.bazilo.navigation.NavActions
import app.bazilo.navigation.Placeholder
import app.bazilo.navigation.Route
import app.bazilo.settings.SettingsConfirmAction
import app.bazilo.settings.confirmLabel
import app.bazilo.settings.message
import app.bazilo.settings.title
import app.bazilo.ui.SectionHeading
import app.bazilo.ui.component.BaziloDestination
import app.bazilo.ui.component.BaziloDialog
import app.bazilo.ui.component.BaziloEmptyState
import app.bazilo.ui.component.BaziloGameCard
import app.bazilo.ui.component.BaziloPrimaryButton
import app.bazilo.ui.component.BaziloSecondaryButton
import kotlinx.coroutines.launch

/** The two Library sections as games, in service order (favorites as added, history newest first). */
data class LibrarySections(val favorites: List<GameMetadata>, val recent: List<GameMetadata>)

fun librarySections(favorites: List<GameId>, recent: List<HistoryEntry>, registry: GameRegistry) = LibrarySections(
    favorites = favorites.mapNotNull { registry.find(it)?.metadata },
    recent = recent.mapNotNull { registry.find(it.gameId)?.metadata },
)

/** S15. Both lists are flows, so toggling a favorite or playing a game updates this tab immediately (FR-09, FR-10). */
@Composable
internal fun LibraryScreen(app: AppContainer, nav: NavActions) {
    val favorites by remember { app.favorites.favorites }.collectAsState(null)
    val recent by remember { app.history.recent }.collectAsState(null)
    val hasSavedGame by produceState(false) { value = app.sessions.hasSavedGame() }
    var confirmClear by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val sections = librarySections(favorites ?: return, recent ?: return, app.registry)
    val open: (GameMetadata) -> Unit = { nav.push(Route.GameDetails(it.id.value)) }
    Placeholder("Library") {
        if (hasSavedGame) {
            BaziloPrimaryButton("Continue saved game", onClick = { nav.push(Route.Resume(CURRENT)) }, modifier = Modifier.fillMaxWidth())
        }
        SectionHeading("Favorites")
        if (sections.favorites.isEmpty()) {
            BaziloEmptyState(
                title = "Save games you love",
                message = "Add a game to your favorites from its details to find it here.",
                actionLabel = "Explore games",
                onAction = { nav.selectTab(BaziloDestination.Explore) },
            )
        }
        sections.favorites.forEach { GameRow(it, open) }
        SectionHeading("Recently played")
        if (sections.recent.isEmpty()) {
            BaziloEmptyState(
                title = "Your played games will appear here",
                message = "Games you start show up here, newest first.",
                actionLabel = "Find a game",
                onAction = { nav.push(Route.Finder) },
            )
        } else {
            sections.recent.forEach { GameRow(it, open) }
            BaziloSecondaryButton("Clear history", onClick = { confirmClear = true }, modifier = Modifier.fillMaxWidth())
        }
    }
    if (confirmClear) {
        val action = SettingsConfirmAction.ClearHistory
        BaziloDialog(
            title = action.title(),
            message = action.message(),
            confirmLabel = action.confirmLabel(),
            dismissLabel = "Cancel",
            onConfirm = {
                confirmClear = false
                scope.launch { app.history.clear() }
            },
            onDismiss = { confirmClear = false },
        )
    }
}

@Composable
private fun GameRow(game: GameMetadata, onOpen: (GameMetadata) -> Unit) =
    BaziloGameCard(game.name, game.facts().joinToString(" · "), onClick = { onOpen(game) }, modifier = Modifier.fillMaxWidth())

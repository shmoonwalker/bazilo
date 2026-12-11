package app.bazilo.ui

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import app.bazilo.core.GameId
import app.bazilo.core.GameMetadata
import app.bazilo.countLabel
import app.bazilo.ui.table.GameArt
import app.bazilo.ui.table.GameTile
import app.bazilo.ui.table.StatChip
import app.bazilo.ui.table.TableIcon
import app.bazilo.ui.table.reducedMotion
import app.bazilo.ui.theme.BaziloSpacing

/** Each bundled game's code-drawn picture; anything else gets dice. */
internal val GameId.art: GameArt
    get() = when (value) {
        "bussen" -> GameArt.CARDS
        "pantomime" -> GameArt.MASK
        "time-bomb" -> GameArt.FUSE
        "outsider" -> GameArt.QUESTION
        else -> GameArt.DICE
    }

/** Player count and time as icons. */
@Composable
internal fun GameStats(m: GameMetadata) {
    val players = m.players.countLabel()
    StatChip(TableIcon.PLAYERS, players, "$players players")
    StatChip(TableIcon.TIME, "${m.durationMinutes.first}–${m.durationMinutes.last} min", "${m.durationMinutes.first} to ${m.durationMinutes.last} minutes")
}

/** Set by the app shell around its screens, so a game's art can fly from its tile into its details. */
@OptIn(ExperimentalSharedTransitionApi::class)
internal val LocalSharedArt = staticCompositionLocalOf<SharedTransitionScope?> { null }

/** The game's art as one shared element across screens (nothing with reduced motion). */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun Modifier.sharedArt(id: GameId): Modifier {
    val shared = LocalSharedArt.current ?: return this
    if (reducedMotion()) return this
    val scope = LocalNavAnimatedContentScope.current
    return with(shared) { this@sharedArt.sharedBounds(rememberSharedContentState("art-${id.value}"), scope) }
}

/** Games as big tiles, two to a row. [shared]: the art flies into details (one grid per screen). */
@Composable
internal fun GameTileGrid(games: List<GameMetadata>, onOpen: (GameMetadata) -> Unit, modifier: Modifier = Modifier, shared: Boolean = true) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(BaziloSpacing.md)) {
        games.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BaziloSpacing.md)) {
                row.forEach { game ->
                    GameTile(game.name, game.id.art, onClick = { onOpen(game) }, modifier = Modifier.weight(1f), artModifier = if (shared) Modifier.sharedArt(game.id) else Modifier) {
                        GameStats(game)
                    }
                }
                if (row.size == 1) androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
            }
        }
    }
}

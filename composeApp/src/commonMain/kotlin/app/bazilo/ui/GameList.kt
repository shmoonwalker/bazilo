package app.bazilo.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.bazilo.cardMetadata
import app.bazilo.core.GameMetadata
import app.bazilo.ui.component.BaziloGameCard
import app.bazilo.ui.theme.BaziloSpacing
import app.bazilo.ui.theme.BaziloTheme

@Composable
internal fun SectionHeading(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        modifier = modifier.semantics { heading() },
        style = BaziloTheme.typography.title,
        color = BaziloTheme.colors.text,
    )
}

@Composable
internal fun GameCardColumn(
    games: List<GameMetadata>,
    onOpen: (GameMetadata) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(BaziloSpacing.md),
    ) {
        games.forEach { game ->
            BaziloGameCard(
                name = game.name,
                metadata = game.cardMetadata(),
                onClick = { onOpen(game) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
internal fun ResultsCount(count: Int, modifier: Modifier = Modifier) {
    val label = if (count == 1) "1 GAME" else "$count GAMES"
    Text(
        text = label,
        modifier = modifier.padding(top = BaziloSpacing.xxs),
        style = BaziloTheme.typography.eyebrow,
        color = BaziloTheme.colors.textMuted,
    )
}

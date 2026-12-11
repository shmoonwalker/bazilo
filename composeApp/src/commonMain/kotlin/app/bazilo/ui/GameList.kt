package app.bazilo.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.bazilo.ui.theme.BaziloSpacing
import app.bazilo.ui.theme.BaziloTheme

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

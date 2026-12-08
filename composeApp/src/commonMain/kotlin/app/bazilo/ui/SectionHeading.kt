package app.bazilo.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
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

package app.bazilo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.bazilo.ui.theme.BaziloBorder
import app.bazilo.ui.theme.BaziloComponents
import app.bazilo.ui.theme.BaziloShapes
import app.bazilo.ui.theme.BaziloTheme

/** Search input using theme tokens only (no TextField in :ui yet). */
@Composable
fun BaziloSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search games",
) {
    val colors = BaziloTheme.colors
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = BaziloComponents.inputMinHeight)
            .clip(BaziloShapes.input)
            .background(colors.surface)
            .border(BaziloBorder.control, colors.outline, BaziloShapes.input)
            .padding(horizontal = BaziloComponents.inputPaddingInline, vertical = BaziloTheme.spacing.sm)
            .semantics { contentDescription = placeholder },
        textStyle = BaziloTheme.typography.bodySmall.copy(color = colors.text),
        singleLine = true,
        cursorBrush = SolidColor(colors.primary),
        decorationBox = { inner ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) {
                    Text(placeholder, style = BaziloTheme.typography.bodySmall, color = colors.textMuted)
                }
                inner()
            }
        },
    )
}

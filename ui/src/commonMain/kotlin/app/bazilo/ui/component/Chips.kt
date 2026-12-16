package app.bazilo.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import app.bazilo.ui.audio.LocalAudio
import app.bazilo.ui.audio.Sound
import app.bazilo.ui.theme.BaziloBorder
import app.bazilo.ui.theme.BaziloComponents
import app.bazilo.ui.theme.BaziloShapes
import app.bazilo.ui.theme.BaziloSpacing
import app.bazilo.ui.theme.BaziloTheme

@Composable
fun BaziloFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = BaziloTheme.colors
    val audio = LocalAudio.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shape = BaziloShapes.pill
    val background = if (selected) colors.primary else colors.surface
    val content = if (selected) colors.onPrimary else colors.text
    Row(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.4f)
            .baziloPressScale(interaction)
            .baziloFocusRing(interaction, shape)
            .widthIn(min = BaziloComponents.minimumTouchTarget)
            .heightIn(min = BaziloComponents.minimumTouchTarget)
            .clip(shape)
            .background(background)
            .then(
                if (selected) {
                    Modifier
                } else {
                    Modifier.border(BaziloBorder.control, colors.outline, shape)
                },
            )
            .drawWithContent {
                drawContent()
                if (pressed) drawRect(colors.pressedOverlay)
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Checkbox,
                enabled = enabled,
                onClick = {
                    audio.play(Sound.TAP_SOFT)
                    onClick()
                },
            )
            .semantics { this.selected = selected }
            .padding(horizontal = BaziloSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BaziloSpacing.xs),
    ) {
        if (selected) {
            BaziloIcon(
                icon = BaziloIcon.Check,
                contentDescription = null,
                tint = content,
                size = BaziloComponents.iconSize,
            )
        }
        Text(label, style = BaziloTheme.typography.caption, color = content)
    }
}

package app.bazilo.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.bazilo.ui.theme.BaziloBorder
import app.bazilo.ui.theme.BaziloComponents
import app.bazilo.ui.theme.BaziloShapes
import app.bazilo.ui.theme.BaziloSpacing
import app.bazilo.ui.theme.BaziloTheme

@Composable
fun BaziloPlayerAvatar(
    name: String,
    background: Color,
    content: Color,
    modifier: Modifier = Modifier,
    size: Dp = BaziloComponents.avatarSize,
    contentDescription: String? = name.ifBlank { "Unnamed player" },
) {
    val fontScale = LocalDensity.current.fontScale
    val resolved = size * fontScale.coerceAtLeast(1f)
    val description = if (contentDescription != null) {
        Modifier.semantics { this.contentDescription = contentDescription }
    } else {
        Modifier.clearAndSetSemantics {}
    }
    Box(
        modifier = modifier
            .size(resolved)
            .clip(BaziloShapes.avatar(resolved))
            .background(background)
            .then(description),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?",
            // Big avatars (a pass-the-phone gate) get an initial to match; small ones keep the label size.
            style = if (size >= 56.dp) {
                with(LocalDensity.current) { (size * 0.42f).toSp() }.let { BaziloTheme.typography.titleLarge.copy(fontSize = it, lineHeight = it) }
            } else {
                BaziloTheme.typography.label
            },
            color = content,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun BaziloTeamIndicator(
    name: String,
    memberCount: Int,
    background: Color,
    content: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BaziloTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shape = BaziloShapes.card
    Row(
        modifier = modifier
            .baziloPressScale(interaction)
            .baziloFocusRing(interaction, shape)
            .heightIn(min = BaziloComponents.minimumTouchTarget)
            .clip(shape)
            .background(colors.surface)
            .border(
                width = if (selected) BaziloBorder.selected else BaziloBorder.control,
                color = if (selected) colors.primary else colors.outline,
                shape = shape,
            )
            .drawWithContent {
                drawContent()
                if (pressed) drawRect(colors.pressedOverlay)
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Checkbox,
                onClick = onClick,
            )
            .semantics { this.selected = selected }
            .padding(horizontal = BaziloSpacing.sm, vertical = BaziloSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BaziloSpacing.xs),
    ) {
        BaziloPlayerAvatar(
            name = name,
            background = background,
            content = content,
            contentDescription = null,
        )
        Column(modifier = Modifier.weight(1f, fill = false)) {
            Text(name, style = BaziloTheme.typography.label, color = colors.text)
            Text(
                "$memberCount players",
                style = BaziloTheme.typography.caption,
                color = colors.textMuted,
            )
        }
        if (selected) {
            BaziloIcon(
                icon = BaziloIcon.Check,
                contentDescription = null,
                tint = colors.primary,
                size = BaziloComponents.feedbackIconSize,
            )
        }
    }
}

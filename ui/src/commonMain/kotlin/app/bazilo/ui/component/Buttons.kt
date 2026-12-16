package app.bazilo.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import app.bazilo.ui.audio.LocalAudio
import app.bazilo.ui.audio.Sound
import app.bazilo.ui.theme.BaziloBorder
import app.bazilo.ui.theme.BaziloComponents
import app.bazilo.ui.theme.BaziloShapes
import app.bazilo.ui.theme.BaziloTheme

@Composable
fun BaziloPrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    BaziloButton(
        label = label,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        fill = BaziloTheme.colors.primary,
        content = BaziloTheme.colors.onPrimary,
        border = null,
        sound = Sound.TAP,
    )
}

@Composable
fun BaziloSecondaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    sound: Sound = Sound.TAP,
) {
    BaziloButton(
        label = label,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        sound = sound,
        fill = Color.Transparent,
        content = BaziloTheme.colors.primary,
        border = BaziloTheme.colors.primary,
    )
}

@Composable
fun BaziloIconButton(
    icon: BaziloIcon,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    sound: Sound = Sound.TAP,
) {
    val colors = BaziloTheme.colors
    val audio = LocalAudio.current
    val interaction = remember { MutableInteractionSource() }
    val shape = BaziloShapes.pill
    Box(
        modifier = modifier
            .baziloPressScale(interaction)
            .baziloFocusRing(interaction, shape)
            .size(BaziloComponents.iconButtonMinSize)
            .clip(shape)
            .background(if (enabled) colors.surface else colors.disabledContainer)
            .border(
                width = BaziloBorder.control,
                color = if (enabled) colors.outline else colors.disabledContent,
                shape = shape,
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    audio.play(sound)
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        BaziloIcon(
            icon = icon,
            contentDescription = contentDescription,
            tint = if (enabled) colors.text else colors.disabledContent,
        )
    }
}

@Composable
private fun BaziloButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    fill: Color,
    content: Color,
    border: Color?,
    sound: Sound,
) {
    val colors = BaziloTheme.colors
    val audio = LocalAudio.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shape = BaziloShapes.pill
    val background = if (enabled) fill else colors.disabledContainer
    val foreground = if (enabled) content else colors.disabledContent
    val outline = if (enabled) border else null
    Box(
        modifier = modifier
            .baziloPressScale(interaction)
            .baziloFocusRing(interaction, shape)
            .widthIn(min = BaziloComponents.minimumTouchTarget)
            .heightIn(min = BaziloComponents.buttonMinHeight)
            .clip(shape)
            .background(background)
            .then(
                if (outline != null) {
                    Modifier.border(BaziloBorder.control, outline, shape)
                } else {
                    Modifier
                },
            )
            .drawWithContent {
                drawContent()
                if (pressed && enabled) drawRect(colors.pressedOverlay)
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    audio.play(sound)
                    onClick()
                },
            )
            .padding(PaddingValues(horizontal = BaziloComponents.buttonPaddingInline)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = BaziloTheme.typography.label,
            color = foreground,
            textAlign = TextAlign.Center,
        )
    }
}

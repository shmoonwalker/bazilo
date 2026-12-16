package app.bazilo.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import app.bazilo.ui.audio.LocalAudio
import app.bazilo.ui.audio.Sound
import app.bazilo.ui.theme.BaziloAccessibility
import app.bazilo.ui.theme.BaziloComponents
import app.bazilo.ui.theme.BaziloElevation
import app.bazilo.ui.theme.BaziloShapes
import app.bazilo.ui.theme.BaziloSpacing
import app.bazilo.ui.theme.BaziloTheme

enum class BaziloDestination(val label: String, val icon: BaziloIcon) {
    Home("Home", BaziloIcon.Home),
    Explore("Explore", BaziloIcon.Explore),
    Party("Party", BaziloIcon.Party),
    Library("Library", BaziloIcon.Library),
}

@Composable
fun BaziloTopBar(
    title: String,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = BaziloComponents.iconButtonMinSize),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BaziloSpacing.xs),
    ) {
        Text(
            text = title,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
            style = BaziloTheme.typography.headline,
            color = BaziloTheme.colors.text,
        )
        BaziloIconButton(
            icon = BaziloIcon.Settings,
            contentDescription = "Settings",
            onClick = onSettings,
        )
    }
}

@Composable
fun BaziloBottomBar(
    selected: BaziloDestination,
    onSelect: (BaziloDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BaziloTheme.colors
    val twoColumns = LocalDensity.current.fontScale >= BaziloAccessibility.textScaleTest
    val shape = BaziloShapes.navigation
    val items = BaziloDestination.entries
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = BaziloElevation.raisedY,
                shape = shape,
                ambientColor = colors.shadowRaised,
                spotColor = colors.shadowRaised,
            )
            .clip(shape)
            .background(colors.surface)
            .padding(BaziloSpacing.xs),
        verticalArrangement = Arrangement.spacedBy(BaziloSpacing.xxs),
    ) {
        if (twoColumns) {
            items.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(BaziloSpacing.xxs)) {
                    row.forEach { destination ->
                        DestinationItem(
                            destination = destination,
                            selected = destination == selected,
                            onSelect = onSelect,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(BaziloSpacing.xxs)) {
                items.forEach { destination ->
                    DestinationItem(
                        destination = destination,
                        selected = destination == selected,
                        onSelect = onSelect,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun DestinationItem(
    destination: BaziloDestination,
    selected: Boolean,
    onSelect: (BaziloDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BaziloTheme.colors
    val audio = LocalAudio.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shape = BaziloShapes.navigationActive
    val content = if (selected) colors.onPrimaryContainer else colors.textMuted
    Column(
        modifier = modifier
            .baziloPressScale(interaction)
            .baziloFocusRing(interaction, shape)
            .heightIn(min = BaziloComponents.navigationItemMinHeight)
            .clip(shape)
            .background(if (selected) colors.primaryContainer else androidx.compose.ui.graphics.Color.Transparent)
            .drawWithContent {
                drawContent()
                if (pressed) drawRect(colors.pressedOverlay)
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Tab,
                onClick = {
                    audio.play(Sound.TAP_SOFT)
                    onSelect(destination)
                },
            )
            .semantics { this.selected = selected }
            .padding(horizontal = BaziloSpacing.xxs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(BaziloSpacing.xs, Alignment.CenterVertically),
    ) {
        BaziloIcon(
            icon = destination.icon,
            contentDescription = null,
            tint = content,
            size = BaziloComponents.navigationIconSize,
            strokeUnits = if (selected) {
                BaziloComponents.navigationSelectedStrokeUnits
            } else {
                BaziloComponents.iconStrokeUnits
            },
        )
        Text(
            text = destination.label,
            style = BaziloTheme.typography.navigation,
            color = content,
            textAlign = TextAlign.Center,
        )
    }
}

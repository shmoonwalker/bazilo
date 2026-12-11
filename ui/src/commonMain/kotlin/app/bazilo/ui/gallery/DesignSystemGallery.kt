package app.bazilo.ui.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.semantics
import app.bazilo.ui.component.BaziloBottomBar
import app.bazilo.ui.component.BaziloCategoryCard
import app.bazilo.ui.component.BaziloDestination
import app.bazilo.ui.component.BaziloDialog
import app.bazilo.ui.component.BaziloEmptyState
import app.bazilo.ui.component.BaziloFilterChip
import app.bazilo.ui.component.BaziloGameCard
import app.bazilo.ui.component.BaziloIcon
import app.bazilo.ui.component.BaziloPlayerAvatar
import app.bazilo.ui.component.BaziloPrimaryButton
import app.bazilo.ui.component.BaziloSecondaryButton
import app.bazilo.ui.component.BaziloTeamIndicator
import app.bazilo.ui.component.BaziloTopBar
import app.bazilo.ui.theme.BaziloComponents
import app.bazilo.ui.theme.BaziloSpacing
import app.bazilo.ui.theme.BaziloTheme
import app.bazilo.ui.theme.BaziloThemeMode
import app.bazilo.ui.theme.StatusColors

@Composable
fun ColumnScope.DesignSystemGallery(
    mode: BaziloThemeMode,
    onModeChange: (BaziloThemeMode) -> Unit,
    reducedMotionOverride: Boolean?,
    onReducedMotionOverrideChange: (Boolean?) -> Unit,
) {
    var showDialog by remember { mutableStateOf(false) }
    var destination by remember { mutableStateOf(BaziloDestination.Home) }
    var filters by remember { mutableStateOf(setOf("Short")) }
    var team by remember { mutableStateOf("Team Plum") }

    Section(title = "Theme") {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(BaziloSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(BaziloSpacing.xs),
        ) {
            BaziloThemeMode.entries.forEach { option ->
                BaziloFilterChip(
                    label = option.name,
                    selected = mode == option,
                    onClick = { onModeChange(option) },
                )
            }
        }
    }
    Section(title = "Motion") {
        val motion = BaziloTheme.motion
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(BaziloSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(BaziloSpacing.xs),
        ) {
            BaziloFilterChip(
                label = "System motion",
                selected = reducedMotionOverride == null,
                onClick = { onReducedMotionOverrideChange(null) },
            )
            BaziloFilterChip(
                label = "Reduced motion",
                selected = reducedMotionOverride == true,
                onClick = { onReducedMotionOverrideChange(true) },
            )
        }
        Text(
            text = if (motion.pressDuration == 0) {
                "Press scale stays at 1. Duration is 0 ms."
            } else {
                "Press scales to ${motion.pressScale} for ${motion.pressDuration} ms."
            },
            style = BaziloTheme.typography.caption,
            color = BaziloTheme.colors.textMuted,
        )
    }
    Section(title = "Buttons") {
        BaziloPrimaryButton(label = "Let's play", onClick = { showDialog = true })
        BaziloSecondaryButton(label = "Not now", onClick = {})
        BaziloPrimaryButton(label = "Can't start yet", onClick = {}, enabled = false)
        BaziloSecondaryButton(label = "Unavailable", onClick = {}, enabled = false)
    }
    Section(title = "Game card") {
        BaziloGameCard(
            name = "Sample game",
            metadata = "4–8 players · 15 min",
            onClick = {},
            modifier = Modifier.fillMaxWidth(),
        )
    }
    Section(title = "Categories") {
        BaziloCategoryCard(name = "Party games", count = 4, onClick = {})
        BaziloCategoryCard(name = "Icebreakers", count = 3, onClick = {})
    }
    Section(title = "Filters") {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(BaziloSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(BaziloSpacing.xs),
        ) {
            listOf("Short", "Teams", "Easy").forEach { label ->
                BaziloFilterChip(
                    label = label,
                    selected = label in filters,
                    onClick = {
                        filters = if (label in filters) filters - label else filters + label
                    },
                )
            }
        }
    }
    Section(title = "Players") {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(BaziloSpacing.md),
            verticalArrangement = Arrangement.spacedBy(BaziloSpacing.sm),
        ) {
            Player(name = "Mina", background = BaziloTheme.colors.primary, content = BaziloTheme.colors.onPrimary)
            Player(name = "Luis", background = BaziloTheme.colors.accent, content = BaziloTheme.colors.onAccent)
            Player(name = "Sam", background = BaziloTheme.colors.secondary, content = BaziloTheme.colors.onSecondary)
            Player(name = "Noor", background = BaziloTheme.colors.primaryContainer, content = BaziloTheme.colors.onPrimaryContainer)
        }
    }
    Section(title = "Teams") {
        BaziloTeamIndicator(
            name = "Team Plum",
            memberCount = 2,
            background = BaziloTheme.colors.primary,
            content = BaziloTheme.colors.onPrimary,
            selected = team == "Team Plum",
            onClick = { team = "Team Plum" },
            modifier = Modifier.fillMaxWidth(),
        )
        BaziloTeamIndicator(
            name = "Team Lime",
            memberCount = 2,
            background = BaziloTheme.colors.accent,
            content = BaziloTheme.colors.onAccent,
            selected = team == "Team Lime",
            onClick = { team = "Team Lime" },
            modifier = Modifier.fillMaxWidth(),
        )
    }
    Section(title = "Status") {
        StatusLine(BaziloIcon.Check, "Group ready", BaziloTheme.colors.success)
        StatusLine(BaziloIcon.Warning, "Add at least two players", BaziloTheme.colors.warning)
        StatusLine(BaziloIcon.Error, "Enter a name to continue", BaziloTheme.colors.error)
        StatusLine(BaziloIcon.Information, "Available offline", BaziloTheme.colors.information)
    }
    Section(title = "Empty state") {
        BaziloEmptyState(
            title = "Save games you love",
            message = "Your played games will appear here.",
            actionLabel = "Explore games",
            onAction = { showDialog = true },
        )
    }
    Section(title = "Top bar") {
        BaziloTopBar(title = "Sample", onSettings = { showDialog = true })
    }
    Section(title = "Navigation") {
        BaziloBottomBar(selected = destination, onSelect = { destination = it })
    }
    Section(title = "Party table") {
        PartyTableGallery()
    }
    Section(title = "App shell") {
        ShellGallery()
    }

    if (showDialog) {
        BaziloDialog(
            title = "Start a new game?",
            message = "This replaces your saved game.",
            confirmLabel = "Replace and start",
            dismissLabel = "Cancel",
            onConfirm = { showDialog = false },
            onDismiss = { showDialog = false },
        )
    }
}

@Composable
private fun ColumnScope.Section(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(BaziloSpacing.sm),
    ) {
        Text(
            text = title,
            style = BaziloTheme.typography.eyebrow,
            color = BaziloTheme.colors.textMuted,
        )
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(BaziloSpacing.sm),
            content = content,
        )
    }
}

@Composable
private fun Player(name: String, background: androidx.compose.ui.graphics.Color, content: androidx.compose.ui.graphics.Color) {
    Column(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(BaziloSpacing.xs),
    ) {
        BaziloPlayerAvatar(
            name = name,
            background = background,
            content = content,
            size = BaziloComponents.avatarLargeSize,
            contentDescription = null,
        )
        Text(name, style = BaziloTheme.typography.caption, color = BaziloTheme.colors.text)
    }
}

@Composable
private fun StatusLine(icon: app.bazilo.ui.component.BaziloIcon, label: String, colors: StatusColors) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(BaziloComponents.feedbackRadius))
            .background(colors.container)
            .padding(BaziloComponents.feedbackPadding),
        horizontalArrangement = Arrangement.spacedBy(BaziloComponents.feedbackGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BaziloIcon(
            icon = icon,
            contentDescription = null,
            tint = colors.foreground,
            size = BaziloComponents.feedbackIconSize,
        )
        Text(label, style = BaziloTheme.typography.bodySmall, color = colors.onContainer)
    }
}

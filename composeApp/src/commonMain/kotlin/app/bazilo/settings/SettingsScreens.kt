package app.bazilo.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.bazilo.AppContainer
import app.bazilo.core.Preferences
import app.bazilo.core.ThemeMode
import app.bazilo.label
import app.bazilo.ui.SectionHeading
import app.bazilo.ui.component.BaziloDialog
import app.bazilo.ui.component.BaziloFilterChip
import app.bazilo.ui.component.BaziloSecondaryButton
import app.bazilo.ui.theme.BaziloComponents
import app.bazilo.ui.theme.BaziloScreen
import app.bazilo.ui.theme.BaziloSpacing
import app.bazilo.ui.theme.BaziloTheme
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    app: AppContainer,
    onPrivacy: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val preferences by app.preferences.data.collectAsState(initial = Preferences())
    val view = preferences.toSettingsViewState()
    val privacyOptionsRequired by app.ads.service.privacyOptionsRequired.collectAsState()
    val scope = rememberCoroutineScope()
    var pendingConfirm by remember { mutableStateOf<SettingsConfirmAction?>(null) }

    Column(
        modifier
            .fillMaxSize()
            .background(BaziloTheme.colors.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = BaziloScreen.paddingInline, vertical = BaziloSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(BaziloSpacing.md),
    ) {
        BaziloSecondaryButton(label = "Back", onClick = onBack)
        SectionHeading("Settings")

        SettingsSection("Theme") {
            Text(
                text = "Applies immediately. Navigation and any game in progress stay as they are.",
                style = BaziloTheme.typography.caption,
                color = BaziloTheme.colors.textMuted,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(BaziloSpacing.xs)) {
                ThemeMode.entries.forEach { mode ->
                    BaziloFilterChip(
                        label = mode.label(),
                        selected = view.theme == mode,
                        onClick = {
                            scope.launch {
                                app.preferences.update { it.copy(theme = mode) }
                            }
                        },
                        modifier = Modifier.semantics {
                            contentDescription = "Theme ${mode.label()}" +
                                if (view.theme == mode) ", selected" else ""
                        },
                    )
                }
            }
        }

        SettingsSection("Sound, music and vibration") {
            PreferenceToggle(
                label = "Sounds",
                enabled = view.sound,
                onToggle = {
                    scope.launch {
                        app.preferences.update { it.copy(sound = !it.sound) }
                    }
                },
            )
            PreferenceToggle(
                label = "Music",
                enabled = view.music,
                onToggle = {
                    scope.launch {
                        app.preferences.update { it.copy(music = !it.music) }
                    }
                },
            )
            PreferenceToggle(
                label = "Vibration",
                enabled = view.vibration,
                onToggle = {
                    scope.launch {
                        app.preferences.update { it.copy(vibration = !it.vibration) }
                    }
                },
            )
        }

        SettingsSection("Privacy") {
            BaziloSecondaryButton(
                label = "Privacy and ad choices",
                onClick = onPrivacy,
                modifier = Modifier.fillMaxWidth(),
            )
            // Only where the consent SDK requires it (EEA/UK/Switzerland).
            if (privacyOptionsRequired) {
                BaziloSecondaryButton(
                    label = "Privacy choices",
                    onClick = app.ads.service::showPrivacyOptions,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        SettingsSection("Local data") {
            BaziloSecondaryButton(
                label = "Clear history",
                onClick = { pendingConfirm = SettingsConfirmAction.ClearHistory },
                modifier = Modifier.fillMaxWidth(),
            )
            BaziloSecondaryButton(
                label = "Reset all local data",
                onClick = { pendingConfirm = SettingsConfirmAction.ResetAllLocalData },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        SettingsSection("About") {
            Text(
                text = "${view.appName} ${view.appVersion}",
                modifier = Modifier.semantics {
                    contentDescription = "App ${view.appName} version ${view.appVersion}"
                    heading()
                },
                style = BaziloTheme.typography.titleSmall,
                color = BaziloTheme.colors.text,
            )
            Text(
                text = view.fontLicences,
                style = BaziloTheme.typography.caption,
                color = BaziloTheme.colors.textMuted,
            )
        }
    }

    pendingConfirm?.let { action ->
        BaziloDialog(
            title = action.title(),
            message = action.message(),
            confirmLabel = action.confirmLabel(),
            dismissLabel = "Cancel",
            onConfirm = {
                scope.launch {
                    when (action) {
                        SettingsConfirmAction.ClearHistory -> app.history.clear()
                        SettingsConfirmAction.ResetAllLocalData -> app.resetLocalData()
                    }
                    pendingConfirm = null
                }
            },
            onDismiss = { pendingConfirm = null },
        )
    }
}

@Composable
fun PrivacyPlaceholderScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxSize()
            .background(BaziloTheme.colors.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = BaziloScreen.paddingInline, vertical = BaziloSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(BaziloSpacing.md),
    ) {
        BaziloSecondaryButton(label = "Back", onClick = onBack)
        SectionHeading("Privacy and ad choices")
        Text(
            text = "Privacy policy, consent and ad choices will appear here. Ads and consent are handled in later work (#43 / #45).",
            style = BaziloTheme.typography.body,
            color = BaziloTheme.colors.textMuted,
        )
        Text(
            text = "Bazilo works offline. No account is required. Local data stays on this device until you clear it in Settings.",
            style = BaziloTheme.typography.body,
            color = BaziloTheme.colors.text,
        )
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(BaziloSpacing.xs)) {
        Text(
            text = title,
            modifier = Modifier.semantics { heading() },
            style = BaziloTheme.typography.titleSmall,
            color = BaziloTheme.colors.text,
        )
        content()
    }
}

@Composable
private fun PreferenceToggle(
    label: String,
    enabled: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = BaziloComponents.minimumTouchTarget),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = BaziloTheme.typography.body,
            color = BaziloTheme.colors.text,
            modifier = Modifier.weight(1f),
        )
        BaziloFilterChip(
            label = if (enabled) "On" else "Off",
            selected = enabled,
            onClick = onToggle,
            modifier = Modifier.semantics {
                contentDescription = "$label ${if (enabled) "on" else "off"}. Double tap to toggle."
            },
        )
    }
}

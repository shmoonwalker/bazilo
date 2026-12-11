package app.bazilo.settings

import app.bazilo.AppConfig
import app.bazilo.core.Preferences
import app.bazilo.core.ThemeMode

/** Snapshot of Settings UI (S18) derived from [Preferences] — no domain writes here. */
data class SettingsViewState(
    val theme: ThemeMode,
    val sound: Boolean,
    val music: Boolean,
    val vibration: Boolean,
    val appName: String = AppConfig.NAME,
    val appVersion: String = AppConfig.VERSION,
    val fontLicences: String = AppConfig.FONT_LICENCES,
)

fun Preferences.toSettingsViewState(): SettingsViewState = SettingsViewState(
    theme = theme,
    sound = sound,
    music = music,
    vibration = vibration,
)

enum class SettingsConfirmAction {
    ClearHistory,
    ResetAllLocalData,
}

fun SettingsConfirmAction.title(): String = when (this) {
    SettingsConfirmAction.ClearHistory -> "Clear history?"
    SettingsConfirmAction.ResetAllLocalData -> "Reset all local data?"
}

fun SettingsConfirmAction.message(): String = when (this) {
    SettingsConfirmAction.ClearHistory ->
        "This removes your recently played list. Favorites and the current group stay. You can't undo this."

    SettingsConfirmAction.ResetAllLocalData ->
        "This clears preferences, favorites, history, the current group and any saved game. You can't undo this."
}

fun SettingsConfirmAction.confirmLabel(): String = when (this) {
    SettingsConfirmAction.ClearHistory -> "Clear history"
    SettingsConfirmAction.ResetAllLocalData -> "Reset everything"
}

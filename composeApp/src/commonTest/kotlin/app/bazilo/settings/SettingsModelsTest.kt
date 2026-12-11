package app.bazilo.settings

import app.bazilo.AppConfig
import app.bazilo.core.Preferences
import app.bazilo.core.ThemeMode
import app.bazilo.toBaziloThemeMode
import app.bazilo.toThemeMode
import app.bazilo.ui.theme.BaziloThemeMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SettingsModelsTest {
    @Test
    fun preferencesMapToViewStateWithAppConfig() {
        val view = Preferences(theme = ThemeMode.DARK, sound = false, music = true, vibration = true).toSettingsViewState()
        assertEquals(ThemeMode.DARK, view.theme)
        assertEquals(false, view.sound)
        assertEquals(true, view.music)
        assertEquals(true, view.vibration)
        assertEquals(AppConfig.NAME, view.appName)
        assertEquals(AppConfig.VERSION, view.appVersion)
        assertTrue(view.fontLicences.contains("Outfit"))
        assertTrue(view.fontLicences.contains("DM Sans"))
        assertTrue(view.fontLicences.contains("Open Font License"))
    }

    @Test
    fun themeModeRoundTripsToBaziloTheme() {
        ThemeMode.entries.forEach { mode ->
            assertEquals(mode, mode.toBaziloThemeMode().toThemeMode())
        }
        assertEquals(BaziloThemeMode.System, ThemeMode.SYSTEM.toBaziloThemeMode())
        assertEquals(BaziloThemeMode.Light, ThemeMode.LIGHT.toBaziloThemeMode())
        assertEquals(BaziloThemeMode.Dark, ThemeMode.DARK.toBaziloThemeMode())
    }

    @Test
    fun destructiveConfirmCopyExplainsImpact() {
        assertTrue(SettingsConfirmAction.ClearHistory.message().contains("recently played"))
        assertTrue(SettingsConfirmAction.ResetAllLocalData.message().contains("saved game"))
        assertEquals("Clear history", SettingsConfirmAction.ClearHistory.confirmLabel())
        assertEquals("Reset everything", SettingsConfirmAction.ResetAllLocalData.confirmLabel())
    }
}

package app.bazilo.ui.theme

import kotlin.test.Test
import kotlin.test.assertEquals

class TokenColorTest {
    @Test
    fun sixDigitHexIsOpaqueSrgb() {
        val color = tokenColor("#F5EEF5")
        assertEquals(0xF5 / 255f, color.red, 0.0001f)
        assertEquals(0xEE / 255f, color.green, 0.0001f)
        assertEquals(0xF5 / 255f, color.blue, 0.0001f)
        assertEquals(1f, color.alpha, 0.0001f)
        assertEquals(color, BaziloLightColors.background)
    }

    @Test
    fun eightDigitHexMovesAlphaFromTheEnd() {
        val lightScrim = tokenColor("#21172999")
        assertEquals(0x21 / 255f, lightScrim.red, 0.0001f)
        assertEquals(0x17 / 255f, lightScrim.green, 0.0001f)
        assertEquals(0x29 / 255f, lightScrim.blue, 0.0001f)
        assertEquals(0x99 / 255f, lightScrim.alpha, 0.0001f)
        assertEquals(lightScrim, BaziloLightColors.scrim)

        val darkScrim = tokenColor("#17121DAD")
        assertEquals(0x17 / 255f, darkScrim.red, 0.0001f)
        assertEquals(0x12 / 255f, darkScrim.green, 0.0001f)
        assertEquals(0x1D / 255f, darkScrim.blue, 0.0001f)
        assertEquals(0xAD / 255f, darkScrim.alpha, 0.0001f)
        assertEquals(darkScrim, BaziloDarkColors.scrim)
    }

    @Test
    fun primaryAndDisabledPairsMatchTokens() {
        assertEquals(tokenColor("#92436E"), BaziloLightColors.primary)
        assertEquals(tokenColor("#FFFFFF"), BaziloLightColors.onPrimary)
        assertEquals(tokenColor("#EFB1D1"), BaziloDarkColors.primary)
        assertEquals(tokenColor("#322037"), BaziloDarkColors.onPrimary)
        assertEquals(tokenColor("#34233C14"), BaziloLightColors.pressedOverlay)
        assertEquals(tokenColor("#FFFFFF14"), BaziloDarkColors.pressedOverlay)
        assertEquals(tokenColor("#A7E8BA"), BaziloDarkColors.success.foreground)
        assertEquals(tokenColor("#E8ABC8"), BaziloIllustration.pink)
    }
}

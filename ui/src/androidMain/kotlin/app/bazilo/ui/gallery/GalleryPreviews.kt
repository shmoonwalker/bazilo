package app.bazilo.ui.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import app.bazilo.ui.theme.BaziloScreen
import app.bazilo.ui.theme.BaziloSpacing
import app.bazilo.ui.theme.BaziloTheme
import app.bazilo.ui.theme.BaziloThemeMode

@Preview(name = "Light", showBackground = true, widthDp = 390, heightDp = 4400)
@Composable
private fun GalleryLightPreview() {
    GalleryPreview(BaziloThemeMode.Light)
}

@Preview(name = "Dark", showBackground = true, widthDp = 390, heightDp = 4400)
@Composable
private fun GalleryDarkPreview() {
    GalleryPreview(BaziloThemeMode.Dark)
}

@Composable
private fun GalleryPreview(mode: BaziloThemeMode) {
    BaziloTheme(mode = mode, reducedMotion = false) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(BaziloTheme.colors.background)
                .padding(horizontal = BaziloScreen.paddingInline)
                .padding(top = BaziloSpacing.lg, bottom = BaziloSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(BaziloScreen.sectionGap),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "Bazilo",
                style = BaziloTheme.typography.display,
                color = BaziloTheme.colors.text,
                textAlign = TextAlign.Center,
            )
            Text(
                "The best stories happen between turns.",
                style = BaziloTheme.typography.title,
                color = BaziloTheme.colors.text,
                textAlign = TextAlign.Center,
            )
            DesignSystemGallery(
                mode = mode,
                onModeChange = {},
                reducedMotionOverride = false,
                onReducedMotionOverrideChange = {},
            )
        }
    }
}

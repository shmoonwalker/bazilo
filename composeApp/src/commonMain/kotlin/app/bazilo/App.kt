package app.bazilo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import app.bazilo.ui.gallery.DesignSystemGallery
import app.bazilo.ui.theme.BaziloScreen
import app.bazilo.ui.theme.BaziloSpacing
import app.bazilo.ui.theme.BaziloTheme
import app.bazilo.ui.theme.BaziloThemeMode

@Composable
fun App() {
    var mode by remember { mutableStateOf(BaziloThemeMode.System) }
    var reducedMotionOverride by remember { mutableStateOf<Boolean?>(null) }
    BaziloTheme(mode = mode, reducedMotion = reducedMotionOverride) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BaziloTheme.colors.background)
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = BaziloScreen.paddingInline)
                .padding(top = BaziloSpacing.lg, bottom = BaziloSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(BaziloScreen.sectionGap),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "Bazilo",
                    modifier = Modifier.semantics { heading() },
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
            }
            DesignSystemGallery(
                mode = mode,
                onModeChange = { mode = it },
                reducedMotionOverride = reducedMotionOverride,
                onReducedMotionOverrideChange = { reducedMotionOverride = it },
            )
        }
    }
}

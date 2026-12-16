package app.bazilo.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.bazilo.ui.audio.LocalAudio
import app.bazilo.ui.audio.Sound
import app.bazilo.ui.theme.BaziloComponents
import app.bazilo.ui.theme.BaziloElevation
import app.bazilo.ui.theme.BaziloScreen
import app.bazilo.ui.theme.BaziloShapes
import app.bazilo.ui.theme.BaziloSpacing
import app.bazilo.ui.theme.BaziloTheme

@Composable
fun BaziloDialog(
    title: String,
    message: String,
    confirmLabel: String,
    dismissLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = BaziloTheme.colors
    val audio = LocalAudio.current
    val dismiss = {
        audio.play(Sound.BACK)
        onDismiss()
    }
    Dialog(
        onDismissRequest = dismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
        ),
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val cardMaxHeight = this.maxHeight - BaziloSpacing.lg * 2
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.scrim)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = dismiss,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier
                        .padding(horizontal = BaziloScreen.paddingInline)
                        .fillMaxWidth()
                        .heightIn(max = cardMaxHeight)
                        .shadow(
                            elevation = BaziloElevation.overlayY,
                            shape = BaziloShapes.card,
                            ambientColor = colors.shadowOverlay,
                            spotColor = colors.shadowOverlay,
                        )
                        .clip(BaziloShapes.card)
                        .background(colors.surfaceRaised)
                        .pointerInput(Unit) { detectTapGestures { } }
                        .verticalScroll(rememberScrollState())
                        .padding(BaziloSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(BaziloSpacing.md),
                ) {
                    Text(
                        text = title,
                        modifier = Modifier.semantics { heading() },
                        style = BaziloTheme.typography.title,
                        color = colors.text,
                    )
                    Text(
                        text = message,
                        style = BaziloTheme.typography.body,
                        color = colors.text,
                    )
                    BaziloPrimaryButton(
                        label = confirmLabel,
                        onClick = onConfirm,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    BaziloSecondaryButton(
                        label = dismissLabel,
                        onClick = onDismiss,
                        sound = Sound.BACK,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
fun BaziloEmptyState(
    title: String,
    message: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BaziloTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(BaziloSpacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(BaziloSpacing.sm),
    ) {
        BaziloIcon(
            icon = BaziloIcon.Library,
            contentDescription = null,
            tint = colors.textMuted,
            modifier = Modifier.padding(bottom = BaziloSpacing.xs),
        )
        Text(
            text = title,
            modifier = Modifier.semantics { heading() },
            style = BaziloTheme.typography.title,
            color = colors.text,
            textAlign = TextAlign.Center,
        )
        Text(
            text = message,
            style = BaziloTheme.typography.body,
            color = colors.textMuted,
            textAlign = TextAlign.Center,
        )
        BaziloPrimaryButton(
            label = actionLabel,
            onClick = onAction,
            modifier = Modifier.padding(top = BaziloSpacing.xs),
        )
    }
}

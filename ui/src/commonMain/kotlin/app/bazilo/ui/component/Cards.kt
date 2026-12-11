package app.bazilo.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import app.bazilo.ui.theme.BaziloComponents
import app.bazilo.ui.theme.BaziloIllustration
import app.bazilo.ui.theme.BaziloShapes
import app.bazilo.ui.theme.BaziloTheme

@Composable
fun BaziloGameCard(
    name: String,
    metadata: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BaziloTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shape = BaziloShapes.gameCard
    Column(
        modifier = modifier
            .baziloPressScale(interaction)
            .baziloFocusRing(interaction, shape)
            .heightIn(min = BaziloComponents.minimumTouchTarget)
            .clip(shape)
            .background(colors.surface)
            .drawWithContent {
                drawContent()
                if (pressed) drawRect(colors.pressedOverlay)
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        PlaceholderArtwork(
            modifier = Modifier
                .fillMaxWidth()
                .height(BaziloComponents.avatarLargeSize * 2)
                .background(colors.secondary),
        )
        Column(
            modifier = Modifier.padding(BaziloComponents.gameCardPadding),
            verticalArrangement = Arrangement.spacedBy(BaziloComponents.gameCardGap),
        ) {
            Text(name, style = BaziloTheme.typography.titleSmall, color = colors.text)
            Text(metadata, style = BaziloTheme.typography.caption, color = colors.textMuted)
        }
    }
}

@Composable
fun BaziloCategoryCard(
    name: String,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BaziloTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shape = BaziloShapes.card
    Column(
        modifier = modifier
            .baziloPressScale(interaction)
            .baziloFocusRing(interaction, shape)
            .fillMaxWidth()
            .heightIn(min = BaziloComponents.categoryMinHeight)
            .clip(shape)
            .background(colors.surfaceVariant)
            .drawWithContent {
                drawContent()
                if (pressed) drawRect(colors.pressedOverlay)
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(BaziloComponents.categoryPadding),
        verticalArrangement = Arrangement.spacedBy(BaziloTheme.spacing.xxs),
        horizontalAlignment = Alignment.Start,
    ) {
        Text(name, style = BaziloTheme.typography.caption, color = colors.text)
        Text(if (count == 1) "1 game" else "$count games", style = BaziloTheme.typography.caption, color = colors.textMuted)
    }
}

@Composable
private fun PlaceholderArtwork(modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(
        modifier.clearAndSetSemantics {},
    ) {
        drawCompanion(
            color = BaziloIllustration.plum,
            topLeft = Offset(size.width * 0.12f, size.height * 0.22f),
            oval = Size(size.width * 0.30f, size.height * 0.62f),
        )
        drawCompanion(
            color = BaziloIllustration.lime,
            topLeft = Offset(size.width * 0.36f, size.height * 0.30f),
            oval = Size(size.width * 0.28f, size.height * 0.52f),
        )
        drawCompanion(
            color = BaziloIllustration.pink,
            topLeft = Offset(size.width * 0.58f, size.height * 0.18f),
            oval = Size(size.width * 0.24f, size.height * 0.46f),
        )
    }
}

private fun DrawScope.drawCompanion(color: androidx.compose.ui.graphics.Color, topLeft: Offset, oval: Size) {
    drawOval(color, topLeft = topLeft, size = oval)
    val eye = Size(oval.width * 0.16f, oval.height * 0.16f)
    val eyeY = topLeft.y + oval.height * 0.28f
    drawOval(
        BaziloIllustration.eyeWhite,
        topLeft = Offset(topLeft.x + oval.width * 0.28f, eyeY),
        size = eye,
    )
    drawOval(
        BaziloIllustration.eyeWhite,
        topLeft = Offset(topLeft.x + oval.width * 0.56f, eyeY),
        size = eye,
    )
    drawCircle(
        BaziloIllustration.eyeInk,
        radius = eye.minDimension * 0.22f,
        center = Offset(topLeft.x + oval.width * 0.34f, eyeY + eye.height * 0.55f),
    )
    drawCircle(
        BaziloIllustration.eyeInk,
        radius = eye.minDimension * 0.22f,
        center = Offset(topLeft.x + oval.width * 0.62f, eyeY + eye.height * 0.55f),
    )
}

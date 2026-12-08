package app.bazilo.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.bazilo.AppContainer
import app.bazilo.core.GameId
import app.bazilo.label
import app.bazilo.toRouteId
import app.bazilo.ui.GameCardColumn
import app.bazilo.ui.SectionHeading
import app.bazilo.ui.component.BaziloCategoryCard
import app.bazilo.ui.component.BaziloPrimaryButton
import app.bazilo.ui.component.BaziloSecondaryButton
import app.bazilo.ui.component.BaziloTopBar
import app.bazilo.ui.theme.BaziloBorder
import app.bazilo.ui.theme.BaziloScreen
import app.bazilo.ui.theme.BaziloShapes
import app.bazilo.ui.theme.BaziloSpacing
import app.bazilo.ui.theme.BaziloTheme
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    container: AppContainer,
    onSettings: () -> Unit,
    onFinder: () -> Unit,
    onOpenGame: (GameId) -> Unit,
    onOpenCategory: (String) -> Unit,
    onResume: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val history by container.history.recent.collectAsState(initial = emptyList())
    val content = remember(container.registry, container.featuredIds, history) {
        buildHomeContent(container.registry, container.featuredIds, history)
    }
    var resume by remember { mutableStateOf<ResumeBanner>(ResumeBanner.Hidden) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(container.sessions) {
        resume = container.sessions.loadResumeBanner()
    }

    Column(
        modifier
            .fillMaxSize()
            .background(BaziloTheme.colors.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = BaziloScreen.paddingInline, vertical = BaziloSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(BaziloScreen.sectionGap),
    ) {
        BaziloTopBar(title = "Bazilo", onSettings = onSettings)

        Text(
            text = "One phone. Everyone plays.",
            style = BaziloTheme.typography.body,
            color = BaziloTheme.colors.textMuted,
        )

        when (val banner = resume) {
            ResumeBanner.Hidden -> Unit

            is ResumeBanner.Ready -> ResumeReadyBanner(
                gameName = banner.gameName,
                onResume = { onResume(banner.sessionId) },
            )

            is ResumeBanner.Unreadable -> ResumeUnreadableBanner(
                message = banner.message,
                onDiscard = {
                    scope.launch {
                        container.sessions.discard()
                        resume = container.sessions.loadResumeBanner()
                    }
                },
            )
        }

        BaziloPrimaryButton(
            label = "Find a game",
            onClick = onFinder,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = "Find a game" },
        )

        if (content.featured.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(BaziloSpacing.md)) {
                SectionHeading("Featured")
                GameCardColumn(content.featured, onOpen = { onOpenGame(it.id) })
            }
        }

        if (content.categories.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(BaziloSpacing.md)) {
                SectionHeading("Categories")
                content.categories.chunked(2).forEach { row ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(BaziloSpacing.sm),
                    ) {
                        row.forEach { item ->
                            BaziloCategoryCard(
                                name = item.category.label(),
                                count = item.count,
                                onClick = { onOpenCategory(item.category.toRouteId()) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (row.size == 1) {
                            androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        if (content.recent.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(BaziloSpacing.md)) {
                SectionHeading("Recent")
                GameCardColumn(content.recent, onOpen = { onOpenGame(it.id) })
            }
        }
    }
}

@Composable
private fun ResumeReadyBanner(gameName: String, onResume: () -> Unit) {
    val colors = BaziloTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .clip(BaziloShapes.card)
            .background(colors.primaryContainer)
            .padding(BaziloSpacing.md),
        verticalArrangement = Arrangement.spacedBy(BaziloSpacing.sm),
    ) {
        Text(
            text = "Continue $gameName",
            modifier = Modifier.semantics { heading() },
            style = BaziloTheme.typography.titleSmall,
            color = colors.onPrimaryContainer,
        )
        Text(
            text = "You have a saved game ready to resume.",
            style = BaziloTheme.typography.bodySmall,
            color = colors.onPrimaryContainer,
        )
        BaziloPrimaryButton(
            label = "Resume",
            onClick = onResume,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = "Resume $gameName" },
        )
    }
}

@Composable
private fun ResumeUnreadableBanner(message: String, onDiscard: () -> Unit) {
    val colors = BaziloTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .clip(BaziloShapes.card)
            .border(BaziloBorder.control, colors.outline, BaziloShapes.card)
            .background(colors.surface)
            .padding(BaziloSpacing.md),
        verticalArrangement = Arrangement.spacedBy(BaziloSpacing.sm),
    ) {
        Text(
            text = "Resume unavailable",
            modifier = Modifier.semantics { heading() },
            style = BaziloTheme.typography.titleSmall,
            color = colors.text,
        )
        Text(
            text = message,
            style = BaziloTheme.typography.bodySmall,
            color = colors.textMuted,
        )
        BaziloSecondaryButton(
            label = "Discard saved game",
            onClick = onDiscard,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(min = BaziloTheme.spacing.xxxl)
                .semantics { contentDescription = "Discard saved game" },
        )
    }
}

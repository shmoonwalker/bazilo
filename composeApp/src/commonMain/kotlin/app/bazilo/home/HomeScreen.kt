package app.bazilo.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.bazilo.AppContainer
import app.bazilo.core.GameId
import app.bazilo.label
import app.bazilo.toRouteId
import app.bazilo.ui.GameTileGrid
import app.bazilo.ui.SectionHeading
import app.bazilo.ui.art
import app.bazilo.ui.component.BaziloCategoryCard
import app.bazilo.ui.component.BaziloPrimaryButton
import app.bazilo.ui.component.BaziloSecondaryButton
import app.bazilo.ui.component.BaziloTopBar
import app.bazilo.ui.table.GameArt
import app.bazilo.ui.table.GameArtwork
import app.bazilo.ui.table.CardPaper
import app.bazilo.ui.table.OnFelt
import app.bazilo.ui.table.felt
import app.bazilo.ui.theme.BaziloBorder
import app.bazilo.ui.theme.BaziloScreen
import app.bazilo.ui.theme.BaziloShapes
import app.bazilo.ui.theme.BaziloSpacing
import app.bazilo.ui.theme.BaziloTheme
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    app: AppContainer,
    onSettings: () -> Unit,
    onFinder: () -> Unit,
    onOpenGame: (GameId) -> Unit,
    onOpenCategory: (String) -> Unit,
    onResume: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val history by app.history.recent.collectAsState(initial = emptyList())
    val content = remember(app.registry, app.featuredIds, history) {
        buildHomeContent(app.registry, app.featuredIds, history)
    }
    var resume by remember { mutableStateOf<ResumeBanner>(ResumeBanner.Hidden) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(app.flow) {
        resume = app.flow.loadResumeBanner()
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

        GameBoxLid(app.registry.games.map { it.id.art })

        when (val banner = resume) {
            ResumeBanner.Hidden -> Unit

            is ResumeBanner.Ready -> ContinueCard(
                gameName = banner.gameName,
                art = app.registry.games.firstOrNull { it.name == banner.gameName }?.id?.art ?: GameArt.DICE,
                onResume = onResume,
            )

            is ResumeBanner.Unreadable -> ResumeUnreadableBanner(
                title = banner.title,
                message = banner.message,
                onDiscard = {
                    scope.launch {
                        app.flow.discard()
                        resume = app.flow.loadResumeBanner()
                    }
                },
            )
        }

        GameTileGrid(
            games = (content.featured + app.registry.games).distinctBy { it.id },
            onOpen = { onOpenGame(it.id) },
        )

        BaziloSecondaryButton(
            label = "Find a game",
            onClick = onFinder,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = "Find a game" },
        )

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
                GameTileGrid(content.recent, onOpen = { onOpenGame(it.id) }, shared = false)
            }
        }
    }
}

/** The top of the box: the tagline on the felt and every game's picture, fanned like cards. */
@Composable
private fun GameBoxLid(arts: List<GameArt>) {
    Column(
        Modifier.fillMaxWidth().felt().padding(BaziloSpacing.md),
        verticalArrangement = Arrangement.spacedBy(BaziloSpacing.md),
    ) {
        Text(
            text = "One phone. Everyone plays.",
            style = BaziloTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = OnFelt,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy((-6).dp, Alignment.CenterHorizontally)) {
            val mid = (arts.size - 1) / 2f
            arts.forEachIndexed { i, art ->
                val shape = RoundedCornerShape(18.dp)
                GameArtwork(
                    art,
                    Modifier.rotate((i - mid) * 7f).size(72.dp).shadow(4.dp, shape).clip(shape).border(3.dp, CardPaper, shape),
                )
            }
        }
    }
}

/** The saved game, on top of Home: its art, its name and one big button. */
@Composable
private fun ContinueCard(gameName: String, art: GameArt, onResume: () -> Unit) {
    val colors = BaziloTheme.colors
    val shape = RoundedCornerShape(28.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .shadow(6.dp, shape)
            .clip(shape)
            .background(colors.primaryContainer)
            .padding(BaziloSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BaziloSpacing.md),
    ) {
        GameArtwork(art, Modifier.size(88.dp).clip(RoundedCornerShape(20.dp)))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BaziloSpacing.xs)) {
            Text(
                text = "Continue $gameName",
                modifier = Modifier.semantics { heading() },
                style = BaziloTheme.typography.title.copy(fontWeight = FontWeight.ExtraBold),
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
}

@Composable
private fun ResumeUnreadableBanner(title: String, message: String, onDiscard: () -> Unit) {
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
            text = title,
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

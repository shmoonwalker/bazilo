package app.bazilo.finder

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.bazilo.AppContainer
import app.bazilo.cardMetadata
import app.bazilo.core.Difficulty
import app.bazilo.core.GameFormat
import app.bazilo.core.GameId
import app.bazilo.core.Party
import app.bazilo.core.Recommendation
import app.bazilo.label
import app.bazilo.ui.SectionHeading
import app.bazilo.ui.audio.Sound
import app.bazilo.ui.component.BaziloEmptyState
import app.bazilo.ui.component.BaziloFilterChip
import app.bazilo.ui.component.BaziloGameCard
import app.bazilo.ui.component.BaziloPrimaryButton
import app.bazilo.ui.component.BaziloSecondaryButton
import app.bazilo.ui.theme.BaziloScreen
import app.bazilo.ui.theme.BaziloSpacing
import app.bazilo.ui.theme.BaziloTheme
import kotlin.random.Random

@Composable
fun FinderScreen(
    app: AppContainer,
    draft: FinderDraft,
    onDraftChange: (FinderDraft) -> Unit,
    onShowRecommendations: () -> Unit,
    onSurprise: (GameId) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val party by app.party.party.collectAsState(initial = Party())
    LaunchedEffect(party.players.size) {
        val next = draft.prefilledFromParty(party.players.size)
        if (next != draft) onDraftChange(next)
    }

    Column(
        modifier
            .fillMaxSize()
            .background(BaziloTheme.colors.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = BaziloScreen.paddingInline, vertical = BaziloSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(BaziloSpacing.md),
    ) {
        BaziloSecondaryButton(label = "Back", onClick = onBack, sound = Sound.BACK)
        SectionHeading("Find a game")
        Text(
            text = "Choose how many are playing. Time, format and difficulty are optional — player count is never relaxed.",
            style = BaziloTheme.typography.body,
            color = BaziloTheme.colors.textMuted,
        )

        FilterSection("Players") {
            Text(
                text = "Required",
                style = BaziloTheme.typography.caption,
                color = BaziloTheme.colors.textMuted,
            )
            ChipWrap {
                FinderPlayerCounts.forEach { count ->
                    BaziloFilterChip(
                        label = "$count",
                        selected = draft.players == count,
                        onClick = {
                            onDraftChange(draft.withPlayers(if (draft.players == count) null else count))
                        },
                        modifier = Modifier.semantics {
                            contentDescription = if (draft.players == count) {
                                "$count players selected"
                            } else {
                                "Select $count players"
                            }
                        },
                    )
                }
            }
        }

        FilterSection("Max time") {
            ChipWrap {
                FinderMaxMinutesOptions.forEach { minutes ->
                    BaziloFilterChip(
                        label = "$minutes min",
                        selected = draft.maxMinutes == minutes,
                        onClick = { onDraftChange(draft.withMaxMinutes(minutes)) },
                    )
                }
            }
        }

        FilterSection("Format") {
            ChipWrap {
                GameFormat.entries.forEach { format ->
                    BaziloFilterChip(
                        label = format.label(),
                        selected = draft.format == format,
                        onClick = { onDraftChange(draft.withFormat(format)) },
                    )
                }
            }
        }

        FilterSection("Difficulty") {
            ChipWrap {
                Difficulty.entries.forEach { difficulty ->
                    BaziloFilterChip(
                        label = difficulty.label(),
                        selected = draft.difficulty == difficulty,
                        onClick = { onDraftChange(draft.withDifficulty(difficulty)) },
                    )
                }
            }
        }

        BaziloPrimaryButton(
            label = "Show recommendations",
            onClick = onShowRecommendations,
            modifier = Modifier.fillMaxWidth(),
            enabled = draft.isComplete(),
        )
        BaziloSecondaryButton(
            label = "Surprise me",
            onClick = {
                val pick = surprisePick(app.registry, draft, Random.Default)
                if (pick != null) onSurprise(pick.id)
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = draft.isComplete(),
        )
        if (!draft.isComplete()) {
            Text(
                text = "Pick a player count to continue.",
                style = BaziloTheme.typography.caption,
                color = BaziloTheme.colors.textMuted,
            )
        }
    }
}

@Composable
fun RecommendationsScreen(
    app: AppContainer,
    draft: FinderDraft,
    onEditPreferences: () -> Unit,
    onOpenGame: (GameId) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val results = remember(app.registry, draft) {
        resolveFinderResults(app.registry, draft)
    }

    Column(
        modifier
            .fillMaxSize()
            .background(BaziloTheme.colors.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = BaziloScreen.paddingInline, vertical = BaziloSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(BaziloSpacing.md),
    ) {
        BaziloSecondaryButton(label = "Back", onClick = onBack, sound = Sound.BACK)
        SectionHeading("Recommendations")

        when (val state = results) {
            FinderResults.Incomplete -> {
                BaziloEmptyState(
                    title = "Choose a player count",
                    message = "Go back to the finder and pick how many people are playing.",
                    actionLabel = "Edit preferences",
                    onAction = onEditPreferences,
                )
            }

            is FinderResults.NoCompatible -> {
                BaziloEmptyState(
                    title = "No compatible games",
                    message = state.message,
                    actionLabel = "Edit preferences",
                    onAction = onEditPreferences,
                )
            }

            is FinderResults.Matches -> {
                val alternatives = softPreferenceAlternatives(draft, state)
                Text(
                    text = recommendationSummary(state),
                    style = BaziloTheme.typography.eyebrow,
                    color = BaziloTheme.colors.textMuted,
                )
                if (alternatives != null) {
                    Text(
                        text = alternatives,
                        style = BaziloTheme.typography.body,
                        color = BaziloTheme.colors.textMuted,
                        modifier = Modifier.semantics { contentDescription = alternatives },
                    )
                }
                state.recommendations.forEach { recommendation ->
                    RecommendationCard(
                        recommendation = recommendation,
                        onOpen = { onOpenGame(recommendation.game.id) },
                    )
                }
                BaziloSecondaryButton(
                    label = "Edit preferences",
                    onClick = onEditPreferences,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun RecommendationCard(
    recommendation: Recommendation,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val matched = recommendation.matchedLabels()
    val missed = recommendation.missedLabels()
    val reasonSummary = buildString {
        append("Matches: ${matched.joinToString()}")
        if (missed.isNotEmpty()) append(". Misses: ${missed.joinToString()}")
    }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(BaziloSpacing.xs),
    ) {
        BaziloGameCard(
            name = recommendation.game.name,
            metadata = recommendation.game.cardMetadata(),
            onClick = onOpen,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = "${recommendation.game.name}. $reasonSummary" },
        )
        Text(
            text = "Matches: ${matched.joinToString()}",
            style = BaziloTheme.typography.caption,
            color = BaziloTheme.colors.text,
        )
        if (missed.isNotEmpty()) {
            Text(
                text = "Misses: ${missed.joinToString()}",
                style = BaziloTheme.typography.caption,
                color = BaziloTheme.colors.textMuted,
            )
        }
    }
}

@Composable
private fun FilterSection(title: String, content: @Composable () -> Unit) {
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
private fun ChipWrap(content: @Composable () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(BaziloSpacing.xs),
    ) {
        content()
    }
}

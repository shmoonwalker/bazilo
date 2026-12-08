package app.bazilo.explore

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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.bazilo.AppContainer
import app.bazilo.categoryFromRouteId
import app.bazilo.core.Category
import app.bazilo.core.Difficulty
import app.bazilo.core.GameFormat
import app.bazilo.core.GameId
import app.bazilo.core.categoriesInUse
import app.bazilo.label
import app.bazilo.ui.BaziloSearchField
import app.bazilo.ui.GameCardColumn
import app.bazilo.ui.ResultsCount
import app.bazilo.ui.SectionHeading
import app.bazilo.ui.component.BaziloEmptyState
import app.bazilo.ui.component.BaziloFilterChip
import app.bazilo.ui.component.BaziloPrimaryButton
import app.bazilo.ui.component.BaziloSecondaryButton
import app.bazilo.ui.theme.BaziloScreen
import app.bazilo.ui.theme.BaziloSpacing
import app.bazilo.ui.theme.BaziloTheme

@Composable
fun ExploreScreen(
    container: AppContainer,
    filters: ExploreFilterState,
    onFiltersChange: (ExploreFilterState) -> Unit,
    onOpenFilters: () -> Unit,
    onOpenGame: (GameId) -> Unit,
    modifier: Modifier = Modifier,
) {
    val results = remember(container.registry, filters) { exploreResults(container.registry, filters) }
    CatalogueBrowser(
        title = "Explore",
        filters = filters,
        results = results,
        onFiltersChange = onFiltersChange,
        onOpenFilters = onOpenFilters,
        onOpenGame = onOpenGame,
        showCategoryChips = true,
        modifier = modifier,
    )
}

@Composable
fun SearchScreen(
    container: AppContainer,
    filters: ExploreFilterState,
    onFiltersChange: (ExploreFilterState) -> Unit,
    onOpenFilters: () -> Unit,
    onOpenGame: (GameId) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val results = remember(container.registry, filters) { exploreResults(container.registry, filters) }
    CatalogueBrowser(
        title = "Search",
        filters = filters,
        results = results,
        onFiltersChange = onFiltersChange,
        onOpenFilters = onOpenFilters,
        onOpenGame = onOpenGame,
        showCategoryChips = true,
        onBack = onBack,
        modifier = modifier,
    )
}

@Composable
fun CategoryScreen(
    container: AppContainer,
    categoryId: String,
    filters: ExploreFilterState,
    onFiltersChange: (ExploreFilterState) -> Unit,
    onOpenFilters: () -> Unit,
    onOpenGame: (GameId) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val category = categoryFromRouteId(categoryId)
    val scoped = remember(filters, category) {
        if (category == null) {
            filters
        } else {
            filters.copy(categories = setOf(category) + filters.categories)
        }
    }
    val results = remember(container.registry, scoped) { exploreResults(container.registry, scoped) }
    CatalogueBrowser(
        title = category?.label() ?: "Category",
        filters = scoped,
        results = results,
        onFiltersChange = onFiltersChange,
        onOpenFilters = onOpenFilters,
        onOpenGame = onOpenGame,
        showCategoryChips = false,
        onBack = onBack,
        emptyTitle = if (category == null) "This category isn't available" else "No games match these filters",
        modifier = modifier,
    )
}

@Composable
private fun CatalogueBrowser(
    title: String,
    filters: ExploreFilterState,
    results: ExploreResults,
    onFiltersChange: (ExploreFilterState) -> Unit,
    onOpenFilters: () -> Unit,
    onOpenGame: (GameId) -> Unit,
    showCategoryChips: Boolean,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    emptyTitle: String = "No games match these filters",
) {
    Column(
        modifier
            .fillMaxSize()
            .background(BaziloTheme.colors.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = BaziloScreen.paddingInline, vertical = BaziloSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(BaziloSpacing.md),
    ) {
        if (onBack != null) {
            BaziloSecondaryButton(label = "Back", onClick = onBack)
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(BaziloSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
                style = BaziloTheme.typography.headline,
                color = BaziloTheme.colors.text,
            )
            BaziloSecondaryButton(
                label = if (filters.hasConstraints()) "Filters · on" else "Filters",
                onClick = onOpenFilters,
                modifier = Modifier.semantics {
                    contentDescription = if (filters.hasConstraints()) "Filters, filters applied" else "Filters"
                },
            )
        }

        BaziloSearchField(
            value = filters.query,
            onValueChange = { onFiltersChange(filters.withQuery(it)) },
        )

        if (showCategoryChips && results.categoriesInUse.isNotEmpty()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(BaziloSpacing.xs),
            ) {
                results.categoriesInUse.forEach { category ->
                    BaziloFilterChip(
                        label = category.label(),
                        selected = category in filters.categories,
                        onClick = { onFiltersChange(filters.toggleCategory(category)) },
                    )
                }
            }
        }

        when {
            results.games.isNotEmpty() -> {
                ResultsCount(results.games.size)
                GameCardColumn(results.games, onOpen = { onOpenGame(it.id) })
            }

            results.emptyBecauseFilters -> {
                BaziloEmptyState(
                    title = emptyTitle,
                    message = "Try clearing filters or searching for something else.",
                    actionLabel = "Clear filters",
                    onAction = { onFiltersChange(filters.resetFilters()) },
                )
            }

            else -> {
                Text(
                    text = "Games will appear here when the catalogue is ready.",
                    style = BaziloTheme.typography.body,
                    color = BaziloTheme.colors.textMuted,
                )
            }
        }
    }
}

@Composable
fun FiltersScreen(
    filters: ExploreFilterState,
    categoriesInUse: List<Category>,
    onFiltersChange: (ExploreFilterState) -> Unit,
    onApply: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxSize()
            .background(BaziloTheme.colors.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = BaziloScreen.paddingInline, vertical = BaziloSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(BaziloSpacing.md),
    ) {
        BaziloSecondaryButton(label = "Back", onClick = onBack)
        SectionHeading("Filters")
        Text(
            text = "Combine count, time, difficulty, category and format. Reset clears them and keeps your search.",
            style = BaziloTheme.typography.body,
            color = BaziloTheme.colors.textMuted,
        )

        FilterSection("Players") {
            Row(horizontalArrangement = Arrangement.spacedBy(BaziloSpacing.xs)) {
                listOf(2, 4, 6, 8).forEach { count ->
                    BaziloFilterChip(
                        label = "$count+",
                        selected = filters.players == count,
                        onClick = {
                            onFiltersChange(
                                filters.copy(players = if (filters.players == count) null else count),
                            )
                        },
                    )
                }
            }
        }

        FilterSection("Max minutes") {
            Row(horizontalArrangement = Arrangement.spacedBy(BaziloSpacing.xs)) {
                listOf(10, 15, 20, 30).forEach { minutes ->
                    BaziloFilterChip(
                        label = "$minutes min",
                        selected = filters.maxMinutes == minutes,
                        onClick = {
                            onFiltersChange(
                                filters.copy(maxMinutes = if (filters.maxMinutes == minutes) null else minutes),
                            )
                        },
                    )
                }
            }
        }

        FilterSection("Difficulty") {
            ChipWrap {
                Difficulty.entries.forEach { difficulty ->
                    BaziloFilterChip(
                        label = difficulty.label(),
                        selected = difficulty in filters.difficulties,
                        onClick = { onFiltersChange(filters.toggleDifficulty(difficulty)) },
                    )
                }
            }
        }

        if (categoriesInUse.isNotEmpty()) {
            FilterSection("Category") {
                ChipWrap {
                    categoriesInUse.forEach { category ->
                        BaziloFilterChip(
                            label = category.label(),
                            selected = category in filters.categories,
                            onClick = { onFiltersChange(filters.toggleCategory(category)) },
                        )
                    }
                }
            }
        }

        FilterSection("Format") {
            ChipWrap {
                GameFormat.entries.forEach { format ->
                    BaziloFilterChip(
                        label = format.label(),
                        selected = format in filters.formats,
                        onClick = { onFiltersChange(filters.toggleFormat(format)) },
                    )
                }
            }
        }

        BaziloPrimaryButton(
            label = "Show results",
            onClick = onApply,
            modifier = Modifier.fillMaxWidth(),
        )
        BaziloSecondaryButton(
            label = "Reset filters",
            onClick = { onFiltersChange(filters.resetFilters()) },
            modifier = Modifier.fillMaxWidth(),
            enabled = filters.hasConstraints(),
        )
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

/** Categories available for the Filters screen (empty categories stay hidden). */
fun AppContainer.filterCategories(): List<Category> = registry.games.categoriesInUse()

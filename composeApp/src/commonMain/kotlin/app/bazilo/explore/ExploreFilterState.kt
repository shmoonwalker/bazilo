package app.bazilo.explore

import app.bazilo.core.Category
import app.bazilo.core.Difficulty
import app.bazilo.core.GameFilter
import app.bazilo.core.GameFormat
import app.bazilo.core.GameMetadata
import app.bazilo.core.GameRegistry
import app.bazilo.core.categoriesInUse
import app.bazilo.core.search

/**
 * Explore / Search / Filters draft (FR-04). Plain data — unit-tested without Compose.
 * [resetFilters] keeps the query (screen inventory); [clearQuery] clears search alone.
 */
data class ExploreFilterState(
    val query: String = "",
    val players: Int? = null,
    val maxMinutes: Int? = null,
    val categories: Set<Category> = emptySet(),
    val difficulties: Set<Difficulty> = emptySet(),
    val formats: Set<GameFormat> = emptySet(),
) {
    fun toGameFilter(): GameFilter = GameFilter(
        query = query,
        players = players,
        maxMinutes = maxMinutes,
        categories = categories,
        difficulties = difficulties,
        formats = formats,
    )

    /** True when any filter besides the default empty draft is set (including query). */
    fun isActive(): Boolean = this != ExploreFilterState()

    /** Non-query constraints only — drives the Filters control badge / enable Reset. */
    fun hasConstraints(): Boolean =
        players != null || maxMinutes != null || categories.isNotEmpty() ||
            difficulties.isNotEmpty() || formats.isNotEmpty()

    fun withQuery(query: String): ExploreFilterState = copy(query = query)

    fun toggleCategory(category: Category): ExploreFilterState =
        copy(categories = if (category in categories) categories - category else categories + category)

    fun toggleDifficulty(difficulty: Difficulty): ExploreFilterState =
        copy(difficulties = if (difficulty in difficulties) difficulties - difficulty else difficulties + difficulty)

    fun toggleFormat(format: GameFormat): ExploreFilterState =
        copy(formats = if (format in formats) formats - format else formats + format)

    /** Clear filters but keep the typed query (no-results recovery). */
    fun resetFilters(): ExploreFilterState = ExploreFilterState(query = query)

    fun clearQuery(): ExploreFilterState = copy(query = "")

    fun encode(): String = listOf(
        query.replace('\n', ' '),
        players?.toString().orEmpty(),
        maxMinutes?.toString().orEmpty(),
        categories.joinToString(",") { it.name },
        difficulties.joinToString(",") { it.name },
        formats.joinToString(",") { it.name },
    ).joinToString("\n")

    companion object {
        fun decode(raw: String): ExploreFilterState {
            val parts = raw.split("\n")
            fun part(i: Int) = parts.getOrNull(i).orEmpty()
            return ExploreFilterState(
                query = part(0),
                players = part(1).toIntOrNull(),
                maxMinutes = part(2).toIntOrNull(),
                categories = part(3).split(',').mapNotNull { name ->
                    name.takeIf { it.isNotEmpty() }?.let { runCatching { Category.valueOf(it) }.getOrNull() }
                }.toSet(),
                difficulties = part(4).split(',').mapNotNull { name ->
                    name.takeIf { it.isNotEmpty() }?.let { runCatching { Difficulty.valueOf(it) }.getOrNull() }
                }.toSet(),
                formats = part(5).split(',').mapNotNull { name ->
                    name.takeIf { it.isNotEmpty() }?.let { runCatching { GameFormat.valueOf(it) }.getOrNull() }
                }.toSet(),
            )
        }
    }
}

data class ExploreResults(
    val games: List<GameMetadata>,
    val categoriesInUse: List<Category>,
    val emptyBecauseFilters: Boolean,
)

fun exploreResults(registry: GameRegistry, state: ExploreFilterState): ExploreResults {
    val games = registry.games.search(state.toGameFilter())
    val emptyBecauseFilters = games.isEmpty() && (registry.games.isNotEmpty() || state.isActive())
    return ExploreResults(
        games = games,
        categoriesInUse = registry.games.categoriesInUse(),
        emptyBecauseFilters = emptyBecauseFilters && registry.games.isNotEmpty(),
    )
}

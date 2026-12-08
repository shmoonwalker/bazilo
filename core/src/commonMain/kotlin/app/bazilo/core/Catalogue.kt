package app.bazilo.core

import kotlin.random.Random

/** Categories with at least one game, in catalogue order (FR-03: empty categories are hidden). */
fun List<GameMetadata>.categoriesInUse(): List<Category> = Category.entries.filter { c -> any { c in it.categories } }

/** Explore filters (FR-04). Empty sets and nulls mean "any". */
data class GameFilter(
    val query: String = "",
    val players: Int? = null,
    val maxMinutes: Int? = null,
    val categories: Set<Category> = emptySet(),
    val difficulties: Set<Difficulty> = emptySet(),
    val formats: Set<GameFormat> = emptySet(),
)

/** Case-insensitive search over name, tags and description, combined with every filter. */
fun List<GameMetadata>.search(filter: GameFilter): List<GameMetadata> {
    val q = filter.query.trim().lowercase()
    return filter { g ->
        (
            q.isEmpty() || q in g.name.lowercase() || q in g.shortDescription.lowercase() ||
                q in g.fullDescription.lowercase() || g.tags.any { q in it.lowercase() }
            ) &&
            (filter.players == null || filter.players in g.players.min..g.players.max) &&
            (filter.maxMinutes == null || g.durationMinutes.first <= filter.maxMinutes) &&
            (filter.categories.isEmpty() || g.categories.any { it in filter.categories }) &&
            (filter.difficulties.isEmpty() || g.difficulty in filter.difficulties) &&
            (filter.formats.isEmpty() || g.format in filter.formats)
    }
}

/** Game finder input (FR-14). Player count is a hard constraint; the rest are preferences. */
data class FinderInput(
    val players: Int,
    val maxMinutes: Int? = null,
    val format: GameFormat? = null,
    val difficulty: Difficulty? = null,
)

enum class Reason { PLAYERS, TIME, FORMAT, DIFFICULTY }

/** [matched] explains why it fits; [missed] lists preferences it does not meet (for "no exact match"). */
data class Recommendation(val game: GameMetadata, val matched: List<Reason>, val missed: List<Reason>)

/**
 * Every game that fits the player count, best matches first. Player count is never relaxed;
 * an empty result means no game fits the group at all.
 */
fun List<GameMetadata>.recommend(input: FinderInput): List<Recommendation> =
    filter { input.players in it.players.min..it.players.max }
        .map { g ->
            val checks = listOfNotNull(
                input.maxMinutes?.let { Reason.TIME to (g.durationMinutes.first <= it) },
                input.format?.let { Reason.FORMAT to (g.format == it) },
                input.difficulty?.let { Reason.DIFFICULTY to (g.difficulty == it) },
            )
            Recommendation(g, listOf(Reason.PLAYERS) + checks.filter { it.second }.map { it.first }, checks.filter { !it.second }.map { it.first })
        }
        .sortedWith(compareBy<Recommendation> { it.missed.size }.thenByDescending { input.players in it.game.players.recommended })

/** "Surprise me": a random game among the best matches; never one that does not fit the group. */
fun List<GameMetadata>.surprise(input: FinderInput, random: Random): GameMetadata? {
    val ranked = recommend(input)
    val best = ranked.filter { it.missed.size == ranked.firstOrNull()?.missed?.size }
    return best.randomOrNull(random)?.game
}

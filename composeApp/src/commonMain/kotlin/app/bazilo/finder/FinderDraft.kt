package app.bazilo.finder

import app.bazilo.core.Difficulty
import app.bazilo.core.FinderInput
import app.bazilo.core.GameFormat
import app.bazilo.core.GameMetadata
import app.bazilo.core.GameRegistry
import app.bazilo.core.Recommendation
import app.bazilo.core.recommend
import app.bazilo.core.surprise
import app.bazilo.label
import kotlin.random.Random

/** Allowed group sizes for the finder (S16). Player count is always exact and never relaxed. */
val FinderPlayerCounts: List<Int> = (2..12).toList()

val FinderMaxMinutesOptions: List<Int> = listOf(10, 15, 20, 30)

/**
 * Game finder draft (FR-14 / S16–S17). Plain data — unit-tested without Compose.
 * [players] is required before recommending; soft preferences may be null ("any").
 */
data class FinderDraft(
    val players: Int? = null,
    val maxMinutes: Int? = null,
    val format: GameFormat? = null,
    val difficulty: Difficulty? = null,
) {
    /** Ready to recommend once a positive player count is set (chips offer [FinderPlayerCounts]). */
    fun isComplete(): Boolean = players != null && players > 0

    fun toFinderInput(): FinderInput? {
        val count = players ?: return null
        if (count <= 0) return null
        return FinderInput(
            players = count,
            maxMinutes = maxMinutes,
            format = format,
            difficulty = difficulty,
        )
    }

    fun withPlayers(count: Int?): FinderDraft = copy(players = count)

    fun withMaxMinutes(minutes: Int?): FinderDraft =
        copy(maxMinutes = if (maxMinutes == minutes) null else minutes)

    fun withFormat(value: GameFormat?): FinderDraft =
        copy(format = if (format == value) null else value)

    fun withDifficulty(value: Difficulty?): FinderDraft =
        copy(difficulty = if (difficulty == value) null else value)

    /** Prefill from the current party roster when the draft has no count yet. */
    fun prefilledFromParty(partySize: Int): FinderDraft {
        if (players != null) return this
        if (partySize !in FinderPlayerCounts) return this
        return copy(players = partySize)
    }

    fun encode(): String = listOf(
        players?.toString().orEmpty(),
        maxMinutes?.toString().orEmpty(),
        format?.name.orEmpty(),
        difficulty?.name.orEmpty(),
    ).joinToString("\n")

    companion object {
        fun decode(raw: String): FinderDraft {
            val parts = raw.split("\n")
            fun part(i: Int) = parts.getOrNull(i).orEmpty()
            return FinderDraft(
                players = part(0).toIntOrNull(),
                maxMinutes = part(1).toIntOrNull(),
                format = part(2).takeIf { it.isNotEmpty() }?.let { runCatching { GameFormat.valueOf(it) }.getOrNull() },
                difficulty = part(3).takeIf { it.isNotEmpty() }?.let { runCatching { Difficulty.valueOf(it) }.getOrNull() },
            )
        }
    }
}

sealed interface FinderResults {
    /** Player count not chosen yet. */
    data object Incomplete : FinderResults

    /** At least one game fits the hard player-count constraint. */
    data class Matches(
        val recommendations: List<Recommendation>,
        val exactCount: Int,
        val softMissCount: Int,
    ) : FinderResults

    /**
     * No game fits this group size. Soft preferences are irrelevant until the count changes —
     * never suggest silently relaxing players (screen inventory / FR-14).
     */
    data class NoCompatible(
        val players: Int,
        val message: String,
    ) : FinderResults
}

/** Maps [FinderDraft] + catalogue through `:core` recommend(); Compose stays free of ranking rules. */
fun resolveFinderResults(registry: GameRegistry, draft: FinderDraft): FinderResults {
    val input = draft.toFinderInput() ?: return FinderResults.Incomplete
    val ranked = registry.games.recommend(input)
    if (ranked.isEmpty()) {
        return FinderResults.NoCompatible(
            players = input.players,
            message = noCompatibleMessage(input.players),
        )
    }
    val exact = ranked.count { it.missed.isEmpty() }
    return FinderResults.Matches(
        recommendations = ranked,
        exactCount = exact,
        softMissCount = ranked.size - exact,
    )
}

fun surprisePick(registry: GameRegistry, draft: FinderDraft, random: Random = Random.Default): GameMetadata? {
    val input = draft.toFinderInput() ?: return null
    return registry.games.surprise(input, random)
}

fun noCompatibleMessage(players: Int): String =
    "No games support $players players. Try a different group size — player count is never changed for you."

/**
 * Explains how to get closer matches when some results miss soft preferences.
 * Never proposes changing the player count.
 */
fun softPreferenceAlternatives(draft: FinderDraft, results: FinderResults.Matches): String? {
    if (results.exactCount > 0 || results.softMissCount == 0) return null
    val soft = buildList {
        if (draft.maxMinutes != null) add("max time")
        if (draft.format != null) add("format")
        if (draft.difficulty != null) add("difficulty")
    }
    if (soft.isEmpty()) return null
    val joined = when (soft.size) {
        1 -> soft.single()
        2 -> "${soft[0]} or ${soft[1]}"
        else -> soft.dropLast(1).joinToString(", ") + ", or ${soft.last()}"
    }
    return "No exact match for every preference. Clear $joined to see more options — player count stays fixed."
}

fun Recommendation.matchedLabels(): List<String> = matched.map { it.label() }

fun Recommendation.missedLabels(): List<String> = missed.map { it.label() }

fun recommendationSummary(results: FinderResults.Matches): String {
    val total = results.recommendations.size
    return when {
        results.exactCount == total -> if (total == 1) "1 exact match" else "$total exact matches"

        results.exactCount == 0 ->
            if (total == 1) {
                "1 compatible game (soft preferences missed)"
            } else {
                "$total compatible games (soft preferences missed)"
            }

        else -> "${results.exactCount} exact · ${results.softMissCount} close"
    }
}

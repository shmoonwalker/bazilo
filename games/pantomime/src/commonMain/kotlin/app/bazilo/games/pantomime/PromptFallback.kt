package app.bazilo.games.pantomime

import kotlin.math.abs

/**
 * Select from a deck already shuffled for the session. A null category means Mix.
 * [lastShown] stores each prompt’s latest draw number. Deck order breaks ties.
 */
internal fun nextPrompt(
    deck: List<WordPrompt>,
    lastShown: Map<String, Long>,
    category: WordCategory?,
    level: WordLevel,
): WordPrompt = deck.asSequence()
    .filterNot { it.id in lastShown }
    .minWithOrNull(
        compareBy<WordPrompt>(
            { if (category == null || it.category == category) 0 else 1 },
            { abs(it.level.ordinal - level.ordinal) },
            { it.level.ordinal },
        ),
    ) ?: deck.minBy { lastShown.getValue(it.id) }

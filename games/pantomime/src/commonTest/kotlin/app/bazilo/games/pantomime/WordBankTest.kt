package app.bazilo.games.pantomime

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WordBankTest {
    @Test
    fun eachOfTheFourteenCategoriesHasThirtyPromptsAtEachOfTheFourLevels() {
        assertEquals(14, WordCategory.entries.size)
        assertEquals(4, WordLevel.entries.size)
        val counts = wordBank.groupingBy { it.category to it.level }.eachCount()
        for (category in WordCategory.entries) {
            for (level in WordLevel.entries) {
                assertTrue(counts.getValue(category to level) >= 30, "${category.label} / ${level.label}")
            }
        }
    }

    @Test
    fun eachPromptIsNonblankAndHasUniqueTextAndId() {
        assertTrue(wordBank.all { it.text.isNotBlank() && it.text == it.text.trim() })
        assertEquals(wordBank.size, wordBank.map { it.text.lowercase() }.toSet().size)
        assertEquals(wordBank.size, wordBank.map { it.id }.toSet().size)
    }

    @Test
    fun promptsExcludeDrinkVocabulary() {
        val excluded = Regex(
            "\\b(?:alcohol|ale|beer|bourbon|brandy|champagne|cider|cocktails?|coffee|drinks?|gin|juice|liqueur|mead|rum|sake|soda|tea|tequila|vodka|whisk(?:e)?y|wine)\\b",
            RegexOption.IGNORE_CASE,
        )
        wordBank.forEach { assertFalse(excluded.containsMatchIn(it.text), it.id) }
    }
}

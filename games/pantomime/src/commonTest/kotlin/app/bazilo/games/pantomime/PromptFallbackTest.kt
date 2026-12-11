package app.bazilo.games.pantomime

import kotlin.test.Test
import kotlin.test.assertEquals

class PromptFallbackTest {
    private val hardObject = WordPrompt("net", WordCategory.OBJECTS, WordLevel.HARD, "Safety net")
    private val mediumObject = WordPrompt("wheel", WordCategory.OBJECTS, WordLevel.MEDIUM, "Steering wheel")
    private val easyObject = WordPrompt("book", WordCategory.OBJECTS, WordLevel.EASY, "Book")
    private val mediumAnimal = WordPrompt("seal", WordCategory.ANIMALS, WordLevel.MEDIUM, "Seal")
    private val deck = listOf(mediumAnimal, hardObject, mediumObject, easyObject)

    @Test
    fun usesNearestLevelInCategoryAndBreaksTiesTowardEasy() {
        assertEquals(mediumObject, nextPrompt(deck, emptyMap(), WordCategory.OBJECTS, WordLevel.MEDIUM))
        assertEquals(easyObject, nextPrompt(deck, mapOf(mediumObject.id to 1L), WordCategory.OBJECTS, WordLevel.MEDIUM))
        assertEquals(hardObject, nextPrompt(deck, mapOf(mediumObject.id to 1L, easyObject.id to 2L), WordCategory.OBJECTS, WordLevel.MEDIUM))
    }

    @Test
    fun usesMixAfterCategoryRunsOutAndNeverReturnsAUsedPrompt() {
        val used = mapOf(hardObject.id to 1L, mediumObject.id to 2L, easyObject.id to 3L)
        assertEquals(mediumAnimal, nextPrompt(deck, used, WordCategory.OBJECTS, WordLevel.MEDIUM))
        assertEquals(mediumAnimal, nextPrompt(deck, used, null, WordLevel.MEDIUM))
    }

    @Test
    fun reusesTheLeastRecentlyShownPromptWhenTheBankRunsOut() {
        val lastShown = mapOf(hardObject.id to 1L, mediumObject.id to 2L, easyObject.id to 3L, mediumAnimal.id to 4L)
        val firstReuse = nextPrompt(deck, lastShown, WordCategory.ANIMALS, WordLevel.MEDIUM)
        assertEquals(hardObject, firstReuse)
        assertEquals(mediumObject, nextPrompt(deck, lastShown + (firstReuse.id to 5L), WordCategory.ANIMALS, WordLevel.MEDIUM))
    }
}

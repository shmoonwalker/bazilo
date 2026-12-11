package app.bazilo.games.pantomime

import kotlin.test.Test
import kotlin.test.assertEquals

class PromptFallbackTest {
    private val hardObject = Prompt("net", Category.OBJECT, Level.HARD, "Safety net")
    private val mediumObject = Prompt("wheel", Category.OBJECT, Level.MEDIUM, "Steering wheel")
    private val easyObject = Prompt("book", Category.OBJECT, Level.EASY, "Book")
    private val mediumAnimal = Prompt("seal", Category.ANIMAL, Level.MEDIUM, "Seal")
    private val deck = listOf(mediumAnimal, hardObject, mediumObject, easyObject)

    @Test
    fun usesNearestLevelInCategoryAndBreaksTiesTowardEasy() {
        assertEquals(mediumObject, nextPrompt(deck, emptyMap(), Category.OBJECT, Level.MEDIUM))
        assertEquals(easyObject, nextPrompt(deck, mapOf(mediumObject.id to 1L), Category.OBJECT, Level.MEDIUM))
        assertEquals(hardObject, nextPrompt(deck, mapOf(mediumObject.id to 1L, easyObject.id to 2L), Category.OBJECT, Level.MEDIUM))
    }

    @Test
    fun usesMixAfterCategoryRunsOutAndNeverReturnsAUsedPrompt() {
        val used = mapOf(hardObject.id to 1L, mediumObject.id to 2L, easyObject.id to 3L)
        assertEquals(mediumAnimal, nextPrompt(deck, used, Category.OBJECT, Level.MEDIUM))
        assertEquals(mediumAnimal, nextPrompt(deck, used, null, Level.MEDIUM))
    }

    @Test
    fun reusesTheLeastRecentlyShownPromptWhenTheBankRunsOut() {
        val lastShown = mapOf(hardObject.id to 1L, mediumObject.id to 2L, easyObject.id to 3L, mediumAnimal.id to 4L)
        val firstReuse = nextPrompt(deck, lastShown, Category.ANIMAL, Level.MEDIUM)
        assertEquals(hardObject, firstReuse)
        assertEquals(mediumObject, nextPrompt(deck, lastShown + (firstReuse.id to 5L), Category.ANIMAL, Level.MEDIUM))
    }
}

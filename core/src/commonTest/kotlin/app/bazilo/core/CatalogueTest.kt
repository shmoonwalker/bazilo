package app.bazilo.core

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CatalogueTest {
    private val quick = CountingGame(
        "quick-cards",
        categories = setOf(Category.CARDS),
        durationMinutes = 5..10,
        tags = setOf("Luck"),
        players = PlayerRules(2, 4, 2..3),
    )
    private val party = CountingGame(
        "big-party",
        categories = setOf(Category.ACTING_GUESSING, Category.SOCIAL_CREATIVE),
        durationMinutes = 15..20,
        difficulty = Difficulty.MEDIUM,
        format = GameFormat.TEAMS,
        players = PlayerRules(4, 12, 6..8),
    )
    private val games = listOf(quick, party).map { it.metadata }

    @Test
    fun emptyCategoriesAreHiddenInCatalogueOrder() =
        assertEquals(listOf(Category.CARDS, Category.ACTING_GUESSING, Category.SOCIAL_CREATIVE), games.categoriesInUse())

    @Test
    fun searchIsCaseInsensitiveOverNameTagsAndDescription() {
        assertEquals(listOf(quick.metadata), games.search(GameFilter(query = "QUICK")))
        assertEquals(listOf(quick.metadata), games.search(GameFilter(query = "luck")))
        assertEquals(games, games.search(GameFilter(query = "test game")))
        assertTrue(games.search(GameFilter(query = "chess")).isEmpty())
    }

    @Test
    fun filtersCombine() {
        assertEquals(listOf(party.metadata), games.search(GameFilter(players = 8)))
        assertEquals(listOf(quick.metadata), games.search(GameFilter(maxMinutes = 10)))
        assertEquals(listOf(party.metadata), games.search(GameFilter(categories = setOf(Category.SOCIAL_CREATIVE), formats = setOf(GameFormat.TEAMS))))
        assertTrue(games.search(GameFilter(players = 8, maxMinutes = 10)).isEmpty())
        assertEquals(games, games.search(GameFilter()))
    }

    @Test
    fun recommendationsNeverBreakThePlayerCount() {
        val result = games.recommend(FinderInput(players = 3, maxMinutes = 30, format = GameFormat.TEAMS))
        assertEquals(listOf(quick.metadata), result.map { it.game })
        assertEquals(listOf(Reason.FORMAT), result.single().missed)
        assertTrue(games.recommend(FinderInput(players = 20)).isEmpty())
    }

    @Test
    fun bestMatchesComeFirst() {
        val result = games.recommend(FinderInput(players = 4, difficulty = Difficulty.MEDIUM))
        assertEquals(listOf(party.metadata, quick.metadata), result.map { it.game })
        assertEquals(listOf(Reason.PLAYERS, Reason.DIFFICULTY), result.first().matched)
    }

    @Test
    fun surprisePicksOnlyAmongBestFits() {
        repeat(20) { seed ->
            assertEquals(party.metadata, games.surprise(FinderInput(players = 4, difficulty = Difficulty.MEDIUM), Random(seed)))
        }
        assertNull(games.surprise(FinderInput(players = 20), Random(1)))
    }
}

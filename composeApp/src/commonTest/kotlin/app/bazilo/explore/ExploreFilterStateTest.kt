package app.bazilo.explore

import app.bazilo.core.Category
import app.bazilo.core.Difficulty
import app.bazilo.core.GameFormat
import app.bazilo.core.GameRegistry
import app.bazilo.fakeRegistry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ExploreFilterStateTest {
    private val registry = fakeRegistry()
    private val quick = registry.find(app.bazilo.core.GameId("quick-cards"))!!.metadata
    private val party = registry.find(app.bazilo.core.GameId("big-party"))!!.metadata

    @Test
    fun searchIsCaseInsensitiveOverNameTagsAndDescription() {
        assertEquals(listOf(quick), exploreResults(registry, ExploreFilterState(query = "QUICK")).games)
        assertEquals(listOf(quick), exploreResults(registry, ExploreFilterState(query = "luck")).games)
        assertEquals(listOf(quick, party), exploreResults(registry, ExploreFilterState(query = "test game")).games)
        assertTrue(exploreResults(registry, ExploreFilterState(query = "chess")).games.isEmpty())
    }

    @Test
    fun filtersCombineAndResetPreservesQuery() {
        var state = ExploreFilterState(query = "party")
            .toggleCategory(Category.SOCIAL_CREATIVE)
            .toggleFormat(GameFormat.TEAMS)
            .copy(players = 8)
        assertTrue(state.hasConstraints())
        assertEquals(listOf(party), exploreResults(registry, state).games)

        state = state.copy(maxMinutes = 10)
        assertTrue(exploreResults(registry, state).games.isEmpty())
        assertTrue(exploreResults(registry, state).emptyBecauseFilters)

        val reset = state.resetFilters()
        assertEquals("party", reset.query)
        assertFalse(reset.hasConstraints())
        assertEquals(listOf(party), exploreResults(registry, reset).games)
    }

    @Test
    fun emptyRegistryLooksEmptyWithoutFilterBlame() {
        val empty = exploreResults(GameRegistry(emptyList()), ExploreFilterState())
        assertTrue(empty.games.isEmpty())
        assertFalse(empty.emptyBecauseFilters)
        assertTrue(empty.categoriesInUse.isEmpty())
    }

    @Test
    fun encodeRoundTrips() {
        val state = ExploreFilterState(
            query = "dice",
            players = 4,
            maxMinutes = 15,
            categories = setOf(Category.CARDS, Category.DICE_LUCK),
            difficulties = setOf(Difficulty.EASY),
            formats = setOf(GameFormat.INDIVIDUAL),
        )
        assertEquals(state, ExploreFilterState.decode(state.encode()))
    }

    @Test
    fun categoryChipsToggle() {
        val on = ExploreFilterState().toggleCategory(Category.CARDS)
        assertEquals(setOf(Category.CARDS), on.categories)
        assertEquals(emptySet(), on.toggleCategory(Category.CARDS).categories)
    }
}

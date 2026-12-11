package app.bazilo.navigation

import app.bazilo.core.GameRegistry
import app.bazilo.ui.component.BaziloDestination.Explore
import app.bazilo.ui.component.BaziloDestination.Home
import app.bazilo.ui.component.BaziloDestination.Party
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NavStateTest {
    private val details = Route.GameDetails("outsider")

    @Test
    fun launchesOnHomeRoot() {
        assertEquals(Route.Home, NavState().current)
    }

    @Test
    fun eachTabKeepsItsStackWhenSwitching() {
        val state = NavState().selectTab(Explore).push(details).selectTab(Party).selectTab(Explore)
        assertEquals(listOf(Route.Explore, details), state.stack)
    }

    @Test
    fun reselectingTheCurrentTabReturnsToItsRoot() {
        val state = NavState().selectTab(Explore).push(details).selectTab(Explore)
        assertEquals(listOf(Route.Explore), state.stack)
    }

    @Test
    fun backPopsThenGoesHomeThenExits() {
        var state: NavState? = NavState().selectTab(Explore).push(details)
        state = state!!.back()
        assertEquals(Route.Explore, state!!.current)
        state = state.back()
        assertEquals(Home, state!!.tab)
        assertNull(state.back(), "back at Home root leaves the app")
    }

    @Test
    fun backDuringGameplayOpensPauseAndBackFromPauseResumes() {
        val playing = NavState().push(details).push(Route.Setup("outsider")).push(Route.Gameplay("s1"))
        val paused = playing.back()!!
        assertEquals(Route.Pause("s1"), paused.current)
        assertEquals(playing, paused.back())
    }

    @Test
    fun instructionsFromPauseReturnToPause() {
        val paused = NavState().push(Route.Gameplay("s1")).back()!!
        assertEquals(Route.Pause("s1"), paused.push(Route.Instructions("outsider", fromPause = true)).back()!!.current)
    }

    @Test
    fun leavingAGameClearsTheFlowAndOpensTheTargetRoot() {
        val state = NavState().selectTab(Explore).push(details)
            .selectTab(Home).push(details).push(Route.Gameplay("s1")).replaceTop(Route.Results("r1"))
            .leaveGame(Explore)
        assertEquals(Explore, state.tab)
        assertEquals(listOf(Route.Explore), state.stack)
        assertEquals(listOf(Route.Home), state.stacks.getValue(Home))
    }

    @Test
    fun tabsShowOnlyOnRoots() {
        listOf(Route.Home, Route.Explore, Route.Party, Route.Library)
            .forEach { assertTrue(it.showsTabs, "$it") }
        listOf(
            Route.Settings, Route.Finder, Route.Recommendations, details,
            Route.Instructions("g"), Route.Setup("g"), Route.Players(), Route.Teams(),
            Route.Gameplay("s"), Route.Pause("s"), Route.Results("r"), Route.Resume("s"),
        ).forEach { assertFalse(it.showsTabs, "$it") }
    }

    @Test
    fun stateSurvivesSerialization() {
        val state = NavState().selectTab(Party).push(Route.Players()).push(Route.Gameplay("s1"))
        assertEquals(state, Json.decodeFromString<NavState>(Json.encodeToString(state)))
    }

    @Test
    fun unknownOrMalformedGameIdsResolveToNull() {
        val registry = GameRegistry(emptyList())
        assertNull(registry.findOrNull("outsider"))
        assertNull(registry.findOrNull("Not A Valid Id!"))
    }
}

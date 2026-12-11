package app.bazilo.navigation

import app.bazilo.core.GameDefinition
import app.bazilo.core.GameId
import app.bazilo.core.GameRegistry
import app.bazilo.ui.audio.Track
import app.bazilo.ui.component.BaziloDestination
import kotlinx.serialization.Serializable

/**
 * The route contract from docs/design/information-architecture.md. Parameters are stable IDs only;
 * screens resolve data from local state. A game ID stays a String so an unknown or malformed ID
 * reaches the screen and shows a message instead of failing during navigation.
 * The "origin" of details and the caller of players/teams are the entry below in the tab's back
 * stack, so back returns there without a parameter.
 */
@Serializable
sealed interface Route {
    @Serializable data object Home : Route

    @Serializable data object Explore : Route

    @Serializable data object Party : Route

    @Serializable data object Library : Route

    @Serializable data object Settings : Route

    /** Privacy and ad choices placeholder from Settings (S18); ads/consent land in #43/#45. */
    @Serializable data object Privacy : Route

    @Serializable data class Category(val categoryId: String) : Route

    @Serializable data class Search(val query: String = "") : Route

    @Serializable data object Filters : Route

    @Serializable data object Finder : Route

    @Serializable data object Recommendations : Route

    @Serializable data class GameDetails(val gameId: String) : Route

    /** [fromPause]: opened from pause, so it offers no setup action and back returns to pause. */
    @Serializable data class Instructions(val gameId: String, val fromPause: Boolean = false) : Route

    @Serializable data class Setup(val gameId: String, val replayResultId: String? = null) : Route

    /** [gameId] is the setup draft being edited; null when opened from Party. */
    @Serializable data class Players(val gameId: String? = null) : Route

    @Serializable data class Teams(val gameId: String? = null) : Route

    @Serializable data class Gameplay(val sessionId: String) : Route

    @Serializable data class Pause(val sessionId: String) : Route

    @Serializable data class Results(val resultId: String) : Route

    @Serializable data class Resume(val sessionId: String) : Route
}

val BaziloDestination.root: Route
    get() = when (this) {
        BaziloDestination.Home -> Route.Home
        BaziloDestination.Explore -> Route.Explore
        BaziloDestination.Party -> Route.Party
        BaziloDestination.Library -> Route.Library
    }

/**
 * Theme on the home screen, setup and the library. A game's own loop on the table and on pause.
 * Every other screen, including results, is quiet.
 */
fun soundtrack(route: Route, gameId: String?): Track? = when (route) {
    Route.Home, Route.Library, is Route.Setup -> Track.THEME

    is Route.Gameplay, is Route.Pause -> when (gameId) {
        "bussen" -> Track.BUSSEN
        "time-bomb" -> Track.TIME_BOMB
        "outsider" -> Track.OUTSIDER
        "pantomime" -> Track.PANTOMIME
        else -> null
    }

    else -> null
}

/** Tabs show on the four roots and the catalogue browsing views; every other route is focused. */
val Route.showsTabs: Boolean
    get() = this is Route.Home || this is Route.Explore || this is Route.Party || this is Route.Library ||
        this is Route.Category || this is Route.Search

/** Null for malformed or unregistered IDs: the screen shows "This game isn't available". */
fun GameRegistry.findOrNull(gameId: String): GameDefinition? =
    runCatching { GameId(gameId) }.getOrNull()?.let(::find)

/** Immutable app navigation state: one back stack per tab, each starting at the tab's root. */
@Serializable
data class NavState(
    val tab: BaziloDestination = BaziloDestination.Home,
    val stacks: Map<BaziloDestination, List<Route>> = BaziloDestination.entries.associateWith { listOf(it.root) },
) {
    val stack: List<Route> get() = stacks.getValue(tab)
    val current: Route get() = stack.last()

    /** Switching keeps each tab's stack; reselecting the current tab returns to its root. */
    fun selectTab(destination: BaziloDestination): NavState =
        if (destination == tab) withStack(listOf(tab.root)) else copy(tab = destination)

    fun push(route: Route): NavState = withStack(stack + route)

    /** For steps that must not be returned to, e.g. resume -> gameplay. */
    fun replaceTop(route: Route): NavState = withStack(stack.dropLast(1) + route)

    /**
     * System back (Android back, iOS swipe-back). Gameplay opens pause instead of leaving; a tab
     * root other than Home goes to Home; null means Home root, where the system closes the app.
     */
    fun back(): NavState? {
        val top = current
        return when {
            top is Route.Gameplay -> push(Route.Pause(top.sessionId))
            stack.size > 1 -> withStack(stack.dropLast(1))
            tab != BaziloDestination.Home -> copy(tab = BaziloDestination.Home)
            else -> null
        }
    }

    /** Leaves the game flow (pause/results actions): clears it from this tab and opens [destination] at its root. */
    fun leaveGame(destination: BaziloDestination): NavState =
        copy(tab = destination, stacks = stacks + (tab to listOf(tab.root)) + (destination to listOf(destination.root)))

    private fun withStack(newStack: List<Route>) = copy(stacks = stacks + (tab to newStack))
}

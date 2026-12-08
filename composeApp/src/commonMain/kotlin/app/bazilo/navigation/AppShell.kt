package app.bazilo.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import app.bazilo.AppContainer
import app.bazilo.explore.ExploreFilterState
import app.bazilo.ui.component.BaziloBottomBar
import app.bazilo.ui.component.BaziloDestination
import app.bazilo.ui.theme.BaziloScreen
import app.bazilo.ui.theme.BaziloSpacing
import app.bazilo.ui.theme.BaziloTheme
import kotlinx.serialization.json.Json

private val navStateSaver = Saver<NavState, String>(
    save = { Json.encodeToString(it) },
    restore = { Json.decodeFromString(it) },
)

/** String saver so we do not require @Serializable on :core enums. */
private val exploreFilterSaver = Saver<ExploreFilterState, String>(
    save = { it.encode() },
    restore = { ExploreFilterState.decode(it) },
)

/**
 * App shell: one Navigation 3 back stack per tab. Every tab's entries stay decorated (so each keeps its
 * saved UI state); NavDisplay shows Home's stack plus the selected tab's, so back from another tab's
 * root lands on Home, as in the Navigation 3 multiple-back-stacks pattern.
 */
@Composable
fun AppShell(
    container: AppContainer,
    settingsContent: @Composable ColumnScope.() -> Unit,
) {
    var nav by rememberSaveable(stateSaver = navStateSaver) { mutableStateOf(NavState()) }
    var exploreFilters by rememberSaveable(stateSaver = exploreFilterSaver) {
        mutableStateOf(ExploreFilterState())
    }
    val actions = NavActions(
        state = { nav },
        update = { nav = it },
    )
    val stateHolder = rememberSaveableStateHolderNavEntryDecorator<Pair<BaziloDestination, Route>>()
    val entriesByTab = BaziloDestination.entries.associateWith { tab ->
        rememberDecoratedNavEntries(
            // The tab is part of the key so the same route in two tabs keeps separate state.
            backStack = nav.stacks.getValue(tab).map { tab to it },
            entryDecorators = listOf(stateHolder),
            entryProvider = { key ->
                NavEntry(key) {
                    RouteScreen(
                        route = key.second,
                        container = container,
                        nav = actions,
                        exploreFilters = exploreFilters,
                        onExploreFiltersChange = { exploreFilters = it },
                        settingsContent = settingsContent,
                    )
                }
            },
        )
    }
    val home = entriesByTab.getValue(BaziloDestination.Home)
    val entries = if (nav.tab == BaziloDestination.Home) home else home + entriesByTab.getValue(nav.tab)

    Column(
        Modifier
            .fillMaxSize()
            .background(BaziloTheme.colors.background)
            .safeDrawingPadding(),
    ) {
        NavDisplay(
            entries = entries,
            modifier = Modifier.weight(1f),
            onBack = { actions.back() },
        )
        if (nav.current.showsTabs) {
            BaziloBottomBar(
                selected = nav.tab,
                onSelect = { nav = nav.selectTab(it) },
                modifier = Modifier.padding(horizontal = BaziloScreen.compactPaddingInline, vertical = BaziloSpacing.xs),
            )
        }
    }
}

class NavActions(private val state: () -> NavState, private val update: (NavState) -> Unit) {
    fun push(route: Route) = update(state().push(route))
    fun replaceTop(route: Route) = update(state().replaceTop(route))
    fun back() { state().back()?.let(update) }
    fun leaveGame(destination: BaziloDestination) = update(state().leaveGame(destination))
}

/** Gameplay intercepts back before NavDisplay does, so back opens pause instead of previewing a pop. */
@Composable
internal fun InterceptBack(onBack: () -> Unit) {
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        onBackCompleted = onBack,
    )
}

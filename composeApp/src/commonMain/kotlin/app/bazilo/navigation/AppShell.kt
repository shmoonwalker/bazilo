package app.bazilo.navigation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import app.bazilo.AppContainer
import app.bazilo.core.Preferences
import app.bazilo.explore.ExploreFilterState
import app.bazilo.finder.FinderDraft
import app.bazilo.game.SecureWindow
import app.bazilo.ui.LocalSharedArt
import app.bazilo.ui.audio.LocalAudio
import app.bazilo.ui.audio.Sound
import app.bazilo.ui.component.BaziloBottomBar
import app.bazilo.ui.component.BaziloDestination
import app.bazilo.ui.table.reducedMotion
import app.bazilo.ui.theme.BaziloScreen
import app.bazilo.ui.theme.BaziloSpacing
import app.bazilo.ui.theme.BaziloTheme
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

private val navStateSaver = Saver<NavState, String>(
    save = { Json.encodeToString(it) },
    restore = { Json.decodeFromString(it) },
)

private val finderDraftSaver = Saver<FinderDraft, String>(
    save = { it.encode() },
    restore = { FinderDraft.decode(it) },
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
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun AppShell(app: AppContainer) {
    var nav by rememberSaveable(stateSaver = navStateSaver) { mutableStateOf(NavState()) }
    var finderDraft by rememberSaveable(stateSaver = finderDraftSaver) { mutableStateOf(FinderDraft()) }
    var exploreFilters by rememberSaveable(stateSaver = exploreFilterSaver) {
        mutableStateOf(ExploreFilterState())
    }
    val game by app.flow.active.collectAsState()
    val secret = game?.session?.secretOnScreen() == true
    var covered by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val audio = LocalAudio.current
    val preferences by app.preferences.data.collectAsState(initial = Preferences())
    val route = nav.current
    val gameId = game?.definition?.metadata?.id?.value
    LaunchedEffect(route, gameId, preferences.music) {
        val track = soundtrack(route, gameId)
        if (track == null) {
            audio.stop()
        } else {
            audio.play(track)
        }
    }
    var heardRoute by remember { mutableStateOf(false) }
    LaunchedEffect(route) {
        if (heardRoute) {
            audio.play(Sound.SWOOSH)
        }
        heardRoute = true
    }
    // The app's lifecycle, read outside NavDisplay (entries have their own). ON_PAUSE is iOS
    // will-resign-active, before the app-switcher snapshot; on Android it precedes ON_STOP.
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        covered = secret
        audio.setForeground(false)
        scope.launch { app.flow.pause() }
        // Come back on the pause screen (S12), not on a frozen game.
        if (nav.current is Route.Gameplay) nav = nav.back() ?: nav
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        covered = false
        audio.setForeground(true)
    }
    SecureWindow(secret)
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
                        app = app,
                        nav = actions,
                        finderDraft = finderDraft,
                        onFinderDraftChange = { finderDraft = it },
                        exploreFilters = exploreFilters,
                        onExploreFiltersChange = { exploreFilters = it },
                    )
                }
            },
        )
    }
    val home = entriesByTab.getValue(BaziloDestination.Home)
    val entries = if (nav.tab == BaziloDestination.Home) home else home + entriesByTab.getValue(nav.tab)

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .background(BaziloTheme.colors.background)
                .safeDrawingPadding(),
        ) {
            val reduced = reducedMotion()
            SharedTransitionLayout(Modifier.weight(1f)) {
                CompositionLocalProvider(LocalSharedArt provides this) {
                    NavDisplay(
                        entries = entries,
                        onBack = { actions.back() },
                        transitionSpec = { screenTransition(reduced, forward = true) },
                        popTransitionSpec = { screenTransition(reduced, forward = false) },
                        predictivePopTransitionSpec = { screenTransition(reduced, forward = false) },
                    )
                }
            }
            if (nav.current.showsTabs) {
                BaziloBottomBar(
                    selected = nav.tab,
                    onSelect = { nav = nav.selectTab(it) },
                    modifier = Modifier.padding(horizontal = BaziloScreen.compactPaddingInline, vertical = BaziloSpacing.xs),
                )
            }
        }
        if (covered) SecretCover()
    }
}

/** Screens slide in a little and scale up as they come; back plays it in reverse. Reduced motion: a plain cut. */
private fun screenTransition(reduced: Boolean, forward: Boolean): ContentTransform {
    if (reduced) return EnterTransition.None togetherWith ExitTransition.None
    val move = tween<IntOffset>(SCREEN_MS)
    val scale = tween<Float>(SCREEN_MS)
    val sign = if (forward) 1 else -1
    return (slideInHorizontally(move) { sign * it / 4 } + scaleIn(scale, if (forward) 0.92f else 1.04f) + fadeIn(tween(SCREEN_MS / 2))) togetherWith
        (slideOutHorizontally(move) { -sign * it / 6 } + scaleOut(scale, if (forward) 1.04f else 0.92f) + fadeOut(tween(SCREEN_MS / 2)))
}

private const val SCREEN_MS = 320

/** Covers private information while the app is in the background (FR-13). */
@Composable
private fun SecretCover() {
    Box(
        Modifier
            .fillMaxSize()
            .background(BaziloTheme.colors.background)
            .pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.Center,
    ) {
        Text("Hidden while you're away", style = BaziloTheme.typography.title, color = BaziloTheme.colors.text)
    }
}

class NavActions(private val state: () -> NavState, private val update: (NavState) -> Unit) {
    fun push(route: Route) = update(state().push(route))
    fun replaceTop(route: Route) = update(state().replaceTop(route))
    fun back() { state().back()?.let(update) }
    fun selectTab(destination: BaziloDestination) = update(state().selectTab(destination))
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

package app.bazilo

import app.bazilo.ads.AdGate
import app.bazilo.ads.AdService
import app.bazilo.ads.NoOpAdService
import app.bazilo.core.FavoritesService
import app.bazilo.core.GameDefinition
import app.bazilo.core.GameId
import app.bazilo.core.GameRegistry
import app.bazilo.core.HistoryService
import app.bazilo.core.Library
import app.bazilo.core.Party
import app.bazilo.core.PartyService
import app.bazilo.core.Preferences
import app.bazilo.core.SessionService
import app.bazilo.core.Store
import app.bazilo.core.resetAllLocalData
import app.bazilo.data.BaziloStores
import app.bazilo.game.GameFlow
import app.bazilo.games.bussen.BussenGame
import app.bazilo.games.bussen.BussenUi
import app.bazilo.games.outsider.OutsiderGame
import app.bazilo.games.outsider.OutsiderUi
import app.bazilo.games.pantomime.PantomimeGame
import app.bazilo.games.pantomime.PantomimeUi
import app.bazilo.games.timebomb.TimeBombGame
import app.bazilo.games.timebomb.TimeBombUi
import app.bazilo.testgame.PracticeCounter
import app.bazilo.testgame.PracticeCounterUi
import app.bazilo.ui.game.GameUi
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.TimeSource

/** A game's two halves, paired by the same [GameId]. */
class BundledGame(val definition: GameDefinition, val ui: GameUi) {
    init {
        require(definition.metadata.id == ui.gameId) { "UI ${ui.gameId} does not match ${definition.metadata.id}" }
    }
}

/** Real games, one line per game module (#51–#54). */
private val realGames: List<BundledGame> = listOf(
    BundledGame(OutsiderGame, OutsiderUi),
    BundledGame(TimeBombGame, TimeBombUi),
    BundledGame(PantomimeGame, PantomimeUi),
    BundledGame(BussenGame, BussenUi),
)

/** The test game is bundled only until a real game exists, so the flow is usable now and never ships beside real games. */
val bundledGames: List<BundledGame> = realGames.ifEmpty { listOf(BundledGame(PracticeCounter, PracticeCounterUi)) }

/**
 * The app's object graph, built once per process (manual DI, architecture doc §8).
 * Extends the #41 graph with [history] and store handles for Settings reset (#42).
 */
class AppContainer(
    preferences: Store<Preferences>,
    library: Store<Library>,
    party: Store<Party>,
    session: Store<String?>,
    games: List<BundledGame> = bundledGames,
    /** Editorial featured order for Home; unknown or unpublished IDs are skipped. */
    val featuredIds: List<GameId> = emptyList(),
    /** Platform ads; only [leaveResults] can show one. */
    adService: AdService = NoOpAdService,
    /** Host monotonic foreground clock; shared by [flow], pause/checkpoint, ad pacing and timed game UIs. */
    val nowMs: () -> Long = TimeSource.Monotonic.markNow().let { started -> { started.elapsedNow().inWholeMilliseconds } },
    /** Seed for each new game; fixed only by recorded play-throughs. */
    newSeed: () -> Long = { Random.nextLong() },
) {
    private val uis = games.associate { it.definition.metadata.id to it.ui }
    private val wallClockMs = { Clock.System.now().toEpochMilliseconds() }
    private val libraryStore = library
    private val partyStore = party
    private val sessionStore = session

    val registry = GameRegistry(games.map { it.definition })
    val preferences = preferences
    val party = PartyService(party)
    val favorites = FavoritesService(library, registry)
    val history = HistoryService(library, registry, wallClockMs)
    val sessions = SessionService(session, registry, history, wallClockMs)
    val flow = GameFlow(sessions, nowMs = nowMs, newSeed = newSeed)
    val ads = AdGate(adService, preferences, nowMs)

    fun ui(id: GameId): GameUi? = uis[id]

    /**
     * Leaving results (S13): may show a full-screen ad over the results, then clears the outcome and [then] navigates.
     * The only ad call site. The outcome is cleared after the ad so the results screen stays put underneath it.
     */
    suspend fun leaveResults(then: () -> Unit) {
        suspendCoroutine { done -> ads.afterResults { done.resume(Unit) } }
        flow.finish()
        then()
    }

    /** Settings "Reset all local data" (J07); UI confirms first. */
    suspend fun resetLocalData() =
        resetAllLocalData(preferences, libraryStore, partyStore, sessionStore)
}

/** Build once per process: [BaziloStores] allows one live instance per file. */
fun AppContainer(stores: BaziloStores, ads: AdService = NoOpAdService) =
    AppContainer(stores.preferences, stores.library, stores.party, stores.session, adService = ads)

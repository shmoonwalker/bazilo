package app.bazilo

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
import app.bazilo.data.BaziloStores
import app.bazilo.game.GameFlow
import app.bazilo.testgame.PracticeCounter
import app.bazilo.testgame.PracticeCounterUi
import app.bazilo.ui.game.GameUi
import kotlin.time.Clock
import kotlin.time.TimeSource

/** A game's two halves, paired by the same [GameId]. */
class BundledGame(val definition: GameDefinition, val ui: GameUi) {
    init {
        require(definition.metadata.id == ui.gameId) { "UI ${ui.gameId} does not match ${definition.metadata.id}" }
    }
}

/** Real games, one line per game module (#51–#54). */
private val realGames: List<BundledGame> = emptyList()

/** The test game is bundled only until a real game exists, so the flow is usable now and never ships beside real games. */
val bundledGames: List<BundledGame> = realGames.ifEmpty { listOf(BundledGame(PracticeCounter, PracticeCounterUi)) }

/** The app's object graph, built once per process (manual DI, architecture doc §8). */
class AppContainer(
    preferences: Store<Preferences>,
    library: Store<Library>,
    party: Store<Party>,
    session: Store<String?>,
    games: List<BundledGame> = bundledGames,
) {
    private val uis = games.associate { it.definition.metadata.id to it.ui }
    private val wallClockMs = { Clock.System.now().toEpochMilliseconds() }
    private val started = TimeSource.Monotonic.markNow()

    val registry = GameRegistry(games.map { it.definition })
    val preferences = preferences
    val party = PartyService(party)
    val favorites = FavoritesService(library, registry)
    val sessions = SessionService(session, registry, HistoryService(library, registry, wallClockMs), wallClockMs)
    val flow = GameFlow(sessions, nowMs = { started.elapsedNow().inWholeMilliseconds })

    fun ui(id: GameId): GameUi? = uis[id]
}

/** Build once per process: [BaziloStores] allows one live instance per file. */
fun AppContainer(stores: BaziloStores) = AppContainer(stores.preferences, stores.library, stores.party, stores.session)

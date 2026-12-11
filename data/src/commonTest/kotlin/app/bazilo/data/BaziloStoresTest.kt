package app.bazilo.data

import app.bazilo.core.GameId
import app.bazilo.core.GameRegistry
import app.bazilo.core.HistoryEntry
import app.bazilo.core.HistoryService
import app.bazilo.core.InMemoryStore
import app.bazilo.core.Library
import app.bazilo.core.Party
import app.bazilo.core.Player
import app.bazilo.core.Preferences
import app.bazilo.core.SessionLoad
import app.bazilo.core.SessionService
import app.bazilo.core.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.SYSTEM
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class BaziloStoresTest {
    private val fs = FileSystem.SYSTEM
    private val dir = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "bazilo-data-test-${Random.nextLong().toULong()}"
    private var job = Job()

    init {
        fs.createDirectories(dir)
    }

    @AfterTest
    fun cleanUp() {
        job.cancel()
        fs.deleteRecursively(dir)
    }

    private fun open() = BaziloStores(dir, CoroutineScope(Dispatchers.Default + job))

    /** Simulates a process restart: the old DataStores must be gone before new ones open the files. */
    private suspend fun reopen(): BaziloStores {
        job.cancelAndJoin()
        job = Job()
        return open()
    }

    private val prefs = Preferences(theme = ThemeMode.DARK, sound = false)
    private val library = Library(favorites = listOf(GameId("outsider")), history = listOf(HistoryEntry(GameId("outsider"), 5L)))
    private val party = Party(players = listOf(Player("p1", "Ana", 2)))

    @Test
    fun missingFilesReadAsDefaults() = runTest {
        val stores = open()
        assertEquals(Preferences(), stores.preferences.data.first())
        assertEquals(Library(), stores.library.data.first())
        assertEquals(Party(), stores.party.data.first())
        assertNull(stores.session.data.first())
    }

    @Test
    fun audioSwitchesDefaultAndSurviveRestart() = runTest {
        val stores = open()
        val defaults = stores.preferences.data.first()
        assertEquals(true, defaults.sound)
        assertEquals(false, defaults.music)
        assertEquals(true, defaults.vibration)
        stores.preferences.update { it.copy(sound = false, music = true, vibration = false) }
        val saved = reopen().preferences.data.first()
        assertEquals(false, saved.sound)
        assertEquals(true, saved.music)
        assertEquals(false, saved.vibration)
    }

    @Test
    fun valuesRoundTripAndSurviveRestart() = runTest {
        val stores = open()
        stores.preferences.update { prefs }
        stores.library.update { library }
        stores.party.update { party }
        stores.session.update { """{"any":"json"}""" }

        val reopened = reopen()
        assertEquals(prefs, reopened.preferences.data.first())
        assertEquals(library, reopened.library.data.first())
        assertEquals(party, reopened.party.data.first())
        assertEquals("""{"any":"json"}""", reopened.session.data.first())
    }

    @Test
    fun unknownFieldsAreIgnored() = runTest {
        fs.write(dir / "preferences.json") { writeUtf8("""{"theme":"LIGHT","futureField":1}""") }
        assertEquals(Preferences(theme = ThemeMode.LIGHT), open().preferences.data.first())
    }

    @Test
    fun corruptTypedFilesResetToDefaults() = runTest {
        for (name in listOf("preferences.json", "library.json", "party.json")) fs.write(dir / name) { writeUtf8("{not json") }
        val stores = open()
        assertEquals(Preferences(), stores.preferences.data.first())
        assertEquals(Library(), stores.library.data.first())
        assertEquals(Party(), stores.party.data.first())
        // The other files are untouched by the reset.
        stores.party.update { party }
        assertEquals(party, reopen().party.data.first())
    }

    @Test
    fun corruptSessionIsHandedToCoreUnchanged() = runTest {
        val garbage = "{not a session"
        fs.write(dir / "session.json") { writeUtf8(garbage) }
        val stores = open()
        assertEquals(garbage, stores.session.data.first())

        val registry = GameRegistry(emptyList())
        val sessions = SessionService(stores.session, registry, HistoryService(InMemoryStore(Library()), registry) { 0L }) { 0L }
        assertIs<SessionLoad.Corrupt>(sessions.load())
        assertEquals(garbage, fs.read(dir / "session.json") { readUtf8() }, "never replaced automatically")
    }

    @Test
    fun writingNullClearsTheSession() = runTest {
        val stores = open()
        stores.session.update { "saved" }
        stores.session.update { null }
        assertNull(stores.session.data.first())
        assertNull(reopen().session.data.first())
    }
}

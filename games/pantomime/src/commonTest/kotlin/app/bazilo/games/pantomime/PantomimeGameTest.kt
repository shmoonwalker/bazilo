package app.bazilo.games.pantomime

import app.bazilo.core.GameRegistry
import app.bazilo.core.GameResult
import app.bazilo.core.GameSetup
import app.bazilo.core.GameStatus
import app.bazilo.core.HistoryService
import app.bazilo.core.InMemoryStore
import app.bazilo.core.Library
import app.bazilo.core.Player
import app.bazilo.core.SessionLoad
import app.bazilo.core.SessionService
import app.bazilo.core.SettingValue
import app.bazilo.core.StartResult
import app.bazilo.core.Team
import app.bazilo.core.defaults
import app.bazilo.core.validateSetup
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** The plug, driven the way the host and [PantomimeUi] drive it. */
class PantomimeGameTest {
    private val teams = listOf(Team("t1", "Silent Owls", 0, emptyList()), Team("t2", "Sneaky Pandas", 1, emptyList()))
    private fun setup(vararg settings: Pair<String, SettingValue>) = GameSetup(emptyList(), teams, PantomimeGame.settings.defaults() + ("rounds" to SettingValue.IntValue(3)) + settings)

    @Test fun namedTeamsAloneAreAValidSetup() {
        assertTrue(PantomimeGame.metadata.players.teamsOnly)
        assertFalse(PantomimeGame.metadata.players.namesRequired)
        assertTrue(PantomimeGame.validateSetup(setup()).isEmpty())
        assertTrue(PantomimeGame.validateSetup(setup().copy(players = listOf(Player("p", "Ada", 0)))).isNotEmpty(), "no players")
        assertTrue(PantomimeGame.validateSetup(setup("rounds" to SettingValue.IntValue(13))).isNotEmpty())
        assertTrue(PantomimeGame.validateSetup(setup().copy(settings = PantomimeGame.settings.defaults())).isNotEmpty())
    }

    @Test fun speedUsesEachSelectedTurnLength() {
        for (minutes in 1..3) {
            val speedSetup = setup(
                "kind" to SettingValue.Choice(Kind.SPEED.name),
                "rounds" to SettingValue.IntValue(12),
                "speedMinutes" to SettingValue.Choice(minutes.toString()),
            )
            assertTrue(PantomimeGame.validateSetup(speedSetup).isEmpty())
            val s = PantomimeGame.start(speedSetup, 1) as PantomimeSession
            assertEquals(minutes * 60_000, s.game.view().totalMs)
            assertEquals(24, s.game.view().turns)
        }
    }

    @Test fun aTapAfterTheDeadlineEndsTheTurnInsteadOfScoring() {
        var s = PantomimeGame.start(setup(), 1) as PantomimeSession
        s = s.move(0) { pickCategory(it, WordCategory.ANIMALS) }.move(0) { pickLevel(it, WordLevel.EASY) }
            .move(0) { ready(it) }.move(1_000) { go(it) }
        assertTrue(s.secretOnScreen())
        s = s.move(61_000) { got(it) }
        assertEquals(End.TIME, s.game.view().last!!.end)
        assertFalse(s.secretOnScreen())
    }

    @Test fun pauseFlushesTimeAndHidesTheCard() {
        var s = PantomimeGame.start(setup("kind" to SettingValue.Choice(Kind.SPEED.name)), 1) as PantomimeSession
        s = s.move(0) { pickCategory(it, null) }.move(0) { ready(it) }.move(0) { go(it) }.move(5_000) { got(it) }
        val paused = s.pause(20_000) as PantomimeSession
        assertFalse(paused.secretOnScreen())
        assertEquals(100_000, paused.game.view().remainingMs)
        val back = PantomimeGame.restore(paused.checkpoint(99_999)) as PantomimeSession
        assertEquals(100_000, back.game.view().remainingMs, "no time passes while paused")
    }

    @Test fun aFullGameEndsInATeamRanking() = runTest {
        val registry = GameRegistry(listOf(PantomimeGame))
        val sessions = SessionService(InMemoryStore(null), registry, HistoryService(InMemoryStore(Library()), registry) { 0L }) { 0L }
        val started = sessions.start(PantomimeGame, setup("rounds" to SettingValue.IntValue(1)), seed = 3, nowMs = 0)
        var s = assertIs<StartResult.Started>(started).game.session as PantomimeSession
        repeat(2) {
            s = s.move(0) { pickCategory(it, WordCategory.ANIMALS) }.move(0) { pickLevel(it, WordLevel.HARD) }
                .move(0) { ready(it) }.move(0) { go(it) }.move(1) { got(it) }.move(2) { next(it) }
        }
        val done = assertIs<GameStatus.Completed>(s.status())
        assertEquals(GameResult.Ranking(listOf("t1" to 16, "t2" to 16)), done.result)
    }

    @Test fun oldSavesAreRejectedCleanly() = runTest {
        assertEquals(3, PantomimeGame.metadata.stateVersion)
        val registry = GameRegistry(listOf(PantomimeGame))
        val store = InMemoryStore<String?>(
            """{"gameId":"pantomime","stateVersion":2,"setup":{"players":[]},"checkpoint":"{}","completed":false,"updatedAtMs":0}""",
        )
        val sessions = SessionService(store, registry, HistoryService(InMemoryStore(Library()), registry) { 0L }) { 0L }
        assertIs<SessionLoad.Incompatible>(sessions.load())
    }
}

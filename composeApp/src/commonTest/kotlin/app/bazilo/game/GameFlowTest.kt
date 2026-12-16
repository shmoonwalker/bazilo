package app.bazilo.game

import app.bazilo.AppContainer
import app.bazilo.BundledGame
import app.bazilo.core.GameResult
import app.bazilo.core.GameSetup
import app.bazilo.core.GameStatus
import app.bazilo.core.InMemoryStore
import app.bazilo.core.Library
import app.bazilo.core.Party
import app.bazilo.core.Player
import app.bazilo.core.Preferences
import app.bazilo.core.SessionLoad
import app.bazilo.core.SettingValue
import app.bazilo.core.SetupError
import app.bazilo.core.StartResult
import app.bazilo.core.Team
import app.bazilo.core.validateSetup
import app.bazilo.testgame.PracticeCounter
import app.bazilo.testgame.PracticeCounterUi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GameFlowTest {
    private val sessionStore = InMemoryStore<String?>(null)
    private val library = InMemoryStore(Library())
    private val app = AppContainer(InMemoryStore(Preferences()), library, InMemoryStore(Party()), sessionStore, listOf(BundledGame(PracticeCounter, PracticeCounterUi)))
    private val flow = app.flow
    private val game = PracticeCounter
    private val two = Party(listOf(Player("a", "Ann", 0), Player("b", "Bo", 1)))

    private fun setup(party: Party = two, secret: Boolean = false) =
        game.setupFrom(party, game.initialSettings() + ("secret" to SettingValue.Toggle(secret)))

    private suspend fun started(setup: GameSetup = setup()) = assertIs<StartResult.Started>(flow.start(game, setup)).game

    /** Ann and Bo alternate; with target 5 and 1 point per tap, Ann wins on her 5th tap. */
    private suspend fun playToWin(): List<Boolean> {
        val completions = mutableListOf<Boolean>()
        repeat(9) {
            val s = flow.active.value!!.session as PracticeCounter.Session
            completions += flow.play(s.reveal().score())
        }
        return completions
    }

    @Test
    fun setupStartsFromDefaultsAndReplayKeepsValidPreviousSettings() {
        assertEquals(mapOf("target" to SettingValue.IntValue(5), "step" to SettingValue.Choice("1"), "secret" to SettingValue.Toggle(false)), game.initialSettings())
        val previous = mapOf("target" to SettingValue.IntValue(8), "step" to SettingValue.Choice("9"))
        val replay = game.initialSettings(previous)
        assertEquals(SettingValue.IntValue(8), replay["target"])
        assertEquals(SettingValue.Choice("1"), replay["step"], "an option that no longer exists falls back to the default")
    }

    @Test
    fun setupErrorsPointAtTheFirstInvalidSection() {
        assertEquals(emptyList(), game.validateSetup(setup()))
        val tooFew = game.validateSetup(setup(Party(two.players.take(1))))
        assertEquals(SetupError.Section.PLAYERS, tooFew.first().section)
        val badSetting = game.validateSetup(setup().copy(settings = game.initialSettings() + ("target" to SettingValue.IntValue(99))))
        assertEquals(listOf(SetupError.Section.SETTINGS), badSetting.map { it.section })
    }

    @Test
    fun gamesWithoutTeamsIgnoreTheGroupsTeams() {
        val withTeams = two.copy(teams = listOf(Team("t", "Team 1", 0, listOf("a", "b"))))
        assertEquals(emptyList(), game.setupFrom(withTeams, game.initialSettings()).teams)
    }

    @Test
    fun invalidSetupCannotStart() = runTest {
        assertIs<StartResult.Invalid>(flow.start(game, setup(Party())))
        assertNull(flow.active.value)
        assertNull(sessionStore.data.first())
    }

    @Test
    fun startingWhileAGameIsSavedAsksToReplace() = runTest {
        started()
        flow.exit()
        assertIs<StartResult.ReplaceRequired>(flow.start(game, setup()))
        assertNull(flow.active.value, "cancelling keeps the saved game untouched")
        assertTrue(app.sessions.hasSavedGame())
        assertIs<StartResult.Started>(flow.start(game, setup(), replace = true))
    }

    @Test
    fun completionIsReportedOnceAndSavedUntilResultsAreLeft() = runTest {
        started()
        val completions = playToWin()
        assertEquals(listOf(8), completions.indices.filter { completions[it] }, "only the winning move completes")
        val result = assertIs<GameStatus.Completed>(flow.active.value!!.session.status()).result
        assertEquals(GameResult.Winners(listOf("a")), result)
        assertTrue(sessionStore.data.first()!!.contains("\"completed\":true"))
        assertEquals(1, library.data.first().history.size, "history was recorded once, at start")

        flow.finish()
        assertNull(flow.active.value)
        assertEquals(SessionLoad.None, app.sessions.load())
        assertEquals(game.metadata.id, flow.lastPlayed?.first, "Play again reuses the finished setup")
    }

    @Test
    fun pauseHidesSecretsAndCheckpoints() = runTest {
        started(setup(secret = true))
        flow.play((flow.active.value!!.session as PracticeCounter.Session).reveal())
        assertTrue(flow.active.value!!.session.secretOnScreen())
        flow.pause()
        assertFalse(flow.active.value!!.session.secretOnScreen())
        val restored = assertIs<SessionLoad.Ready>(app.sessions.load()).game
        assertFalse(restored.session.secretOnScreen(), "resume lands on the pass gate")
    }

    @Test
    fun restartKeepsTheSetupWithAFreshGame() = runTest {
        val first = started()
        flow.play((first.session as PracticeCounter.Session).reveal().score())
        assertIs<StartResult.Started>(flow.restart())
        val again = flow.active.value!!
        assertEquals(first.setup, again.setup)
        assertEquals(listOf(0, 0), (again.session as PracticeCounter.Session).state.scores)
    }

    @Test
    fun exitSavesAndResumeRestoresTheGame() = runTest {
        started()
        flow.play((flow.active.value!!.session as PracticeCounter.Session).reveal().score())
        flow.exit()
        assertNull(flow.active.value)
        assertIs<SessionLoad.Ready>(flow.load())
        assertEquals(listOf(1, 0), (flow.active.value!!.session as PracticeCounter.Session).state.scores)
    }

    @Test
    fun quitDropsTheGameAndItsSave() = runTest {
        started()
        flow.pause()
        // The moment the game disappears, the Pause screen reloads; the save must already be gone (#114).
        var saveWhenCleared: String? = "unseen"
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            flow.active.first { it == null }
            saveWhenCleared = sessionStore.data.first()
        }
        flow.quit()
        assertNull(flow.active.value)
        assertNull(saveWhenCleared)
        assertEquals(SessionLoad.None, flow.load())
    }

    @Test
    fun finishDropsTheSaveBeforeTheGame() = runTest {
        started()
        // Results "Home": the moment the game disappears, Results shows RestoreScreen; the save must already be gone.
        var saveWhenCleared: String? = "unseen"
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            flow.active.first { it == null }
            saveWhenCleared = sessionStore.data.first()
        }
        flow.finish()
        assertNull(saveWhenCleared)
        assertEquals(SessionLoad.None, flow.load())
    }

    @Test
    fun unreadableSavesExplainAndOfferDiscard() = runTest {
        sessionStore.update { "not json" }
        val problem = assertNotNull(flow.load().problem { null })
        assertTrue(problem.canDiscard)
        assertEquals("not json", sessionStore.data.first(), "never discarded without the user")
        flow.discard()
        assertEquals(false, flow.load().problem { null }!!.canDiscard, "nothing left to discard")
    }

    @Test
    fun incompatibleAndRemovedGamesExplainAndOfferDiscard() {
        val id = game.metadata.id
        val outdated = assertNotNull(SessionLoad.Incompatible(id).problem { "Practice" })
        assertTrue(outdated.canDiscard && "Practice" in outdated.message)
        assertTrue(assertNotNull(SessionLoad.UnknownGame(id).problem { null }).canDiscard)
    }

    @Test
    fun resultSummariesCoverEveryOutcome() {
        val s = setup()
        assertEquals("Ann wins!", GameResult.Winners(listOf("a")).summary(s).headline)
        assertEquals(ResultSummary("It's a tie!", listOf("Ann", "Bo")), GameResult.Winners(listOf("a", "b")).summary(s))
        assertEquals(ResultSummary("Bo wins!", listOf("1. Bo — 7", "2. Ann — 3")), GameResult.Ranking(listOf("a" to 3, "b" to 7)).summary(s))
        assertEquals("You did it together!", GameResult.Cooperative(true).summary(s).headline)
        assertEquals("Game over", GameResult.NoScore.summary(s).headline)
    }

    @Test
    fun tiedScoresShareAPlaceAndTheNextPlaceSkips() {
        assertEquals(listOf(1, 1, 3), competitionRanks(listOf(9, 9, 4)))
        assertEquals(listOf(1, 2, 2, 4, 4), competitionRanks(listOf(9, 5, 5, 2, 2)))
        assertEquals(emptyList(), competitionRanks(emptyList()))
        val tie = GameResult.Ranking(listOf("a" to 7, "b" to 7)).summary(setup())
        assertEquals(ResultSummary("It's a tie!", listOf("1. Ann — 7", "1. Bo — 7")), tie)
    }
}

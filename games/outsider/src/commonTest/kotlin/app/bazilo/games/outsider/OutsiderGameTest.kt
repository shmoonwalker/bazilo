package app.bazilo.games.outsider

import app.bazilo.core.GameRegistry
import app.bazilo.core.GameResult
import app.bazilo.core.GameSetup
import app.bazilo.core.GameStatus
import app.bazilo.core.HistoryService
import app.bazilo.core.InMemoryStore
import app.bazilo.core.Library
import app.bazilo.core.SessionLoad
import app.bazilo.core.SessionService
import app.bazilo.core.SettingValue
import app.bazilo.core.SetupError
import app.bazilo.core.StartResult
import app.bazilo.core.Team
import app.bazilo.core.defaults
import app.bazilo.core.validateSetup
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import app.bazilo.core.Player as PartyPlayer

/** The plug: the adapter as the host drives it, with moves made the way [OutsiderUi] makes them. */
class OutsiderGameTest {
    private fun setup(n: Int = 4, vararg settings: Pair<String, SettingValue>) =
        GameSetup(List(n) { PartyPlayer("p$it", "Player $it", it) }, settings = OutsiderGame.settings.defaults() + settings)

    /** One UI action: resume if paused, open/hide a card, give a clue, start the vote, vote for the next seat, next round. */
    private fun OutsiderSession.step(): OutsiderSession {
        val g = if (game.publicView().paused) game.resume() else game
        val v = g.publicView()
        val actor = v.actor
        return when (val c = card) {
            is PrivateView.Role -> OutsiderSession(g.hideAndPass(actor!!))

            is PrivateView.Ballot -> OutsiderSession(g.castVote(actor!!, c.candidates.first()))

            null -> when (v.phase) {
                Phase.ROLE_PASS, Phase.VOTE_PASS -> g.openPrivate(actor!!).let { OutsiderSession(it.session, it.view) }
                Phase.CLUES -> OutsiderSession(g.finishClue(actor!!))
                Phase.DISCUSS -> OutsiderSession(g.startVote())
                Phase.GUESS -> OutsiderSession(g.judgeGuess(false))
                Phase.ROUND_RESULT -> OutsiderSession(g.nextRound())
                Phase.FINISHED -> this
            }
        }
    }

    private fun playOut(start: OutsiderSession): OutsiderSession {
        var s = start
        repeat(1000) {
            if (s.status() != GameStatus.InProgress) return s
            assertEquals(s.card != null, s.secretOnScreen())
            s = s.step()
        }
        error("Game did not finish")
    }

    @Test
    fun aFullGameEndsCompletedWithTheEngineScores() {
        val s = playOut(OutsiderGame.start(setup(5, "rounds" to SettingValue.IntValue(2), "clueLaps" to SettingValue.IntValue(2)), seed = 3) as OutsiderSession)
        val v = s.game.publicView()
        assertEquals(Phase.FINISHED, v.phase)
        assertFalse(s.secretOnScreen())
        val ranking = assertIs<GameResult.Ranking>(assertIs<GameStatus.Completed>(s.status()).result)
        assertEquals(v.players.map { it.id to v.scores.getValue(it.id) }, ranking.scores)
        val top = ranking.scores.maxOf { it.second }
        assertEquals(v.winners, ranking.scores.filter { it.second == top }.map { it.first })
        assertEquals(2, v.round)
    }

    @Test
    fun oldSavesAreIncompatible() = runTest {
        // A v1 envelope from the previous build: the host reports it instead of crashing or replaying it.
        val registry = GameRegistry(listOf(OutsiderGame))
        val store = InMemoryStore<String?>(null)
        val sessions = SessionService(store, registry, HistoryService(InMemoryStore(Library()), registry) { 0L }) { 0L }
        val started = assertIs<StartResult.Started>(sessions.start(OutsiderGame, setup(), seed = 7, nowMs = 0)).game
        sessions.checkpoint(started, nowMs = 0)
        store.update { saved -> saved!!.replace("\"stateVersion\":2", "\"stateVersion\":1").also { check(it != saved) } }
        assertIs<SessionLoad.Incompatible>(sessions.load())
    }

    @Test
    fun settingsReachTheEngine() {
        val s = OutsiderGame.start(
            setup(3, "theme" to SettingValue.Choice("MAKING"), "words" to SettingValue.Choice("TRICKY"), "timer" to SettingValue.Choice("0"), "lastChance" to SettingValue.Toggle(false)),
            seed = 1,
        ) as OutsiderSession
        assertEquals(0, s.game.publicView().timerSeconds)
        assertFalse(s.game.publicView().lastChance)
        val opened = s.step()
        val words = englishDeck().filter { it.theme == Theme.MAKING && it.difficulty == Difficulty.TRICKY }.map { it.word }
        val role = assertIs<PrivateView.Role>(opened.card)
        val word = role.word ?: (opened.step().step().card as PrivateView.Role).word
        assertTrue(word in words)
        assertEquals(3, s.game.publicView().rounds)
        assertEquals(Theme.MAKING, s.game.publicView().theme)
    }

    @Test
    fun pauseAndRestoreLandOnACoveredGate() = runTest {
        val registry = GameRegistry(listOf(OutsiderGame))
        val sessions = SessionService(InMemoryStore(null), registry, HistoryService(InMemoryStore(Library()), registry) { 0L }) { 0L }
        var active = assertIs<StartResult.Started>(sessions.start(OutsiderGame, setup(), seed = 7, nowMs = 0)).game

        // A role card is open when the app goes to the background.
        val open = (active.session as OutsiderSession).step()
        assertTrue(open.secretOnScreen())
        active = active.copy(session = open.pause(nowMs = 1))
        assertFalse(active.session.secretOnScreen(), "pause hides the secret")
        sessions.checkpoint(active, nowMs = 1)

        // Process death: the restored game is on the same player's gate, covered.
        val restored = assertIs<SessionLoad.Ready>(sessions.load()).game.session as OutsiderSession
        assertFalse(restored.secretOnScreen())
        assertNull(restored.card)
        assertEquals(Phase.ROLE_PASS, restored.game.publicView().phase)
        assertEquals("p0", restored.game.publicView().actor)
        assertEquals(open.card, restored.step().card, "the same card opens again")

        // Mid-ballot: a covered gate again, committed votes kept.
        var s = restored
        while (s.game.publicView().phase != Phase.VOTE_PASS || s.card != null || s.game.publicView().actor != "p2") s = s.step()
        s = s.step()
        assertIs<PrivateView.Ballot>(s.card)
        val back = OutsiderGame.restore(s.pause(0).checkpoint(0)) as OutsiderSession
        assertFalse(back.secretOnScreen())
        assertEquals("p2", back.game.publicView().actor)
        assertIs<GameStatus.Completed>(playOut(back).status())
    }

    @Test
    fun everySafePointRoundTrips() {
        var s = OutsiderGame.start(setup(3, "rounds" to SettingValue.IntValue(2)), seed = -9) as OutsiderSession
        while (true) {
            val restored = OutsiderGame.restore(s.checkpoint(0)) as OutsiderSession
            assertFalse(restored.secretOnScreen())
            assertEquals(s.checkpoint(0), restored.checkpoint(0))
            if (s.status() != GameStatus.InProgress) break
            s = s.step()
        }
        assertIs<GameStatus.Completed>(OutsiderGame.restore(s.checkpoint(0)).status())
    }

    @Test
    fun sameSeedSameGame() {
        fun game(seed: Long) = playOut(OutsiderGame.start(setup(6), seed) as OutsiderSession).checkpoint(0)
        assertEquals(game(42), game(42))
        assertTrue((1L..10L).map { game(it) }.toSet().size > 1)
    }

    @Test
    fun invalidSetupsAreRejected() {
        fun errors(s: GameSetup) = OutsiderGame.validateSetup(s).map { it.section }
        assertEquals(emptyList(), errors(setup(3)))
        assertEquals(emptyList(), errors(setup(10)))
        assertEquals(listOf(SetupError.Section.PLAYERS), errors(setup(2)))
        assertEquals(listOf(SetupError.Section.PLAYERS), errors(setup(11)))
        val four = setup()
        assertEquals(listOf(SetupError.Section.PLAYERS), errors(four.copy(players = four.players.mapIndexed { i, p -> if (i == 1) p.copy(name = "PLAYER 0") else p })))
        assertEquals(listOf(SetupError.Section.PLAYERS), errors(four.copy(players = four.players.mapIndexed { i, p -> if (i == 1) p.copy(name = "a".repeat(49)) else p })))
        assertEquals(listOf(SetupError.Section.TEAMS), errors(four.copy(teams = listOf(Team("t", "Team", 0, listOf("p0", "p1"))))))
        assertEquals(listOf(SetupError.Section.SETTINGS), errors(setup(4, "rounds" to SettingValue.IntValue(6))))
        assertEquals(listOf(SetupError.Section.SETTINGS), errors(setup(4, "clueLaps" to SettingValue.IntValue(3))))
        assertEquals(listOf(SetupError.Section.SETTINGS), errors(setup(4, "theme" to SettingValue.Choice("SPACE"))))
        assertEquals(listOf(SetupError.Section.SETTINGS), errors(setup(4, "timer" to SettingValue.Choice("45"))))
    }

    @Test
    fun metadataAndDefaultsMatchTheRulebook() {
        assertEquals(listOf(OutsiderGame.metadata), GameRegistry(listOf(OutsiderGame)).games)
        val m = OutsiderGame.metadata
        assertEquals("outsider", m.id.value)
        assertEquals(3, m.players.min)
        assertEquals(10, m.players.max)
        assertEquals(4..7, m.players.recommended)
        // Setup defaults are the engine's defaults.
        val s = OutsiderGame.start(setup(), seed = 0) as OutsiderSession
        val v = s.game.publicView()
        val defaults = Config(emptyList())
        assertEquals(listOf(defaults.rounds, defaults.clueLaps), listOf(v.rounds, v.clueLaps))
        assertEquals(listOf(defaults.theme, defaults.difficulty), listOf(v.theme, v.difficulty))
        assertEquals(listOf(defaults.timerSeconds, defaults.lastChance), listOf<Any>(v.timerSeconds, v.lastChance))
        assertEquals(2, m.stateVersion)
        assertEquals(OutsiderUi.gameId, m.id)
    }
}

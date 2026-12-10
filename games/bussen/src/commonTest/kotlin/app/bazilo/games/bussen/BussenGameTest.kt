package app.bazilo.games.bussen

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
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertSame
import app.bazilo.core.Player as PartyPlayer

/** The plug: the adapter as the host drives it, with moves made the way [BussenUi] makes them. */
class BussenGameTest {
    private fun setup(n: Int = 3, vararg settings: Pair<String, SettingValue>) =
        GameSetup(List(n) { PartyPlayer("p$it", "Player $it", it) }, settings = BussenGame.settings.defaults() + settings)

    private fun BussenSession.step() = smartMove(game.view()).let { m -> BussenSession(game.act(game.view().revision, m, if (m == Move.PICK) game.target() else null)) }

    private fun playOut(start: BussenSession): BussenSession {
        var s = start
        repeat(100_000) {
            assertFalse(s.secretOnScreen(), "open table: nothing is secret")
            if (s.status() != GameStatus.InProgress) return s
            s = s.step()
        }
        error("Game did not finish")
    }

    @Test
    fun aFullGameEndsCompletedWithoutAWinner() {
        val s = playOut(BussenGame.start(setup(4), seed = 1) as BussenSession)
        assertEquals(Stage.RESULTS, s.game.view().stage)
        assertEquals(GameStatus.Completed(GameResult.NoScore), s.status())
    }

    @Test
    fun settingsReachTheEngine() {
        val s = BussenGame.start(
            setup(
                2,
                "pyramidRows" to SettingValue.IntValue(5),
                "order" to SettingValue.Choice(Order.HARD.name),
                "busLength" to SettingValue.IntValue(3),
                "busMode" to SettingValue.Choice(BusMode.HARD.name),
            ),
            seed = 1,
        ) as BussenSession
        assertEquals(Rules(5, Order.HARD, 3, BusMode.HARD), s.game.rules)
        assertEquals(listOf(0, 1), s.game.roster.map { it.colorIndex })
    }

    @Test
    fun pauseAndRestoreLandOnTheSameTable() = runTest {
        val registry = GameRegistry(listOf(BussenGame))
        val sessions = SessionService(InMemoryStore(null), registry, HistoryService(InMemoryStore(Library()), registry) { 0L }) { 0L }
        var active = assertIs<StartResult.Started>(sessions.start(BussenGame, setup(3), seed = 1, nowMs = 0)).game
        var s = active.session as BussenSession
        repeat(14) { s = s.step() } // into the pyramid
        assertSame(s, s.pause(nowMs = 1), "nothing to hide or freeze")
        active = active.copy(session = s)
        sessions.checkpoint(active, nowMs = 1)
        val restored = assertIs<SessionLoad.Ready>(sessions.load()).game.session as BussenSession
        assertEquals(s.game.view(), restored.game.view())
        assertIs<GameStatus.Completed>(playOut(restored).status())
    }

    @Test
    fun anOldCheckpointIsRejected() {
        val v1 = """{"version":1,"game":"bussen","players":[{"id":"a","name":"Ada"},{"id":"b","name":"Bea"}],""" +
            """"rules":{"pyramidRows":3,"stops":3},"seed":1,"events":[]}"""
        assertFailsWith<IllegalArgumentException> { BussenGame.restore(v1) }
        assertEquals(3, BussenGame.metadata.stateVersion)
    }

    @Test
    fun sameSeedSameGame() {
        fun game(seed: Long) = playOut(BussenGame.start(setup(3), seed) as BussenSession).checkpoint(0)
        assertEquals(game(42), game(42))
    }

    @Test
    fun invalidSetupsAreRejected() {
        fun errors(s: GameSetup) = BussenGame.validateSetup(s).map { it.section }
        assertEquals(emptyList(), errors(setup(2)))
        assertEquals(emptyList(), errors(setup(30)))
        assertEquals(listOf(SetupError.Section.PLAYERS), errors(setup(1)))
        assertEquals(listOf(SetupError.Section.PLAYERS), errors(setup(31)))
        val three = setup()
        assertEquals(
            listOf(SetupError.Section.PLAYERS),
            errors(three.copy(players = three.players.mapIndexed { i, p -> if (i == 1) p.copy(name = "a".repeat(65)) else p })),
        )
        assertEquals(listOf(SetupError.Section.TEAMS), errors(three.copy(teams = listOf(Team("t", "Team", 0, listOf("p0", "p1"))))))
        assertEquals(listOf(SetupError.Section.SETTINGS), errors(setup(3, "pyramidRows" to SettingValue.IntValue(2))))
        assertEquals(listOf(SetupError.Section.SETTINGS), errors(setup(3, "busLength" to SettingValue.IntValue(6))))
        assertEquals(listOf(SetupError.Section.SETTINGS), errors(setup(3, "order" to SettingValue.Choice("OTHER"))))
        assertEquals(listOf(SetupError.Section.SETTINGS), errors(setup(3, "busMode" to SettingValue.Choice("EASY"))))
    }

    /** The UI maps the engine's suits to the shared kit's by position. */
    @Test
    fun suitsLineUpWithTheSharedCardKit() {
        assertEquals(Suit.entries.map { it.name }, app.bazilo.ui.table.CardSuit.entries.map { it.name })
        assertEquals(Suit.entries.map { it.red }, app.bazilo.ui.table.CardSuit.entries.map { it.red })
    }

    @Test
    fun metadataAndDefaultsMatchTheRulebook() {
        assertEquals(listOf(BussenGame.metadata), GameRegistry(listOf(BussenGame)).games)
        val m = BussenGame.metadata
        assertEquals("bussen", m.id.value)
        assertEquals(2..30, m.players.min..m.players.max)
        val s = BussenGame.start(setup(), seed = 0) as BussenSession
        assertEquals(Rules(), s.game.rules)
        assertEquals(BussenUi.gameId, m.id)
        val words = (listOf(m.shortDescription, m.fullDescription, m.instructions.objective, m.instructions.winning) + m.instructions.steps + m.instructions.examples)
            .joinToString(" ").lowercase()
        val banned = Regex("\\b(drink\\w*|sips?|shots?|beers?|booze|cheers|glass\\w*|bottles?|chug\\w*|down it|points?)\\b")
        assertEquals(null, banned.find(words)?.value, "nothing refers to drinking or points")
    }
}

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
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import app.bazilo.core.Player as PartyPlayer

/** The plug: the adapter as the host drives it, with moves made the way [BussenUi] makes them. */
class BussenGameTest {
    private fun setup(n: Int = 3, vararg settings: Pair<String, SettingValue>) =
        GameSetup(List(n) { PartyPlayer("p$it", "Player $it", it) }, settings = BussenGame.settings.defaults() + settings)

    /** One UI action: resume a cover, open a handoff, pick a choice, or continue feedback. */
    private fun BussenSession.step(): BussenSession {
        val v = game.view()
        return when (v.step) {
            Step.COVERED -> BussenSession(game.resume(v.actor))

            Step.HANDOFF -> BussenSession(game.act(v.revision, v.actor, Move.OPEN))

            Step.FEEDBACK -> BussenSession(game.act(v.revision, v.actor, Move.NEXT))

            Step.CHOICE -> {
                val move = when (v.stage) {
                    Stage.PYRAMID -> Move.FLIP
                    else -> v.choices[(v.revision + 3) % v.choices.size]
                }
                BussenSession(game.act(v.revision, v.actor, move))
            }

            Step.FINISHED -> this
        }
    }

    private fun playOut(start: BussenSession): BussenSession {
        var s = start
        repeat(2000) {
            if (s.status() != GameStatus.InProgress) return s
            val v = s.game.view()
            val expectSecret = (v.stage == Stage.DEAL || v.stage == Stage.BUS) &&
                (v.step == Step.CHOICE || v.step == Step.FEEDBACK)
            assertEquals(expectSecret, s.secretOnScreen())
            s = s.step()
        }
        error("Game did not finish")
    }

    @Test
    fun aFullGameEndsCompletedWithSharedRanking() {
        val s = playOut(
            BussenGame.start(
                setup(2, "pyramidRows" to SettingValue.IntValue(2), "stops" to SettingValue.IntValue(1)),
                seed = 1,
            ) as BussenSession,
        )
        val v = s.game.view()
        assertEquals(Stage.RESULTS, v.stage)
        assertEquals(Step.FINISHED, v.step)
        assertFalse(s.secretOnScreen())
        val ranking = assertIs<GameResult.Ranking>(assertIs<GameStatus.Completed>(s.status()).result)
        assertEquals(v.standings.map { it.player.id to it.points }, ranking.scores)
        val top = ranking.scores.maxOf { it.second }
        assertEquals(v.winners, ranking.scores.filter { it.second == top }.map { it.first })
    }

    @Test
    fun settingsReachTheEngine() {
        val s = BussenGame.start(
            setup(
                2,
                "pyramidRows" to SettingValue.IntValue(4),
                "stops" to SettingValue.IntValue(2),
                "fourth" to SettingValue.Choice(Fourth.EXACT_SUIT.name),
            ),
            seed = 1,
        ) as BussenSession
        assertEquals(Rules(4, 2, Fourth.EXACT_SUIT), s.game.rules)
        var cur = s
        while (cur.game.view().question != 4 || cur.game.view().step != Step.CHOICE) {
            cur = cur.step()
        }
        assertEquals(
            listOf(Move.HEARTS, Move.DIAMONDS, Move.CLUBS, Move.SPADES),
            cur.game.view().choices,
        )
    }

    @Test
    fun teamsAreRejected() {
        val withTeams = setup(4).copy(teams = listOf(Team("t", "Team", 0, listOf("p0", "p1"))))
        assertEquals(listOf(SetupError.Section.TEAMS), BussenGame.validateSetup(withTeams).map { it.section })
    }

    @Test
    fun pauseAndRestoreLandOnACoveredGate() = runTest {
        val registry = GameRegistry(listOf(BussenGame))
        val sessions = SessionService(InMemoryStore(null), registry, HistoryService(InMemoryStore(Library()), registry) { 0L }) { 0L }
        var active = assertIs<StartResult.Started>(
            sessions.start(BussenGame, setup(2, "pyramidRows" to SettingValue.IntValue(2), "stops" to SettingValue.IntValue(1)), seed = 1, nowMs = 0),
        ).game

        // Private deal choice open when the app goes to the background.
        var s = (active.session as BussenSession).step() // OPEN
        assertEquals(Step.CHOICE, s.game.view().step)
        assertTrue(s.secretOnScreen())
        active = active.copy(session = s.pause(nowMs = 1))
        assertFalse(active.session.secretOnScreen(), "pause hides the hand")
        assertEquals(Step.COVERED, (active.session as BussenSession).game.view().step)
        sessions.checkpoint(active, nowMs = 1)

        // Process death: restored on the covered gate, not the hand.
        val restored = assertIs<SessionLoad.Ready>(sessions.load()).game.session as BussenSession
        assertFalse(restored.secretOnScreen())
        assertEquals(Step.COVERED, restored.game.view().step)
        assertTrue(restored.game.view().references.isEmpty())
        assertEquals("p0", restored.game.view().actor)

        val reopened = restored.step()
        assertEquals(Step.CHOICE, reopened.game.view().step)
        assertTrue(reopened.secretOnScreen())

        // Pyramid is public: secretOnScreen stays false through a flip.
        var mid = reopened
        while (mid.game.view().stage != Stage.PYRAMID) mid = mid.step()
        assertFalse(mid.secretOnScreen())
        assertIs<GameStatus.Completed>(playOut(mid).status())
    }

    @Test
    fun everySafePointRoundTrips() {
        var s = BussenGame.start(
            setup(2, "pyramidRows" to SettingValue.IntValue(2), "stops" to SettingValue.IntValue(1)),
            seed = -9,
        ) as BussenSession
        while (true) {
            val restored = BussenGame.restore(s.checkpoint(0)) as BussenSession
            assertFalse(restored.secretOnScreen())
            if (s.game.view().stage != Stage.RESULTS) {
                assertEquals(Step.COVERED, restored.game.view().step)
            }
            assertEquals(s.checkpoint(0), restored.checkpoint(0))
            if (s.status() != GameStatus.InProgress) break
            s = s.step()
        }
        assertIs<GameStatus.Completed>(BussenGame.restore(s.checkpoint(0)).status())
    }

    @Test
    fun sameSeedSameDeal() {
        fun game(seed: Long) = playOut(
            BussenGame.start(
                setup(2, "pyramidRows" to SettingValue.IntValue(2), "stops" to SettingValue.IntValue(1)),
                seed,
            ) as BussenSession,
        ).checkpoint(0)
        assertEquals(game(42), game(42))
        assertTrue((1L..10L).map { game(it) }.toSet().size > 1)
    }

    @Test
    fun invalidSetupsAreRejected() {
        fun errors(s: GameSetup) = BussenGame.validateSetup(s).map { it.section }
        assertEquals(emptyList(), errors(setup(2)))
        assertEquals(emptyList(), errors(setup(8)))
        assertEquals(listOf(SetupError.Section.PLAYERS), errors(setup(1)))
        assertEquals(listOf(SetupError.Section.PLAYERS), errors(setup(9)))
        val three = setup()
        assertEquals(
            listOf(SetupError.Section.PLAYERS),
            errors(three.copy(players = three.players.mapIndexed { i, p -> if (i == 1) p.copy(name = "PLAYER 0") else p })),
        )
        assertEquals(
            listOf(SetupError.Section.PLAYERS),
            errors(three.copy(players = three.players.mapIndexed { i, p -> if (i == 1) p.copy(name = "a".repeat(65)) else p })),
        )
        assertEquals(listOf(SetupError.Section.TEAMS), errors(three.copy(teams = listOf(Team("t", "Team", 0, listOf("p0", "p1"))))))
        assertEquals(listOf(SetupError.Section.SETTINGS), errors(setup(3, "pyramidRows" to SettingValue.IntValue(1))))
        assertEquals(listOf(SetupError.Section.SETTINGS), errors(setup(3, "stops" to SettingValue.IntValue(6))))
        assertEquals(listOf(SetupError.Section.SETTINGS), errors(setup(3, "fourth" to SettingValue.Choice("OTHER"))))
    }

    @Test
    fun metadataAndDefaultsMatchTheRulebook() {
        assertEquals(listOf(BussenGame.metadata), GameRegistry(listOf(BussenGame)).games)
        val m = BussenGame.metadata
        assertEquals("bussen", m.id.value)
        assertEquals(2, m.players.min)
        assertEquals(8, m.players.max)
        assertEquals(3..6, m.players.recommended)
        assertEquals(5..15, m.durationMinutes)
        val s = BussenGame.start(setup(), seed = 0) as BussenSession
        assertEquals(Rules(), s.game.rules)
        assertEquals(BussenUi.gameId, m.id)
    }
}

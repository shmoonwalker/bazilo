package app.bazilo.games.pantomime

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

/** The plug: the adapter as the host drives it, with moves made the way [PantomimeUi] makes them. */
class PantomimeGameTest {
    private fun setup(n: Int = 4, vararg settings: Pair<String, SettingValue>, teams: List<Team> = emptyList()) =
        GameSetup(
            List(n) { PartyPlayer("p$it", "Player $it", it) },
            teams = teams,
            settings = PantomimeGame.settings.defaults() + settings,
        )

    /** One UI action: resume if paused, reveal/start/correct/pass/advance. */
    private fun PantomimeSession.step(nowMs: Long = 0): PantomimeSession {
        val g = if (game.view().paused) game.resume() else game
        val v = g.view()
        return when (v.phase) {
            Phase.HANDOFF -> PantomimeSession(g.reveal(v.turn, v.seat!!.actor))
            Phase.PRIVATE -> PantomimeSession(g.startActing(v.turn), actingAnchorMs = nowMs)
            Phase.ACTING -> PantomimeSession(g.correct(v.turn))
            Phase.RECAP -> PantomimeSession(g.advance(v.turn))
            Phase.FINISHED -> this
        }
    }

    private fun playOut(start: PantomimeSession): PantomimeSession {
        var s = start
        var t = 0L
        repeat(1000) {
            if (s.status() != GameStatus.InProgress) return s
            assertEquals(s.game.view().prompt != null, s.secretOnScreen())
            s = s.step(t)
            t += 1
        }
        error("Game did not finish")
    }

    @Test
    fun aFullGameEndsCompletedWithTheEngineScores() {
        val s = playOut(
            PantomimeGame.start(
                setup(4, "cycles" to SettingValue.IntValue(1), "theme" to SettingValue.Choice("EVERYDAY")),
                seed = 42,
            ) as PantomimeSession,
        )
        val v = s.game.view()
        assertEquals(Phase.FINISHED, v.phase)
        assertFalse(s.secretOnScreen())
        val ranking = assertIs<GameResult.Ranking>(assertIs<GameStatus.Completed>(s.status()).result)
        assertEquals(v.scores.toList(), ranking.scores)
        val top = ranking.scores.maxOf { it.second }
        assertEquals(v.winners, ranking.scores.filter { it.second == top }.map { it.first })
        assertEquals(4, v.turns)
    }

    @Test
    fun settingsReachTheEngine() {
        val s = PantomimeGame.start(
            setup(
                3,
                "cycles" to SettingValue.IntValue(2),
                "seconds" to SettingValue.Choice("30"),
                "theme" to SettingValue.Choice("WILDLIFE"),
                "scenes" to SettingValue.Choice("HARD"),
            ),
            seed = 1,
        ) as PantomimeSession
        val cfg = s.game.settings()
        assertEquals(2, cfg.cycles)
        assertEquals(30, cfg.seconds)
        assertEquals(Theme.WILDLIFE, cfg.theme)
        assertEquals(Difficulty.HARD, cfg.difficulty)
        val opened = s.step()
        val prompt = requireNotNull(opened.game.view().prompt)
        assertEquals(Theme.WILDLIFE, prompt.theme)
        assertEquals(Difficulty.HARD, prompt.difficulty)
    }

    @Test
    fun pauseAndRestoreLandOnACoveredGate() = runTest {
        val registry = GameRegistry(listOf(PantomimeGame))
        val sessions = SessionService(InMemoryStore(null), registry, HistoryService(InMemoryStore(Library()), registry) { 0L }) { 0L }
        var active = assertIs<StartResult.Started>(
            sessions.start(PantomimeGame, setup(3, "cycles" to SettingValue.IntValue(1)), seed = 7, nowMs = 0),
        ).game

        // Private scene open when the app goes to the background.
        var s = (active.session as PantomimeSession).step()
        assertTrue(s.secretOnScreen())
        assertEquals(Phase.PRIVATE, s.game.view().phase)
        val prompt = s.game.view().prompt
        active = active.copy(session = s.pause(nowMs = 1))
        assertFalse(active.session.secretOnScreen(), "pause hides the scene")
        assertEquals(Phase.HANDOFF, (active.session as PantomimeSession).game.view().phase)
        sessions.checkpoint(active, nowMs = 1)

        // Process death: restored on the covered handoff gate, not the private scene.
        val restored = assertIs<SessionLoad.Ready>(sessions.load()).game.session as PantomimeSession
        assertFalse(restored.secretOnScreen())
        assertNull(restored.game.view().prompt)
        assertEquals(Phase.HANDOFF, restored.game.view().phase)
        val reread = restored.step()
        assertTrue(reread.secretOnScreen())
        assertEquals(prompt, reread.game.view().prompt)

        // Mid-acting: cover again; remaining time preserved after flush.
        s = PantomimeSession(reread.game.startActing(1), actingAnchorMs = 1_000)
        assertFalse(s.secretOnScreen())
        assertEquals(Phase.ACTING, s.game.view().phase)
        val paused = s.pause(nowMs = 1_500) as PantomimeSession
        assertFalse(paused.secretOnScreen())
        assertEquals(Phase.HANDOFF, paused.game.view().phase)
        assertTrue(paused.game.view().remainingMs < s.game.settings().seconds * 1000)
        assertIs<GameStatus.Completed>(playOut(paused).status())
    }

    @Test
    fun everySafePointRoundTrips() {
        var s = PantomimeGame.start(
            setup(3, "cycles" to SettingValue.IntValue(1), "seconds" to SettingValue.Choice("30")),
            seed = -9,
        ) as PantomimeSession
        var t = 0L
        while (true) {
            val restored = PantomimeGame.restore(s.checkpoint(t)) as PantomimeSession
            assertFalse(restored.secretOnScreen())
            assertEquals(s.checkpoint(t), restored.checkpoint(0))
            if (s.status() != GameStatus.InProgress) break
            s = s.step(t)
            t += 1
        }
        assertIs<GameStatus.Completed>(PantomimeGame.restore(s.checkpoint(t)).status())
    }

    @Test
    fun sameSeedSameGame() {
        fun game(seed: Long) = playOut(
            PantomimeGame.start(
                setup(4, "cycles" to SettingValue.IntValue(1), "theme" to SettingValue.Choice("EVERYDAY")),
                seed,
            ) as PantomimeSession,
        ).checkpoint(0)
        assertEquals(game(42), game(42))
        assertTrue((1L..10L).map { game(it) }.toSet().size > 1)
    }

    @Test
    fun invalidSetupsAreRejected() {
        fun errors(s: GameSetup) = PantomimeGame.validateSetup(s).map { it.section }
        assertEquals(emptyList(), errors(setup(2)))
        assertEquals(emptyList(), errors(setup(12)))
        assertEquals(listOf(SetupError.Section.PLAYERS), errors(setup(1)))
        assertEquals(listOf(SetupError.Section.PLAYERS), errors(setup(13)))
        val four = setup()
        assertEquals(
            listOf(SetupError.Section.PLAYERS),
            errors(four.copy(players = four.players.mapIndexed { i, p -> if (i == 1) p.copy(name = "PLAYER 0") else p })),
        )
        assertEquals(
            listOf(SetupError.Section.PLAYERS),
            errors(four.copy(players = four.players.mapIndexed { i, p -> if (i == 1) p.copy(name = "a".repeat(81)) else p })),
        )
        // Differ by more than one: allowUneven=false rejects (2+3 is fine; 2+4 is not).
        assertEquals(
            emptyList(),
            errors(
                setup(
                    5,
                    teams = listOf(
                        Team("t0", "A", 0, listOf("p0", "p1")),
                        Team("t1", "B", 1, listOf("p2", "p3", "p4")),
                    ),
                ),
            ),
        )
        assertEquals(
            listOf(SetupError.Section.TEAMS),
            errors(
                setup(
                    6,
                    teams = listOf(
                        Team("t0", "A", 0, listOf("p0", "p1")),
                        Team("t1", "B", 1, listOf("p2", "p3", "p4", "p5")),
                    ),
                ),
            ),
        )
        assertEquals(listOf(SetupError.Section.SETTINGS), errors(setup(4, "cycles" to SettingValue.IntValue(4))))
        assertEquals(listOf(SetupError.Section.SETTINGS), errors(setup(4, "seconds" to SettingValue.Choice("45"))))
        assertEquals(listOf(SetupError.Section.SETTINGS), errors(setup(4, "theme" to SettingValue.Choice("SPACE"))))
    }

    @Test
    fun metadataAndDefaultsMatchTheRulebook() {
        assertEquals(listOf(PantomimeGame.metadata), GameRegistry(listOf(PantomimeGame)).games)
        val m = PantomimeGame.metadata
        assertEquals("pantomime", m.id.value)
        assertEquals(2, m.players.min)
        assertEquals(12, m.players.max)
        assertEquals(4..8, m.players.recommended)
        val s = PantomimeGame.start(setup(), seed = 0) as PantomimeSession
        val defaults = Config(emptyList())
        val cfg = s.game.settings()
        assertEquals(defaults.cycles, cfg.cycles)
        assertEquals(defaults.seconds, cfg.seconds)
        assertEquals(defaults.theme, cfg.theme)
        assertEquals(defaults.difficulty, cfg.difficulty)
        assertEquals(Mode.INDIVIDUAL, cfg.mode)
        assertEquals(PantomimeUi.gameId, m.id)
    }
}

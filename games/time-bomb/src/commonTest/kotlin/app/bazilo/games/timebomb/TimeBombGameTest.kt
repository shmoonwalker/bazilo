package app.bazilo.games.timebomb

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
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import app.bazilo.core.Player as PartyPlayer

/** The plug: the adapter as the host drives it, with moves made the way [TimeBombUi] makes them. */
class TimeBombGameTest {
    private fun setup(n: Int = 4, vararg settings: Pair<String, SettingValue>, teams: List<Team> = emptyList()) =
        GameSetup(
            List(n) { PartyPlayer("p$it", "Player $it", it) },
            teams = teams,
            settings = TimeBombGame.settings.defaults() + settings,
        )

    /** Play until finished using host times that exercise arm, pass and expiry. */
    private fun playOut(start: TimeBombSession): TimeBombSession {
        var s = start
        var t = 0L
        repeat(500) {
            if (s.status() != GameStatus.InProgress) return s
            assertEquals(s.game.view().phase == Phase.LIVE, s.secretOnScreen())
            when (s.game.view().phase) {
                Phase.READY -> {
                    s = TimeBombSession(s.game.arm(s.game.view().turn.round, t))
                    t += 1
                }

                Phase.PAUSED -> {
                    s = TimeBombSession(s.game.resume(s.game.view().turn.round, t))
                    t += 1
                }

                Phase.LIVE -> {
                    s = TimeBombSession(s.game.pass(s.game.view().turn, t))
                    t += 1
                    if (s.game.view().phase == Phase.LIVE) {
                        t += 100_000
                        s = TimeBombSession(s.game.tick(s.game.view().turn.round, t))
                    }
                }

                Phase.RECAP -> s = TimeBombSession(s.game.next(s.game.view().turn.round))

                Phase.FINISHED -> return s
            }
        }
        error("Game did not finish")
    }

    @Test
    fun aFullGameEndsCompletedWithTheEngineWinners() {
        val s = playOut(
            TimeBombGame.start(
                setup(4, "rounds" to SettingValue.IntValue(2), "theme" to SettingValue.Choice("EVERYDAY")),
                seed = 42,
            ) as TimeBombSession,
        )
        val v = s.game.view()
        assertEquals(Phase.FINISHED, v.phase)
        assertFalse(s.secretOnScreen())
        val winners = assertIs<GameResult.Winners>(assertIs<GameStatus.Completed>(s.status()).result)
        assertEquals(v.winnerIds, winners.playerOrTeamIds)
        assertEquals(2, v.turn.round)
    }

    @Test
    fun settingsReachTheEngine() {
        val s = TimeBombGame.start(
            setup(
                3,
                "rounds" to SettingValue.IntValue(2),
                "pace" to SettingValue.Choice("RELAXED"),
                "words" to SettingValue.Choice("TRICKY"),
                "theme" to SettingValue.Choice("OUTDOORS"),
            ),
            seed = 1,
        ) as TimeBombSession
        val cfg = s.game.settings
        assertEquals(2, cfg.rounds)
        assertEquals(Pace.RELAXED, cfg.pace)
        assertEquals(Difficulty.TRICKY, cfg.difficulty)
        assertEquals(Theme.OUTDOORS, cfg.theme)
        val live = TimeBombSession(s.game.arm(1, 0))
        val prompt = requireNotNull(live.game.view().prompt)
        assertEquals(Difficulty.TRICKY, prompt.difficulty)
        assertEquals(Theme.OUTDOORS, prompt.theme)
    }

    @Test
    fun pauseAndRestoreLandOnACoveredGate() = runTest {
        val registry = GameRegistry(listOf(TimeBombGame))
        val sessions = SessionService(InMemoryStore(null), registry, HistoryService(InMemoryStore(Library()), registry) { 0L }) { 0L }
        var active = assertIs<StartResult.Started>(
            sessions.start(TimeBombGame, setup(3, "rounds" to SettingValue.IntValue(1)), seed = 7, nowMs = 0),
        ).game

        // Live with the prompt open when the app goes to the background.
        var s = active.session as TimeBombSession
        s = TimeBombSession(s.game.arm(1, 1_000))
        assertTrue(s.secretOnScreen())
        assertEquals(Phase.LIVE, s.game.view().phase)
        active = active.copy(session = s.pause(nowMs = 2_000))
        assertFalse(active.session.secretOnScreen(), "pause hides the prompt")
        assertEquals(Phase.PAUSED, (active.session as TimeBombSession).game.view().phase)
        sessions.checkpoint(active, nowMs = 2_000)

        // Process death: restored on the covered pause gate, not the live prompt.
        val restored = assertIs<SessionLoad.Ready>(sessions.load()).game.session as TimeBombSession
        assertFalse(restored.secretOnScreen())
        assertEquals(Phase.PAUSED, restored.game.view().phase)
        assertNull(restored.game.view().prompt)
        val resumed = TimeBombSession(restored.game.resume(1, 0))
        assertTrue(resumed.secretOnScreen())
        assertEquals(Phase.LIVE, resumed.game.view().phase)
    }

    @Test
    fun expiryAtTheSameMomentAsPassPauseOrRestore() {
        val live = TimeBombSession(
            (
                TimeBombGame.start(
                    setup(2, "rounds" to SettingValue.IntValue(1), "theme" to SettingValue.Choice("EVERYDAY")),
                    seed = 42,
                ) as TimeBombSession
                ).game.arm(1, 0),
        )
        val fuse = Json.parseToJsonElement(live.checkpoint(0)).jsonObject.getValue("remainingMs").jsonPrimitive.int
        // Expiry wins equality against pass.
        val atPass = TimeBombSession(live.game.pass(Turn(1, 0), fuse.toLong()))
        assertEquals(Phase.FINISHED, atPass.game.view().phase)
        assertFalse(atPass.secretOnScreen())
        // Expiry also beats pause at the same sample.
        val atPause = TimeBombSession(live.game.pause(fuse.toLong()))
        assertEquals(Phase.FINISHED, atPause.game.view().phase)
        // Checkpoint at expiry persists the finished stop; the live receiver is unchanged.
        val saved = live.checkpoint(fuse.toLong())
        assertEquals(Phase.LIVE, live.game.view().phase)
        val fromSave = TimeBombGame.restore(saved) as TimeBombSession
        assertEquals(Phase.FINISHED, fromSave.game.view().phase)
        assertFalse(fromSave.secretOnScreen())
    }

    @Test
    fun everySafePointRoundTrips() {
        var s = TimeBombGame.start(
            setup(3, "rounds" to SettingValue.IntValue(2), "theme" to SettingValue.Choice("EVERYDAY")),
            seed = -9,
        ) as TimeBombSession
        var t = 0L
        while (true) {
            val restored = TimeBombGame.restore(s.checkpoint(t)) as TimeBombSession
            assertFalse(restored.secretOnScreen())
            assertEquals(s.checkpoint(t), restored.checkpoint(0))
            if (s.status() != GameStatus.InProgress) break
            when (s.game.view().phase) {
                Phase.READY -> {
                    s = TimeBombSession(s.game.arm(s.game.view().turn.round, t))
                    t += 1
                }

                Phase.PAUSED -> {
                    s = TimeBombSession(s.game.resume(s.game.view().turn.round, t))
                    t += 1
                }

                Phase.LIVE -> {
                    t += 100_000
                    s = TimeBombSession(s.game.tick(s.game.view().turn.round, t))
                }

                Phase.RECAP -> s = TimeBombSession(s.game.next(s.game.view().turn.round))

                Phase.FINISHED -> break
            }
        }
        assertIs<GameStatus.Completed>(TimeBombGame.restore(s.checkpoint(t)).status())
    }

    @Test
    fun sameSeedSameGame() {
        fun game(seed: Long) = playOut(
            TimeBombGame.start(
                setup(4, "rounds" to SettingValue.IntValue(2), "theme" to SettingValue.Choice("EVERYDAY")),
                seed,
            ) as TimeBombSession,
        ).checkpoint(0)
        assertEquals(game(42), game(42))
        assertTrue((1L..10L).map { game(it) }.toSet().size > 1)
    }

    @Test
    fun invalidSetupsAreRejected() {
        fun errors(s: GameSetup) = TimeBombGame.validateSetup(s).map { it.section }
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
            errors(four.copy(players = four.players.mapIndexed { i, p -> if (i == 1) p.copy(name = "a".repeat(65)) else p })),
        )
        // Differ by one: generic allowUneven=false permits it; the game requires equal sizes.
        assertEquals(
            listOf(SetupError.Section.TEAMS),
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
        assertEquals(listOf(SetupError.Section.SETTINGS), errors(setup(4, "rounds" to SettingValue.IntValue(13))))
        assertEquals(listOf(SetupError.Section.SETTINGS), errors(setup(4, "pace" to SettingValue.Choice("FAST"))))
        assertEquals(listOf(SetupError.Section.SETTINGS), errors(setup(4, "theme" to SettingValue.Choice("SPACE"))))
    }

    @Test
    fun metadataAndDefaultsMatchTheRulebook() {
        assertEquals(listOf(TimeBombGame.metadata), GameRegistry(listOf(TimeBombGame)).games)
        val m = TimeBombGame.metadata
        assertEquals("time-bomb", m.id.value)
        assertEquals(2, m.players.min)
        assertEquals(12, m.players.max)
        assertEquals(4..8, m.players.recommended)
        val s = TimeBombGame.start(setup(), seed = 0) as TimeBombSession
        val defaults = Config(emptyList())
        assertEquals(defaults.rounds, s.game.settings.rounds)
        assertEquals(defaults.pace, s.game.settings.pace)
        assertEquals(defaults.difficulty, s.game.settings.difficulty)
        assertEquals(defaults.theme, s.game.settings.theme)
        assertEquals(TimeBombUi.gameId, m.id)
    }
}

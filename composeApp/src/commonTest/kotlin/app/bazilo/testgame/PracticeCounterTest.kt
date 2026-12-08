package app.bazilo.testgame

import app.bazilo.core.GameRegistry
import app.bazilo.core.GameResult
import app.bazilo.core.GameStatus
import app.bazilo.core.Party
import app.bazilo.core.Player
import app.bazilo.core.SettingValue
import app.bazilo.game.initialSettings
import app.bazilo.game.setupFrom
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class PracticeCounterTest {
    private val setup = PracticeCounter.setupFrom(
        Party(listOf(Player("a", "Ann", 0), Player("b", "Bo", 1))),
        PracticeCounter.initialSettings() + ("secret" to SettingValue.Toggle(true)) + ("step" to SettingValue.Choice("2")),
    )

    @Test
    fun metadataPassesRegistryChecks() {
        GameRegistry(listOf(PracticeCounter))
    }

    @Test
    fun sameSeedSameGameAndCheckpointsRoundTripToTheGate() {
        val a = PracticeCounter.start(setup, seed = 7) as PracticeCounter.Session
        val b = PracticeCounter.start(setup, seed = 7) as PracticeCounter.Session
        val played = a.reveal().score().reveal()
        assertEquals(played, b.reveal().score().reveal())
        assertTrue(played.secretOnScreen())
        assertFalse(played.pause(0).secretOnScreen())
        val restored = PracticeCounter.restore(played.checkpoint(0)) as PracticeCounter.Session
        assertFalse(restored.secretOnScreen())
        assertEquals(played.state.scores, restored.state.scores)
    }

    @Test
    fun firstToTheTargetWins() {
        var s = PracticeCounter.start(setup, seed = 1) as PracticeCounter.Session
        while (s.status() == GameStatus.InProgress) s = s.reveal().score()
        val result = assertIs<GameResult.Winners>(assertIs<GameStatus.Completed>(s.status()).result)
        val winner = s.state.playerIds.indexOf(result.playerOrTeamIds.single())
        assertTrue(s.state.scores[winner] >= s.state.target)
    }
}

package app.bazilo.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class GameRegistryTest {
    @Test
    fun findsGamesAndKeepsOrder() {
        val registry = GameRegistry(listOf(CountingGame("b"), CountingGame("a")))
        assertEquals(listOf("b", "a"), registry.games.map { it.id.value })
        assertEquals(GameId("a"), registry.find(GameId("a"))?.metadata?.id)
        assertNull(registry.find(GameId("missing")))
    }

    @Test
    fun rejectsBrokenMetadata() {
        assertFailsWith<IllegalArgumentException> { GameRegistry(listOf(CountingGame("a"), CountingGame("a"))) }
        assertFailsWith<IllegalArgumentException> { GameRegistry(listOf(CountingGame(players = PlayerRules(4, 2, 2..3)))) }
        assertFailsWith<IllegalArgumentException> { GameRegistry(listOf(CountingGame(players = PlayerRules(2, 6, 5..8)))) }
        assertFailsWith<IllegalArgumentException> { GameRegistry(listOf(CountingGame(categories = emptySet()))) }
        assertFailsWith<IllegalArgumentException> { GameRegistry(listOf(CountingGame(stateVersion = 0))) }
        assertFailsWith<IllegalArgumentException> {
            GameRegistry(listOf(CountingGame(players = PlayerRules(2, 4, 2..4, teams = TeamRules(TeamMode.REQUIRED, 2..2, minPerTeam = 3)))))
        }
        val badDefault = object : GameDefinition by CountingGame() {
            override val settings = listOf(SettingSpec.IntSetting("rounds", "Rounds", 1..5, 9))
        }
        assertFailsWith<IllegalArgumentException> { GameRegistry(listOf(badDefault)) }
    }
}

package app.bazilo.games.pantomime

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class TeamShuffleTest {
    @Test
    fun balancedShuffleIncludesEveryPlayerForAllNonemptyTeamSizes() {
        for (size in 4..60) {
            val names = List(size) { "Player ${it + 1}" }
            for (count in 2..(size / 2)) {
                val teams = shufflePantomimePlayers(names, count, Random(42))
                assertEquals(count, teams.size)
                assertEquals(names.sorted(), teams.flatten().sorted())
                assertEquals(teams, shufflePantomimePlayers(names, count, Random(42)))
                val sizes = teams.map { it.size }
                assertTrue(sizes.min() >= 2)
                assertTrue(sizes.max() - sizes.min() <= 1)
            }
        }
    }

    @Test
    fun teamLimitLeavesTwoPlayersPerTeamWithoutAnUpperCap() {
        for ((players, limit) in listOf(3 to 1, 4 to 2, 5 to 2, 6 to 3, 12 to 6, 30 to 15, 40 to 20)) {
            assertEquals(limit, pantomimeShuffleTeamLimit(players))
        }
        assertFailsWith<IllegalArgumentException> { shufflePantomimePlayers(List(5) { "Player ${it + 1}" }, 3, Random(42)) }
    }

    @Test
    fun differentSeedsShuffleTheSameRosterDifferently() {
        val names = List(12) { "Player ${it + 1}" }
        val assignments = (0..4).map { shufflePantomimePlayers(names, 3, Random(it)) }
        assertTrue(assignments.distinct().size > 1)
    }
}

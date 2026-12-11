package app.bazilo.games.pantomime

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TeamShuffleTest {
    @Test
    fun balancedShuffleIncludesEveryPlayerForAllNonemptyTeamSizes() {
        for (size in 3..30) {
            val names = List(size) { "Player ${it + 1}" }
            for (count in 2..minOf(6, size)) {
                val teams = shufflePantomimePlayers(names, count, Random(42))
                assertEquals(count, teams.size)
                assertEquals(names.sorted(), teams.flatten().sorted())
                assertEquals(teams, shufflePantomimePlayers(names, count, Random(42)))
                val sizes = teams.map { it.size }
                assertTrue(sizes.min() > 0)
                assertTrue(sizes.max() - sizes.min() <= 1)
            }
        }
    }

    @Test
    fun differentSeedsShuffleTheSameRosterDifferently() {
        val names = List(12) { "Player ${it + 1}" }
        val assignments = (0..4).map { shufflePantomimePlayers(names, 3, Random(it)) }
        assertTrue(assignments.distinct().size > 1)
    }
}

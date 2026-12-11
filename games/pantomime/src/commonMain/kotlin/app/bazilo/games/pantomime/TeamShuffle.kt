package app.bazilo.games.pantomime

import kotlin.random.Random

internal val PantomimeTeamCount = 2..Int.MAX_VALUE

fun pantomimeShuffleTeamLimit(playerCount: Int): Int = playerCount / 2

/** Shuffle the setup roster and deal one name at a time around the teams. */
fun shufflePantomimePlayers(names: List<String>, teamCount: Int, random: Random): List<List<String>> {
    require(teamCount in PantomimeTeamCount.first..pantomimeShuffleTeamLimit(names.size))
    require(names.none { it.isBlank() })
    val shuffled = names.shuffled(random)
    return List(teamCount) { team ->
        (team until shuffled.size step teamCount).map { shuffled[it] }
    }
}

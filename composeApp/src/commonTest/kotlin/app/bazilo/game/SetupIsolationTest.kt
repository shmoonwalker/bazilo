package app.bazilo.game

import app.bazilo.core.GameSetup
import app.bazilo.core.Party
import app.bazilo.core.Player
import app.bazilo.core.SetupError
import app.bazilo.core.Team
import app.bazilo.core.validateSetup
import app.bazilo.games.bussen.BussenGame
import app.bazilo.games.pantomime.PantomimeGame
import app.bazilo.party.FUN_TEAM_NAMES
import app.bazilo.party.funTeams
import app.bazilo.party.rerollTeamName
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * Issue #118 bug: after a Bussen game, Pantomime's setup showed Bussen's saved players. Cause: every game's setup
 * read the one shared Party group. A teams-only game now never reads it.
 */
class SetupIsolationTest {
    private val bussenParty = Party(
        listOf(Player("a", "Ada", 0), Player("b", "Bea", 1), Player("c", "Cy", 2)),
        listOf(Team("x", "Bus riders", 0, listOf("a", "b", "c"))),
    )
    private var ids = 0
    private val newId = { "id${ids++}" }

    @Test fun pantomimeNeverTakesAnotherGamesSavedPlayers() {
        val bussenSetup = BussenGame.setupFrom(bussenParty, BussenGame.initialSettings())
        assertEquals(3, bussenSetup.players.size, "Bussen still uses the shared group")

        val teams = PantomimeGame.initialTeams(BussenGame.metadata.id to bussenSetup, newId)
        val setup = PantomimeGame.setupFrom(bussenParty, PantomimeGame.initialSettings(), teams)
        assertEquals(emptyList(), setup.players)
        assertEquals(FUN_TEAM_NAMES.take(2), setup.teams.map { it.name })
        assertTrue(setup.teams.all { it.memberIds.isEmpty() })
        assertTrue(PantomimeGame.validateSetup(setup).any { it.section == SetupError.Section.SETTINGS })
    }

    @Test fun playAgainKeepsPantomimesOwnTeams() {
        val own = GameSetup(emptyList(), listOf(Team("t1", "Owls", 2, emptyList()), Team("t2", "Llamas", 3, emptyList()), Team("t3", "Cats", 0, emptyList())))
        assertEquals(own.teams, PantomimeGame.initialTeams(PantomimeGame.metadata.id to own, newId))
        assertEquals(emptyList(), BussenGame.initialTeams(PantomimeGame.metadata.id to own, newId), "only teams-only games")
    }

    @Test fun funTeamsGrowAndShrinkWithDistinctNamesAndColours() {
        val four = funTeams(funTeams(emptyList(), 2, newId), 4, newId)
        assertEquals(4, four.map { it.name }.toSet().size)
        assertEquals(listOf(0, 1, 2, 3), four.map { it.colorIndex })
        assertEquals(four.take(3), funTeams(four, 3, newId))
        val renamed = rerollTeamName(four, four[0].id, Random(1))
        assertNotEquals(four[0].name, renamed[0].name)
        assertEquals(4, renamed.map { it.name }.toSet().size)
    }
}

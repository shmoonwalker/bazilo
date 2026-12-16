package app.bazilo.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SetupValidationTest {
    private val game = CountingGame()
    private fun errors(setup: GameSetup, g: GameDefinition = game) = g.validateSetup(setup)

    @Test
    fun validSetupHasNoErrors() = assertTrue(errors(game.validSetup()).isEmpty())

    @Test
    fun playerCountIsChecked() {
        assertEquals(SetupError.Section.PLAYERS, errors(game.validSetup(1)).single().section)
        assertEquals(SetupError.Section.PLAYERS, errors(game.validSetup(7)).single().section)
    }

    @Test
    fun namesMustBePresentAndDistinctWhenRequired() {
        val blank = game.validSetup().let { it.copy(players = it.players + Player("x", " ", 9)) }
        val duplicate = game.validSetup().let { it.copy(players = it.players + Player("x", "PLAYER 0", 9)) }
        assertTrue(errors(blank).any { it.section == SetupError.Section.PLAYERS })
        assertTrue(errors(duplicate).any { it.section == SetupError.Section.PLAYERS })
    }

    @Test
    fun settingsMustBePresentAndInRange() {
        assertEquals(SetupError.Section.SETTINGS, errors(game.validSetup().copy(settings = emptyMap())).single().section)
        val outOfRange = game.validSetup().copy(settings = mapOf("rounds" to SettingValue.IntValue(9)))
        assertEquals(SetupError.Section.SETTINGS, errors(outOfRange).single().section)
    }

    @Test
    fun teamsFollowTheGameRules() {
        val teamGame = CountingGame(players = PlayerRules(4, 8, 4..6, teams = TeamRules(TeamMode.REQUIRED, 2..2, minPerTeam = 2, allowUneven = false)))
        val ps = players(5)
        fun withTeams(vararg teams: List<String>) = GameSetup(ps, teams.mapIndexed { i, m -> Team("t$i", "Team $i", i, m) }, teamGame.settings.defaults())
        assertTrue(errors(withTeams(listOf("p0", "p1", "p2"), listOf("p3", "p4")), teamGame).isEmpty())
        assertTrue(errors(GameSetup(ps, settings = teamGame.settings.defaults()), teamGame).isNotEmpty(), "teams are required")
        assertTrue(errors(withTeams(listOf("p0", "p1", "p2"), listOf("p2", "p3", "p4")), teamGame).isNotEmpty(), "player in two teams")
        assertTrue(errors(withTeams(listOf("p0", "p1"), listOf("p2", "p3")), teamGame).isNotEmpty(), "p4 unassigned")
        assertTrue(errors(withTeams(listOf("p0", "p1", "p2", "p3"), listOf("p4")), teamGame).isNotEmpty(), "uneven and too small")
        assertTrue(errors(GameSetup(players(3), listOf(Team("t", "T", 0, listOf("p0"))), game.settings.defaults())).isNotEmpty(), "no teams in this game")
    }

    @Test
    fun teamsOnlyGamesTakeNamedTeamsAndNoPlayers() {
        val g = CountingGame(players = PlayerRules(4, 20, 4..12, namesRequired = false, teams = TeamRules(TeamMode.REQUIRED, 2..4), teamsOnly = true))
        fun setup(vararg names: String, ps: List<Player> = emptyList()) =
            GameSetup(ps, names.mapIndexed { i, n -> Team("t$i", n, i, emptyList()) }, g.settings.defaults())
        assertTrue(errors(setup("Owls", "Pandas"), g).isEmpty())
        assertTrue(errors(setup("Owls"), g).isNotEmpty(), "too few teams")
        assertTrue(errors(setup("Owls", " "), g).isNotEmpty(), "blank name")
        assertTrue(errors(setup("Owls", "owls"), g).isNotEmpty(), "same name")
        // The shared Party group never sneaks in: a setup carrying players is refused.
        assertTrue(errors(setup("Owls", "Pandas", ps = players(4)), g).isNotEmpty(), "players are refused")
    }

    @Test
    fun errorsAreOrderedByScreenSection() {
        val bad = GameSetup(players(1), settings = emptyMap())
        assertEquals(listOf(SetupError.Section.PLAYERS, SetupError.Section.SETTINGS), errors(bad).map { it.section })
    }

    @Test
    fun gameSpecificRulesRunToo() {
        val strict = object : GameDefinition by game {
            override fun validate(setup: GameSetup) = listOf(SetupError(SetupError.Section.PLAYERS, "Needs an odd number"))
        }
        assertEquals("Needs an odd number", errors(game.validSetup(), strict).single().message)
    }

    @Test
    fun openTeamCountNeverShowsIntMax() {
        val g = CountingGame(players = PlayerRules(4, 20, 4..12, namesRequired = false, teams = TeamRules(TeamMode.REQUIRED, 2..Int.MAX_VALUE), teamsOnly = true))
        assertEquals("Make at least 2 teams.", errors(GameSetup(emptyList(), settings = g.settings.defaults()), g).first().message)
        assertEquals("Make 2–4 teams.", teamCountMessage(2..4))
    }
}

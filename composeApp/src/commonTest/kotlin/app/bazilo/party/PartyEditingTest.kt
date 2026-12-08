package app.bazilo.party

import app.bazilo.core.InMemoryStore
import app.bazilo.core.Party
import app.bazilo.core.PartyService
import app.bazilo.core.Player
import app.bazilo.core.PlayerRules
import app.bazilo.core.Team
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PartyEditingTest {
    private val ann = Player("a", "Ann", 0)
    private val bo = Player("b", "Bo", 1)
    private val cy = Player("c", "", 2)

    @Test
    fun defaultNamesSkipNamesInUse() {
        assertEquals("Player 1", defaultPlayerName(emptyList()))
        assertEquals("Player 3", defaultPlayerName(listOf(Player("x", "Player 1", 0), Player("y", "Player 2", 1))))
        // After removing Player 2, the next default must not duplicate the remaining "Player 3".
        assertEquals("Player 4", defaultPlayerName(listOf(Player("x", "Player 1", 0), Player("z", "Player 3", 2))))
    }

    @Test
    fun blankNamesAreOnlyInvalidWhenTheGameNeedsNames() {
        val players = listOf(ann, cy)
        assertNull(nameMessage(cy, players, namesRequired = false))
        assertNotNull(nameMessage(cy, players, namesRequired = true))
        assertNull(nameMessage(ann, players, namesRequired = true))
    }

    @Test
    fun duplicateNamesAreFlaggedIgnoringCaseAndSpaces() {
        val twin = Player("d", " ann ", 3)
        assertEquals("Another player has this name.", nameMessage(ann, listOf(ann, twin), namesRequired = false))
        assertEquals("Another player has this name.", nameMessage(twin, listOf(ann, twin), namesRequired = true))
    }

    @Test
    fun countMessageUsesTheGameRange() {
        val rules = PlayerRules(3, 5, 3..4)
        assertEquals("This game needs 3–5 players. Add 2 more.", countMessage(1, rules))
        assertNull(countMessage(3, rules))
        assertEquals("This game needs 3–5 players. Remove 1.", countMessage(6, rules))
    }

    @Test
    fun removeMessageMentionsTheTeam() {
        val teams = listOf(Team("t1", "Reds", 0, listOf("a")))
        assertTrue(removeMessage(ann, teams).contains("taken off Reds"))
        assertEquals("Remove Bo from the group?", removeMessage(bo, teams))
    }

    @Test
    fun movingAPlayerKeepsThemInExactlyOneTeam() {
        val teams = listOf(Team("t1", "Reds", 0, listOf("a", "b")), Team("t2", "Blues", 1, listOf("c")))
        val moved = movePlayer(teams, "a", "t2")
        assertEquals(listOf("b"), moved[0].memberIds)
        assertEquals(listOf("c", "a"), moved[1].memberIds)
        // Moving into the team they're already in changes nothing.
        assertEquals(moved, movePlayer(moved, "a", "t2"))
        val all = movePlayer(moved, "b", "t2").flatMap { it.memberIds }
        assertEquals(all.toSet().size, all.size)
    }

    @Test
    fun changingTeamCountKeepsEarlierTeamsAndAddsEmptyOnes() {
        val teams = listOf(Team("t1", "Reds", 0, listOf("a")), Team("t2", "Blues", 1, listOf("b")))
        var n = 0
        val three = withTeamCount(teams, 3) { "new${n++}" }
        assertEquals(listOf("t1", "t2", "new0"), three.map { it.id })
        assertEquals(Team("new0", "Team 3", 2, emptyList()), three[2])
        assertEquals(teams.take(1), withTeamCount(teams, 1) { "x" })
    }

    @Test
    fun teamCountOptionsFollowTheGameOrTheGroup() {
        assertEquals(2..4, teamCountOptions(10, 2..4))
        assertEquals(2..3, teamCountOptions(3, null))
        assertEquals(2..2, teamCountOptions(0, null))
        assertEquals(2..PARTY_MAX_TEAMS, teamCountOptions(20, null))
    }

    @Test
    fun teamIssuesNameUnassignedPlayersAndEmptyOrUnnamedTeams() {
        val players = listOf(ann, bo, cy)
        assertEquals(emptyList(), teamIssues(players, emptyList()))
        val teams = listOf(Team("t1", "Reds", 0, listOf("a")), Team("t2", " ", 1, emptyList()))
        assertEquals(
            listOf("Not in a team yet: Bo, Unnamed player.", "Team 2 has no players.", "Give Team 2 a name."),
            teamIssues(players, teams),
        )
        assertEquals(emptyList(), teamIssues(players, listOf(Team("t1", "Reds", 0, listOf("a", "b")), Team("t2", "Blues", 1, listOf("c")))))
    }

    @Test
    fun editorMovesWorkWithPartyServiceAndBalanceIsEven() = runTest {
        val service = PartyService(InMemoryStore(Party()))
        repeat(5) { service.addPlayer(defaultPlayerName(service.party.first().players)) }
        service.balanceTeams(2, Random(42))
        val balanced = service.party.first().teams
        assertEquals(listOf(3, 2), balanced.map { it.memberIds.size })
        val mover = balanced[0].memberIds.first()
        service.setTeams(movePlayer(balanced, mover, balanced[1].id))
        val after = service.party.first()
        assertEquals(listOf(2, 3), after.teams.map { it.memberIds.size })
        assertEquals(emptyList(), teamIssues(after.players, after.teams))
    }
}

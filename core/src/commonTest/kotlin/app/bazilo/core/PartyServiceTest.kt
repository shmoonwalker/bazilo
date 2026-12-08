package app.bazilo.core

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class PartyServiceTest {
    private var nextId = 0
    private val service = PartyService(InMemoryStore(Party())) { "id${nextId++}" }

    @Test
    fun playersGetUniqueIdsAndTheLowestFreeColor() = runTest {
        val a = service.addPlayer(" Ana ")
        val b = service.addPlayer("Ben")
        service.removePlayer(a.id)
        val c = service.addPlayer("Cy")
        assertEquals("Ana", a.name)
        assertEquals(listOf(1, 0), listOf(b.colorIndex, c.colorIndex))
        assertEquals(3, setOf(a.id, b.id, c.id).size)
    }

    @Test
    fun balancedTeamsDifferByAtMostOneAndCoverEveryone() = runTest {
        repeat(7) { service.addPlayer("P$it") }
        service.balanceTeams(3, Random(4))
        val party = service.party.first()
        val sizes = party.teams.map { it.memberIds.size }
        assertTrue(sizes.max() - sizes.min() <= 1)
        assertEquals(party.players.map { it.id }.toSet(), party.teams.flatMap { it.memberIds }.toSet())
        assertEquals(7, party.teams.sumOf { it.memberIds.size })
    }

    @Test
    fun removingAPlayerRemovesThemFromTheirTeam() = runTest {
        val a = service.addPlayer("A"); service.addPlayer("B")
        service.balanceTeams(2, Random(1))
        service.removePlayer(a.id)
        assertTrue(service.party.first().teams.none { a.id in it.memberIds })
    }

    @Test
    fun aPlayerCannotBeInTwoTeams() = runTest {
        val a = service.addPlayer("A")
        assertFailsWith<IllegalArgumentException> {
            service.setTeams(listOf(Team("t1", "One", 0, listOf(a.id)), Team("t2", "Two", 1, listOf(a.id))))
        }
        assertFailsWith<IllegalArgumentException> { service.balanceTeams(2, Random(1)) }
    }

    @Test
    fun setupIsASnapshotUnaffectedByLaterEdits() = runTest {
        service.addPlayer("A"); service.addPlayer("B")
        val setup = service.setupFor(emptyMap())
        service.reset()
        assertEquals(2, setup.players.size)
        assertTrue(service.party.first().players.isEmpty())
    }
}

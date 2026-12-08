package app.bazilo.core

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlin.random.Random

@Serializable data class Player(val id: String, val name: String, val colorIndex: Int)

@Serializable data class Team(val id: String, val name: String, val colorIndex: Int, val memberIds: List<String>)

/** The one current group (no saved groups in V1). */
@Serializable data class Party(val players: List<Player> = emptyList(), val teams: List<Team> = emptyList())

/** Current roster and teams (FR-07, FR-08). Games get an immutable copy via [setupFor]. */
class PartyService(
    private val store: Store<Party>,
    private val newId: () -> String = { Random.nextLong().toULong().toString(36) },
) {
    val party: Flow<Party> = store.data

    /** New players get the lowest unused color, so identities stay distinct. */
    suspend fun addPlayer(name: String): Player {
        lateinit var added: Player
        store.update { p ->
            val used = p.players.map { it.colorIndex }.toSet()
            added = Player(newId(), name.trim(), generateSequence(0) { it + 1 }.first { it !in used })
            p.copy(players = p.players + added)
        }
        return added
    }

    suspend fun renamePlayer(id: String, name: String) =
        store.update { p -> p.copy(players = p.players.map { if (it.id == id) it.copy(name = name.trim()) else it }) }

    /** Also removes the player from their team. */
    suspend fun removePlayer(id: String) = store.update { p ->
        p.copy(players = p.players.filter { it.id != id }, teams = p.teams.map { t -> t.copy(memberIds = t.memberIds - id) })
    }

    suspend fun setTeams(teams: List<Team>) {
        val members = teams.flatMap { it.memberIds }
        require(members.toSet().size == members.size) { "A player can only be in one team." }
        store.update { p ->
            require(members.all { m -> p.players.any { it.id == m } }) { "Unknown player in a team." }
            p.copy(teams = teams)
        }
    }

    /** Shuffles players into [teamCount] teams whose sizes differ by at most one. */
    suspend fun balanceTeams(teamCount: Int, random: Random) = store.update { p ->
        require(teamCount >= 2 && teamCount <= p.players.size) { "Choose 2 teams or more, with at least one player each." }
        val groups = p.players.map { it.id }.shuffled(random).withIndex().groupBy({ it.index % teamCount }, { it.value })
        p.copy(
            teams = (0 until teamCount).map { i ->
                val old = p.teams.getOrNull(i)
                Team(old?.id ?: newId(), old?.name ?: "Team ${i + 1}", old?.colorIndex ?: i, groups[i].orEmpty())
            },
        )
    }

    suspend fun reset() = store.update { Party() }

    suspend fun setupFor(settings: Settings): GameSetup = store.data.first().let { GameSetup(it.players, it.teams, settings) }
}

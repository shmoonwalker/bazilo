package app.bazilo.party

import app.bazilo.core.Player
import app.bazilo.core.PlayerRules
import app.bazilo.core.Team

// Plain rules behind the player and team editors (S09, S10, FR-07, FR-08); screens only render them.

/** The first free "Player N" from N = group size + 1, so defaults never clash with existing names. */
fun defaultPlayerName(players: List<Player>): String {
    val used = players.map { it.name.trim().lowercase() }.toSet()
    return generateSequence(players.size + 1) { it + 1 }.map { "Player $it" }.first { it.lowercase() !in used }
}

fun displayName(player: Player) = player.name.ifBlank { "Unnamed player" }

/** Inline guidance for one name field. Blank is fine unless the game needs names; duplicates are always ambiguous. */
fun nameMessage(player: Player, players: List<Player>, namesRequired: Boolean): String? {
    val name = player.name.trim().lowercase()
    return when {
        name.isEmpty() -> if (namesRequired) "Enter a name for this game." else null
        players.count { it.name.trim().lowercase() == name } > 1 -> "Another player has this name."
        else -> null
    }
}

/** Count guidance for a game's player range; null when the roster fits. */
fun countMessage(count: Int, rules: PlayerRules): String? = when {
    count < rules.min -> "This game needs ${rules.min}–${rules.max} players. Add ${rules.min - count} more."
    count > rules.max -> "This game needs ${rules.min}–${rules.max} players. Remove ${count - rules.max}."
    else -> null
}

fun removeMessage(player: Player, teams: List<Team>): String {
    val team = teams.firstOrNull { player.id in it.memberIds }
    val also = if (team != null) " They'll also be taken off ${teamName(team, teams)}." else ""
    return "Remove ${displayName(player)} from the group?$also"
}

fun teamName(team: Team, teams: List<Team>) = team.name.ifBlank { "Team ${teams.indexOf(team) + 1}" }

/** Team counts offered: the game's range, or 2 up to one team per player (at most [PARTY_MAX_TEAMS]) from Party. */
fun teamCountOptions(playerCount: Int, gameRange: IntRange?): IntRange =
    gameRange ?: 2..maxOf(2, minOf(playerCount, PARTY_MAX_TEAMS))

const val PARTY_MAX_TEAMS = 6

/** Keeps the first [count] teams and their members; extra teams' members become unassigned, new teams start empty. */
fun withTeamCount(teams: List<Team>, count: Int, newId: () -> String): List<Team> {
    val kept = teams.take(count)
    val usedColors = kept.map { it.colorIndex }.toMutableSet()
    return kept + (kept.size until count).map { i ->
        val color = generateSequence(0) { it + 1 }.first { it !in usedColors }.also { usedColors += it }
        Team(newId(), "Team ${i + 1}", color, emptyList())
    }
}

/** Moves [playerId] into [toTeamId], taking them out of every other team, so no player is ever in two teams. */
fun movePlayer(teams: List<Team>, playerId: String, toTeamId: String): List<Team> = teams.map { t ->
    val others = t.memberIds - playerId
    t.copy(memberIds = if (t.id == toTeamId) others + playerId else others)
}

fun renameTeam(teams: List<Team>, teamId: String, name: String): List<Team> =
    teams.map { if (it.id == teamId) it.copy(name = name) else it }

/** Generic team problems for the Party view (game rules come from validateSetup when opened from setup). */
fun teamIssues(players: List<Player>, teams: List<Team>): List<String> {
    if (teams.isEmpty()) return emptyList()
    val assigned = teams.flatMap { it.memberIds }.toSet()
    val unassigned = players.filter { it.id !in assigned }
    return buildList {
        if (unassigned.isNotEmpty()) add("Not in a team yet: ${unassigned.joinToString { displayName(it) }}.")
        teams.filter { it.memberIds.isEmpty() }.forEach { add("${teamName(it, teams)} has no players.") }
        teams.filter { it.name.isBlank() }.forEach { add("Give ${teamName(it, teams)} a name.") }
    }
}

/** Playful default names for games played by named teams only. */
val FUN_TEAM_NAMES = listOf(
    "Silent Owls", "Wiggly Noodles", "Mighty Mimes", "Sneaky Pandas", "Jolly Jellyfish", "Dancing Llamas",
    "Cosmic Cats", "Busy Beavers", "Giggling Geckos", "Flying Pancakes", "Turbo Turtles", "Happy Hippos",
)

/**
 * Teams for a teams-only game, never taken from the Party group: keeps the first [count] of [teams] and adds new
 * empty teams with the lowest free colour and the first fun name not in use.
 */
fun funTeams(teams: List<Team>, count: Int, newId: () -> String): List<Team> {
    val kept = teams.take(count)
    val usedColors = kept.map { it.colorIndex }.toMutableSet()
    val usedNames = kept.map { it.name.trim().lowercase() }.toMutableSet()
    return kept + (kept.size until count).map {
        val color = generateSequence(0) { it + 1 }.first { it !in usedColors }.also { usedColors += it }
        val name = FUN_TEAM_NAMES.firstOrNull { it.lowercase() !in usedNames } ?: "Team ${it + 1}"
        usedNames += name.lowercase()
        Team(newId(), name, color, emptyList())
    }
}

/** A different fun name for [teamId], one no other team uses. */
fun rerollTeamName(teams: List<Team>, teamId: String, random: kotlin.random.Random): List<Team> {
    val used = teams.map { it.name.trim().lowercase() }.toSet()
    val name = FUN_TEAM_NAMES.filter { it.lowercase() !in used }.randomOrNull(random) ?: return teams
    return renameTeam(teams, teamId, name)
}

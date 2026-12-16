package app.bazilo.core

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Catalogue categories (docs/research/game-catalogue.md). */
enum class Category { CARDS, ACTING_GUESSING, BLUFF_DEDUCTION, SPEED_REACTION, DICE_LUCK, STRATEGY_LOGIC, SOCIAL_CREATIVE, TRIVIA_WORDS }
enum class Difficulty { EASY, MEDIUM, HARD }
enum class GameFormat { INDIVIDUAL, TEAMS, COOPERATIVE, MIXED }
enum class InteractionMode { PASS_THE_PHONE, SHARED_SCREEN, NARRATOR }
enum class ContentRating { EVERYONE, TEEN }
enum class TeamMode { NONE, OPTIONAL, REQUIRED }

data class TeamRules(
    val mode: TeamMode = TeamMode.NONE,
    val teamCount: IntRange = 2..2,
    val minPerTeam: Int = 1,
    val allowUneven: Boolean = true,
)

data class PlayerRules(
    val min: Int,
    val max: Int,
    val recommended: IntRange,
    val namesRequired: Boolean = true,
    val teams: TeamRules = TeamRules(),
    /**
     * Played by named teams only: the setup asks for the number of teams and their names, never for players, and
     * never fills in the shared Party group. The setup then has no players and teams without members.
     */
    val teamsOnly: Boolean = false,
)

data class Instructions(val objective: String, val steps: List<String>, val examples: List<String>, val winning: String)

/** Every field from requirements "Game metadata". Artwork is supplied by the game's UI, keyed by [id]. */
data class GameMetadata(
    val id: GameId,
    val name: String,
    val shortDescription: String,
    val fullDescription: String,
    val categories: Set<Category>,
    val tags: Set<String>,
    val players: PlayerRules,
    val durationMinutes: IntRange,
    val difficulty: Difficulty,
    val format: GameFormat,
    val interactionMode: InteractionMode,
    val instructions: Instructions,
    val contentRating: ContentRating,
    val culturalOrigin: String? = null,
    /** Bump when the checkpoint format changes; older saves are then discarded with an explanation. */
    val stateVersion: Int,
    /** False: the session lives in memory only and the host warns before exit. */
    val resumable: Boolean = true,
)

@Serializable
sealed interface SettingValue {
    @Serializable
    @SerialName("int")
    data class IntValue(val value: Int) : SettingValue

    @Serializable
    @SerialName("choice")
    data class Choice(val value: String) : SettingValue

    @Serializable
    @SerialName("toggle")
    data class Toggle(val value: Boolean) : SettingValue
}
typealias Settings = Map<String, SettingValue>

/** A game option rendered by the shared setup screen (FR-06). */
sealed interface SettingSpec {
    val key: String
    val label: String
    val default: SettingValue
    fun accepts(value: SettingValue): Boolean

    data class IntSetting(override val key: String, override val label: String, val range: IntRange, val defaultValue: Int) : SettingSpec {
        override val default get() = SettingValue.IntValue(defaultValue)
        override fun accepts(value: SettingValue) = value is SettingValue.IntValue && value.value in range
    }
    data class ChoiceSetting(override val key: String, override val label: String, val options: List<Option>, val defaultValue: String) : SettingSpec {
        data class Option(val value: String, val label: String)
        override val default get() = SettingValue.Choice(defaultValue)
        override fun accepts(value: SettingValue) = value is SettingValue.Choice && options.any { it.value == value.value }
    }
    data class ToggleSetting(override val key: String, override val label: String, val defaultValue: Boolean) : SettingSpec {
        override val default get() = SettingValue.Toggle(defaultValue)
        override fun accepts(value: SettingValue) = value is SettingValue.Toggle
    }
}

fun List<SettingSpec>.defaults(): Settings = associate { it.key to it.default }

/** Immutable copy of the group and options taken at game start; later Party edits never change it. */
@Serializable
data class GameSetup(val players: List<Player>, val teams: List<Team> = emptyList(), val settings: Settings = emptyMap())

data class SetupError(val section: Section, val message: String) {
    /** In screen order, so the first error points at the first section to fix. */
    enum class Section { PLAYERS, TEAMS, SETTINGS }
}

sealed interface GameResult {
    data class Winners(val playerOrTeamIds: List<String>) : GameResult
    data class Ranking(val scores: List<Pair<String, Int>>) : GameResult
    data class Cooperative(val success: Boolean) : GameResult
    data object NoScore : GameResult
}

sealed interface GameStatus {
    data object InProgress : GameStatus
    data class Completed(val result: GameResult) : GameStatus
}

/**
 * The game plug (architecture doc §3). One per game; the shell uses only these handles.
 * Game-specific moves and views stay in the game's own module and UI.
 */
interface GameDefinition {
    val metadata: GameMetadata
    val settings: List<SettingSpec>

    /** Game-specific rules beyond the generic checks in [validateSetup]. Empty = can start. */
    fun validate(setup: GameSetup): List<SetupError> = emptyList()

    /** 1. Start. All randomness must come from [seed]. */
    fun start(setup: GameSetup, seed: Long): GameSession

    /** 2. Load. Throws on a corrupt or unreadable checkpoint. */
    fun restore(checkpoint: String): GameSession
}

/** Immutable: every move returns a new session. */
interface GameSession {
    /** 3. Finished, and who won. */
    fun status(): GameStatus

    /** 4. True while private information is visible; the host covers the screen when backgrounded. */
    fun secretOnScreen(): Boolean

    /** 5. Freeze timers and hide secrets. Time comes from the host's monotonic clock. */
    fun pause(nowMs: Long): GameSession

    /** 5b. The player tapped Resume on the pause screen, phone in hand: a game may go straight back to play. */
    fun resume(nowMs: Long): GameSession = this

    /** 6. Save as versioned private JSON. Restoring never lands on a visible secret. */
    fun checkpoint(nowMs: Long): String
}

/** Generic checks (count, teams, names, settings) followed by the game's own [GameDefinition.validate]. */
fun GameDefinition.validateSetup(setup: GameSetup): List<SetupError> {
    val errors = mutableListOf<SetupError>()
    val rules = metadata.players
    if (rules.teamsOnly) return (teamsOnlyErrors(rules.teams, setup) + settingErrors(setup) + validate(setup)).sortedBy { it.section }
    val ids = setup.players.map { it.id }
    if (setup.players.size !in rules.min..rules.max) {
        errors += SetupError(SetupError.Section.PLAYERS, "This game needs ${rules.min}–${rules.max} players.")
    }
    if (ids.toSet().size != ids.size) errors += SetupError(SetupError.Section.PLAYERS, "Each player must be unique.")
    if (rules.namesRequired && setup.players.any { it.name.isBlank() }) {
        errors += SetupError(SetupError.Section.PLAYERS, "Every player needs a name.")
    }
    if (rules.namesRequired && setup.players.map { it.name.trim().lowercase() }.toSet().size != setup.players.size) {
        errors += SetupError(SetupError.Section.PLAYERS, "Use a different name for each player.")
    }
    errors += teamErrors(rules.teams, setup, ids.toSet())
    errors += settingErrors(setup)
    errors += validate(setup)
    return errors.sortedBy { it.section }
}

private fun GameDefinition.settingErrors(setup: GameSetup) = settings.mapNotNull { spec ->
    val value = setup.settings[spec.key]
    if (value == null || !spec.accepts(value)) SetupError(SetupError.Section.SETTINGS, "Check “${spec.label}”.") else null
}

/** An open upper bound (Int.MAX_VALUE) is not a number to show. */
internal fun teamCountMessage(count: IntRange) = when {
    count.last == Int.MAX_VALUE -> "Make at least ${count.first} teams."
    count.first == count.last -> "Make ${count.first} teams."
    else -> "Make ${count.first}–${count.last} teams."
}

private fun teamsOnlyErrors(rules: TeamRules, setup: GameSetup): List<SetupError> {
    fun error(message: String) = listOf(SetupError(SetupError.Section.TEAMS, message))
    val names = setup.teams.map { it.name.trim().lowercase() }
    return when {
        setup.players.isNotEmpty() || setup.teams.any { it.memberIds.isNotEmpty() } -> error("This game is played by teams, without players.")
        setup.teams.size !in rules.teamCount -> error(teamCountMessage(rules.teamCount))
        names.any { it.isEmpty() } -> error("Give every team a name.")
        names.toSet().size != names.size -> error("Give each team a different name.")
        setup.teams.map { it.id }.toSet().size != setup.teams.size -> error("Each team must be unique.")
        else -> emptyList()
    }
}

private fun teamErrors(rules: TeamRules, setup: GameSetup, playerIds: Set<String>): List<SetupError> {
    fun error(message: String) = listOf(SetupError(SetupError.Section.TEAMS, message))
    val teams = setup.teams
    if (rules.mode == TeamMode.NONE) return if (teams.isEmpty()) emptyList() else error("This game is played without teams.")
    if (teams.isEmpty()) return if (rules.mode == TeamMode.REQUIRED) error(teamCountMessage(rules.teamCount)) else emptyList()
    if (teams.size !in rules.teamCount) return error(teamCountMessage(rules.teamCount))
    val members = teams.flatMap { it.memberIds }
    if (members.toSet().size != members.size) return error("A player can only be in one team.")
    if (members.toSet() != playerIds) return error("Put every player in a team.")
    if (teams.any { it.memberIds.size < rules.minPerTeam }) return error("Each team needs at least ${rules.minPerTeam} players.")
    val sizes = teams.map { it.memberIds.size }
    if (!rules.allowUneven && sizes.max() - sizes.min() > 1) return error("Team sizes may differ by at most one player.")
    return emptyList()
}

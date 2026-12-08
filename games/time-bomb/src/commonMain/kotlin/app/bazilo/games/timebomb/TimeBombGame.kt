package app.bazilo.games.timebomb

import app.bazilo.core.Category
import app.bazilo.core.ContentRating
import app.bazilo.core.GameDefinition
import app.bazilo.core.GameFormat
import app.bazilo.core.GameId
import app.bazilo.core.GameMetadata
import app.bazilo.core.GameResult
import app.bazilo.core.GameSession
import app.bazilo.core.GameSetup
import app.bazilo.core.GameStatus
import app.bazilo.core.Instructions
import app.bazilo.core.InteractionMode
import app.bazilo.core.PlayerRules
import app.bazilo.core.SettingSpec
import app.bazilo.core.SettingSpec.ChoiceSetting.Option
import app.bazilo.core.SettingValue
import app.bazilo.core.SetupError
import app.bazilo.core.TeamMode
import app.bazilo.core.TeamRules
import app.bazilo.core.Difficulty as GameDifficulty

/** The plug for the host (architecture doc §3). Rules and content: docs/games/time-bomb/game-design.md. */
object TimeBombGame : GameDefinition {
    override val metadata = GameMetadata(
        id = GameId("time-bomb"),
        name = "Time Bomb",
        shortDescription = "Answer a prompt and pass the phone before the hidden fuse runs out. Fewest marks wins.",
        fullDescription = "Give a fitting answer nobody has used this round, then hand the turn to your neighbor " +
            "before the surprise stop. The fuse length is hidden; pauses and backgrounding freeze it. " +
            "One phone, rotating starters, no elimination. Play as individuals or equal-sized teams.",
        categories = setOf(Category.SPEED_REACTION, Category.TRIVIA_WORDS),
        tags = setOf("word association", "hot potato", "quick thinking", "timer"),
        players = PlayerRules(
            min = 2,
            max = 12,
            recommended = 4..8,
            teams = TeamRules(TeamMode.OPTIONAL, teamCount = 2..4, minPerTeam = 2, allowUneven = false),
        ),
        durationMinutes = 3..6,
        difficulty = GameDifficulty.EASY,
        format = GameFormat.MIXED,
        interactionMode = InteractionMode.PASS_THE_PHONE,
        instructions = Instructions(
            objective = "Give fitting answers and pass before the hidden fuse stops. Fewest marks wins.",
            steps = listOf(
                "The named starter takes the phone and presses Start round when ready. Ready time never counts.",
                "Read the category aloud. The holder gives one fitting answer nobody has used this round. Spoken, signed or pointed-to answers count; the group judges meaning.",
                "Bring the phone within the next player's reach. When both are ready, tap Pass once. The next name owns the turn immediately. Never throw the phone.",
                "At or after the hidden deadline, the player who held the turn receives one mark. No one is eliminated. Standings update after each stop.",
                "Start the next round when ready. After the last round, the lowest total wins. All tied lowest scorers share the win.",
            ),
            examples = listOf(
                "Ada starts “What might you carry in a picnic basket?”, answers “a pear” and passes to Cy. Cy answers “napkins” and passes to Bo. The fuse stops on Bo: Comets 1, Moons 0.",
                "If nobody confirms a handoff before the stop, the starter receives the mark.",
            ),
            winning = "After the last round, the lowest mark total wins. Joint leaders share the win. In team mode, team totals replace individual totals.",
        ),
        contentRating = ContentRating.EVERYONE,
        stateVersion = 1,
    )

    override val settings = listOf(
        SettingSpec.IntSetting("rounds", "Rounds", 1..12, 5),
        SettingSpec.ChoiceSetting(
            "pace",
            "Pace",
            Pace.entries.map { Option(it.name, it.label) },
            Pace.STANDARD.name,
        ),
        SettingSpec.ChoiceSetting(
            "words",
            "Words",
            Difficulty.entries.map { Option(it.name, it.label) },
            Difficulty.EASY.name,
        ),
        SettingSpec.ChoiceSetting(
            "theme",
            "Theme",
            listOf(Option(THEME_ALL, "All themes")) + Theme.entries.map { Option(it.name, it.label) },
            THEME_ALL,
        ),
    )

    /**
     * Equal team sizes (the engine rejects uneven) and the engine's name/ID length limit.
     * Count, uniqueness and optional teams are covered by the generic checks.
     */
    override fun validate(setup: GameSetup): List<SetupError> {
        val errors = mutableListOf<SetupError>()
        if (setup.players.any { it.name.trim().length > 64 }) {
            errors += SetupError(SetupError.Section.PLAYERS, "Keep each name to 64 characters.")
        }
        if (setup.teams.isNotEmpty()) {
            val sizes = setup.teams.map { it.memberIds.size }
            if (sizes.distinct().size != 1) {
                errors += SetupError(SetupError.Section.TEAMS, "Each team needs the same number of players.")
            }
        }
        return errors
    }

    override fun start(setup: GameSetup, seed: Long): GameSession {
        fun int(key: String) = (setup.settings.getValue(key) as SettingValue.IntValue).value
        fun choice(key: String) = (setup.settings.getValue(key) as SettingValue.Choice).value
        val themeChoice = choice("theme")
        val config = Config(
            players = setup.players.map { Player(it.id, it.name.trim()) },
            teams = setup.teams.map { Team(it.id, it.name.trim(), it.memberIds) },
            rounds = int("rounds"),
            pace = Pace.valueOf(choice("pace")),
            difficulty = Difficulty.valueOf(choice("words")),
            theme = if (themeChoice == THEME_ALL) null else Theme.valueOf(themeChoice),
        )
        return TimeBombSession(TimeBomb.start(config, seed.toInt()))
    }

    /** Checkpoint always pauses first, so a restored game never shows the live prompt. */
    override fun restore(checkpoint: String): GameSession = TimeBombSession(TimeBomb.restore(checkpoint))
}

/** The engine in play. Moves are made by [TimeBombUi]; time comes from the host's [nowMs]. */
class TimeBombSession internal constructor(internal val game: TimeBomb) : GameSession {
    override fun status(): GameStatus {
        val v = game.view()
        return if (v.phase == Phase.FINISHED) {
            GameStatus.Completed(GameResult.Winners(v.winnerIds))
        } else {
            GameStatus.InProgress
        }
    }

    /** True while the live prompt is on screen; the host covers on background. Remaining time is never shown. */
    override fun secretOnScreen() = game.view().phase == Phase.LIVE

    override fun pause(nowMs: Long) = TimeBombSession(game.pause(nowMs))

    override fun checkpoint(nowMs: Long) = game.checkpoint(nowMs)
}

internal const val THEME_ALL = "ALL"

internal val Pace.label get() = when (this) {
    Pace.STANDARD -> "Standard"
    Pace.RELAXED -> "Relaxed"
}

internal val Difficulty.label get() = name.lowercase().replaceFirstChar { it.uppercase() }

internal val Theme.label get() = when (this) {
    Theme.EVERYDAY -> "Everyday"
    Theme.OUTDOORS -> "Outdoors"
    Theme.MAKE_BELIEVE -> "Make-believe"
}

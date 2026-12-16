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
        shortDescription = "Pass the ticking bomb around the circle. Say an answer, hit Pass, and pray it doesn't go BOOM on you.",
        fullDescription = "A hot-potato word game for one phone. Everyone shares one prompt: a category, a letter, a rhyme " +
            "or \"something sticky\". Say a new answer, hand the phone to the next player and tap the giant Pass. " +
            "The fuse is hidden and the ticking speeds up. Whoever holds the bomb at BOOM gets a sooty mark. " +
            "Fewest marks wins. Hand it over, never throw it.",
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
            objective = "Don't be holding the bomb when it goes BOOM. Fewest marks wins.",
            steps = listOf(
                "The starter lights the fuse. A prompt card pops up: a category, a letter, a rhyme or a \"something…\".",
                "Say one answer nobody has said this round, out loud. The group decides if it counts.",
                "Hand the phone to the next player, then tap Pass. Hand it over, never throw it.",
                "The fuse is secret and the ticking gets faster. Whoever holds the bomb at BOOM gets a sooty mark.",
                "Nobody is out. After the last round, the fewest marks wins. Ties share the win.",
            ),
            examples = listOf(
                "\"Rhymes with CAT\": Ada says \"hat\" and passes to Bea. Bea says \"mat\" and passes to Cy. Cy freezes… BOOM! Cy gets a mark.",
                "In teams, the phone goes Comets, Moons, Comets, Moons, and marks count for the team.",
            ),
            winning = "After the last round, the fewest marks wins. Joint leaders share the win. In team mode, team totals count.",
        ),
        contentRating = ContentRating.EVERYONE,
        stateVersion = TimeBomb.VERSION,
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
            "prompts",
            "Prompts",
            listOf(Option(PROMPTS_MIX, "Mix")) + Kind.entries.map { Option(it.name, it.label) },
            PROMPTS_MIX,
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
        val kind = choice("prompts")
        val config = Config(
            players = setup.players.map { Player(it.id, it.name.trim(), it.colorIndex) },
            teams = setup.teams.map { Team(it.id, it.name.trim(), it.memberIds, it.colorIndex) },
            rounds = int("rounds"),
            pace = Pace.valueOf(choice("pace")),
            prompts = if (kind == PROMPTS_MIX) null else Kind.valueOf(kind),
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

    /** Back to the live round with the fuse it had; a restore or background still lands on the Continue gate. */
    override fun resume(nowMs: Long) = if (game.view().phase == Phase.PAUSED) TimeBombSession(game.resume(game.view().turn.round, nowMs)) else this

    override fun checkpoint(nowMs: Long) = game.checkpoint(nowMs)
}

internal const val PROMPTS_MIX = "MIX"

internal val Pace.label get() = when (this) {
    Pace.STANDARD -> "Standard"
    Pace.RELAXED -> "Relaxed"
}

internal val Kind.label get() = when (this) {
    Kind.CATEGORY -> "Categories"
    Kind.LETTER -> "Letters"
    Kind.RHYME -> "Rhymes"
    Kind.SOMETHING -> "Something…"
}

package app.bazilo.games.pantomime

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

/** The plug for the host (architecture doc §3). Rules and content: docs/games/pantomime/game-design.md. */
object PantomimeGame : GameDefinition {
    override val metadata = GameMetadata(
        id = GameId("pantomime"),
        name = "Pantomime",
        shortDescription = "Make a scene without saying a word. Can your partner guess before time runs out?",
        fullDescription = "Act out a private scene for one designated guesser. Correct earns a point for the " +
            "actor or acting team; pass or expiry earns nothing. One phone, rotating actors, optional teams " +
            "with equal scoring opportunities. Pause and restore always cover the scene.",
        categories = setOf(Category.ACTING_GUESSING, Category.SOCIAL_CREATIVE),
        tags = setOf("mime", "charades", "partner", "family", "timed"),
        players = PlayerRules(
            min = 2,
            max = 12,
            recommended = 4..8,
            teams = TeamRules(TeamMode.OPTIONAL, teamCount = 2..4, minPerTeam = 2, allowUneven = false),
        ),
        durationMinutes = 4..7,
        difficulty = GameDifficulty.EASY,
        format = GameFormat.MIXED,
        interactionMode = InteractionMode.PASS_THE_PHONE,
        instructions = Instructions(
            objective = "Mime a private scene so your designated guesser understands it before the clock runs out.",
            steps = listOf(
                "The handoff screen names the actor and the one eligible guesser. Pass the phone face down.",
                "The actor confirms their identity, reads the scene privately without a clock, then chooses Start acting or Pass.",
                "Mime with hands, face or body only — no speech, sounds, mouthing, finger spelling or props. The guesser may make unlimited guesses.",
                "Accept a paraphrase that conveys the main action and any twist. Tap Correct before expiry, or Pass at any time. Mistaken guesses do not stop the clock.",
                "Correct earns one for the actor (individual) or acting team; pass or timeout earns zero. Review, then advance. Highest scorers share the win after the last turn.",
            ),
            examples = listOf(
                "Fern (Ana, Ben) and Kite (Cy, Di, Eli): Ana → Ben mimes “Peeling a long banana”; Ben says “peeling a banana”; Ana accepts. Fern 1, Kite 0.",
                "Cy → Di: Cy passes after reading. Later Di → Eli scores; Ana → Ben scores again; Eli → Cy scores. Results 2–2, joint winners.",
            ),
            winning = "After the final turn, all highest scorers share the win, even at zero. In team mode, team totals replace individual totals.",
        ),
        contentRating = ContentRating.EVERYONE,
        stateVersion = 1,
    )

    override val settings = listOf(
        SettingSpec.IntSetting("cycles", "Cycles", 1..3, 1),
        SettingSpec.ChoiceSetting(
            "seconds",
            "Clock",
            listOf(Option("30", "30 seconds"), Option("60", "60 seconds"), Option("90", "90 seconds")),
            "60",
        ),
        SettingSpec.ChoiceSetting(
            "theme",
            "Theme",
            listOf(Option(FILTER_ALL, "All themes")) + Theme.entries.map { Option(it.name, it.label) },
            FILTER_ALL,
        ),
        SettingSpec.ChoiceSetting(
            "scenes",
            "Scenes",
            listOf(Option(FILTER_ALL, "All difficulties")) + Difficulty.entries.map { Option(it.name, it.label) },
            FILTER_ALL,
        ),
    )

    /** The generic checks cover count, teams-within-one and settings; this adds the engine's name limit. */
    override fun validate(setup: GameSetup): List<SetupError> {
        val errors = mutableListOf<SetupError>()
        if (setup.players.any { it.name.trim().length > 80 }) {
            errors += SetupError(SetupError.Section.PLAYERS, "Keep each name to 80 characters.")
        }
        if (setup.teams.any { it.name.trim().length > 80 }) {
            errors += SetupError(SetupError.Section.TEAMS, "Keep each team name to 80 characters.")
        }
        return errors
    }

    override fun start(setup: GameSetup, seed: Long): GameSession {
        fun int(key: String) = (setup.settings.getValue(key) as SettingValue.IntValue).value
        fun choice(key: String) = (setup.settings.getValue(key) as SettingValue.Choice).value
        val themeChoice = choice("theme")
        val sceneChoice = choice("scenes")
        val teams = setup.teams.map { Team(it.id, it.name.trim(), it.memberIds) }
        val config = Config(
            players = setup.players.map { Player(it.id, it.name.trim()) },
            mode = if (teams.isEmpty()) Mode.INDIVIDUAL else Mode.TEAMS,
            teams = teams,
            cycles = int("cycles"),
            seconds = choice("seconds").toInt(),
            theme = if (themeChoice == FILTER_ALL) null else Theme.valueOf(themeChoice),
            difficulty = if (sceneChoice == FILTER_ALL) null else Difficulty.valueOf(sceneChoice),
        )
        return PantomimeSession(Pantomime.start(config, seed.toInt()))
    }

    /** Checkpoint always covers unfinished play, so a restored game never shows the scene. */
    override fun restore(checkpoint: String): GameSession = PantomimeSession(Pantomime.restore(checkpoint))
}

/**
 * The engine in play. [actingAnchorMs] is the host clock sample for the current ACTING stretch
 * so pause and checkpoint can flush elapsed time before covering. Moves are made by [PantomimeUi].
 */
class PantomimeSession internal constructor(
    internal val game: Pantomime,
    internal val actingAnchorMs: Long? = null,
) : GameSession {
    override fun status(): GameStatus {
        val v = game.view()
        return if (v.phase == Phase.FINISHED) {
            GameStatus.Completed(GameResult.Ranking(v.scores.toList()))
        } else {
            GameStatus.InProgress
        }
    }

    /** True only while a private scene is on screen; never during ACTING, handoff, pause or restore. */
    override fun secretOnScreen() = game.view().prompt != null

    override fun pause(nowMs: Long): GameSession {
        val flushed = flush(nowMs)
        return if (flushed.game.view().phase == Phase.FINISHED) flushed else PantomimeSession(flushed.game.pause())
    }

    override fun checkpoint(nowMs: Long) = flush(nowMs).game.checkpoint()

    /** Apply host-clock delta while ACTING so background pause does not skip elapsed time. */
    internal fun flush(nowMs: Long): PantomimeSession {
        val v = game.view()
        if (v.phase != Phase.ACTING || actingAnchorMs == null) return this
        val delta = (nowMs - actingAnchorMs).coerceAtLeast(0)
        val next = game.elapse(v.turn, delta)
        val stillActing = next.view().phase == Phase.ACTING
        return PantomimeSession(next, if (stillActing) nowMs else null)
    }
}

internal const val FILTER_ALL = "ALL"

internal val Theme.label get() = when (this) {
    Theme.EVERYDAY -> "Everyday"
    Theme.WILDLIFE -> "Wildlife"
    Theme.WORKSHOP -> "Workshop"
    Theme.FANTASY -> "Fantasy"
}

internal val Difficulty.label get() = name.lowercase().replaceFirstChar { it.uppercase() }

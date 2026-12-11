package app.bazilo.games.pantomime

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
import app.bazilo.core.Category as GameCategory
import app.bazilo.core.Difficulty as GameDifficulty

/** The plug for the host (architecture doc §3). Rules and content: docs/games/pantomime/game-design.md. */
object PantomimeGame : GameDefinition {
    override val metadata = GameMetadata(
        id = GameId(Pantomime.ID),
        name = "Pantomime",
        shortDescription = "Act out a secret word while your team guesses against the sand timer.",
        fullDescription = "Pick a category and play Classic or Speed. Another team holds the phone and shows the actor the secret word. " +
            "In Classic, a fast guess earns a bonus. In Speed, guess as many words as possible before time runs out.",
        categories = setOf(GameCategory.ACTING_GUESSING, GameCategory.SOCIAL_CREATIVE),
        tags = setOf("mime", "charades", "teams", "family", "timed"),
        players = PlayerRules(
            min = 4,
            max = Int.MAX_VALUE,
            recommended = 4..12,
            namesRequired = false,
            teams = TeamRules(TeamMode.REQUIRED, teamCount = PantomimeTeamCount),
            teamsOnly = true,
        ),
        durationMinutes = 10..30,
        difficulty = GameDifficulty.EASY,
        format = GameFormat.TEAMS,
        interactionMode = InteractionMode.PASS_THE_PHONE,
        instructions = Instructions(
            objective = "Get your team to guess what you act out, with no words and no sounds, before the sand runs out.",
            steps = listOf(
                "Make teams or shuffle player names into teams. Each team gets one turn per round.",
                "Choose a category. In Classic, choose a level too. In Speed, you can choose Mix.",
                "Give the phone to another team. The holder shows the word to the actor privately and starts the timer.",
                "Act without talking, mouthing, making sounds, or pointing at the real thing. Only your team guesses.",
                "In Classic, a fast guess earns bonus points. You can change the word once for two fewer points.",
                "In Speed, Got it scores and Skip moves on. A foul costs a point in either mode.",
            ),
            examples = listOf("A Hard word guessed with 50 of 80 seconds left earns eight points plus five for speed."),
            winning = "After the last round the team with the most points wins. Equal top scores share the win.",
        ),
        contentRating = ContentRating.EVERYONE,
        culturalOrigin = "Inspired by the Persian party game Ada Bazi",
        stateVersion = Pantomime.VERSION,
    )

    override val settings = listOf(
        SettingSpec.ChoiceSetting(
            "kind",
            "Mode",
            listOf(
                Option(Kind.CLASSIC.name, "Classic"),
                Option(Kind.SPEED.name, "Speed"),
            ),
            Kind.CLASSIC.name,
        ),
        SettingSpec.IntSetting("rounds", "Rounds", 0..12, 0),
        SettingSpec.ChoiceSetting(
            "speedMinutes",
            "Speed turn length",
            listOf(Option("1", "1 minute"), Option("2", "2 minutes"), Option("3", "3 minutes")),
            "2",
        ),
    )

    override fun validate(setup: GameSetup): List<SetupError> =
        if (setup.settings["rounds"] == SettingValue.IntValue(0)) {
            listOf(SetupError(SetupError.Section.SETTINGS, "Choose the number of rounds."))
        } else {
            emptyList()
        }

    override fun start(setup: GameSetup, seed: Long): GameSession {
        val kind = Kind.valueOf((setup.settings.getValue("kind") as SettingValue.Choice).value)
        val rounds = (setup.settings.getValue("rounds") as SettingValue.IntValue).value
        val teams = setup.teams.map { TeamSpec(it.id, it.name.trim(), it.colorIndex) }
        val speedMinutes = (setup.settings.getValue("speedMinutes") as SettingValue.Choice).value.toInt()
        return PantomimeSession(Pantomime.start(Config(teams, kind, rounds, speedMinutes), seed.toInt()))
    }

    override fun restore(checkpoint: String): GameSession = PantomimeSession(Pantomime.restore(checkpoint))
}

/**
 * The engine in play. [actingAnchorMs] is the host clock sample for the current ACTING stretch, so pause and
 * checkpoint can flush elapsed time first. Moves are made by [PantomimeUi].
 */
class PantomimeSession internal constructor(
    internal val game: Pantomime,
    internal val actingAnchorMs: Long? = null,
) : GameSession {
    override fun status(): GameStatus {
        val v = game.view()
        return if (v.phase == Phase.FINISHED) {
            GameStatus.Completed(GameResult.Ranking(game.config.teams.mapIndexed { i, t -> t.id to v.scores[i] }))
        } else {
            GameStatus.InProgress
        }
    }

    override fun secretOnScreen() = game.view().card != null

    override fun pause(nowMs: Long): GameSession {
        val flushed = flush(nowMs)
        return if (flushed.game.view().phase == Phase.FINISHED) flushed else PantomimeSession(flushed.game.pause())
    }

    override fun checkpoint(nowMs: Long) = flush(nowMs).game.checkpoint()

    /** Apply the host-clock delta while acting, so a pause never skips elapsed time. */
    internal fun flush(nowMs: Long): PantomimeSession {
        val v = game.view()
        if (v.phase != Phase.ACTING || v.paused || actingAnchorMs == null) return this
        val next = game.elapse(v.turn, (nowMs - actingAnchorMs).coerceAtLeast(0))
        return PantomimeSession(next, if (next.view().phase == Phase.ACTING) nowMs else null)
    }

    /** A move made at [nowMs]: time is flushed first, so a tap after the deadline cannot score (the turn just ends). */
    internal fun move(nowMs: Long, block: Pantomime.(turn: Int) -> Pantomime): PantomimeSession {
        val base = flush(nowMs)
        if (base.game !== game && base.game.view().phase != Phase.ACTING) return base
        val g = if (base.game.view().paused) base.game.resume() else base.game
        val wasActing = g.view().phase == Phase.ACTING
        val next = g.block(g.view().turn)
        val acting = next.view().phase == Phase.ACTING
        return PantomimeSession(
            next,
            if (!acting) {
                null
            } else if (wasActing) {
                base.actingAnchorMs
            } else {
                nowMs
            },
        )
    }
}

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
        shortDescription = "Team charades: pick a card for the other team, then act without a word before the sand runs out.",
        fullDescription = "Two or more teams take turns. The team holding the phone picks a challenge for the other " +
            "team's actor, who mimes it while their own team guesses against a sand timer. Harder cards score more " +
            "and give more time. Helpers cost a point, a foul costs the card. Most points after the last round wins.",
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
                "Make at least two teams and give them names. A round is one turn for every team.",
                "The team holding the phone flips three cards and picks one for the other team. Easy = 3 points and 60 s, medium = 5 points and 70 s, hard = 10 points and 90 s.",
                "Hand the phone to one actor from that team. Hold the card to peek, then tap Let's go.",
                "Act it out. No talking, no sounds, no mouthing, no pointing at the real thing. Your own team shouts guesses.",
                "Got it scores the card. Helpers cost 1 point each: a new word (the first one is free), show the topic, or 30 more seconds.",
                "The other team taps Foul if the actor breaks a rule: the turn ends and the card scores nothing.",
                "Random mode deals the card for you. Speed mode gives 120 s for as many words as you can: green scores, red skips.",
            ),
            examples = listOf(
                "The Owls pick the hard card “Penguin” for the Pandas. The Pandas guess it in 40 s: +10.",
                "The Pandas pick “Clapping” for the Owls. The Owls ask for the topic (−1) and get it: +3 − 1 = +2.",
            ),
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
                Option(Kind.CHOOSE.name, "Classic"),
                Option(Kind.SPEED.name, "Speed"),
            ),
            Kind.CHOOSE.name,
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

    /** The three offers and the actor's card are private to one team; the gate and results are not. */
    override fun secretOnScreen() = game.view().let { it.offers.isNotEmpty() || it.card != null }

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

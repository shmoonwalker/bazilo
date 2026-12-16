package app.bazilo.games.outsider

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
import app.bazilo.core.Difficulty as GameDifficulty

/** The plug for the host (architecture doc §3). Rules and content: docs/games/outsider/game-design.md. */
object OutsiderGame : GameDefinition {
    override val metadata = GameMetadata(
        id = GameId("outsider"),
        name = "Outsider",
        shortDescription = "Everyone but one person knows the word. Give clues, then vote to find the bluffer.",
        fullDescription = "Everyone but one person knows the word. Give a clue that convinces the group you know it " +
            "without handing the outsider the answer. Then use a private vote to find the bluffer. " +
            "Caught? The outsider gets one last guess at the word to steal the round. " +
            "One phone, secret peeks, a private vote and a dramatic unmasking.",
        categories = setOf(Category.BLUFF_DEDUCTION, Category.TRIVIA_WORDS),
        tags = setOf("bluff", "clues", "hidden role", "voting"),
        players = PlayerRules(min = 3, max = 10, recommended = 4..7),
        durationMinutes = 12..20,
        difficulty = GameDifficulty.EASY,
        format = GameFormat.INDIVIDUAL,
        interactionMode = InteractionMode.PASS_THE_PHONE,
        instructions = Instructions(
            objective = "Find the outsider, the one player who does not know the secret word, or bluff your way through as the outsider.",
            steps = listOf(
                "Peek alone. Take the phone when it shows your face, then hold the card to peek. Everyone sees the same word, except the outsider, who sees a mask. Let go and pass the phone.",
                "Leave a clue. The arrow points at who speaks. Give a short association without saying, spelling or translating the word. You may say \"pass\".",
                "Discuss which clues fit. Watch the timer if it is on, and tap Vote now when the group is ready.",
                "Vote alone. In player order, everyone, the outsider included, privately stamps one other player. No self-votes, no changes after stamping.",
                "Unmask. If the outsider alone has the most votes, they are caught. With Last chance on, they say one guess at the word out loud: right steals the round.",
                "Score. Caught (and the guess missed): every word-holder gets 1 point. Otherwise, including a tie for most votes or a right guess, only the outsider gets 2 points.",
            ),
            examples = listOf(
                "Ari, Bo and Dee see Umbrella; Cy is the outsider. Clues: folds, travel, handle, drizzle. Votes: Cy 2, Bo 1, Dee 1. Cy has the most votes, so Ari, Bo and Dee each get 1 point.",
                "If the votes are Cy 2, Ari 2, it is a tie for most votes: Cy escapes and gets 2 points.",
                "If Cy is caught but says \"Umbrella\" on the last chance, Cy steals the round and gets 2 points.",
            ),
            winning = "After the last round, the highest total score wins. Joint leaders share the win.",
        ),
        contentRating = ContentRating.EVERYONE,
        // 2: last-chance guess, timer and the final reveal before finishing. 3: the discussion clock is saved.
        // Older saves are reported as incompatible.
        stateVersion = 3,
    )

    override val settings = listOf(
        SettingSpec.IntSetting("rounds", "Rounds", 1..5, 3),
        SettingSpec.IntSetting("clueLaps", "Clue laps", 1..2, 1),
        SettingSpec.ChoiceSetting("timer", "Timer", TIMER_CHOICES.map { Option(it.toString(), timerLabel(it)) }, "120"),
        SettingSpec.ToggleSetting("lastChance", "Last chance", true),
        SettingSpec.ChoiceSetting("theme", "Theme", Theme.entries.map { Option(it.name, it.label) }, Theme.EVERYDAY.name),
        SettingSpec.ChoiceSetting("words", "Words", Difficulty.entries.map { Option(it.name, it.label) }, Difficulty.EASY.name),
    )

    /** The generic checks cover count, unique names and settings; this adds the engine's name limit. */
    override fun validate(setup: GameSetup) = if (setup.players.any { it.name.trim().length > 48 }) {
        listOf(SetupError(SetupError.Section.PLAYERS, "Keep each name to 48 characters."))
    } else {
        emptyList()
    }

    override fun start(setup: GameSetup, seed: Long): GameSession {
        fun int(key: String) = (setup.settings.getValue(key) as SettingValue.IntValue).value
        fun choice(key: String) = (setup.settings.getValue(key) as SettingValue.Choice).value
        val config = Config(
            players = setup.players.map { Player(it.id, it.name.trim()) },
            rounds = int("rounds"),
            clueLaps = int("clueLaps"),
            theme = Theme.valueOf(choice("theme")),
            difficulty = Difficulty.valueOf(choice("words")),
            timerSeconds = choice("timer").toInt(),
            lastChance = (setup.settings.getValue("lastChance") as SettingValue.Toggle).value,
        )
        return OutsiderSession(Outsider.start(config, seed.toInt()))
    }

    /** The checkpoint never holds an open card, so a restored game shows a gate. */
    override fun restore(checkpoint: String): GameSession = OutsiderSession(Outsider.restore(checkpoint))
}

/** The engine in play plus the private [card] currently on screen (never saved). Moves are made by [OutsiderUi]. */
class OutsiderSession internal constructor(internal val game: Outsider, internal val card: PrivateView? = null) : GameSession {
    override fun status(): GameStatus {
        val v = game.publicView()
        return if (v.phase == Phase.FINISHED) GameStatus.Completed(GameResult.Ranking(v.players.map { it.id to v.scores.getValue(it.id) })) else GameStatus.InProgress
    }

    override fun secretOnScreen() = card != null

    override fun pause(nowMs: Long) = OutsiderSession(game.pause())

    override fun checkpoint(nowMs: Long) = game.checkpoint()
}

internal val Theme.label get() = name.lowercase().replaceFirstChar { it.uppercase() }
internal fun timerLabel(seconds: Int) = if (seconds == 0) "Off" else "${seconds / 60} min"
internal val Difficulty.label get() = name.lowercase().replaceFirstChar { it.uppercase() }

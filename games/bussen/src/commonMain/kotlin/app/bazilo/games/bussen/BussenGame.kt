package app.bazilo.games.bussen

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

/** The plug for the host (architecture doc §3). Rules: docs/games/bussen/game-design.md. */
object BussenGame : GameDefinition {
    override val metadata = GameMetadata(
        id = GameId("bussen"),
        name = "Bussen",
        shortDescription = "Predict cards, turn the pyramid, then ride a short personal encore.",
        fullDescription = "Read the deck across four predictions, then watch a shared pyramid flip " +
            "matching ranks from every hand. Tied riders take a higher/lower bus that never changes " +
            "the competitive score. One phone, individual seats only, no timer.",
        categories = setOf(Category.CARDS),
        tags = setOf("predictions", "probability", "luck", "turn-based", "pass-and-play"),
        players = PlayerRules(min = 2, max = 8, recommended = 3..6),
        durationMinutes = 5..15,
        difficulty = GameDifficulty.EASY,
        format = GameFormat.INDIVIDUAL,
        interactionMode = InteractionMode.PASS_THE_PHONE,
        instructions = Instructions(
            objective = "Earn the most prediction and pyramid points. The bus is a personal encore that does not change the standings.",
            steps = listOf(
                "Pass to the named player. Confirm identity, then predict from your own reference cards. A choice locks and reveals one card.",
                "Four questions in order: red or black; higher or lower; inside or outside; familiar/new suit (or exact suit in that mode). Correct earns 1; keep all four cards.",
                "Put the phone where everyone can see. Flip pyramid tiles left to right, base first. Matching ranks leave every hand and score the row number per card.",
                "Players with the most cards left each ride in seat order. Predict higher/lower for the selected stops. Equal misses. The bus never changes competitive points.",
                "Most prediction + pyramid points wins. All tied leaders share the win, including a zero-point tie.",
            ),
            examples = listOf(
                "Ada then Bea; two rows, one stop, familiar/new suit (seed 1): both score 4 on predictions. Pyramid awards leave Ada with 8 and Bea with 5; Bea rides 1/1.",
                "If every hand clears in the pyramid, skip the bus and go straight to results.",
            ),
            winning = "Highest prediction + pyramid total wins. Joint leaders share the win. Bus hits are shown only for riders.",
        ),
        contentRating = ContentRating.EVERYONE,
        culturalOrigin = "Dutch-inspired",
        stateVersion = 1,
    )

    override val settings = listOf(
        SettingSpec.IntSetting("pyramidRows", "Pyramid height", 2..5, 3),
        SettingSpec.IntSetting("stops", "Bus stops", 1..5, 3),
        SettingSpec.ChoiceSetting(
            "fourth",
            "Fourth question",
            listOf(
                Option(Fourth.FAMILIAR_SUIT.name, "Familiar or new suit"),
                Option(Fourth.EXACT_SUIT.name, "Exact suit"),
            ),
            Fourth.FAMILIAR_SUIT.name,
        ),
    )

    /** The generic checks cover count and TeamMode.NONE; this adds the engine's name limit. */
    override fun validate(setup: GameSetup) = if (setup.players.any { it.name.trim().length > 64 }) {
        listOf(SetupError(SetupError.Section.PLAYERS, "Keep each name to 64 characters."))
    } else {
        emptyList()
    }

    override fun start(setup: GameSetup, seed: Long): GameSession {
        fun int(key: String) = (setup.settings.getValue(key) as SettingValue.IntValue).value
        fun choice(key: String) = (setup.settings.getValue(key) as SettingValue.Choice).value
        val rules = Rules(
            pyramidRows = int("pyramidRows"),
            stops = int("stops"),
            fourth = Fourth.valueOf(choice("fourth")),
        )
        val players = setup.players.map { Player(it.id, it.name.trim()) }
        return BussenSession(Bussen.start(players, rules, seed.toInt(), teams = emptyList()))
    }

    /** Restore always covers unfinished play, so a restored game never shows a hand. */
    override fun restore(checkpoint: String): GameSession = BussenSession(Bussen.restore(checkpoint))
}

/**
 * Thin adapter around the prototype. No timer — [nowMs] is unused.
 * Moves are made by [BussenUi].
 */
class BussenSession internal constructor(internal val game: Bussen) : GameSession {
    override fun status(): GameStatus {
        val v = game.view()
        return if (v.stage == Stage.RESULTS) {
            GameStatus.Completed(GameResult.Ranking(v.standings.map { it.player.id to it.points }))
        } else {
            GameStatus.InProgress
        }
    }

    /**
     * True only while a private screen is visible: own reference cards during deal choice/feedback,
     * and the bus reference after the rider's handoff. Pyramid is public.
     */
    override fun secretOnScreen(): Boolean {
        val v = game.view()
        if (v.step != Step.CHOICE && v.step != Step.FEEDBACK) return false
        return v.stage == Stage.DEAL || v.stage == Stage.BUS
    }

    override fun pause(nowMs: Long): GameSession {
        val v = game.view()
        return if (v.stage == Stage.RESULTS) this else BussenSession(game.pause())
    }

    /** Pause first so a save taken mid-hand restores to a covered gate. */
    override fun checkpoint(nowMs: Long): String {
        val v = game.view()
        return if (v.stage == Stage.RESULTS) game.checkpoint() else game.pause().checkpoint()
    }
}

internal val Move.label: String
    get() = when (this) {
        Move.OPEN -> "I'm ready"
        Move.NEXT -> "Continue"
        Move.FLIP -> "Flip next card"
        Move.RED -> "Red"
        Move.BLACK -> "Black"
        Move.HIGHER -> "Higher"
        Move.LOWER -> "Lower"
        Move.INSIDE -> "Inside"
        Move.OUTSIDE -> "Outside"
        Move.SEEN -> "Familiar suit"
        Move.NEW -> "New suit"
        Move.HEARTS -> "Hearts"
        Move.DIAMONDS -> "Diamonds"
        Move.CLUBS -> "Clubs"
        Move.SPADES -> "Spades"
    }

internal fun Card.spoken(): String {
    val rankName = when (rank) {
        11 -> "Jack"
        12 -> "Queen"
        13 -> "King"
        14 -> "Ace"
        else -> rank.toString()
    }
    val suitName = suit.name.lowercase()
    val color = if (suit == Suit.HEARTS || suit == Suit.DIAMONDS) "red" else "black"
    return "$rankName of $suitName, $color"
}

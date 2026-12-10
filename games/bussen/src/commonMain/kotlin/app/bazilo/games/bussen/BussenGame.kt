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
        shortDescription = "Guess four cards, turn the pyramid, and ride the bus until you get it right.",
        fullDescription = "An open card table: the phone lies in the middle and every hand is face-up. " +
            "Guess red or black, higher or lower, inside or outside and the suit. When a pyramid card matches, " +
            "play it and pick someone, or keep it; whoever holds the most cards at the end rides the bus. " +
            "What a match means is up to your group.",
        categories = setOf(Category.CARDS),
        tags = setOf("cards", "open table", "pyramid", "bus", "shared screen"),
        // The rules have no limit (decks are added automatically); 30 is what the layout is built and recorded for.
        players = PlayerRules(min = 2, max = 30, recommended = 3..8),
        durationMinutes = 10..25,
        difficulty = GameDifficulty.EASY,
        format = GameFormat.INDIVIDUAL,
        interactionMode = InteractionMode.SHARED_SCREEN,
        instructions = Instructions(
            objective = "Get rid of your cards in the pyramid, or ride the bus until you get through it.",
            steps = listOf(
                "Put the phone in the middle. Every hand stays face-up; only the deck, the pyramid and the bus are hidden.",
                "Deal: four rounds around the table. Red or black; higher or lower than card 1; inside or outside cards 1 and 2; " +
                    "rainbow: name the suit. An equal rank is wrong.",
                "Pyramid: tap to turn the next card. Everyone holding that rank, in seat order, plays it or keeps it. " +
                    "Play: pick any player; the dots show how many asks they get: the row value (bottom row = 1) times your cards. " +
                    "Kept cards stay and count for the bus.",
                "Bus: whoever holds the most cards rides, ties one after another. One wrong guess reshuffles the bus and the " +
                    "rider starts over.",
            ),
            examples = listOf(
                "Ada holds two nines. A nine turns up in the second row from the bottom: Ada plays both, picks Bea, and Bea gets 4 asks.",
                "Classic bus, start card 5: higher gives a jack (right), lower a 3 (right), higher another 3: equal is wrong, so the bus is reshuffled for try 2.",
            ),
            winning = "Nobody wins. The end shows who rode the bus and how many tries it took.",
        ),
        contentRating = ContentRating.EVERYONE,
        culturalOrigin = "Dutch-inspired",
        stateVersion = 3,
    )

    override val settings = listOf(
        SettingSpec.IntSetting("pyramidRows", "Pyramid rows", 3..5, 4),
        SettingSpec.ChoiceSetting(
            "order",
            "Pyramid order",
            listOf(Option(Order.EASY.name, "Easy: top first"), Option(Order.HARD.name, "Hard: bottom first")),
            Order.EASY.name,
        ),
        SettingSpec.IntSetting("busLength", "Bus length", 3..5, 4),
        SettingSpec.ChoiceSetting(
            "busMode",
            "Bus",
            listOf(Option(BusMode.CLASSIC.name, "Classic: higher or lower"), Option(BusMode.HARD.name, "Hard: all four questions")),
            BusMode.CLASSIC.name,
        ),
    )

    /** The generic checks cover count, teams and settings; this adds the engine's name limit. */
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
            order = Order.valueOf(choice("order")),
            busLength = int("busLength"),
            busMode = BusMode.valueOf(choice("busMode")),
        )
        return BussenSession(Bussen.start(setup.players.map { Player(it.id, it.name.trim(), it.colorIndex) }, rules, seed.toInt()))
    }

    override fun restore(checkpoint: String): GameSession = BussenSession(Bussen.restore(checkpoint))
}

/** Thin adapter. No timer and nothing secret: pause is a no-op and the checkpoint is the engine's. */
class BussenSession internal constructor(internal val game: Bussen) : GameSession {
    /** No winner, so [GameResult.NoScore]; riders and tries are shown by [BussenUi.Results]. */
    override fun status(): GameStatus = if (game.view().stage == Stage.RESULTS) GameStatus.Completed(GameResult.NoScore) else GameStatus.InProgress

    /** Open table: every hand is public; the deck, pyramid and bus stay face-down in the view itself. */
    override fun secretOnScreen() = false

    override fun pause(nowMs: Long): GameSession = this

    override fun checkpoint(nowMs: Long): String = game.checkpoint()
}

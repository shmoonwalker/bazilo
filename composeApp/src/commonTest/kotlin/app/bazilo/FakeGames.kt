package app.bazilo

import app.bazilo.core.Category
import app.bazilo.core.ContentRating
import app.bazilo.core.Difficulty
import app.bazilo.core.GameDefinition
import app.bazilo.core.GameFormat
import app.bazilo.core.GameId
import app.bazilo.core.GameMetadata
import app.bazilo.core.GameSession
import app.bazilo.core.GameSetup
import app.bazilo.core.GameStatus
import app.bazilo.core.Instructions
import app.bazilo.core.InteractionMode
import app.bazilo.core.Player
import app.bazilo.core.PlayerRules
import app.bazilo.core.SettingSpec
import app.bazilo.core.defaults

/**
 * Tiny catalogue for composeApp host tests only — not used by the shipped AppContainer.
 */
class FakeGame(
    id: String,
    categories: Set<Category>,
    durationMinutes: IntRange = 5..10,
    difficulty: Difficulty = Difficulty.EASY,
    format: GameFormat = GameFormat.INDIVIDUAL,
    players: PlayerRules = PlayerRules(2, 6, 3..4),
    tags: Set<String> = setOf("test"),
    name: String = id.replaceFirstChar { it.uppercase() },
    shortDescription: String = "A test game.",
    fullDescription: String = "Full test game description.",
) : GameDefinition {
    override val metadata = GameMetadata(
        id = GameId(id),
        name = name,
        shortDescription = shortDescription,
        fullDescription = fullDescription,
        categories = categories,
        tags = tags,
        players = players,
        durationMinutes = durationMinutes,
        difficulty = difficulty,
        format = format,
        interactionMode = InteractionMode.SHARED_SCREEN,
        instructions = Instructions("Play", listOf("Start"), emptyList(), "Finish"),
        contentRating = ContentRating.EVERYONE,
        stateVersion = 1,
    )
    override val settings = listOf(SettingSpec.IntSetting("rounds", "Rounds", 1..5, 3))

    override fun start(setup: GameSetup, seed: Long) = Session()
    override fun restore(checkpoint: String) = Session()

    class Session : GameSession {
        override fun status() = GameStatus.InProgress
        override fun secretOnScreen() = false
        override fun pause(nowMs: Long) = this
        override fun checkpoint(nowMs: Long) = "ok"
    }
}

fun FakeGame.validSetup(n: Int = 3) = GameSetup(
    players = List(n) { Player("p$it", "Player $it", it) },
    settings = settings.defaults(),
)

fun fakeRegistry() = app.bazilo.core.GameRegistry(
    listOf(
        FakeGame(
            "quick-cards",
            setOf(Category.CARDS),
            tags = setOf("Luck"),
            name = "Quick-cards",
            shortDescription = "Count to 3",
            fullDescription = "A test game.",
        ),
        FakeGame(
            "big-party",
            setOf(Category.ACTING_GUESSING, Category.SOCIAL_CREATIVE),
            durationMinutes = 15..20,
            difficulty = Difficulty.MEDIUM,
            format = GameFormat.TEAMS,
            players = PlayerRules(4, 12, 6..8),
            name = "Big-party",
        ),
    ),
)

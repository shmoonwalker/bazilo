package app.bazilo.core

/** A minimal counting game: first to reach the target wins. Checkpoint is "version:count". */
class CountingGame(
    id: String = "counting",
    val target: Int = 3,
    stateVersion: Int = 1,
    resumable: Boolean = true,
    players: PlayerRules = PlayerRules(min = 2, max = 6, recommended = 3..4),
    categories: Set<Category> = setOf(Category.DICE_LUCK),
    durationMinutes: IntRange = 5..10,
    difficulty: Difficulty = Difficulty.EASY,
    format: GameFormat = GameFormat.INDIVIDUAL,
    tags: Set<String> = setOf("counting"),
) : GameDefinition {
    override val metadata = GameMetadata(
        id = GameId(id), name = id.replaceFirstChar { it.uppercase() }, shortDescription = "Count to $target",
        fullDescription = "A test game.", categories = categories, tags = tags, players = players,
        durationMinutes = durationMinutes, difficulty = difficulty, format = format,
        interactionMode = InteractionMode.SHARED_SCREEN, instructions = Instructions("Count", listOf("Tap"), emptyList(), "Reach the target"),
        contentRating = ContentRating.EVERYONE, stateVersion = stateVersion, resumable = resumable,
    )
    override val settings = listOf(SettingSpec.IntSetting("rounds", "Rounds", 1..5, 3))

    override fun start(setup: GameSetup, seed: Long) = Session(this, 0)
    override fun restore(checkpoint: String): GameSession {
        val (version, count) = checkpoint.split(":").map { it.toInt() }
        require(version == 1)
        return Session(this, count)
    }

    data class Session(val game: CountingGame, val count: Int, val secret: Boolean = false) : GameSession {
        fun tap() = copy(count = count + 1)
        fun reveal() = copy(secret = true)
        override fun status() = if (count >= game.target) GameStatus.Completed(GameResult.NoScore) else GameStatus.InProgress
        override fun secretOnScreen() = secret
        override fun pause(nowMs: Long) = copy(secret = false)
        override fun checkpoint(nowMs: Long) = "1:$count"
    }
}

fun players(n: Int) = List(n) { Player("p$it", "Player $it", it) }

fun CountingGame.validSetup(n: Int = 3) = GameSetup(players(n), settings = settings.defaults())

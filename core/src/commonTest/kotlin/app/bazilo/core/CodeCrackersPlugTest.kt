package app.bazilo.core

import app.bazilo.games.codecrackers.CodeCrackers
import app.bazilo.games.codecrackers.CodeSource
import app.bazilo.games.codecrackers.Config
import app.bazilo.games.codecrackers.Phase
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import app.bazilo.games.codecrackers.Difficulty as CrackersDifficulty
import app.bazilo.games.codecrackers.Player as CrackersPlayer

/** Proves the Code Crackers game-lab prototype fits the six-handle plug (issue #67). */
private object CodeCrackersDefinition : GameDefinition {
    override val metadata = GameMetadata(
        id = GameId("code-crackers"),
        name = "Code Crackers",
        shortDescription = "Crack a secret digit code from exact and close clues",
        fullDescription = "Rotating setter, shared clue log, team deduction.",
        categories = setOf(Category.STRATEGY_LOGIC, Category.BLUFF_DEDUCTION),
        tags = setOf("code", "deduction", "logic"),
        players = PlayerRules(2, 12, 3..8, teams = TeamRules(TeamMode.OPTIONAL, teamCount = 2..2)),
        durationMinutes = 5..15,
        difficulty = Difficulty.MEDIUM, // catalogue difficulty, not Easy/Hard code length
        format = GameFormat.MIXED,
        interactionMode = InteractionMode.PASS_THE_PHONE,
        instructions = Instructions(
            "Crack the code",
            listOf("Setter enters a private code", "Teams guess from the shared log", "Exact and close scores"),
            emptyList(),
            "Highest score after the rounds",
        ),
        contentRating = ContentRating.EVERYONE,
        stateVersion = 1,
    )
    override val settings = listOf(
        SettingSpec.IntSetting("rounds", "Rounds", 1..5, 3),
        SettingSpec.ChoiceSetting(
            "difficulty",
            "Difficulty",
            listOf(
                SettingSpec.ChoiceSetting.Option("EASY", "Easy"),
                SettingSpec.ChoiceSetting.Option("HARD", "Hard"),
            ),
            "EASY",
        ),
        SettingSpec.ChoiceSetting(
            "codeSource",
            "Code source",
            listOf(
                SettingSpec.ChoiceSetting.Option("SETTER", "Setter"),
                SettingSpec.ChoiceSetting.Option("APP", "App"),
            ),
            "SETTER",
        ),
    )

    override fun start(setup: GameSetup, seed: Long): GameSession {
        val rounds = (setup.settings.getValue("rounds") as SettingValue.IntValue).value
        val difficulty = CrackersDifficulty.valueOf((setup.settings.getValue("difficulty") as SettingValue.Choice).value)
        val codeSource = CodeSource.valueOf((setup.settings.getValue("codeSource") as SettingValue.Choice).value)
        val config = Config(
            players = setup.players.map { CrackersPlayer(it.id, it.name) },
            rounds = rounds,
            difficulty = difficulty,
            codeSource = codeSource,
        )
        return CodeCrackersSession(CodeCrackers.start(config, seed.toInt()))
    }

    override fun restore(checkpoint: String): GameSession =
        CodeCrackersSession(CodeCrackers.restore(checkpoint))
}

private data class CodeCrackersSession(
    val game: CodeCrackers,
    val secretOpen: Boolean = false,
) : GameSession {
    override fun status(): GameStatus = game.publicView().let { v ->
        if (v.phase == Phase.FINISHED) {
            GameStatus.Completed(GameResult.Ranking(v.ranking))
        } else {
            GameStatus.InProgress
        }
    }

    override fun secretOnScreen() = secretOpen || game.publicView().secretOpen
    override fun pause(nowMs: Long) = CodeCrackersSession(game.pause(), secretOpen = false)
    override fun checkpoint(nowMs: Long) = game.checkpoint()

    fun step(): CodeCrackersSession {
        val v = game.publicView()
        return when (v.phase) {
            Phase.SETTER_PASS -> {
                if (!secretOpen && !v.secretOpen) {
                    val opened = game.openSetter()
                    CodeCrackersSession(opened.session, secretOpen = true)
                } else {
                    val setter = requireNotNull(v.setterId)
                    val length = v.difficulty.codeLength
                    val code = (0 until length).map { it + 1 }
                    CodeCrackersSession(game.setCode(setter, code))
                }
            }

            Phase.GUESSING -> {
                val side = requireNotNull(v.actorSideId)
                // Prefer cracking with 1..n when that is the code; otherwise burn a safe miss then crack.
                val length = v.difficulty.codeLength
                val crack = (1..length).toList()
                val miss = (0 until length).map { (9 - it) }
                val guess = if (v.clueLog.isEmpty()) miss else crack
                CodeCrackersSession(game.guess(side, guess))
            }

            Phase.ROUND_RESULT -> CodeCrackersSession(game.nextRound())

            Phase.FINISHED -> this
        }
    }
}

class CodeCrackersPlugTest {
    @Test
    fun aRealPrototypePlaysSavesAndResumesThroughTheShell() = runTest {
        val registry = GameRegistry(listOf(CodeCrackersDefinition))
        val sessions = SessionService(
            InMemoryStore(null),
            registry,
            HistoryService(InMemoryStore(Library()), registry) { 0L },
        ) { 0L }
        val setup = GameSetup(
            players(3),
            settings = mapOf(
                "rounds" to SettingValue.IntValue(1),
                "difficulty" to SettingValue.Choice("EASY"),
                "codeSource" to SettingValue.Choice("SETTER"),
            ),
        )
        var active = assertIs<StartResult.Started>(
            sessions.start(CodeCrackersDefinition, setup, seed = 7, nowMs = 0),
        ).game

        // Open the private setter gate, then background: pause must hide the secret.
        var session = (active.session as CodeCrackersSession).step()
        assertTrue(session.secretOnScreen())
        active = active.copy(session = session.pause(nowMs = 1))
        assertFalse(active.session.secretOnScreen(), "pause hides the secret")
        sessions.checkpoint(active, nowMs = 1)

        val resumed = assertIs<SessionLoad.Ready>(sessions.load()).game
        assertFalse(resumed.session.secretOnScreen())
        session = CodeCrackersSession(CodeCrackers.restore(resumed.session.checkpoint(0)).resume())

        repeat(200) {
            if (session.status() == GameStatus.InProgress) session = session.step()
        }
        val result = assertIs<GameStatus.Completed>(session.status()).result
        assertTrue(assertIs<GameResult.Ranking>(result).scores.isNotEmpty())
        assertEquals(registry.games, listOf(CodeCrackersDefinition.metadata))
    }
}

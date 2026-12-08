package app.bazilo.core

import app.bazilo.games.onlyifisay.Config
import app.bazilo.games.onlyifisay.OnlyIfISay
import app.bazilo.games.onlyifisay.Pace
import app.bazilo.games.onlyifisay.Phase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import app.bazilo.games.onlyifisay.Player as OnlyIfISayPlayer

/** Proves the Only If I Say game-lab prototype fits the six-handle plug (issue #68). */
private object OnlyIfISayDefinition : GameDefinition {
    override val metadata = GameMetadata(
        id = GameId("only-if-i-say"),
        name = "Only If I Say",
        shortDescription = "Obey only when the magic phrase leads the card",
        fullDescription = "Caller game with marks instead of elimination.",
        categories = setOf(Category.SPEED_REACTION, Category.SOCIAL_CREATIVE),
        tags = setOf("caller", "reaction", "marks"),
        players = PlayerRules(3, 12, 4..10),
        durationMinutes = 5..10,
        difficulty = Difficulty.EASY,
        format = GameFormat.INDIVIDUAL,
        interactionMode = InteractionMode.SHARED_SCREEN,
        instructions = Instructions(
            "Fewest marks wins",
            listOf("Watch the card", "Obey only with the phrase", "Mark who slipped"),
            emptyList(),
            "Lowest mark total",
        ),
        contentRating = ContentRating.EVERYONE,
        stateVersion = 1,
    )
    override val settings = listOf(
        SettingSpec.IntSetting("cards", "Cards", 8..24, 12),
        SettingSpec.ChoiceSetting(
            "pace",
            "Pace",
            listOf(
                SettingSpec.ChoiceSetting.Option("standard", "Standard"),
                SettingSpec.ChoiceSetting.Option("relaxed", "Relaxed"),
                SettingSpec.ChoiceSetting.Option("tap", "Tap to advance"),
            ),
            "standard",
        ),
        SettingSpec.ToggleSetting("preferSeated", "Prefer seated actions", false),
    )

    override fun start(setup: GameSetup, seed: Long): GameSession {
        val cards = (setup.settings.getValue("cards") as SettingValue.IntValue).value
        val pace = when ((setup.settings.getValue("pace") as SettingValue.Choice).value) {
            "relaxed" -> Pace.RELAXED
            "tap" -> Pace.TAP
            else -> Pace.STANDARD
        }
        val preferSeated = (setup.settings.getValue("preferSeated") as SettingValue.Toggle).value
        return OnlyIfISaySession(
            OnlyIfISay.start(
                Config(
                    players = setup.players.map { OnlyIfISayPlayer(it.id, it.name) },
                    cards = cards,
                    pace = pace,
                    preferSeated = preferSeated,
                ),
                seed.toInt(),
            ),
        )
    }

    override fun restore(checkpoint: String): GameSession = OnlyIfISaySession(OnlyIfISay.restore(checkpoint))
}

private data class OnlyIfISaySession(val game: OnlyIfISay) : GameSession {
    override fun status(): GameStatus = game.view().let { v ->
        if (v.phase == Phase.FINISHED) {
            GameStatus.Completed(GameResult.Ranking(v.standings.map { it.id to it.marks }))
        } else {
            GameStatus.InProgress
        }
    }

    override fun secretOnScreen() = false
    override fun pause(nowMs: Long) = OnlyIfISaySession(game.pause(nowMs))
    override fun checkpoint(nowMs: Long) = game.checkpoint(nowMs)

    fun step(nowMs: Long): OnlyIfISaySession {
        val v = game.view()
        return when (v.phase) {
            Phase.READY -> OnlyIfISaySession(game.show(v.card, nowMs))
            Phase.LIVE -> OnlyIfISaySession(game.advance(v.card, nowMs))
            Phase.PAUSED -> OnlyIfISaySession(game.resume(v.card, nowMs))
            Phase.MARKING -> OnlyIfISaySession(game.confirmMarks(emptySet()))
            Phase.FINISHED -> this
        }
    }
}

class OnlyIfISayPlugTest {
    @Test
    fun aRealPrototypePlaysSavesAndResumesThroughTheShell() = runTest {
        val registry = GameRegistry(listOf(OnlyIfISayDefinition))
        val sessions = SessionService(
            InMemoryStore(null),
            registry,
            HistoryService(InMemoryStore(Library()), registry) { 0L },
        ) { 0L }
        val setup = GameSetup(
            players(4),
            settings = mapOf(
                "cards" to SettingValue.IntValue(8),
                "pace" to SettingValue.Choice("tap"),
                "preferSeated" to SettingValue.Toggle(false),
            ),
        )
        var active = assertIs<StartResult.Started>(
            sessions.start(OnlyIfISayDefinition, setup, seed = 7, nowMs = 0),
        ).game

        var session = (active.session as OnlyIfISaySession).step(nowMs = 1)
        assertFalse(session.secretOnScreen())
        assertEquals(GameStatus.InProgress, session.status())
        active = active.copy(session = session.pause(nowMs = 2))
        assertFalse(active.session.secretOnScreen())
        sessions.checkpoint(active, nowMs = 2)

        val resumed = assertIs<SessionLoad.Ready>(sessions.load()).game
        assertFalse(resumed.session.secretOnScreen())
        session = OnlyIfISaySession(OnlyIfISay.restore(resumed.session.checkpoint(0)).resume(1, 0))

        var clock = 10L
        repeat(200) {
            if (session.status() == GameStatus.InProgress) {
                session = session.step(clock)
                clock += 10
            }
        }
        val result = assertIs<GameStatus.Completed>(session.status()).result
        val ranking = assertIs<GameResult.Ranking>(result)
        assertEquals(4, ranking.scores.size)
        assertTrue(ranking.scores.all { it.second >= 0 })
        assertEquals(registry.games, listOf(OnlyIfISayDefinition.metadata))
    }
}

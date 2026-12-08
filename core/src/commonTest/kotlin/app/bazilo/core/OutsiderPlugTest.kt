package app.bazilo.core

import app.bazilo.games.outsider.Config
import app.bazilo.games.outsider.Outsider
import app.bazilo.games.outsider.Phase
import app.bazilo.games.outsider.PrivateView
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import app.bazilo.games.outsider.Player as OutsiderPlayer

/** Proves an existing game-lab prototype fits the six-handle plug with a thin adapter (issue #36). */
private object OutsiderDefinition : GameDefinition {
    override val metadata = GameMetadata(
        id = GameId("outsider"), name = "Outsider", shortDescription = "Find who does not know the word",
        fullDescription = "Secret-word social deduction.", categories = setOf(Category.BLUFF_DEDUCTION, Category.TRIVIA_WORDS),
        tags = setOf("bluff", "clues", "voting"), players = PlayerRules(3, 10, 4..8), durationMinutes = 10..20,
        difficulty = Difficulty.EASY, format = GameFormat.INDIVIDUAL, interactionMode = InteractionMode.PASS_THE_PHONE,
        instructions = Instructions("Catch the outsider", listOf("See your word privately", "Give a clue", "Vote"), emptyList(), "Most points"),
        contentRating = ContentRating.EVERYONE, stateVersion = 1,
    )
    override val settings = listOf(SettingSpec.IntSetting("rounds", "Rounds", 1..5, 3))

    override fun start(setup: GameSetup, seed: Long): GameSession {
        val rounds = (setup.settings.getValue("rounds") as SettingValue.IntValue).value
        return OutsiderSession(Outsider.start(Config(setup.players.map { OutsiderPlayer(it.id, it.name) }, rounds = rounds), seed.toInt()))
    }

    override fun restore(checkpoint: String): GameSession = OutsiderSession(Outsider.restore(checkpoint))
}

/** The adapter: the game's own moves stay on [game]; the host sees only the six handles. */
private data class OutsiderSession(val game: Outsider, val revealed: PrivateView? = null) : GameSession {
    override fun status(): GameStatus = game.publicView().let { v ->
        if (v.phase == Phase.FINISHED) GameStatus.Completed(GameResult.Winners(v.winners)) else GameStatus.InProgress
    }
    override fun secretOnScreen() = revealed != null
    override fun pause(nowMs: Long) = OutsiderSession(game.pause())
    override fun checkpoint(nowMs: Long) = game.checkpoint()

    /** One step of play, as the game's UI would do it. */
    fun step(): OutsiderSession {
        val v = game.publicView()
        val actor = v.actor
        return when (v.phase) {
            Phase.ROLE_PASS -> if (revealed == null) {
                game.openPrivate(actor!!).let { OutsiderSession(it.session, it.view) }
            } else {
                OutsiderSession(game.hideAndPass(actor!!))
            }

            Phase.CLUES -> OutsiderSession(game.finishClue(actor!!))

            Phase.DISCUSS -> OutsiderSession(game.startVote())

            Phase.VOTE_PASS -> game.openPrivate(actor!!).let { opened ->
                OutsiderSession(opened.session.castVote(actor, (opened.view as PrivateView.Ballot).candidates.first()))
            }

            Phase.ROUND_RESULT -> OutsiderSession(game.nextRound())

            Phase.FINISHED -> this
        }
    }
}

class OutsiderPlugTest {
    @Test
    fun aRealPrototypePlaysSavesAndResumesThroughTheShell() = runTest {
        val registry = GameRegistry(listOf(OutsiderDefinition))
        val sessions = SessionService(InMemoryStore(null), registry, HistoryService(InMemoryStore(Library()), registry) { 0L }) { 0L }
        val setup = GameSetup(players(4), settings = mapOf("rounds" to SettingValue.IntValue(1)))
        var active = assertIs<StartResult.Started>(sessions.start(OutsiderDefinition, setup, seed = 7, nowMs = 0)).game

        // Play until a role is revealed, then the app goes to the background.
        var session = (active.session as OutsiderSession).step()
        assertTrue(session.secretOnScreen())
        active = active.copy(session = session.pause(nowMs = 1))
        assertFalse(active.session.secretOnScreen(), "pause hides the secret")
        sessions.checkpoint(active, nowMs = 1)

        // Process death: resume from storage, never on a visible secret.
        val resumed = assertIs<SessionLoad.Ready>(sessions.load()).game
        assertFalse(resumed.session.secretOnScreen())
        session = OutsiderSession(Outsider.restore(resumed.session.checkpoint(0)).resume())

        repeat(200) { if (session.status() == GameStatus.InProgress) session = session.step() }
        val result = assertIs<GameStatus.Completed>(session.status()).result
        assertTrue(assertIs<GameResult.Winners>(result).playerOrTeamIds.isNotEmpty())
        assertEquals(registry.games, listOf(OutsiderDefinition.metadata))
    }
}

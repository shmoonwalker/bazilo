package app.bazilo.core

import app.bazilo.games.lastpebble.Board
import app.bazilo.games.lastpebble.Config
import app.bazilo.games.lastpebble.LastPebble
import app.bazilo.games.lastpebble.Phase
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import app.bazilo.games.lastpebble.Player as LastPebblePlayer
import app.bazilo.games.lastpebble.Team as PebbleTeam

/** Proves the Last Pebble game-lab prototype fits the six-handle plug (issue #69). */
private object LastPebbleDefinition : GameDefinition {
    override val metadata = GameMetadata(
        id = GameId("last-pebble"),
        name = "Last Pebble",
        shortDescription = "Leave the last pebble for the other side",
        fullDescription = "Two sides play a misère take-away series.",
        categories = setOf(Category.STRATEGY_LOGIC),
        tags = setOf("strategy", "pebbles"),
        players = PlayerRules(2, 12, 2..6, teams = TeamRules(TeamMode.OPTIONAL, teamCount = 2..2)),
        durationMinutes = 5..10,
        difficulty = Difficulty.EASY,
        format = GameFormat.MIXED,
        interactionMode = InteractionMode.PASS_THE_PHONE,
        instructions = Instructions(
            "Avoid taking the last pebble",
            listOf("Take from one pile", "Pass to the next captain", "Last take loses"),
            emptyList(),
            "First to a majority of rounds",
        ),
        contentRating = ContentRating.EVERYONE,
        stateVersion = 1,
    )
    override val settings = listOf(
        SettingSpec.IntSetting("bestOf", "Best of", 1..7, 5),
        SettingSpec.ToggleSetting("advisorRound", "Advisor round", false),
        SettingSpec.ChoiceSetting("boards", "Boards", listOf(SettingSpec.ChoiceSetting.Option("MIXED", "Mixed")) + Board.entries.map { SettingSpec.ChoiceSetting.Option(it.name, it.name) }, "MIXED"),
    )
    private fun config(setup: GameSetup) = Config(
        players = setup.players.map { LastPebblePlayer(it.id, it.name) },
        teams = setup.teams.map { PebbleTeam(it.id, it.name, it.memberIds) },
        bestOf = requireNotNull(setup.settings["bestOf"] as? SettingValue.IntValue).value,
        advisorRound = requireNotNull(setup.settings["advisorRound"] as? SettingValue.Toggle).value,
        boards = requireNotNull(setup.settings["boards"] as? SettingValue.Choice).value.let { if (it == "MIXED") Board.entries.toList() else listOf(Board.valueOf(it)) },
    )
    override fun validate(setup: GameSetup): List<SetupError> = try {
        config(setup).validate()
        emptyList()
    } catch (_: IllegalArgumentException) {
        listOf(SetupError(SetupError.Section.SETTINGS, "Choose an odd best-of and two sides."))
    }
    override fun start(setup: GameSetup, seed: Long): GameSession = LastPebbleSession(LastPebble.start(config(setup), seed.toInt()))

    override fun restore(checkpoint: String): GameSession = LastPebbleSession(LastPebble.restore(checkpoint))
}

private data class LastPebbleSession(val game: LastPebble) : GameSession {
    override fun status(): GameStatus = game.view().let { v ->
        if (v.phase == Phase.FINISHED) {
            GameStatus.Completed(GameResult.Winners(v.winnerIds))
        } else {
            GameStatus.InProgress
        }
    }

    override fun secretOnScreen() = false
    override fun pause(nowMs: Long) = LastPebbleSession(game.pause())
    override fun checkpoint(nowMs: Long) = game.checkpoint()

    fun step(): LastPebbleSession {
        val v = game.view()
        return when (v.phase) {
            Phase.PLAYING -> v.legalTakes.first().let { LastPebbleSession(game.take(v.round, game.turn, v.actorId!!, it.pile, it.count)) }
            Phase.ROUND_RESULT -> LastPebbleSession(game.nextRound())
            Phase.FINISHED -> this
        }
    }
}

class LastPebblePlugTest {
    @Test
    fun teamsMapToStableSideIdsAndLargeGroupsNeedTeams() {
        val roster = players(12)
        val settings = LastPebbleDefinition.settings.defaults() + ("bestOf" to SettingValue.IntValue(1))
        assertTrue(LastPebbleDefinition.validate(GameSetup(roster, settings = settings)).isNotEmpty())
        val teams = listOf(
            Team("alpha", "Alpha", 0, roster.take(6).map { it.id }),
            Team("beta", "Beta", 1, roster.drop(6).map { it.id }),
        )
        val setup = GameSetup(roster, teams, settings)
        assertTrue(LastPebbleDefinition.validateSetup(setup).isEmpty())
        var session = LastPebbleDefinition.start(setup, 7) as LastPebbleSession
        repeat(40) { if (session.status() == GameStatus.InProgress) session = session.step() }
        val result = assertIs<GameResult.Winners>(assertIs<GameStatus.Completed>(session.status()).result)
        assertTrue(result.playerOrTeamIds.single() in teams.map { it.id })
    }

    @Test
    fun aRealPrototypePlaysSavesAndResumesThroughTheShell() = runTest {
        val registry = GameRegistry(listOf(LastPebbleDefinition))
        val sessions = SessionService(
            InMemoryStore(null),
            registry,
            HistoryService(InMemoryStore(Library()), registry) { 0L },
        ) { 0L }
        val setup = GameSetup(players(2), settings = LastPebbleDefinition.settings.defaults() + ("bestOf" to SettingValue.IntValue(3)))
        var active = assertIs<StartResult.Started>(
            sessions.start(LastPebbleDefinition, setup, seed = 7, nowMs = 0),
        ).game

        var session = (active.session as LastPebbleSession).step()
        assertFalse(session.secretOnScreen())
        assertEquals(GameStatus.InProgress, session.status())
        active = active.copy(session = session.pause(nowMs = 2))
        assertFalse(active.session.secretOnScreen())
        sessions.checkpoint(active, nowMs = 2)

        val resumed = assertIs<SessionLoad.Ready>(sessions.load()).game
        assertFalse(resumed.session.secretOnScreen())
        session = LastPebbleSession(LastPebble.restore(resumed.session.checkpoint(0)).resume())

        repeat(200) {
            if (session.status() == GameStatus.InProgress) {
                session = session.step()
            }
        }
        val result = assertIs<GameStatus.Completed>(session.status()).result
        val winners = assertIs<GameResult.Winners>(result)
        assertEquals(1, winners.playerOrTeamIds.size)
        assertTrue(winners.playerOrTeamIds.single() in setup.players.map { it.id })
        assertEquals(registry.games, listOf(LastPebbleDefinition.metadata))
    }
}

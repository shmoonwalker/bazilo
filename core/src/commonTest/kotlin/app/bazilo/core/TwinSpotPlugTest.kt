package app.bazilo.core

import app.bazilo.games.twinspot.Config
import app.bazilo.games.twinspot.Pace
import app.bazilo.games.twinspot.Mode
import app.bazilo.games.twinspot.TwinSpot
import app.bazilo.games.twinspot.Team as SpotTeam
import app.bazilo.games.twinspot.Phase
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import app.bazilo.games.twinspot.Player as TwinSpotPlayer

/** Proves the Twin Spot game-lab prototype fits the six-handle plug (issue #70). */
private object TwinSpotDefinition : GameDefinition {
    override val metadata = GameMetadata(
        id = GameId("twin-spot"),
        name = "Twin Spot",
        shortDescription = "Spot matching shape cards",
        fullDescription = "Shared shape cards with timestamped tap zones.",
        categories = setOf(Category.SPEED_REACTION, Category.CARDS),
        tags = setOf("shapes", "reaction"),
        players = PlayerRules(2, 12, 2..4, teams = TeamRules(TeamMode.OPTIONAL, teamCount = 2..4)),
        durationMinutes = 3..8,
        difficulty = Difficulty.EASY,
        format = GameFormat.MIXED,
        interactionMode = InteractionMode.SHARED_SCREEN,
        instructions = Instructions(
            "Spot a matching card",
            listOf("Watch shape and name", "Tap on a match", "False taps lose a point"),
            emptyList(),
            "Highest points wins",
        ),
        contentRating = ContentRating.EVERYONE,
        stateVersion = 1,
    )
    override val settings = listOf(
        SettingSpec.IntSetting("matches", "Match opportunities", 4..20, 12),
        SettingSpec.IntSetting("lookBack", "Compare cards back", 1..2, 1),
        SettingSpec.ChoiceSetting("pace", "Pace", Pace.entries.map { SettingSpec.ChoiceSetting.Option(it.name, it.name) }, "STANDARD"),
        SettingSpec.ChoiceSetting("mode", "Input", Mode.entries.map { SettingSpec.ChoiceSetting.Option(it.name, it.name) }, "TAP"),
    )
    private fun config(setup: GameSetup) = Config(
        players = setup.players.map { TwinSpotPlayer(it.id, it.name) },
        teams = setup.teams.map { SpotTeam(it.id, it.name, it.memberIds) },
        matches = requireNotNull(setup.settings["matches"] as? SettingValue.IntValue).value,
        lookBack = requireNotNull(setup.settings["lookBack"] as? SettingValue.IntValue).value,
        pace = Pace.valueOf(requireNotNull(setup.settings["pace"] as? SettingValue.Choice).value),
        mode = Mode.valueOf(requireNotNull(setup.settings["mode"] as? SettingValue.Choice).value),
    )
    override fun validate(setup: GameSetup): List<SetupError> = try {
        config(setup).validate()
        emptyList()
    } catch (_: IllegalArgumentException) {
        listOf(SetupError(SetupError.Section.SETTINGS, "Choose 2–4 zones and 4–20 opportunities."))
    }
    override fun start(setup: GameSetup, seed: Long): GameSession = TwinSpotSession(TwinSpot.start(config(setup), seed.toInt()))

    override fun restore(checkpoint: String): GameSession = TwinSpotSession(TwinSpot.restore(checkpoint))
}

private data class TwinSpotSession(val game: TwinSpot) : GameSession {
    override fun status(): GameStatus = game.view().let { v ->
        if (v.phase == Phase.FINISHED) {
            GameStatus.Completed(GameResult.Ranking(v.ranking))
        } else {
            GameStatus.InProgress
        }
    }

    override fun secretOnScreen() = false
    override fun pause(nowMs: Long) = TwinSpotSession(game.pause(nowMs))
    override fun checkpoint(nowMs: Long) = game.checkpoint(nowMs)

    fun step(): TwinSpotSession {
        val v = game.view()
        return when (v.phase) {
            Phase.READY -> TwinSpotSession(game.show(0))
            Phase.LIVE -> TwinSpotSession(game.advance(v.card, 0))
            Phase.PAUSED -> TwinSpotSession(game.resume(0))
            Phase.FINISHED -> this
        }
    }
}

class TwinSpotPlugTest {
    @Test
    fun teamsMapToStableSideIdsAndLargeGroupsNeedTeams() {
        val roster = players(12)
        val settings = TwinSpotDefinition.settings.defaults() + mapOf("matches" to SettingValue.IntValue(4), "pace" to SettingValue.Choice("HOLD"))
        assertTrue(TwinSpotDefinition.validate(GameSetup(roster, settings = settings)).isNotEmpty())
        val teams = listOf(
            Team("alpha", "Alpha", 0, roster.take(6).map { it.id }),
            Team("beta", "Beta", 1, roster.drop(6).map { it.id }),
        )
        val setup = GameSetup(roster, teams, settings)
        assertTrue(TwinSpotDefinition.validateSetup(setup).isEmpty())
        var session = TwinSpotDefinition.start(setup, 7) as TwinSpotSession
        repeat(40) { if (session.status() == GameStatus.InProgress) session = session.step() }
        val result = assertIs<GameResult.Ranking>(assertIs<GameStatus.Completed>(session.status()).result)
        assertTrue(result.scores.map { it.first }.toSet() == teams.map { it.id }.toSet())
    }

    @Test
    fun aRealPrototypePlaysSavesAndResumesThroughTheShell() = runTest {
        val registry = GameRegistry(listOf(TwinSpotDefinition))
        val sessions = SessionService(
            InMemoryStore(null),
            registry,
            HistoryService(InMemoryStore(Library()), registry) { 0L },
        ) { 0L }
        val setup = GameSetup(players(2), settings = TwinSpotDefinition.settings.defaults() + mapOf("matches" to SettingValue.IntValue(4), "pace" to SettingValue.Choice("HOLD")))
        var active = assertIs<StartResult.Started>(
            sessions.start(TwinSpotDefinition, setup, seed = 7, nowMs = 0),
        ).game

        var session = (active.session as TwinSpotSession).step()
        assertFalse(session.secretOnScreen())
        assertEquals(GameStatus.InProgress, session.status())
        active = active.copy(session = session.pause(nowMs = 0))
        assertFalse(active.session.secretOnScreen())
        sessions.checkpoint(active, nowMs = 0)

        val resumed = assertIs<SessionLoad.Ready>(sessions.load()).game
        assertFalse(resumed.session.secretOnScreen())
        session = TwinSpotSession(TwinSpot.restore(resumed.session.checkpoint(0)).resume(0))

        repeat(200) {
            if (session.status() == GameStatus.InProgress) {
                session = session.step()
            }
        }
        val result = assertIs<GameStatus.Completed>(session.status()).result
        val winners = assertIs<GameResult.Ranking>(result)
        assertEquals(2, winners.scores.size)
        assertTrue(winners.scores.all { it.second == 0 })
        assertEquals(registry.games, listOf(TwinSpotDefinition.metadata))
    }
}

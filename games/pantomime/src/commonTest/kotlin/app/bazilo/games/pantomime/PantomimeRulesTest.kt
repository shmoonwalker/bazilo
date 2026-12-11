package app.bazilo.games.pantomime

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The engine rules of docs/games/pantomime/game-design.md. */
class PantomimeRulesTest {
    private val two = listOf(TeamSpec("a", "Owls", 0), TeamSpec("b", "Pandas", 1))
    private fun start(kind: Kind = Kind.CHOOSE, rounds: Int = 1, teams: List<TeamSpec> = two, seed: Int = 7) = Pantomime.start(Config(teams, kind, rounds), seed)

    /** Pick the card of [level] (or the first), hand over, peek, go. */
    private fun Pantomime.toActing(level: Level? = null): Pantomime {
        var g = this
        val v = g.view()
        if (v.phase == Phase.PICK) g = g.choose(v.turn, (v.offers.firstOrNull { it.level == level } ?: v.offers.first()).id)
        g = g.ready(v.turn)
        return g.go(v.turn)
    }
    private val Pantomime.turn get() = view().turn

    @Test fun contentHasThirtyOriginalCardsPerCategorySpreadOverLevels() {
        Category.entries.forEach { c ->
            val inC = cards.filter { it.category == c }
            assertTrue(inC.size >= 30, "$c has ${inC.size}")
            Level.entries.forEach { l -> assertTrue(inC.count { it.level == l } >= 8, "$c $l") }
        }
        assertEquals(cards.size, cards.map { it.id }.toSet().size, "ids are unique")
        assertEquals(cards.size, cards.map { it.text.lowercase() }.toSet().size, "texts are unique")
        val banned = listOf("drink", "beer", "wine", "vodka", "alcohol", "cocktail", " bar ", "pub ", "juice", "coffee", " tea ", "milk", "bottle", "cheers", "toast", "drunk", " sip", "pour")
        cards.forEach { card -> banned.forEach { assertFalse(it in " ${card.text.lowercase()} ", "${card.text} mentions $it") } }
    }

    @Test fun difficultySetsPointsAndTime() {
        assertEquals(listOf(3, 5, 10), Level.entries.map { it.points })
        assertEquals(listOf(60, 70, 90), Level.entries.map { it.seconds })
        assertEquals(listOf(1, 2, 3), Level.entries.map { it.stars })
    }

    @Test fun theTeamHoldingThePhonePicksFromOneCardPerLevelForTheOtherTeam() {
        val g = start(teams = two + TeamSpec("c", "Llamas", 2))
        val v = g.view()
        assertEquals(Phase.PICK, v.phase)
        assertEquals(0, v.actor)
        assertEquals(2, v.picker, "the last team picks for the first")
        assertEquals(Level.entries.toSet(), v.offers.map { it.level }.toSet())
        assertNull(v.card)
        assertFailsWith<IllegalArgumentException> { g.choose(1, "act-e-999") }
        val chosen = v.offers.first { it.level == Level.HARD }
        val handed = g.choose(1, chosen.id)
        assertEquals(Phase.HANDOFF, handed.view().phase)
        assertNull(handed.view().card, "the gate hides the card")
        assertEquals(90_000, handed.view().remainingMs)
        assertEquals(chosen, handed.ready(1).view().card)
    }

    @Test fun gotItScoresTheCardAndRolesSwap() {
        var g = start(rounds = 2).toActing(Level.MEDIUM)
        g = g.elapse(g.turn, 20_000).got(g.turn)
        val v = g.view()
        assertEquals(Phase.RESULT, v.phase)
        assertEquals(End.GOT, v.last!!.end)
        assertEquals(listOf(5, 0), v.scores)
        assertEquals(listOf(0, 0), v.before)
        g = g.next(g.turn)
        assertEquals(1, g.view().actor)
        assertEquals(0, g.view().picker, "the team that just acted now picks")
    }

    @Test fun timeRunsOutAtTheDeadlineAndScoresNothing() {
        var g = start().toActing(Level.EASY)
        g = g.elapse(g.turn, 59_999)
        assertEquals(1, g.view().remainingMs)
        g = g.elapse(g.turn, 1)
        assertEquals(End.TIME, g.view().last!!.end)
        assertEquals(0, g.view().scores[0])
        assertFailsWith<IllegalArgumentException> { g.got(1) }
    }

    @Test fun helpersCostAPointButTheFirstNewWordIsFree() {
        var g = start().toActing(Level.HARD)
        val first = g.view().card!!
        g = g.change(g.turn)
        assertNotEquals(first, g.view().card)
        assertEquals(Level.HARD, g.view().card!!.level, "a new word keeps the level")
        assertEquals(0, g.view().penalty)
        g = g.change(g.turn).topic(g.turn).extraTime(g.turn)
        assertEquals(3, g.view().penalty)
        assertTrue(g.view().topicShown)
        assertFailsWith<IllegalArgumentException> { g.topic(g.turn) }
        assertEquals(120_000, g.view().remainingMs)
        assertEquals(120_000, g.view().totalMs)
        g = g.extraTime(g.turn).extraTime(g.turn)
        assertFalse(g.view().canAddTime)
        assertFailsWith<IllegalArgumentException> { g.extraTime(g.turn) }
        g = g.got(g.turn)
        assertEquals(10 - 5, g.view().scores[0])
    }

    @Test fun helpersCountEvenWhenTheTurnFails() {
        var g = start().toActing()
        g = g.topic(g.turn).foul(g.turn)
        assertEquals(-1, g.view().scores[0])
    }

    @Test fun aFoulEndsTheTurnAndTheOpenCardScoresNothing() {
        var g = start().toActing(Level.HARD)
        val open = g.view().card!!
        g = g.foul(g.turn)
        val last = g.view().last!!
        assertEquals(End.FOUL, last.end)
        assertEquals(open.id, last.open)
        assertEquals(0, g.view().scores[0])
    }

    @Test fun speedScoresEveryGuessedWordAndAFoulKeepsThem() {
        var g = start(Kind.SPEED).toActing()
        assertEquals(120_000, g.view().totalMs)
        assertFailsWith<IllegalArgumentException> { g.change(g.turn) }
        assertFailsWith<IllegalArgumentException> { g.topic(g.turn) }
        assertFailsWith<IllegalArgumentException> { g.extraTime(g.turn) }
        var points = 0
        repeat(3) {
            points += g.view().card!!.level.points
            g = g.got(g.turn)
        }
        g = g.miss(g.turn)
        assertEquals(3, g.view().guessed.size)
        assertEquals(1, g.view().missed)
        assertEquals(Phase.ACTING, g.view().phase)
        g = g.foul(g.turn)
        assertEquals(points, g.view().scores[0])
        assertEquals(3, g.view().last!!.guessed.size)
    }

    @Test fun classicCannotSkipWithoutAGuess() {
        val g = start().toActing()
        assertFailsWith<IllegalArgumentException> { g.miss(g.turn) }
    }

    @Test fun randomModeDealsAtTheGate() {
        val g = start(Kind.RANDOM)
        assertEquals(Phase.HANDOFF, g.view().phase)
        val card = g.ready(1).view().card!!
        assertEquals(card.level.seconds * 1000, g.view().remainingMs)
    }

    @Test fun theGameEndsAfterTheSetRoundsWithTheTopTeamsWinning() {
        var g = start(rounds = 2)
        repeat(4) { n ->
            g = g.toActing(Level.EASY)
            g = if (n % 2 == 0) g.got(g.turn) else g.foul(g.turn)
            g = g.next(g.turn)
        }
        val v = g.view()
        assertEquals(Phase.FINISHED, v.phase)
        assertEquals(listOf(6, 0), v.scores)
        assertEquals(listOf(0), v.winners)
    }

    @Test fun tenTeamsEachPlayOncePerRoundAndAllAppearInFinalScores() {
        val teams = List(10) { i -> TeamSpec("team-$i", "Team ${i + 1}", i) }
        var game = start(rounds = 2, teams = teams)
        repeat(20) { i ->
            assertEquals(i % 10, game.view().actor)
            assertEquals(i / 10 + 1, game.view().round)
            game = game.toActing(Level.EASY).let { it.got(it.turn) }
            game = game.next(game.turn)
        }
        assertEquals(Phase.FINISHED, game.view().phase)
        assertEquals(List(10) { 6 }, game.view().scores)
        val restored = Pantomime.restore(game.checkpoint())
        assertEquals(game.view(), restored.view())
        assertEquals(List(10) { 2 }, shufflePantomimePlayers(List(20) { "Player ${it + 1}" }, 10, kotlin.random.Random(1)).map { it.size })
    }

    @Test fun theSameSeedDealsTheSameCardsAndNoCardRepeatsSoon() {
        assertEquals(start(seed = 3).view().offers, start(seed = 3).view().offers)
        assertNotEquals(start(seed = 3).view().offers, start(seed = 4).view().offers)
        var g = start(Kind.SPEED).toActing()
        val seen = mutableListOf<String>()
        repeat(40) {
            seen += g.view().card!!.id
            g = g.got(g.turn)
        }
        assertEquals(seen.size, seen.toSet().size)
    }

    @Test fun staleOrIllegalMovesAreRejected() {
        val g = start()
        assertFailsWith<IllegalArgumentException> { g.ready(1) }
        assertFailsWith<IllegalArgumentException> { g.choose(2, g.view().offers.first().id) }
        assertFailsWith<IllegalArgumentException> { Pantomime.start(Config(two.take(1)), 1) }
        assertFailsWith<IllegalArgumentException> { Pantomime.start(Config(two, rounds = 13), 1) }
        assertFailsWith<IllegalArgumentException> { Pantomime.start(Config(listOf(TeamSpec("a", "Owls", 0), TeamSpec("b", "owls", 1))), 1) }
    }

    @Test fun pauseCoversTheCardAndKeepsTheTurn() {
        var g = start().toActing(Level.MEDIUM)
        g = g.elapse(g.turn, 30_000).change(g.turn).change(g.turn)
        val card = g.view().card!!
        val paused = g.pause()
        assertEquals(Phase.HANDOFF, paused.view().phase)
        assertNull(paused.view().card)
        val back = Pantomime.restore(paused.checkpoint())
        assertTrue(back.view().paused)
        val resumed = back.resume().ready(1)
        assertEquals(card, resumed.view().card)
        assertEquals(40_000, resumed.view().remainingMs)
        assertEquals(1, resumed.view().penalty)
    }

    @Test fun pickingSurvivesRestoreFaceDown() {
        val g = start()
        val back = Pantomime.restore(g.checkpoint())
        assertTrue(back.view().offers.isEmpty(), "paused: nothing shown")
        assertEquals(g.view().offers, back.resume().view().offers)
    }

    @Test fun restoreRejectsOldAndBrokenSaves() {
        val v1 = """{"game":"pantomime","version":1,"config":{"players":[{"id":"a","name":"A"},{"id":"b","name":"B"}],""" +
            """"mode":"INDIVIDUAL","teams":[],"cycles":1,"seconds":60},"seed":1,"phase":"HANDOFF","remainingMs":60000,"outcomes":[]}"""
        assertFailsWith<IllegalArgumentException> { Pantomime.restore(v1) }
        val good = start().checkpoint()
        assertFailsWith<IllegalArgumentException> { Pantomime.restore(good.replace("\"phase\":\"PICK\"", "\"phase\":\"ACTING\"")) }
        assertFailsWith<IllegalArgumentException> { Pantomime.restore(good.replace("\"turn\":0", "\"turn\":5")) }
        assertFailsWith<IllegalArgumentException> { Pantomime.restore("{") }
        assertFailsWith<IllegalArgumentException> { Pantomime.restore("x".repeat(70_000)) }
    }

    @Test fun finishedGamesRestoreToTheEnd() {
        var g = start().toActing()
        g = g.got(g.turn).next(g.turn).toActing()
        g = g.got(g.turn).next(g.turn)
        val back = Pantomime.restore(g.checkpoint())
        assertEquals(Phase.FINISHED, back.view().phase)
        assertFalse(back.view().paused)
        assertEquals(g.view().scores, back.view().scores)
    }
}

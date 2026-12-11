package app.bazilo.games.pantomime

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PantomimeRulesTest {
    private val two = teams(2)
    private fun teams(count: Int) = List(count) { i -> TeamSpec("team-$i", "Team ${i + 1}", i) }
    private val Pantomime.turn get() = view().turn
    private fun classic(rounds: Int = 1, teams: List<TeamSpec> = two, seed: Int = 17) = Pantomime.start(Config(teams, rounds = rounds), seed)
    private fun speed(category: WordCategory? = null) =
        Pantomime.start(Config(two, Kind.SPEED, speedMinutes = 1), 17).pickCategory(1, category).ready(1).go(1)

    private fun Pantomime.act(level: WordLevel = WordLevel.EASY, category: WordCategory = WordCategory.ANIMALS) =
        pickCategory(turn, category).pickLevel(turn, level).ready(turn).go(turn)

    @Test
    fun classicHasFourTimersAndRoundsUpTheTimeBonus() {
        assertEquals(listOf(60, 70, 80, 90), WordLevel.entries.map { it.seconds })
        assertEquals(listOf(3, 5, 8, 12), WordLevel.entries.map { it.points })
        for (level in WordLevel.entries) {
            val g = classic().act(level)
            assertEquals(level.seconds * 1000, g.view().totalMs)
            val result = g.elapse(1, level.seconds * 1000L - 1).got(1).view().last!!
            assertEquals(1, result.bonus)
            assertEquals(level.points + 1, result.points)
        }
        val fast = classic().act(WordLevel.HARD).elapse(1, 30_000).got(1).view().last!!
        assertEquals(8, fast.base)
        assertEquals(5, fast.bonus)
        assertEquals(13, fast.points)
    }

    @Test
    fun classicChangeCostsTwoAndIsAvailableOnlyOnce() {
        val acting = classic().act()
        val changed = acting.change(1)
        assertNotEquals(acting.view().card, changed.view().card)
        assertEquals(acting.view().remainingMs, changed.view().remainingMs)
        assertFalse(changed.view().canChange)
        assertFailsWith<IllegalArgumentException> { changed.change(1) }
        assertEquals(4, changed.got(1).view().last!!.points)
    }

    @Test
    fun classicFoulEndsTheTurnAndTimeoutRevealsTheWord() {
        val game = classic().act()
        val foul = game.foul(1).view().last!!
        assertEquals(End.FOUL, foul.end)
        assertEquals(-1, foul.points)
        val time = game.elapse(1, 60_000).view().last!!
        assertEquals(End.TIME, time.end)
        assertEquals(0, time.points)
        assertEquals(game.view().card!!.id, time.open)
    }

    @Test
    fun speedRampsAndShowsEasyAfterThreeHardOrExpertPrompts() {
        var g = speed()
        assertEquals(WordLevel.EASY, g.view().card!!.level)
        g = g.elapse(1, 20_000).miss(1)
        assertEquals(WordLevel.MEDIUM, g.view().card!!.level)
        g = g.elapse(1, 20_000)
        val hardLevels = List(3) {
            g = g.miss(1)
            g.view().card!!.level
        }
        assertEquals(setOf(WordLevel.HARD, WordLevel.EXPERT), hardLevels.toSet())
        g = g.miss(1)
        assertEquals(WordLevel.EASY, g.view().card!!.level)
        assertTrue(g.miss(1).view().card!!.level >= WordLevel.HARD)
    }

    @Test
    fun speedFoulCostsOneAndKeepsPlayingWithNoTimeBonus() {
        val first = speed()
        val initial = first.view().card!!.id
        val live = first.foul(1).got(1).miss(1)
        assertEquals(Phase.ACTING, live.view().phase)
        assertEquals(1, live.view().fouls)
        assertNotEquals(initial, live.view().card!!.id)
        val result = live.elapse(1, 60_000).view().last!!
        assertEquals(0, result.bonus)
        assertEquals(2, result.points)
    }

    @Test
    fun classicDrawFallsBackToNextLevelInTheSameCategory() {
        var g = classic(rounds = 12, teams = teams(3))
        repeat(30) {
            g = g.act()
            assertEquals(WordLevel.EASY, g.view().card!!.level)
            g = g.foul(g.turn).next(g.turn)
        }
        val fallback = g.act().view().card!!
        assertEquals(WordCategory.ANIMALS, fallback.category)
        assertEquals(WordLevel.MEDIUM, fallback.level)
    }

    @Test
    fun speedDrawFallsBackToNearestLevelThenMixWithoutRepeating() {
        var g = speed(WordCategory.ANIMALS)
        val seen = mutableSetOf<String>()
        repeat(120) {
            val card = g.view().card!!
            assertTrue(seen.add(card.id))
            assertEquals(WordCategory.ANIMALS, card.category)
            if (it == 30) assertEquals(WordLevel.MEDIUM, card.level)
            g = g.miss(1)
        }
        val mix = g.view().card!!
        assertNotEquals(WordCategory.ANIMALS, mix.category)
        assertTrue(seen.add(mix.id))
    }

    @Test
    fun speedReusesLeastRecentlyShownOnlyAfterTheWholeBank() {
        var g = speed()
        val first = g.view().card
        val seen = mutableSetOf<String>()
        repeat(wordBank.size) {
            assertTrue(seen.add(g.view().card!!.id))
            g = g.miss(1)
        }
        assertEquals(first, g.view().card)
        assertEquals(Phase.ACTING, g.view().phase)
    }

    @Test
    fun tenTeamsEachPlayOncePerRoundAndAllAppearInFinalScores() {
        var g = classic(rounds = 2, teams = teams(10))
        repeat(20) { i ->
            assertEquals(i % 10, g.view().actor)
            assertEquals(i / 10 + 1, g.view().round)
            g = g.act().got(g.turn).next(g.turn)
        }
        assertEquals(Phase.FINISHED, g.view().phase)
        assertEquals(List(10) { 12 }, g.view().scores)
        assertEquals(g.view(), Pantomime.restore(g.checkpoint()).view())
        assertEquals(List(10) { 2 }, shufflePantomimePlayers(List(20) { "Player ${it + 1}" }, 10, Random(1)).map { it.size })
    }

    @Test
    fun sameSeedProducesSameDrawsAndDifferentSeedsChangeThem() {
        assertEquals(classic(seed = 41).act().view().card, classic(seed = 41).act().view().card)
        val words = (0..5).map { classic(seed = it).act().view().card }
        assertTrue(words.distinct().size > 1)
    }

    @Test
    fun saveAndPauseCoverTheWordAndPreserveTimeAndTheNextDraw() {
        val g = speed().elapse(1, 2_500).got(1)
        val paused = g.pause()
        assertNull(paused.view().card)
        val restored = Pantomime.restore(g.checkpoint())
        assertEquals(paused.view(), restored.view())
        val revealed = restored.resume().ready(1)
        assertEquals(g.view(), revealed.view())
        assertEquals(g.miss(1).view(), revealed.miss(1).view())
    }

    @Test
    fun illegalMovesAndObsoleteOrInvalidSavesAreRejected() {
        val g = classic()
        assertFailsWith<IllegalArgumentException> { g.pickCategory(1, null) }
        assertFailsWith<IllegalArgumentException> { g.pickCategory(2, WordCategory.ANIMALS) }
        assertFailsWith<IllegalArgumentException> { g.got(1) }
        assertFailsWith<IllegalArgumentException> { g.act().miss(1) }
        assertFailsWith<IllegalArgumentException> { speed().change(1) }
        assertFailsWith<IllegalArgumentException> { g.act().elapse(1, -1) }
        assertFailsWith<IllegalArgumentException> { Pantomime.restore(g.checkpoint().replace("\"version\":3", "\"version\":2")) }
        assertFailsWith<IllegalArgumentException> { Pantomime.restore(g.checkpoint().replace("\"state\":{}", "\"state\":{\"turn\":99}")) }
        assertNotNull(g.act().view().card)
    }
}

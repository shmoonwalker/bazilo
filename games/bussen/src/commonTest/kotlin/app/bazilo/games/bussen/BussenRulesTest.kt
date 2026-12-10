package app.bazilo.games.bussen

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private fun players(n: Int) = List(n) { Player("p$it", "Seat $it", it) }
private val pair = listOf(Player("a", "Ada"), Player("b", "Bea"))
private fun c(rank: Int, suit: Suit) = Card(suit, rank)

/** Test target for a PICK: a seat that varies with the revision, the picker included. */
internal fun Bussen.target(): String = roster[view().revision % roster.size].id
private fun Bussen.go(move: Move): Bussen = act(view().revision, move, if (move == Move.PICK) target() else null)

/** A sensible table: varied deal and Play/Keep choices, then the better odds on the bus so every game ends. */
internal fun smartMove(v: View): Move {
    if (v.stage != Stage.BUS || v.choices == listOf(Move.NEXT)) return v.choices[v.revision % v.choices.size]
    val seen = v.bus.filterNotNull()
    val refs = if (v.question == 0) listOf(seen.lastOrNull() ?: v.busStart!!) else seen.takeLast(v.question - 1)
    return when (v.question) {
        1 -> Move.RED
        3 -> if (refs.maxOf { it.rank } - refs.minOf { it.rank } > 6) Move.INSIDE else Move.OUTSIDE
        4 -> Move.HEARTS
        else -> if (refs.last().rank <= 8) Move.HIGHER else Move.LOWER
    }
}

/** Plays to the end, checking every rule on the way. Returns every state. */
internal fun playOut(start: Bussen, pick: (View) -> Move = ::smartMove): List<Bussen> {
    val states = mutableListOf(start)
    var s = start
    repeat(100_000) {
        val v = s.view()
        if (v.stage == Stage.RESULTS) return states
        val move = pick(v)
        val next = s.go(move)
        checkStep(s, move, next)
        s = next
        states += s
    }
    error("Game did not finish")
}

/** Independent checks of one transition against the rules. */
private fun checkStep(before: Bussen, move: Move, after: Bussen) {
    val v = before.view()
    val w = after.view()
    val total = 52 * v.decks
    assertEquals(total, w.hands.sumOf { it.size } + w.pyramid.count { it != null } + w.deckLeft + matchedSoFar(after))
    when {
        v.stage == Stage.DEAL -> {
            val g = w.lastGuess!!
            val seat = before.roster.indexOfFirst { it.id == v.turn }
            assertEquals(v.turn, g.player)
            assertEquals(v.question, g.question)
            assertEquals(judge(g.move, g.card, v.hands[seat].take(v.question - 1)), g.correct)
            assertEquals(v.hands[seat] + g.card, w.hands[seat])
        }

        move == Move.FLIP -> {
            val f = w.lastFlip!!
            assertEquals(v.nextSlot, f.slot)
            assertEquals(before.rules.value(f.slot), f.value)
            assertEquals(v.hands, w.hands, "a flip takes nothing by itself")
            assertTrue(f.matches.isEmpty())
            val holders = before.roster.filterIndexed { i, _ -> v.hands[i].any { it.rank == f.card.rank } }.map { it.id }
            assertEquals(holders.firstOrNull(), w.turn, "holders choose in seat order")
            assertEquals(holders.drop(1), w.waiting)
            if (holders.isNotEmpty()) assertEquals(listOf(Move.PLAY, Move.KEEP), w.choices)
        }

        move == Move.PLAY -> {
            val seat = before.roster.indexOfFirst { it.id == v.turn }
            val rank = v.lastFlip!!.card.rank
            assertEquals(v.hands[seat].filter { it.rank == rank }, w.playing, "play puts every card of that rank down")
            assertEquals(v.hands[seat].filter { it.rank != rank }, w.hands[seat])
            assertEquals(v.turn, w.turn)
            assertEquals(listOf(Move.PICK), w.choices)
        }

        move == Move.KEEP -> {
            assertEquals(v.hands, w.hands, "kept cards stay in the hand")
            assertEquals(v.waiting.firstOrNull(), w.turn)
            assertEquals(v.lastFlip, w.lastFlip)
        }

        move == Move.PICK -> {
            val f = v.lastFlip!!
            val target = before.target()
            assertEquals(f.matches + Match(v.turn!!, v.playing, target, f.value * v.playing.size), w.lastFlip!!.matches)
            assertEquals(v.hands, w.hands)
            assertTrue(w.playing.isEmpty())
            assertEquals(v.waiting.firstOrNull(), w.turn)
        }

        v.stage == Stage.PYRAMID -> {
            val most = v.hands.maxOf { it.size }
            val riders = before.roster.filterIndexed { i, _ -> most > 0 && v.hands[i].size == most }.map { it.id }
            assertEquals(riders, w.riders, "most cards ride, ties in seat order")
            assertEquals(if (riders.isEmpty()) Stage.RESULTS else Stage.BUS, w.stage)
            if (riders.isNotEmpty()) assertEquals(riders.first(), w.turn)
        }

        v.stage == Stage.BUS && v.crashed -> {
            assertEquals(v.attempt + 1, w.attempt)
            assertTrue(w.bus.all { it == null })
            assertEquals(v.turn, w.turn)
        }

        v.stage == Stage.BUS && v.arrived -> assertEquals(v.rides.size, w.rides.size)

        v.stage == Stage.BUS -> {
            val g = w.lastGuess!!
            val seen = v.bus.filterNotNull()
            val refs = if (before.rules.busMode == BusMode.CLASSIC) listOf(seen.lastOrNull() ?: v.busStart!!) else seen.takeLast(seen.size % 4)
            assertEquals(judge(g.move, g.card, refs), g.correct)
            if (before.rules.busMode == BusMode.HARD) assertEquals(seen.size % 4 + 1, g.question)
            assertEquals(!g.correct, w.crashed)
            assertEquals(g.correct && seen.size + 1 == before.rules.busLength, w.arrived)
            if (w.arrived) assertEquals(Ride(v.turn!!, v.attempt), w.rides.last())
        }
    }
}

private fun matchedSoFar(s: Bussen): Int {
    // Matched cards left the table; count them from the hands' shortfall after the deal.
    val v = s.view()
    return if (v.stage == Stage.DEAL) 0 else 4 * s.roster.size - v.hands.sumOf { it.size }
}

class BussenRulesTest {
    /** docs/games/bussen/game-design.md, "Complete example". */
    @Test
    fun documentedExample() {
        val states = playOut(Bussen.start(pair, Rules(3, Order.EASY, 3, BusMode.CLASSIC), seed = 1))
        val views = states.map { it.view() }
        val deal = views.mapNotNull { it.lastGuess }.distinct().take(8)
        assertEquals(
            listOf(
                c(9, Suit.DIAMONDS),
                c(13, Suit.SPADES),
                c(2, Suit.SPADES),
                c(7, Suit.DIAMONDS),
                c(4, Suit.SPADES),
                c(5, Suit.CLUBS),
                c(9, Suit.SPADES),
                c(10, Suit.HEARTS),
            ),
            deal.map { it.card },
        )
        assertEquals(listOf(true, true, false, true, true, true, false, false), deal.map { it.correct })
        // The last state of each flip, once every holder has chosen.
        val flips = views.mapNotNull { it.lastFlip }.groupBy { it.slot }.map { it.value.last() }
        assertEquals(listOf(7, 8, 9, 5, 6, 12), flips.map { it.card.rank })
        assertEquals(listOf(3, 2, 2, 1, 1, 1), flips.map { it.value })
        assertEquals(emptyList(), flips[0].matches, "Bea keeps her seven")
        assertEquals(listOf(Match("a", listOf(c(9, Suit.DIAMONDS), c(9, Suit.SPADES)), "b", 4)), flips[2].matches)
        assertEquals(emptyList(), flips[3].matches, "Bea keeps her five")
        val end = views.last()
        assertEquals(listOf(c(13, Suit.SPADES), c(7, Suit.DIAMONDS), c(5, Suit.CLUBS), c(10, Suit.HEARTS)), end.hands[1])
        assertEquals(listOf("b"), end.riders)
        assertEquals(listOf(Ride("b", 1)), end.rides)
    }

    @Test
    fun deckScaling() {
        val r = Rules()
        assertEquals(10, r.pyramidCards)
        assertEquals(listOf(1, 1, 1, 2, 3), listOf(2, 8, 9, 13, 30).map { decksFor(it, r) })
        assertEquals(1, decksFor(10, r)) // 50 cards
        assertEquals(2, decksFor(11, r)) // 54 cards
        assertEquals(2, decksFor(10, Rules(pyramidRows = 5))) // 55 cards
        assertEquals(1, decksFor(11, Rules(pyramidRows = 3))) // 50 cards
        for (n in listOf(2, 8, 9, 13, 30)) {
            val v = Bussen.start(players(n), seed = n).view()
            assertEquals(decksFor(n, r), v.decks)
            assertEquals(52 * v.decks, v.deckLeft)
        }
    }

    @Test
    fun everyTableSizePlaysToTheEnd() {
        for (n in listOf(2, 8, 9, 13, 30)) {
            for (rules in listOf(Rules(), Rules(5, Order.HARD, 5, BusMode.HARD), Rules(3, Order.EASY, 3, BusMode.CLASSIC))) {
                val states = playOut(Bussen.start(players(n), rules, seed = n * 31))
                val end = states.last().view()
                assertEquals(Stage.RESULTS, end.stage)
                assertEquals(end.riders, end.rides.map { it.player })
                assertTrue(end.rides.all { it.tries >= 1 })
                assertTrue(end.choices.isEmpty())
                assertTrue(end.pyramid.all { it != null })
            }
        }
    }

    @Test
    fun theDealAsksFourRoundsInSeatOrder() {
        var s = Bussen.start(players(3), seed = 5)
        for (round in 1..4) {
            for (seat in 0..2) {
                val v = s.view()
                assertEquals(Stage.DEAL, v.stage)
                assertEquals("p$seat", v.turn)
                assertEquals(round, v.question)
                assertEquals(choicesFor(round), v.choices)
                s = s.go(v.choices.first())
            }
        }
        val v = s.view()
        assertEquals(Stage.PYRAMID, v.stage)
        assertTrue(v.hands.all { it.size == 4 })
        assertEquals(listOf(Move.FLIP), v.choices)
    }

    @Test
    fun rainbowIsASuitGuess() {
        assertEquals(listOf(Move.HEARTS, Move.DIAMONDS, Move.CLUBS, Move.SPADES), choicesFor(4))
        val hand = listOf(c(2, Suit.HEARTS), c(3, Suit.HEARTS), c(4, Suit.HEARTS))
        for (suit in Suit.entries) {
            for (guess in Suit.entries) {
                // The hand does not matter: right exactly when the suit is the one named.
                assertEquals(suit == guess, judge(guess.guess, c(9, suit), hand))
                assertEquals(suit == guess, judge(guess.guess, c(9, suit), emptyList()))
            }
        }
    }

    /** Until every holder has chosen Play or Keep (and a player has picked), the next card cannot turn. */
    @Test
    fun matchesAreAChoiceResolvedInSeatOrder() {
        var checked = 0
        for (seed in 1..50) {
            var s = Bussen.start(players(4), seed = seed)
            while (s.view().stage == Stage.DEAL) s = s.go(s.view().choices.first())
            while (s.view().stage == Stage.PYRAMID && s.view().choices != listOf(Move.NEXT)) {
                val v = s.view()
                if (v.choices == listOf(Move.FLIP)) {
                    s = s.go(Move.FLIP)
                    continue
                }
                assertFailsWith<IllegalArgumentException> { s.go(Move.FLIP) }
                if (v.choices == listOf(Move.PICK)) {
                    assertFailsWith<IllegalArgumentException> { s.act(v.revision, Move.PICK) }
                    assertFailsWith<IllegalArgumentException> { s.act(v.revision, Move.PICK, "nobody") }
                    // Any seat may be the target, the player who played included.
                    val self = s.act(v.revision, Move.PICK, v.turn).view().lastFlip!!.matches.last()
                    assertEquals(Match(v.turn!!, v.playing, v.turn, v.lastFlip!!.value * v.playing.size), self)
                    s = s.act(v.revision, Move.PICK, v.turn)
                    checked++
                } else {
                    assertFailsWith<IllegalArgumentException> { s.act(v.revision, Move.PLAY, v.turn) }
                    s = s.go(if (v.revision % 2 == 0) Move.PLAY else Move.KEEP)
                }
            }
            if (checked > 5) return
        }
        error("no plays found")
    }

    @Test
    fun keptCardsStayAndCountForTheBus() {
        var s = Bussen.start(players(3), seed = 8)
        var kept = 0
        while (s.view().stage != Stage.BUS && s.view().stage != Stage.RESULTS) {
            val v = s.view()
            if (Move.KEEP in v.choices) kept++
            s = s.go(if (Move.KEEP in v.choices) Move.KEEP else v.choices.first())
        }
        assertTrue(kept > 0)
        val v = s.view()
        assertTrue(v.pyramid.all { it != null })
        assertTrue(v.hands.all { it.size == 4 }, "nothing was played")
        assertEquals(listOf("p0", "p1", "p2"), v.riders)
    }

    @Test
    fun colourAndEqualRanks() {
        assertTrue(judge(Move.RED, c(2, Suit.HEARTS), emptyList()) && judge(Move.RED, c(2, Suit.DIAMONDS), emptyList()))
        assertTrue(judge(Move.BLACK, c(2, Suit.CLUBS), emptyList()) && judge(Move.BLACK, c(2, Suit.SPADES), emptyList()))
        assertFalse(judge(Move.RED, c(2, Suit.SPADES), emptyList()))
        val seven = listOf(c(7, Suit.CLUBS))
        assertTrue(judge(Move.HIGHER, c(8, Suit.CLUBS), seven))
        assertTrue(judge(Move.LOWER, c(6, Suit.CLUBS), seven))
        assertFalse(judge(Move.HIGHER, c(7, Suit.HEARTS), seven), "equal is not higher")
        assertFalse(judge(Move.LOWER, c(7, Suit.HEARTS), seven), "equal is not lower")
        assertTrue(judge(Move.HIGHER, c(14, Suit.HEARTS), listOf(c(13, Suit.CLUBS))), "ace is high")
        val bounds = listOf(c(4, Suit.CLUBS), c(10, Suit.HEARTS))
        assertTrue(judge(Move.INSIDE, c(5, Suit.CLUBS), bounds))
        assertTrue(judge(Move.OUTSIDE, c(11, Suit.CLUBS), bounds))
        assertTrue(judge(Move.OUTSIDE, c(3, Suit.CLUBS), bounds))
        for (edge in listOf(4, 10)) {
            assertFalse(judge(Move.INSIDE, c(edge, Suit.SPADES), bounds), "equal to a bound is not inside")
            assertFalse(judge(Move.OUTSIDE, c(edge, Suit.SPADES), bounds), "equal to a bound is not outside")
        }
        val same = listOf(c(9, Suit.CLUBS), c(9, Suit.HEARTS))
        assertTrue((2..14).none { judge(Move.INSIDE, c(it, Suit.SPADES), same) })
        assertEquals((2..14).filter { it != 9 }, (2..14).filter { judge(Move.OUTSIDE, c(it, Suit.SPADES), same) })
    }

    @Test
    fun rowValuesCountFromTheBottom() {
        val r = Rules(pyramidRows = 4)
        assertEquals(listOf(4, 3, 3, 2, 2, 2, 1, 1, 1, 1), List(10) { r.value(it) })
        assertEquals(listOf(3, 2, 2, 1, 1, 1), List(6) { Rules(pyramidRows = 3).value(it) })
        assertEquals(listOf(5, 1), listOf(0, 14).map { Rules(pyramidRows = 5).value(it) })
    }

    @Test
    fun easyTurnsTheTopFirstAndHardTheBottom() {
        assertEquals((0..9).toList(), Rules(order = Order.EASY).flipOrder())
        assertEquals(listOf(6, 7, 8, 9, 3, 4, 5, 1, 2, 0), Rules(order = Order.HARD).flipOrder())
        assertEquals(listOf(3, 4, 5, 1, 2, 0), Rules(3, Order.HARD).flipOrder())
        for (order in Order.entries) {
            var s = Bussen.start(pair, Rules(order = order), seed = 3)
            while (s.view().stage == Stage.DEAL) s = s.go(s.view().choices.first())
            val seen = mutableListOf<Int>()
            repeat(10) {
                assertEquals(s.rules.flipOrder()[it], s.view().nextSlot)
                s = s.go(Move.FLIP)
                while (s.view().turn != null) s = s.go(s.view().choices.first())
                seen += s.view().lastFlip!!.slot
                assertEquals(seen.size, s.view().pyramid.count { c -> c != null })
            }
            assertEquals(Rules(order = order).flipOrder(), seen)
            assertNull(s.view().nextSlot)
            assertEquals(listOf(Move.NEXT), s.view().choices)
        }
    }

    @Test
    fun aMatchTakesEveryEqualRankAcrossDecks() {
        // 13 players use two decks; find a flip that takes two identical cards from one hand.
        var found = false
        for (seed in 1..200) {
            for (s in playOut(Bussen.start(players(13), seed = seed))) {
                val f = s.view().lastFlip ?: continue
                if (f.matches.any { m -> m.cards.groupBy { it }.any { it.value.size > 1 } }) found = true
            }
            if (found) break
        }
        assertTrue(found, "duplicate cards from two decks matched together")
    }

    @Test
    fun busRidersMostCardsTiesAndEmptyHands() {
        var tie = false
        var nobody = false
        for (seed in 1..300) {
            // Always Play, so a table can run out of cards.
            val end = playOut(Bussen.start(pair, Rules(pyramidRows = 5), seed = seed)) { if (Move.PLAY in it.choices) Move.PLAY else smartMove(it) }.last().view()
            if (end.riders.size > 1) tie = true
            if (end.riders.isEmpty()) {
                nobody = true
                assertTrue(end.hands.all { it.isEmpty() })
                assertTrue(end.rides.isEmpty())
            }
            if (tie && nobody) break
        }
        assertTrue(tie, "tied riders ride one after another")
        assertTrue(nobody, "all hands empty: no bus")
    }

    @Test
    fun classicBusStartsOverAndCountsTries() {
        val rules = Rules(3, Order.EASY, 5, BusMode.CLASSIC)
        var s = Bussen.start(pair, rules, seed = 11)
        while (s.view().stage != Stage.BUS) s = s.go(smartMove(s.view()))
        val v = s.view()
        assertEquals(1, v.attempt)
        assertEquals(List(5) { null }, v.bus)
        assertEquals(listOf(Move.HIGHER, Move.LOWER), v.choices)
        assertEquals(0, v.question)
        // A guaranteed miss: guess higher than an ace, or lower than a two, else take the worse odds until a miss.
        var crashed = s
        while (!crashed.view().crashed) {
            val w = crashed.view()
            val ref = w.bus.filterNotNull().lastOrNull() ?: w.busStart!!
            crashed = crashed.go(if (ref.rank <= 8) Move.LOWER else Move.HIGHER)
            if (crashed.view().arrived) error("seed 11 should miss")
        }
        assertEquals(listOf(Move.NEXT), crashed.view().choices)
        assertFalse(crashed.view().lastGuess!!.correct)
        val again = crashed.go(Move.NEXT).view()
        assertEquals(2, again.attempt)
        assertEquals(List(5) { null }, again.bus)
        assertNull(again.lastGuess)
        val end = playOut(crashed).last().view()
        assertTrue(end.rides.first().tries >= 2)
    }

    @Test
    fun hardBusAsksTheFourQuestionsInTurn() {
        val rules = Rules(3, Order.HARD, 5, BusMode.HARD)
        var asked = mutableListOf<Int>()
        var crashes = 0
        var s = Bussen.start(pair, rules, seed = 4)
        while (s.view().stage != Stage.RESULTS) {
            val v = s.view()
            if (v.stage == Stage.BUS && !v.crashed && !v.arrived) {
                assertNull(v.busStart, "no start card in Hard")
                asked += v.question
                assertEquals(choicesFor(v.question), v.choices)
            }
            if (v.crashed) {
                crashes++
                asked = mutableListOf()
            }
            if (v.arrived) {
                assertEquals(listOf(1, 2, 3, 4, 1), asked)
                asked = mutableListOf()
            }
            s = s.go(smartMove(v))
        }
        assertTrue(crashes > 0)
        assertTrue(s.view().rides.sumOf { it.tries } > s.view().rides.size)
    }

    @Test
    fun checkpointsRoundTripAtEveryStep() {
        for (rules in listOf(Rules(), Rules(3, Order.HARD, 3, BusMode.HARD))) {
            for (s in playOut(Bussen.start(players(3), rules, seed = -9))) {
                val restored = Bussen.restore(s.checkpoint())
                assertEquals(s.view(), restored.view())
                assertEquals(s.checkpoint(), restored.checkpoint())
                assertEquals(s.roster, restored.roster)
                assertEquals(s.rules, restored.rules)
                if (s.view().stage != Stage.RESULTS) {
                    val m = smartMove(s.view())
                    assertEquals(s.go(m).view(), restored.go(m).view())
                }
            }
        }
    }

    @Test
    fun oldAndCorruptCheckpointsFail() {
        val v1 = """{"version":1,"game":"bussen","players":[{"id":"a","name":"Ada","color":""},{"id":"b","name":"Bea","color":""}],""" +
            """"rules":{"pyramidRows":3,"stops":3,"fourth":"FAMILIAR_SUIT"},"seed":1,"events":[{"actor":"a","move":"OPEN"}]}"""
        assertFailsWith<IllegalArgumentException> { Bussen.restore(v1) }
        val base = Bussen.start(pair, Rules(3, Order.HARD, 5, BusMode.HARD), seed = 21).go(Move.RED).checkpoint()
        fun corrupt(old: String, new: String) {
            assertTrue(old in base, old)
            assertFailsWith<IllegalArgumentException> { Bussen.restore(base.replace(old, new)) }
        }
        corrupt("\"version\":3", "\"version\":2")
        corrupt("\"bussen\"", "\"pantomime\"")
        corrupt("\"moves\":\"a\"", "\"moves\":\"z\"")
        corrupt("\"moves\":\"a\"", "\"moves\":\"k\"") // FLIP during the deal
        corrupt("\"moves\":\"a\"", "\"moves\":\"o\"") // PICK is never a letter
        corrupt("\"moves\":\"a\"", "\"moves\":\"\u0100\"") // a target during the deal
        corrupt("\"pyramidRows\":3", "\"pyramidRows\":6")
        corrupt("\"busLength\":5", "\"busLength\":2")
        corrupt("\"HARD\"", "\"EASIER\"")
        corrupt("\"id\":\"b\"", "\"id\":\"a\"")
        assertFailsWith<IllegalArgumentException> { Bussen.restore("{") }
        assertFailsWith<IllegalArgumentException> { Bussen.restore(base.dropLast(1)) }
        assertFailsWith<IllegalArgumentException> { Bussen.restore(base.replace("}", ",\"extra\":1}")) }
    }

    @Test
    fun sameSeedSameGame() {
        fun game(seed: Int) = playOut(Bussen.start(players(4), seed = seed)).last().checkpoint()
        assertEquals(game(42), game(42))
        assertTrue((1..10).map { game(it) }.toSet().size > 1)
        assertNotEquals(Bussen.start(pair, seed = 1).go(Move.RED).view(), Bussen.start(pair, seed = 2).go(Move.RED).view())
        for (seed in listOf(Int.MIN_VALUE, -1, 0, Int.MAX_VALUE)) playOut(Bussen.start(pair, seed = seed))
    }

    @Test
    fun setupValidationAndDefaults() {
        assertEquals(Rules(4, Order.EASY, 4, BusMode.CLASSIC), Rules())
        val s = Bussen.start(pair, seed = 1)
        assertEquals(Rules(), s.rules)
        assertEquals(pair, s.roster)
        for (n in listOf(0, 1)) assertFailsWith<IllegalArgumentException> { Bussen.start(players(n), seed = 0) }
        for (bad in listOf(Player("a", "Other"), Player(" ", "C"), Player("c", "  "), Player("c", " aDa "), Player("c", "x".repeat(65)))) {
            assertFailsWith<IllegalArgumentException> { Bussen.start(listOf(pair[0], bad), seed = 0) }
        }
        for (r in listOf(Rules(pyramidRows = 2), Rules(pyramidRows = 6), Rules(busLength = 2), Rules(busLength = 6))) {
            assertFailsWith<IllegalArgumentException> { Bussen.start(pair, r, 1) }
        }
        assertEquals("Ada", Bussen.start(listOf(Player("a", "  Ada "), pair[1]), seed = 0).roster.first().name)
    }

    @Test
    fun staleAndUnsupportedMovesAreRejected() {
        val s = Bussen.start(pair, seed = 1)
        val next = s.go(Move.RED)
        assertFailsWith<IllegalArgumentException> { next.act(0, Move.RED) }
        assertFailsWith<IllegalArgumentException> { s.go(Move.FLIP) }
        assertFailsWith<IllegalArgumentException> { s.go(Move.HIGHER) }
        assertEquals(Stage.DEAL, s.view().stage) // the old value is untouched
        assertEquals(0, s.view().revision)
        val end = playOut(s).last()
        assertFailsWith<IllegalArgumentException> { end.go(Move.NEXT) }
    }
}

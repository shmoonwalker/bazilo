package app.bazilo.games.horserace

private fun rejected(action: () -> Unit) {
    try {
        action()
    } catch (_: IllegalArgumentException) {
        return
    }
    error("Expected an invalid action or checkpoint")
}

private fun roster(n: Int) = List(n) { Player("p$it", "Player $it") }

private fun HorseRace.roundTrip(): HorseRace {
    val raw = checkpoint()
    return HorseRace.restore(raw).also { restored ->
        check(restored.checkpoint() == raw)
        check(restored.view().step == Step.COVERED || restored.view().stage == Stage.RESULTS)
        if (restored.view().stage != Stage.RESULTS) {
            rejected { restored.act(restored.view().revision, restored.view().actor, Move.NEXT) }
            val opened = restored.resume(restored.view().actor)
            check(opened.view().step != Step.COVERED)
            check(opened.checkpoint() == raw)
        }
    }
}

private fun pickAll(initial: HorseRace, suits: List<Move>): HorseRace {
    var g = initial
    check(suits.size == g.roster.size)
    for (suit in suits) {
        var v = g.view()
        check(v.stage == Stage.PICK && v.step == Step.HANDOFF)
        g = g.act(v.revision, v.actor, Move.OPEN)
        v = g.view()
        check(v.myPick == null && suit in v.choices)
        g = g.act(v.revision, v.actor, suit)
        v = g.view()
        check(v.myPick == Suit.valueOf(suit.name))
        check(v.standings.all { it.pick == null })
        g = g.act(v.revision, v.actor, Move.NEXT)
    }
    check(g.view().stage == Stage.RACE)
    return g
}

private fun raceToRound(initial: HorseRace): HorseRace {
    var g = initial
    var flips = 0
    while (g.view().stage == Stage.RACE) {
        val v = g.view()
        g = when (v.step) {
            Step.CHOICE -> {
                flips++
                check(flips <= 80)
                g.act(v.revision, null, Move.FLIP)
            }
            Step.FEEDBACK -> g.act(v.revision, null, Move.NEXT)
            else -> error("Unexpected race step ${v.step}")
        }
    }
    check(g.view().stage == Stage.ROUND)
    check(g.view().winner != null)
    check(g.view().finishingOrder.size == 4)
    return g
}

private fun playRound(initial: HorseRace, suits: List<Move>): HorseRace {
    val raced = raceToRound(pickAll(initial, suits))
    val v = raced.view()
    return raced.act(v.revision, null, Move.NEXT)
}

private fun suitsFor(n: Int) = List(n) { i ->
    listOf(Move.HEARTS, Move.DIAMONDS, Move.CLUBS, Move.SPADES)[i % 4]
}

private fun setupTests() {
    listOf(
        Rules(),
        Rules(trackLength = 5, rounds = 1, falter = false),
        Rules(trackLength = 9, rounds = 5, falter = true),
    ).forEach { rules ->
        HorseRace.start(roster(2), rules, 0).roundTrip()
        HorseRace.start(roster(12), rules, 3).roundTrip()
    }

    val base = roster(2)
    listOf<() -> Unit>(
        { HorseRace.start(roster(1), seed = 0) },
        { HorseRace.start(roster(13), seed = 0) },
        { HorseRace.start(base, Rules(trackLength = 4), 0) },
        { HorseRace.start(base, Rules(trackLength = 10), 0) },
        { HorseRace.start(base, Rules(rounds = 0), 0) },
        { HorseRace.start(base, Rules(rounds = 6), 0) },
        { HorseRace.start(listOf(Player("a", "Ada"), Player("a", "Bea")), seed = 0) },
        { HorseRace.start(listOf(Player("a", "Ada"), Player("b", "ADA")), seed = 0) },
        { HorseRace.start(listOf(Player("", "Ada"), Player("b", "Bea")), seed = 0) },
        { HorseRace.start(listOf(Player("a", "  "), Player("b", "Bea")), seed = 0) },
    ).forEach { rejected(it) }

    val mutable = roster(3).toMutableList()
    val game = HorseRace.start(mutable, Rules(rounds = 1), 9)
    mutable.clear()
    check(game.roster == roster(3))
    check(game.view().round == 1)
    check(game.view().stage == Stage.PICK && game.view().actor == "p0")
}

private fun documentedExample() {
    val players = listOf(Player("a", "Ada"), Player("b", "Bea"), Player("c", "Cy"))
    val rules = Rules(trackLength = 5, rounds = 1, falter = true)
    var a = HorseRace.start(players, rules, 1)
    var b = HorseRace.start(players, rules, 1)
    check(a.checkpoint() == b.checkpoint())

    a = pickAll(a, listOf(Move.HEARTS, Move.DIAMONDS, Move.CLUBS))
    b = pickAll(b, listOf(Move.HEARTS, Move.DIAMONDS, Move.CLUBS))
    check(a.checkpoint() == b.checkpoint())
    check(a.view().track.all { it == null })

    val expected = listOf(
        Suit.CLUBS to 5,
        Suit.SPADES to 9,
        Suit.HEARTS to 10,
        Suit.HEARTS to 7,
        Suit.CLUBS to 8,
        Suit.HEARTS to 9,
        Suit.SPADES to 5,
        Suit.HEARTS to 6,
        Suit.HEARTS to 12,
        Suit.DIAMONDS to 2,
        Suit.CLUBS to 7,
        Suit.HEARTS to 13,
    )
    for ((i, card) in expected.withIndex()) {
        val revision = a.view().revision
        a = a.act(revision, null, Move.FLIP)
        b = b.act(revision, null, Move.FLIP)
        val v = a.view()
        check(v.reveal == Card(card.first, card.second)) { "flip ${i + 1}" }
        if (i < expected.lastIndex) {
            check(v.winner == null)
            a = a.act(v.revision, null, Move.NEXT)
            b = b.act(v.revision, null, Move.NEXT)
        }
    }
    check(a.view().winner == Suit.HEARTS)
    check(a.view().finishingOrder.isEmpty()) // order/awards wait for the round board
    a = a.act(a.view().revision, null, Move.NEXT)
    b = b.act(b.view().revision, null, Move.NEXT)
    check(a.view().stage == Stage.ROUND)
    check(a.view().finishingOrder == listOf(Suit.HEARTS, Suit.CLUBS, Suit.DIAMONDS, Suit.SPADES))
    check(a.view().awards == mapOf("a" to 3, "c" to 1))
    check(a.view().standings.map { it.points } == listOf(3, 0, 1))
    check(a.view().standings.map { it.pick } == listOf(Suit.HEARTS, Suit.DIAMONDS, Suit.CLUBS))
    check(a.checkpoint() == b.checkpoint())
    a = a.act(a.view().revision, null, Move.NEXT)
    check(a.view().stage == Stage.RESULTS)
    check(a.view().winners == listOf("a"))
    rejected { a.act(a.view().revision, null, Move.NEXT) }
}

private fun interruptions() {
    var g = HorseRace.start(roster(2), Rules(trackLength = 5, rounds = 1, falter = true), 11)
    val start = g.checkpoint()
    rejected { g.act(0, "p0", Move.HEARTS) }
    rejected { g.act(0, null, Move.FLIP) }
    rejected { g.act(1, "p0", Move.OPEN) }
    check(g.checkpoint() == start)

    g = g.act(0, "p0", Move.OPEN)
    val opened = g.checkpoint()
    g = g.pause()
    check(g.view().step == Step.COVERED && g.view().myPick == null && g.view().positions.isEmpty())
    check(g.checkpoint() == opened)
    rejected { g.act(g.view().revision, "p0", Move.HEARTS) }
    rejected { g.resume("p1") }
    g = g.resume("p0")
    g = g.act(g.view().revision, "p0", Move.HEARTS)
    check(g.view().myPick == Suit.HEARTS)
    val midPick = g.checkpoint()
    var restored = HorseRace.restore(midPick)
    check(restored.view().step == Step.COVERED)
    check(restored.view().myPick == null)
    g = restored.resume("p0")
    check(g.view().myPick == Suit.HEARTS)
    g = g.act(g.view().revision, "p0", Move.NEXT)
    g = g.act(g.view().revision, "p1", Move.OPEN)
    g = g.act(g.view().revision, "p1", Move.DIAMONDS)
    g = g.act(g.view().revision, "p1", Move.NEXT)
    check(g.view().stage == Stage.RACE)

    val midRace = g.checkpoint()
    restored = HorseRace.restore(midRace)
    check(restored.view().step == Step.COVERED)
    check(restored.view().positions.isEmpty())
    g = raceToRound(restored.resume(null))
    restored = g.roundTrip()
    check(restored.view().step == Step.COVERED)
    g = restored.resume(null)
    check(g.view().stage == Stage.ROUND)
    g = g.act(g.view().revision, null, Move.NEXT)
    check(g.view().stage == Stage.RESULTS)
    check(HorseRace.restore(g.checkpoint()).view().stage == Stage.RESULTS)

    fun corrupt(from: String, to: String) {
        val changed = midRace.replaceFirst(from, to)
        check(changed != midRace)
        rejected { HorseRace.restore(changed) }
    }
    corrupt("\"version\":1", "\"version\":999")
    corrupt("\"game\":\"horse-race\"", "\"game\":\"bussen\"")
    corrupt("\"trackLength\":5", "\"trackLength\":0")
    corrupt("OPEN", "TYPO")
    rejected { HorseRace.restore("{") }
    rejected { HorseRace.restore("x".repeat(128_001)) }
}

private fun replayMatrix() {
    for (n in 2..12) {
        for (seed in listOf(Int.MIN_VALUE, -1, 0, 5, 42, Int.MAX_VALUE)) {
            for (falter in listOf(true, false)) {
                val rules = Rules(trackLength = 5, rounds = 1, falter = falter)
                var a = HorseRace.start(roster(n), rules, seed)
                var b = HorseRace.start(roster(n), rules, seed)
                check(a.checkpoint() == b.checkpoint())
                a = playRound(a, suitsFor(n))
                b = playRound(b, suitsFor(n))
                check(a.view().stage == Stage.RESULTS)
                check(a.checkpoint() == b.checkpoint())
                check(a.view().winners.isNotEmpty())
                rejected { a.act(a.view().revision, null, Move.FLIP) }
            }
        }
    }
}

private fun multiRoundAndOdds() {
    val players = roster(4)
    val rules = Rules(trackLength = 6, rounds = 2, falter = false)
    var g = HorseRace.start(players, rules, 7)
    check(g.view().track.all { it != null })
    check(g.view().track.size == 6)
    val suits = listOf(Move.HEARTS, Move.DIAMONDS, Move.CLUBS, Move.SPADES)
    g = playRound(g, suits)
    check(g.view().stage == Stage.PICK && g.view().round == 2)
    g = playRound(g, suits)
    check(g.view().stage == Stage.RESULTS)

    val first = HorseRace.start(players, rules, 7).view().track
    val second = HorseRace.start(players, rules, 7).view().track
    check(first == second)
    check(first != HorseRace.start(players, rules, 8).view().track)
}

private fun v1CheckpointFixture() {
    var g = HorseRace.start(
        listOf(Player("a", "Ada"), Player("b", "Bea")),
        Rules(trackLength = 5, rounds = 1),
        3,
    )
    g = g.act(0, "a", Move.OPEN)
    g = g.act(1, "a", Move.HEARTS)
    val saved = g.checkpoint()
    val restored = HorseRace.restore(saved)
    check(restored.checkpoint() == saved)
    check(restored.view().step == Step.COVERED)
    g = restored.resume("a")
    check(g.view().myPick == Suit.HEARTS)
    g = g.act(g.view().revision, "a", Move.NEXT)
    g = g.act(g.view().revision, "b", Move.OPEN)
    g = g.act(g.view().revision, "b", Move.CLUBS)
    g = g.act(g.view().revision, "b", Move.NEXT)
    g = raceToRound(g)
    check(g.view().winner != null)
}

fun main() {
    setupTests()
    documentedExample()
    interruptions()
    multiRoundAndOdds()
    replayMatrix()
    v1CheckpointFixture()
    println("Horse Race checks passed")
}

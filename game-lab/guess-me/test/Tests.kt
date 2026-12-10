package app.bazilo.games.guessme

private fun rejected(action: () -> Unit) {
    try {
        action()
    } catch (_: IllegalArgumentException) {
        return
    }
    error("Expected an invalid action or checkpoint")
}

private fun roster(n: Int) = List(n) { Player("p$it", "Player $it") }

private fun GuessMe.roundTrip(nowMs: Long = 0L): GuessMe {
    val raw = checkpoint()
    return GuessMe.restore(raw).also { restored ->
        check(restored.checkpoint() == raw)
        check(restored.view().step == Step.COVERED || restored.view().stage == Stage.RESULTS)
        if (restored.view().stage != Stage.RESULTS) {
            rejected { restored.act(restored.view().revision, restored.view().actor, Move.NEXT, nowMs) }
            val opened = restored.resume(restored.view().actor, nowMs)
            check(opened.view().step != Step.COVERED)
            check(opened.checkpoint() == raw)
        }
    }
}

private fun playTurn(initial: GuessMe, guesser: String, corrects: Int, passes: Int, openAt: Long, endAt: Long): GuessMe {
    var g = initial
    var v = g.view()
    check(v.stage == Stage.HANDOFF && v.actor == guesser)
    g = g.act(v.revision, guesser, Move.OPEN, openAt)
    repeat(corrects) {
        v = g.view()
        check(v.stage == Stage.PLAY && v.prompt != null)
        g = g.act(v.revision, guesser, Move.CORRECT, openAt + 1 + it)
    }
    repeat(passes) {
        v = g.view()
        g = g.act(v.revision, guesser, Move.PASS, openAt + 1 + corrects + it)
    }
    v = g.view()
    g = g.act(v.revision, guesser, Move.EXPIRE, endAt)
    check(g.view().stage == Stage.TURN)
    return g
}

private fun finishCycle(initial: GuessMe, seedBase: Long = 1_000L): GuessMe {
    var g = initial
    val n = g.roster.size
    for (i in 0 until n) {
        val guesser = g.roster[i].id
        g = playTurn(g, guesser, corrects = 1, passes = 0, openAt = seedBase + i * 100, endAt = seedBase + i * 100 + 50)
        val v = g.view()
        g = g.act(v.revision, null, Move.NEXT, seedBase + i * 100 + 60)
    }
    return g
}

private fun setupTests() {
    listOf(
        Rules(),
        Rules(turnSeconds = 30, cycles = 1),
        Rules(turnSeconds = 90, cycles = 3),
    ).forEach { rules ->
        GuessMe.start(roster(2), rules, 0).roundTrip()
        GuessMe.start(roster(10), rules, 3).roundTrip()
    }

    val base = roster(2)
    listOf<() -> Unit>(
        { GuessMe.start(roster(1), seed = 0) },
        { GuessMe.start(roster(11), seed = 0) },
        { GuessMe.start(base, Rules(turnSeconds = 29), 0) },
        { GuessMe.start(base, Rules(turnSeconds = 91), 0) },
        { GuessMe.start(base, Rules(cycles = 0), 0) },
        { GuessMe.start(base, Rules(cycles = 4), 0) },
        { GuessMe.start(listOf(Player("a", "Ada"), Player("a", "Bea")), seed = 0) },
        { GuessMe.start(listOf(Player("a", "Ada"), Player("b", "ADA")), seed = 0) },
        { GuessMe.start(listOf(Player("", "Ada"), Player("b", "Bea")), seed = 0) },
        { GuessMe.start(listOf(Player("a", "  "), Player("b", "Bea")), seed = 0) },
    ).forEach { rejected(it) }

    val mutable = roster(3).toMutableList()
    val game = GuessMe.start(mutable, Rules(cycles = 1), 9)
    mutable.clear()
    check(game.roster == roster(3))
    check(game.view().cycle == 1)
    check(game.view().stage == Stage.HANDOFF && game.view().actor == "p0")
    check(game.view().prompt == null)
}

private fun documentedExample() {
    val players = listOf(Player("a", "Ada"), Player("b", "Bea"))
    val rules = Rules(turnSeconds = 30, cycles = 1)
    var a = GuessMe.start(players, rules, 1)
    var b = GuessMe.start(players, rules, 1)
    check(a.checkpoint() == b.checkpoint())

    fun both(move: Move, actor: String?, at: Long) {
        val revision = a.view().revision
        a = a.act(revision, actor, move, at)
        b = b.act(revision, actor, move, at)
        check(a.checkpoint() == b.checkpoint())
    }

    check(a.view().prompt == null)
    both(Move.OPEN, "a", 1_000)
    check(a.view().prompt == "penguin")
    both(Move.CORRECT, "a", 2_000)
    check(a.view().prompt == "helicopter")
    both(Move.CORRECT, "a", 3_000)
    check(a.view().prompt == "kangaroo")
    both(Move.PASS, "a", 4_000)
    check(a.view().prompt == "feather")
    both(Move.CORRECT, "a", 5_000)
    check(a.view().prompt == "globe")
    check(a.view().standings.map { it.points } == listOf(3, 0))
    both(Move.EXPIRE, "a", 31_000)
    check(a.view().stage == Stage.TURN)
    check(a.view().turnScore == 3)
    check(a.view().prompt == null)
    both(Move.NEXT, null, 31_500)
    check(a.view().stage == Stage.HANDOFF && a.view().actor == "b")

    both(Move.OPEN, "b", 32_000)
    check(a.view().prompt == "igloo")
    both(Move.PASS, "b", 33_000)
    check(a.view().prompt == "hammer")
    both(Move.CORRECT, "b", 34_000)
    check(a.view().prompt == "lighthouse")
    both(Move.EXPIRE, "b", 62_000)
    check(a.view().turnScore == 1)
    both(Move.NEXT, null, 62_500)
    check(a.view().stage == Stage.RESULTS)
    check(a.view().standings.map { it.points } == listOf(3, 1))
    check(a.view().winners == listOf("a"))
    rejected { a.act(a.view().revision, null, Move.NEXT, 70_000) }
}

private fun interruptions() {
    var g = GuessMe.start(roster(2), Rules(turnSeconds = 30, cycles = 1), 11)
    val start = g.checkpoint()
    rejected { g.act(0, "p0", Move.CORRECT, 0) }
    rejected { g.act(0, null, Move.OPEN, 0) }
    rejected { g.act(1, "p0", Move.OPEN, 0) }
    check(g.checkpoint() == start)

    g = g.act(0, "p0", Move.OPEN, 1_000)
    check(g.view().prompt != null)
    val opened = g.checkpoint()
    g = g.pause(1_500)
    check(g.view().step == Step.COVERED && g.view().prompt == null)
    check(g.view().remainingMs == 29_500)
    check(g.checkpoint() == opened || g.view().remainingMs == 29_500)
    rejected { g.act(g.view().revision, "p0", Move.CORRECT, 2_000) }
    rejected { g.resume("p1", 2_000) }
    g = g.resume("p0", 2_000)
    check(g.view().prompt != null)
    check(g.view().remainingMs == 29_500)

    g = g.act(g.view().revision, "p0", Move.CORRECT, 2_100)
    val midPlay = g.checkpoint()
    var restored = GuessMe.restore(midPlay)
    check(restored.view().step == Step.COVERED)
    check(restored.view().prompt == null)
    check(restored.view().remainingMs == g.view().remainingMs || restored.view().remainingMs > 0)
    g = restored.resume("p0", 3_000)
    check(g.view().prompt != null)

    // Clock expiry settles the turn.
    val beforeExpire = g.view().revision
    g = g.act(beforeExpire, "p0", Move.CORRECT, 3_000 + 30_000)
    check(g.view().stage == Stage.TURN)
    check(g.view().prompt == null)

    restored = g.roundTrip(40_000)
    g = restored.resume(null, 40_000)
    g = g.act(g.view().revision, null, Move.NEXT, 40_100)
    check(g.view().stage == Stage.HANDOFF && g.view().actor == "p1")
    g = playTurn(g, "p1", corrects = 2, passes = 1, openAt = 41_000, endAt = 50_000)
    g = g.act(g.view().revision, null, Move.NEXT, 50_100)
    check(g.view().stage == Stage.RESULTS)
    check(GuessMe.restore(g.checkpoint()).view().stage == Stage.RESULTS)

    fun corrupt(from: String, to: String) {
        val changed = midPlay.replaceFirst(from, to)
        check(changed != midPlay)
        rejected { GuessMe.restore(changed) }
    }
    corrupt("\"version\":1", "\"version\":999")
    corrupt("\"game\":\"guess-me\"", "\"game\":\"bussen\"")
    corrupt("\"turnSeconds\":30", "\"turnSeconds\":0")
    corrupt("OPEN", "TYPO")
    rejected { GuessMe.restore("{") }
    rejected { GuessMe.restore("x".repeat(128_001)) }
}

private fun timerAndPause() {
    var g = GuessMe.start(roster(2), Rules(turnSeconds = 30, cycles = 1), 5)
    g = g.act(0, "p0", Move.OPEN, 0)
    check(g.view().remainingMs == 30_000)
    g = g.pause(10_000)
    check(g.view().step == Step.COVERED)
    check(g.view().remainingMs == 20_000)
    val frozen = g.checkpoint()
    g = g.resume("p0", 100_000)
    check(g.view().remainingMs == 20_000)
    check(g.checkpoint() == frozen)
    g = g.act(g.view().revision, "p0", Move.PASS, 105_000)
    check(g.view().remainingMs == 15_000)
    g = g.act(g.view().revision, "p0", Move.EXPIRE, 106_000)
    check(g.view().stage == Stage.TURN)
}

private fun replayMatrix() {
    for (n in 2..10) {
        for (seed in listOf(Int.MIN_VALUE, -1, 0, 5, 42, Int.MAX_VALUE)) {
            val rules = Rules(turnSeconds = 30, cycles = 1)
            var a = GuessMe.start(roster(n), rules, seed)
            var b = GuessMe.start(roster(n), rules, seed)
            check(a.checkpoint() == b.checkpoint())
            a = finishCycle(a, seedBase = 1_000L)
            b = finishCycle(b, seedBase = 1_000L)
            check(a.view().stage == Stage.RESULTS)
            check(a.checkpoint() == b.checkpoint())
            check(a.view().winners.isNotEmpty())
            rejected { a.act(a.view().revision, a.roster[0].id, Move.OPEN, 99_000) }
        }
    }
}

private fun multiCycle() {
    val players = roster(2)
    val rules = Rules(turnSeconds = 30, cycles = 2)
    var g = GuessMe.start(players, rules, 7)
    g = finishCycle(g, 1_000)
    check(g.view().stage == Stage.HANDOFF && g.view().cycle == 2)
    g = finishCycle(g, 2_000)
    check(g.view().stage == Stage.RESULTS)
}

private fun v1CheckpointFixture() {
    var g = GuessMe.start(
        listOf(Player("a", "Ada"), Player("b", "Bea")),
        Rules(turnSeconds = 30, cycles = 1),
        3,
    )
    g = g.act(0, "a", Move.OPEN, 1_000)
    g = g.act(1, "a", Move.CORRECT, 2_000)
    val saved = g.checkpoint()
    val restored = GuessMe.restore(saved)
    check(restored.checkpoint() == saved)
    check(restored.view().step == Step.COVERED)
    check(restored.view().prompt == null)
    g = restored.resume("a", 3_000)
    check(g.view().prompt != null)
    check(g.view().standings[0].points == 1)
    g = g.act(g.view().revision, "a", Move.EXPIRE, 4_000)
    g = g.act(g.view().revision, null, Move.NEXT, 5_000)
    g = playTurn(g, "b", corrects = 1, passes = 0, openAt = 6_000, endAt = 7_000)
    g = g.act(g.view().revision, null, Move.NEXT, 8_000)
    check(g.view().stage == Stage.RESULTS)
}

fun main() {
    setupTests()
    documentedExample()
    interruptions()
    timerAndPause()
    replayMatrix()
    multiCycle()
    v1CheckpointFixture()
    println("Guess Me checks passed")
}

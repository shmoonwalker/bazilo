package app.bazilo.games.maexchen

private fun rejected(action: () -> Unit) {
    try {
        action()
    } catch (_: IllegalArgumentException) {
        return
    }
    error("Expected an invalid action or checkpoint")
}

private fun roster(n: Int) = List(n) { Player("p$it", "Player $it") }

private fun Maexchen.roundTrip(): Maexchen {
    val raw = checkpoint()
    return Maexchen.restore(raw).also { restored ->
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

private fun openRoll(g: Maexchen): Maexchen {
    val v = g.view()
    check(v.stage == Stage.TURN && v.step == Step.HANDOFF && v.actor != null)
    return g.act(v.revision, v.actor, Move.OPEN)
}

private fun claimAndPass(g0: Maexchen, value: Int): Maexchen {
    var g = g0
    var v = g.view()
    check(v.step == Step.PRIVATE)
    check(value in v.claimOptions) { "claim $value not in ${v.claimOptions}" }
    g = g.act(v.revision, v.actor, Move.CLAIM, value)
    v = g.view()
    check(v.currentClaim == value && v.myDice != null)
    g = g.act(v.revision, v.actor, Move.NEXT)
    v = g.view()
    check(v.step == Step.HANDOFF && v.currentClaim == value && v.myDice == null)
    return g
}

private fun openDecide(g: Maexchen): Maexchen {
    val v = g.view()
    check(v.step == Step.HANDOFF && v.currentClaim != null)
    return g.act(v.revision, v.actor, Move.OPEN)
}

/** Opening claim of a round (mustBeat is null). */
private fun firstClaimPass(g: Maexchen, value: Int): Maexchen =
    claimAndPass(openRoll(g), value)

private fun believeThenClaim(g0: Maexchen, value: Int): Maexchen {
    var g = openDecide(g0)
    var v = g.view()
    check(Move.BELIEVE in v.choices)
    g = g.act(v.revision, v.actor, Move.BELIEVE)
    v = g.view()
    check(v.step == Step.PRIVATE && v.mustBeat != null && v.myDice != null)
    return claimAndPass(g, value)
}

private fun challenge(g0: Maexchen): Maexchen {
    var g = openDecide(g0)
    val v = g.view()
    check(Move.CHALLENGE in v.choices)
    g = g.act(v.revision, v.actor, Move.CHALLENGE)
    check(g.view().step == Step.FEEDBACK && g.view().lifeChange != null)
    return g
}

private fun highestLegal(options: List<Int>): Int = options.maxBy { strength(it) }

/**
 * Drive a full game: each round the opener claims the weakest legal value;
 * responders keep believing and claiming the strongest legal until someone is
 * forced to face 21 (surrender) or a challenge resolves. Deterministic per seed.
 */
private fun playToResults(initial: Maexchen): Maexchen {
    var g = initial
    var guard = 0
    while (g.view().stage != Stage.RESULTS) {
        require(++guard <= 20_000) { "Game did not finish" }
        val v = g.view()
        g = when (v.step) {
            Step.HANDOFF -> g.act(v.revision, v.actor, Move.OPEN)
            Step.PRIVATE -> if (Move.NEXT in v.choices) {
                g.act(v.revision, v.actor, Move.NEXT)
            } else {
                val pick = if (v.mustBeat == null) {
                    31 // weakest opening keeps the round climbing slowly
                } else {
                    highestLegal(v.claimOptions)
                }
                g.act(v.revision, v.actor, Move.CLAIM, pick)
            }
            Step.DECIDE -> when {
                Move.SURRENDER in v.choices -> g.act(v.revision, v.actor, Move.SURRENDER)
                Move.BELIEVE in v.choices && v.currentClaim != null && v.currentClaim != 21 -> {
                    // Believe until the claim is near the top, then challenge.
                    if (strength(v.currentClaim) >= strength(66)) {
                        g.act(v.revision, v.actor, Move.CHALLENGE)
                    } else {
                        g.act(v.revision, v.actor, Move.BELIEVE)
                    }
                }
                else -> g.act(v.revision, v.actor, Move.CHALLENGE)
            }
            Step.FEEDBACK -> g.act(v.revision, null, Move.NEXT)
            else -> error("Unexpected step ${v.step}")
        }
    }
    check(g.view().winners.size == 1)
    return g
}

private fun setupTests() {
    listOf(
        Rules(),
        Rules(lives = 2, miaPenalty = 1),
        Rules(lives = 6, miaPenalty = 2),
    ).forEach { rules ->
        Maexchen.start(roster(2), rules, 0).roundTrip()
        Maexchen.start(roster(12), rules, 3).roundTrip()
    }

    val base = roster(2)
    listOf<() -> Unit>(
        { Maexchen.start(roster(1), seed = 0) },
        { Maexchen.start(roster(13), seed = 0) },
        { Maexchen.start(base, Rules(lives = 1), 0) },
        { Maexchen.start(base, Rules(lives = 7), 0) },
        { Maexchen.start(base, Rules(miaPenalty = 0), 0) },
        { Maexchen.start(base, Rules(miaPenalty = 3), 0) },
        { Maexchen.start(listOf(Player("a", "Ada"), Player("a", "Bea")), seed = 0) },
        { Maexchen.start(listOf(Player("a", "Ada"), Player("b", "ADA")), seed = 0) },
        { Maexchen.start(listOf(Player("", "Ada"), Player("b", "Bea")), seed = 0) },
        { Maexchen.start(listOf(Player("a", "  "), Player("b", "Bea")), seed = 0) },
    ).forEach { rejected(it) }

    val mutable = roster(3).toMutableList()
    val game = Maexchen.start(mutable, Rules(lives = 3), 9)
    mutable.clear()
    check(game.roster == roster(3))
    check(game.view().stage == Stage.TURN && game.view().actor == "p0")
    check(game.view().standings.all { it.lives == 3 })
}

private fun documentedExample() {
    val players = listOf(Player("a", "Ada"), Player("b", "Bea"), Player("c", "Cy"))
    val rules = Rules(lives = 3, miaPenalty = 2)
    var a = Maexchen.start(players, rules, 1)
    var b = Maexchen.start(players, rules, 1)
    check(a.checkpoint() == b.checkpoint())

    a = openRoll(a)
    b = openRoll(b)
    check(a.view().myDice == 4 to 4)
    check(a.view().myRoll == 44)
    a = claimAndPass(a, 44)
    b = claimAndPass(b, 44)
    check(a.checkpoint() == b.checkpoint())

    a = openDecide(a)
    b = openDecide(b)
    check(a.view().actor == "b")
    check(a.view().currentClaim == 44)
    a = a.act(a.view().revision, "b", Move.BELIEVE)
    b = b.act(b.view().revision, "b", Move.BELIEVE)
    check(a.view().myDice == 5 to 1)
    check(a.view().myRoll == 51)
    check(a.view().mustBeat == 44)
    check(55 in a.view().claimOptions)
    check(31 !in a.view().claimOptions)
    a = claimAndPass(a, 55)
    b = claimAndPass(b, 55)

    a = challenge(a)
    b = challenge(b)
    check(a.view().revealDice == 5 to 1)
    check(a.view().revealRoll == 51)
    check(a.view().lifeChange == LifeChange("b", -1, LifeReason.LOST_BLUFF))
    check(a.view().standings.map { it.lives } == listOf(3, 2, 3))
    check(a.checkpoint() == b.checkpoint())

    a = a.act(a.view().revision, null, Move.NEXT)
    check(a.view().step == Step.HANDOFF && a.view().actor == "c")
}

private fun miaPaths() {
    val players = listOf(Player("a", "Ada"), Player("b", "Bea"))
    // Seed 5 opens with 2–1 → 21.
    var g = Maexchen.start(players, Rules(lives = 3, miaPenalty = 2), 5)
    g = firstClaimPass(g, 21)
    g = openDecide(g)
    check(g.view().choices.toSet() == setOf(Move.CHALLENGE, Move.SURRENDER))
    rejected { g.act(g.view().revision, "b", Move.BELIEVE) }
    g = g.act(g.view().revision, "b", Move.CHALLENGE)
    check(g.view().lifeChange == LifeChange("b", -2, LifeReason.LOST_TRUE_MIA))
    check(g.view().standings.map { it.lives } == listOf(3, 1))
    check(g.view().revealRoll == 21)

    var s = Maexchen.start(players, Rules(lives = 3, miaPenalty = 2), 5)
    s = firstClaimPass(s, 21)
    s = openDecide(s)
    s = s.act(s.view().revision, "b", Move.SURRENDER)
    check(s.view().lifeChange == LifeChange("b", -1, LifeReason.SURRENDERED))
    check(s.view().revealDice == null)
    check(s.view().standings.map { it.lives } == listOf(3, 2))
}

private fun interruptions() {
    var g = Maexchen.start(roster(2), Rules(lives = 3), 11)
    val start = g.checkpoint()
    rejected { g.act(0, "p0", Move.CLAIM, 44) }
    rejected { g.act(0, null, Move.NEXT) }
    rejected { g.act(1, "p0", Move.OPEN) }
    check(g.checkpoint() == start)

    g = openRoll(g)
    check(g.view().myDice != null)
    val opened = g.checkpoint()
    g = g.pause()
    check(g.view().step == Step.COVERED && g.view().myDice == null && g.view().standings.isEmpty())
    check(g.checkpoint() == opened)
    rejected { g.act(g.view().revision, "p0", Move.CLAIM, 44) }
    rejected { g.resume("p1") }
    g = g.resume("p0")
    check(g.view().myDice != null)
    g = g.act(g.view().revision, "p0", Move.CLAIM, g.view().myRoll!!)
    val midClaim = g.checkpoint()
    var restored = Maexchen.restore(midClaim)
    check(restored.view().step == Step.COVERED)
    check(restored.view().myDice == null)
    g = restored.resume("p0")
    check(g.view().myDice != null && g.view().currentClaim != null)
    g = g.act(g.view().revision, "p0", Move.NEXT)
    g = openDecide(g)
    val midDecide = g.checkpoint()
    restored = Maexchen.restore(midDecide)
    check(restored.view().step == Step.COVERED)
    check(restored.view().currentClaim == null || restored.view().step == Step.COVERED)
    g = restored.resume("p1")
    check(g.view().step == Step.DECIDE && g.view().currentClaim != null)

    fun corrupt(from: String, to: String) {
        val changed = midDecide.replaceFirst(from, to)
        check(changed != midDecide)
        rejected { Maexchen.restore(changed) }
    }
    corrupt("\"version\":1", "\"version\":999")
    corrupt("\"game\":\"maexchen\"", "\"game\":\"bussen\"")
    corrupt("\"lives\":3", "\"lives\":0")
    corrupt("OPEN", "TYPO")
    rejected { Maexchen.restore("{") }
    rejected { Maexchen.restore("x".repeat(128_001)) }
}

private fun replayMatrix() {
    for (n in 2..12) {
        for (seed in listOf(Int.MIN_VALUE, -1, 0, 5, 42, Int.MAX_VALUE)) {
            var a = Maexchen.start(roster(n), Rules(lives = 2, miaPenalty = 1), seed)
            var b = Maexchen.start(roster(n), Rules(lives = 2, miaPenalty = 1), seed)
            check(a.checkpoint() == b.checkpoint())
            a = playToResults(a)
            b = playToResults(b)
            check(a.view().stage == Stage.RESULTS)
            check(a.checkpoint() == b.checkpoint())
            check(a.view().winners.size == 1)
            rejected { a.act(a.view().revision, null, Move.NEXT) }
        }
    }
}

private fun rankingHelpers() {
    check(normalizeRoll(5, 3) == 53)
    check(normalizeRoll(1, 2) == 21)
    check(beats(21, 66))
    check(beats(11, 65))
    check(!beats(65, 11))
    check(strength(21) > strength(31))
    rejected { strength(12) }
}

private fun v1CheckpointFixture() {
    var g = Maexchen.start(
        listOf(Player("a", "Ada"), Player("b", "Bea")),
        Rules(lives = 3),
        1,
    )
    g = openRoll(g)
    g = g.act(g.view().revision, "a", Move.CLAIM, 44)
    val saved = g.checkpoint()
    val restored = Maexchen.restore(saved)
    check(restored.checkpoint() == saved)
    check(restored.view().step == Step.COVERED)
    g = restored.resume("a")
    check(g.view().myRoll == 44 && g.view().currentClaim == 44)
    g = g.act(g.view().revision, "a", Move.NEXT)
    g = challenge(g)
    check(g.view().lifeChange != null)
}

fun main() {
    rankingHelpers()
    setupTests()
    documentedExample()
    miaPaths()
    interruptions()
    v1CheckpointFixture()
    replayMatrix()
    println("Mäxchen checks passed")
}

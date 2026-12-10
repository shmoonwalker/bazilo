package app.bazilo.games.brokenpicture

private fun rejected(action: () -> Unit) {
    try {
        action()
    } catch (_: IllegalArgumentException) {
        return
    }
    error("Expected an invalid action or checkpoint")
}

private fun roster(n: Int) = List(n) { Player("p$it", "Player $it") }

private fun stroke(vararg xy: Float): Drawing {
    require(xy.size % 2 == 0 && xy.isNotEmpty())
    val marks = xy.toList().chunked(2).map { Mark(it[0], it[1]) }
    return Drawing(listOf(Stroke(marks)))
}

private fun BrokenPicture.roundTrip(): BrokenPicture {
    val raw = checkpoint()
    return BrokenPicture.restore(raw).also { restored ->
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

private fun openSeat(g: BrokenPicture): BrokenPicture {
    val v = g.view()
    check(v.stage == Stage.CHAIN && v.step == Step.HANDOFF && v.actor != null)
    return g.act(v.revision, v.actor, Move.OPEN)
}

private fun submitDrawing(g0: BrokenPicture, drawing: Drawing): BrokenPicture {
    var g = g0
    var v = g.view()
    check(v.step == Step.PRIVATE && v.expecting == Expecting.DRAW)
    g = g.act(v.revision, v.actor, Move.SUBMIT_DRAWING, drawing = drawing)
    v = g.view()
    check(v.drawing == drawing && Move.NEXT in v.choices)
    return g.act(v.revision, v.actor, Move.NEXT)
}

private fun submitGuess(g0: BrokenPicture, guess: String): BrokenPicture {
    var g = g0
    var v = g.view()
    check(v.step == Step.PRIVATE && v.expecting == Expecting.GUESS)
    g = g.act(v.revision, v.actor, Move.SUBMIT_GUESS, guess = guess)
    v = g.view()
    check(v.promptOrText == guess.trim() && Move.NEXT in v.choices)
    return g.act(v.revision, v.actor, Move.NEXT)
}

private fun revealRound(g0: BrokenPicture): BrokenPicture {
    var g = g0
    var guard = 0
    while (g.view().stage == Stage.REVEAL) {
        require(++guard <= 64) { "Reveal did not finish" }
        val v = g.view()
        check(v.actor == null && Move.NEXT in v.choices)
        g = g.act(v.revision, null, Move.NEXT)
    }
    return g
}

private fun playToResults(initial: BrokenPicture): BrokenPicture {
    var g = initial
    var guard = 0
    while (g.view().stage != Stage.RESULTS) {
        require(++guard <= 20_000) { "Game did not finish" }
        val v = g.view()
        g = when (v.step) {
            Step.HANDOFF -> g.act(v.revision, v.actor, Move.OPEN)
            Step.PRIVATE -> if (Move.NEXT in v.choices) {
                g.act(v.revision, v.actor, Move.NEXT)
            } else if (v.expecting == Expecting.DRAW) {
                g.act(
                    v.revision,
                    v.actor,
                    Move.SUBMIT_DRAWING,
                    drawing = stroke(0.2f, 0.3f, 0.4f, 0.5f),
                )
            } else {
                g.act(v.revision, v.actor, Move.SUBMIT_GUESS, guess = "lab-guess-${v.linkIndex}")
            }
            Step.REVEAL_LINK -> g.act(v.revision, null, Move.NEXT)
            else -> error("Unexpected step ${v.step}")
        }
    }
    check(g.view().winners.isEmpty())
    return g
}

private fun setupTests() {
    listOf(Rules(), Rules(rounds = 2), Rules(rounds = 3)).forEach { rules ->
        BrokenPicture.start(roster(3), rules, 0).roundTrip()
        BrokenPicture.start(roster(12), rules, 3).roundTrip()
    }

    val base = roster(3)
    listOf<() -> Unit>(
        { BrokenPicture.start(roster(2), seed = 0) },
        { BrokenPicture.start(roster(13), seed = 0) },
        { BrokenPicture.start(base, Rules(rounds = 0), 0) },
        { BrokenPicture.start(base, Rules(rounds = 4), 0) },
        { BrokenPicture.start(listOf(Player("a", "Ada"), Player("a", "Bea"), Player("c", "Cy")), seed = 0) },
        { BrokenPicture.start(listOf(Player("a", "Ada"), Player("b", "ADA"), Player("c", "Cy")), seed = 0) },
        { BrokenPicture.start(listOf(Player("", "Ada"), Player("b", "Bea"), Player("c", "Cy")), seed = 0) },
        { BrokenPicture.start(listOf(Player("a", "  "), Player("b", "Bea"), Player("c", "Cy")), seed = 0) },
    ).forEach { rejected(it) }

    val mutable = roster(3).toMutableList()
    val game = BrokenPicture.start(mutable, Rules(rounds = 1), 9)
    mutable.clear()
    check(game.roster == roster(3))
    check(game.view().stage == Stage.CHAIN)
    check(game.view().actor != null)
    check(game.view().winners.isEmpty())
}

private fun documentedExample() {
    val players = listOf(Player("a", "Ada"), Player("b", "Bo"), Player("c", "Cy"))
    var a = BrokenPicture.start(players, Rules(rounds = 1), 0)
    var b = BrokenPicture.start(players, Rules(rounds = 1), 0)
    check(a.checkpoint() == b.checkpoint())

    a = openSeat(a)
    b = openSeat(b)
    check(a.view().actor == "a")
    check(a.view().expecting == Expecting.DRAW)
    check(a.view().promptOrText == "A robot watering flowers")
    val adaDraw = stroke(0.1f, 0.1f, 0.9f, 0.9f)
    a = submitDrawing(a, adaDraw)
    b = submitDrawing(b, adaDraw)
    check(a.checkpoint() == b.checkpoint())

    a = openSeat(a)
    b = openSeat(b)
    check(a.view().actor == "b" && a.view().expecting == Expecting.GUESS)
    check(a.view().drawing == adaDraw)
    a = submitGuess(a, "garden bot")
    b = submitGuess(b, "garden bot")

    a = openSeat(a)
    b = openSeat(b)
    check(a.view().actor == "c" && a.view().expecting == Expecting.DRAW)
    check(a.view().promptOrText == "garden bot")
    val cyDraw = stroke(0.2f, 0.8f, 0.8f, 0.2f)
    a = submitDrawing(a, cyDraw)
    b = submitDrawing(b, cyDraw)
    check(a.view().stage == Stage.REVEAL)
    check(a.checkpoint() == b.checkpoint())

    a = revealRound(a)
    b = revealRound(b)
    check(a.view().stage == Stage.RESULTS)
    check(a.view().winners.isEmpty())
    check(a.checkpoint() == b.checkpoint())
}

private fun drawingGuards() {
    var g = openSeat(BrokenPicture.start(roster(3), seed = 2))
    rejected { g.act(g.view().revision, g.view().actor, Move.SUBMIT_DRAWING, drawing = Drawing()) }
    rejected {
        g.act(
            g.view().revision,
            g.view().actor,
            Move.SUBMIT_DRAWING,
            drawing = Drawing(List(MAX_STROKES + 1) { Stroke(listOf(Mark(0f, 0f))) }),
        )
    }
    rejected {
        g.act(
            g.view().revision,
            g.view().actor,
            Move.SUBMIT_DRAWING,
            drawing = Drawing(listOf(Stroke(List(MAX_MARKS + 1) { Mark(0f, 0f) }))),
        )
    }
    rejected {
        g.act(
            g.view().revision,
            g.view().actor,
            Move.SUBMIT_DRAWING,
            drawing = Drawing(listOf(Stroke(listOf(Mark(1.5f, 0f))))),
        )
    }
    rejected { g.act(g.view().revision, g.view().actor, Move.SUBMIT_GUESS, guess = "nope") }
    rejected { g.act(g.view().revision, g.view().actor, Move.NEXT) }

    g = submitDrawing(g, stroke(0f, 0f, 1f, 1f))
    g = openSeat(g)
    rejected { g.act(g.view().revision, g.view().actor, Move.SUBMIT_GUESS, guess = "   ") }
    rejected { g.act(g.view().revision, g.view().actor, Move.SUBMIT_GUESS, guess = "x".repeat(MAX_GUESS + 1)) }
    rejected {
        g.act(g.view().revision, g.view().actor, Move.SUBMIT_DRAWING, drawing = stroke(0.1f, 0.2f))
    }
}

private fun interruptions() {
    var g = BrokenPicture.start(roster(3), Rules(rounds = 1), 11)
    val start = g.checkpoint()
    rejected { g.act(0, "p0", Move.SUBMIT_DRAWING, drawing = stroke(0f, 0f)) }
    rejected { g.act(0, null, Move.NEXT) }
    rejected { g.act(1, "p0", Move.OPEN) }
    check(g.checkpoint() == start)

    g = openSeat(g)
    check(g.view().promptOrText != null)
    val opened = g.checkpoint()
    g = g.pause()
    check(g.view().step == Step.COVERED && g.view().promptOrText == null && g.view().drawing == null)
    check(g.checkpoint() == opened)
    rejected { g.act(g.view().revision, "p0", Move.SUBMIT_DRAWING, drawing = stroke(0f, 1f)) }
    rejected { g.resume("p1") }
    g = g.resume(g.view().actor)
    check(g.view().promptOrText != null)

    g = submitDrawing(g, stroke(0.3f, 0.3f, 0.6f, 0.6f))
    g = openSeat(g)
    val midGuess = g.checkpoint()
    var restored = BrokenPicture.restore(midGuess)
    check(restored.view().step == Step.COVERED)
    check(restored.view().drawing == null)
    g = restored.resume(restored.view().actor)
    check(g.view().step == Step.PRIVATE && g.view().drawing != null)

    fun corrupt(from: String, to: String) {
        val changed = midGuess.replaceFirst(from, to)
        check(changed != midGuess)
        rejected { BrokenPicture.restore(changed) }
    }
    corrupt("\"version\":1", "\"version\":999")
    corrupt("\"game\":\"broken-picture\"", "\"game\":\"bussen\"")
    corrupt("\"rounds\":1", "\"rounds\":0")
    corrupt("OPEN", "TYPO")
    rejected { BrokenPicture.restore("{") }
    rejected { BrokenPicture.restore("x".repeat(512_001)) }
}

private fun replayMatrix() {
    for (n in 3..12) {
        for (seed in listOf(Int.MIN_VALUE, -1, 0, 1, 42, Int.MAX_VALUE)) {
            var a = BrokenPicture.start(roster(n), Rules(rounds = 1), seed)
            var b = BrokenPicture.start(roster(n), Rules(rounds = 1), seed)
            check(a.checkpoint() == b.checkpoint())
            a = playToResults(a)
            b = playToResults(b)
            check(a.view().stage == Stage.RESULTS)
            check(a.checkpoint() == b.checkpoint())
            check(a.view().winners.isEmpty())
            rejected { a.act(a.view().revision, null, Move.NEXT) }
        }
    }
}

private fun multiRound() {
    var g = BrokenPicture.start(roster(4), Rules(rounds = 2), 7)
    g = playToResults(g)
    check(g.view().stage == Stage.RESULTS)
    check(g.view().rounds == 2)
}

private fun v1CheckpointFixture() {
    var g = BrokenPicture.start(
        listOf(Player("a", "Ada"), Player("b", "Bo"), Player("c", "Cy")),
        Rules(rounds = 1),
        0,
    )
    g = openSeat(g)
    g = g.act(g.view().revision, "a", Move.SUBMIT_DRAWING, drawing = stroke(0.1f, 0.2f, 0.3f, 0.4f))
    val saved = g.checkpoint()
    val restored = BrokenPicture.restore(saved)
    check(restored.checkpoint() == saved)
    check(restored.view().step == Step.COVERED)
    g = restored.resume("a")
    check(g.view().drawing != null && Move.NEXT in g.view().choices)
}

fun main() {
    setupTests()
    documentedExample()
    drawingGuards()
    interruptions()
    v1CheckpointFixture()
    multiRound()
    replayMatrix()
    println("Broken Picture checks passed")
}

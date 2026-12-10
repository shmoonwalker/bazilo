package app.bazilo.games.wordcategories

private fun rejected(action: () -> Unit) {
    try {
        action()
    } catch (_: IllegalArgumentException) {
        return
    }
    error("Expected an invalid action or checkpoint")
}

private fun roster(n: Int) = List(n) { Player("p$it", "Player $it") }

private fun WordCategories.roundTrip(nowMs: Long = 0): WordCategories {
    val raw = checkpoint(nowMs)
    return WordCategories.restore(raw).also { restored ->
        check(restored.checkpoint(0) == raw)
        check(restored.view().step == Step.COVERED || restored.view().stage == Stage.RESULTS)
        if (restored.view().stage != Stage.RESULTS) {
            rejected { restored.act(restored.view().revision, restored.view().actor, Move.NEXT) }
            val opened = restored.resume(restored.view().actor)
            check(opened.view().step != Step.COVERED)
            check(opened.checkpoint(0) == raw)
        }
    }
}

private fun openRound(g: WordCategories, nowMs: Long = 1_000): WordCategories {
    val v = g.view()
    check(v.stage == Stage.ROUND && v.step == Step.HANDOFF && v.actor == null)
    return g.act(v.revision, null, Move.OPEN, nowMs)
}

private fun stopWriting(g: WordCategories, nowMs: Long = 2_000): WordCategories {
    val v = g.view()
    check(v.step == Step.WRITING)
    return g.act(v.revision, null, Move.STOP, nowMs)
}

private fun enterAnswers(g0: WordCategories, answers: List<String>, nowMs: Long = 3_000): WordCategories {
    var g = g0
    var v = g.view()
    check(v.step == Step.HANDOFF && v.stage == Stage.COLLECT && v.actor != null)
    g = g.act(v.revision, v.actor, Move.OPEN, nowMs)
    v = g.view()
    check(v.step == Step.PRIVATE && v.myAnswers.size == answers.size)
    for ((i, text) in answers.withIndex()) {
        g = g.act(g.view().revision, g.view().actor, Move.SET_ANSWER, nowMs, categoryIndex = i, text = text)
    }
    v = g.view()
    check(v.myAnswers == answers.map { it.trim() })
    g = g.act(v.revision, v.actor, Move.NEXT, nowMs)
    return g
}

private fun confirmAllCategories(g0: WordCategories): WordCategories {
    var g = g0
    while (g.view().step == Step.JUDGE) {
        val v = g.view()
        g = g.act(v.revision, null, Move.CONFIRM)
    }
    return g
}

/** Deterministic full play: Stop, patterned answers, accept-all judging. */
private fun playToResults(initial: WordCategories): WordCategories {
    var g = initial
    var guard = 0
    while (g.view().stage != Stage.RESULTS) {
        require(++guard <= 50_000) { "Game did not finish" }
        val v = g.view()
        g = when (v.step) {
            Step.HANDOFF -> g.act(v.revision, v.actor, Move.OPEN, nowMs = guard.toLong())
            Step.WRITING -> g.act(v.revision, null, Move.STOP, nowMs = guard.toLong())
            Step.PRIVATE -> {
                val letter = v.letter!!
                var next = g
                for (i in v.categories.indices) {
                    val word = "$letter${v.actor}$i"
                    next = next.act(
                        next.view().revision,
                        next.view().actor,
                        Move.SET_ANSWER,
                        nowMs = guard.toLong(),
                        categoryIndex = i,
                        text = word,
                    )
                }
                next.act(next.view().revision, next.view().actor, Move.NEXT, nowMs = guard.toLong())
            }
            Step.JUDGE -> g.act(v.revision, null, Move.CONFIRM)
            Step.FEEDBACK -> g.act(v.revision, null, Move.NEXT)
            else -> error("Unexpected step ${v.step}")
        }
    }
    check(g.view().winners.isNotEmpty())
    return g
}

private fun setupTests() {
    listOf(
        Rules(),
        Rules(rounds = 1, categoryCount = 4, timerSec = 30, stopEarly = false, easyLetters = false),
        Rules(rounds = 5, categoryCount = 8, timerSec = 180, stopEarly = true, easyLetters = true),
    ).forEach { rules ->
        WordCategories.start(roster(2), rules, 0).roundTrip()
        WordCategories.start(roster(12), rules, 3).roundTrip()
    }

    val base = roster(2)
    listOf<() -> Unit>(
        { WordCategories.start(roster(1), seed = 0) },
        { WordCategories.start(roster(13), seed = 0) },
        { WordCategories.start(base, Rules(rounds = 0), 0) },
        { WordCategories.start(base, Rules(rounds = 6), 0) },
        { WordCategories.start(base, Rules(categoryCount = 3), 0) },
        { WordCategories.start(base, Rules(categoryCount = 9), 0) },
        { WordCategories.start(base, Rules(timerSec = 29), 0) },
        { WordCategories.start(base, Rules(timerSec = 181), 0) },
        { WordCategories.start(listOf(Player("a", "Ada"), Player("a", "Bea")), seed = 0) },
        { WordCategories.start(listOf(Player("a", "Ada"), Player("b", "ADA")), seed = 0) },
        { WordCategories.start(listOf(Player("", "Ada"), Player("b", "Bea")), seed = 0) },
        { WordCategories.start(listOf(Player("a", "  "), Player("b", "Bea")), seed = 0) },
    ).forEach { rejected(it) }

    val mutable = roster(3).toMutableList()
    val game = WordCategories.start(mutable, Rules(rounds = 1), 9)
    mutable.clear()
    check(game.roster == roster(3))
    check(game.view().stage == Stage.ROUND && game.view().actor == null)
    check(game.view().standings.all { it.score == 0 })
}

private fun documentedExample() {
    val players = listOf(Player("a", "Ada"), Player("b", "Bea"), Player("c", "Cy"))
    val rules = Rules(rounds = 1, categoryCount = 4, timerSec = 60, stopEarly = true, easyLetters = true)
    var a = WordCategories.start(players, rules, 1)
    var b = WordCategories.start(players, rules, 1)
    check(a.checkpoint(0) == b.checkpoint(0))

    a = openRound(a, 1_000)
    b = openRound(b, 1_000)
    check(a.view().letter == 'W')
    check(a.view().categories.map { it.label } == listOf("Food", "Movie or show", "Country", "Object"))
    check(a.view().remainingMs == 60_000)
    check(a.checkpoint(1_000) == b.checkpoint(1_000))

    a = stopWriting(a, 2_000)
    b = stopWriting(b, 2_000)
    check(a.view().stage == Stage.COLLECT && a.view().step == Step.HANDOFF && a.view().actor == "a")

    a = enterAnswers(a, listOf("Waffles", "Wonder Woman", "Wales", "Wheel"))
    b = enterAnswers(b, listOf("Waffles", "Wonder Woman", "Wales", "Wheel"))
    a = enterAnswers(a, listOf("Waffles", "WandaVision", "Wales", "Window"))
    b = enterAnswers(b, listOf("Waffles", "WandaVision", "Wales", "Window"))
    a = enterAnswers(a, listOf("Wrap", "Wall-E", "", "Wheel"))
    b = enterAnswers(b, listOf("Wrap", "Wall-E", "", "Wheel"))
    check(a.view().step == Step.JUDGE && a.view().categoryIndex == 0)
    check(a.checkpoint(0) == b.checkpoint(0))

    // Wrong letter rejected at entry:
    var bad = WordCategories.start(players, rules, 1)
    bad = openRound(bad)
    bad = stopWriting(bad)
    bad = bad.act(bad.view().revision, "a", Move.OPEN, 3_000)
    rejected { bad.act(bad.view().revision, "a", Move.SET_ANSWER, 3_000, 0, "Pizza") }

    fun confirm(g0: WordCategories): WordCategories {
        val v = g0.view()
        return g0.act(v.revision, null, Move.CONFIRM)
    }

    a = confirm(a) // food
    b = confirm(b)
    a = confirm(a) // movie
    b = confirm(b)
    a = confirm(a) // country
    b = confirm(b)
    a = confirm(a) // object → results
    b = confirm(b)
    check(a.view().stage == Stage.RESULTS)
    check(a.view().standings.map { it.score } == listOf(5, 6, 5))
    check(a.view().winners == listOf("b"))
    check(a.checkpoint(0) == b.checkpoint(0))
}

private fun timerAndStop() {
    val rules = Rules(rounds = 1, categoryCount = 4, timerSec = 30, stopEarly = false)
    var g = WordCategories.start(roster(2), rules, 7)
    g = openRound(g, 0)
    check(g.view().remainingMs == 30_000)
    rejected { g.act(g.view().revision, null, Move.STOP, 1_000) }
    g = g.tick(10_000)
    check(g.view().step == Step.WRITING && g.view().remainingMs == 20_000)
    val paused = g.pause(15_000)
    check(paused.view().step == Step.COVERED)
    check(WordCategories.restore(paused.checkpoint(15_000)).view().step == Step.COVERED)
    g = paused.resume(null)
    g = g.tick(15_000) // arm
    g = g.tick(15_000 + 20_000)
    check(g.view().stage == Stage.COLLECT && g.view().step == Step.HANDOFF)
}

private fun interruptions() {
    var g = WordCategories.start(roster(2), Rules(rounds = 1, categoryCount = 4), 11)
    val start = g.checkpoint(0)
    rejected { g.act(0, "p0", Move.SET_ANSWER, text = "A") }
    rejected { g.act(0, null, Move.NEXT) }
    rejected { g.act(1, null, Move.OPEN) }
    check(g.checkpoint(0) == start)

    g = openRound(g, 100)
    g = stopWriting(g, 200)
    g = g.act(g.view().revision, "p0", Move.OPEN, 300)
    check(g.view().step == Step.PRIVATE && g.view().myAnswers.all { it.isEmpty() })
    val L = g.view().letter!!
    g = g.act(g.view().revision, "p0", Move.SET_ANSWER, 300, 0, "${L}nswer")
    check(g.view().myAnswers[0] == "${L}nswer")
    val midPrivate = g.checkpoint(300)
    var restored = WordCategories.restore(midPrivate)
    check(restored.view().step == Step.COVERED)
    check(restored.view().myAnswers.isEmpty())
    rejected { restored.resume("p1") }
    g = restored.resume("p0")
    check(g.view().myAnswers[0] == "${L}nswer")

    fun fillSeat(g0: WordCategories, id: String): WordCategories {
        var x = g0
        if (x.view().step == Step.HANDOFF) x = x.act(x.view().revision, id, Move.OPEN, 400)
        val let = x.view().letter!!
        for (i in x.view().categories.indices) {
            x = x.act(x.view().revision, id, Move.SET_ANSWER, 400, i, "$let$id$i")
        }
        return x.act(x.view().revision, id, Move.NEXT, 400)
    }
    g = fillSeat(g, "p0")
    g = fillSeat(g, "p1")
    check(g.view().step == Step.JUDGE)
    g = g.act(g.view().revision, null, Move.REJECT, targetId = "p0")
    check(g.view().judgeRows.first { it.playerId == "p0" }.rejected)
    g = g.act(g.view().revision, null, Move.REJECT, targetId = "p0")
    check(!g.view().judgeRows.first { it.playerId == "p0" }.rejected)
    val midJudge = g.checkpoint(0)
    restored = WordCategories.restore(midJudge)
    check(restored.view().step == Step.COVERED)
    g = restored.resume(null)
    check(g.view().step == Step.JUDGE)

    fun corrupt(from: String, to: String) {
        val changed = midJudge.replaceFirst(from, to)
        check(changed != midJudge)
        rejected { WordCategories.restore(changed) }
    }
    corrupt("\"version\":1", "\"version\":999")
    corrupt("\"game\":\"word-categories\"", "\"game\":\"bussen\"")
    corrupt("\"rounds\":1", "\"rounds\":0")
    corrupt("OPEN", "TYPO")
    rejected { WordCategories.restore("{") }
    rejected { WordCategories.restore("x".repeat(128_001)) }
}

private fun replayMatrix() {
    for (n in 2..12) {
        for (seed in listOf(Int.MIN_VALUE, -1, 0, 5, 42, Int.MAX_VALUE)) {
            val rules = Rules(rounds = 1, categoryCount = 4, timerSec = 60, stopEarly = true)
            var a = WordCategories.start(roster(n), rules, seed)
            var b = WordCategories.start(roster(n), rules, seed)
            check(a.checkpoint(0) == b.checkpoint(0))
            a = playToResults(a)
            b = playToResults(b)
            check(a.view().stage == Stage.RESULTS)
            check(a.checkpoint(0) == b.checkpoint(0))
            check(a.view().winners.isNotEmpty())
            rejected { a.act(a.view().revision, null, Move.NEXT) }
        }
    }
}

private fun v1CheckpointFixture() {
    var g = WordCategories.start(
        listOf(Player("a", "Ada"), Player("b", "Bea")),
        Rules(rounds = 1, categoryCount = 4),
        1,
    )
    g = openRound(g, 50)
    g = stopWriting(g, 60)
    g = g.act(g.view().revision, "a", Move.OPEN, 70)
    g = g.act(g.view().revision, "a", Move.SET_ANSWER, 70, 0, "Waffles")
    val saved = g.checkpoint(70)
    val restored = WordCategories.restore(saved)
    check(restored.checkpoint(0) == saved)
    check(restored.view().step == Step.COVERED)
    g = restored.resume("a")
    check(g.view().myAnswers[0] == "Waffles")
}

fun main() {
    setupTests()
    documentedExample()
    timerAndStop()
    interruptions()
    v1CheckpointFixture()
    replayMatrix()
    println("Word Categories checks passed")
}

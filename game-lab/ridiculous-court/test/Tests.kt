package app.bazilo.games.ridiculouscourt

private fun rejected(action: () -> Unit) {
    try {
        action()
    } catch (_: IllegalArgumentException) {
        return
    }
    error("Expected an invalid action or checkpoint")
}

private fun roster(n: Int) = List(n) { Player("p$it", "Player $it") }

private fun RidiculousCourt.roundTrip(): RidiculousCourt {
    val raw = checkpoint()
    return RidiculousCourt.restore(raw).also { restored ->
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

private fun next(g0: RidiculousCourt): RidiculousCourt {
    val v = g0.view()
    return g0.act(v.revision, v.actor, Move.NEXT)
}

private fun openVote(g0: RidiculousCourt): RidiculousCourt {
    val v = g0.view()
    check(v.step == Step.HANDOFF && v.actor != null)
    return g0.act(v.revision, v.actor, Move.OPEN)
}

private fun ballot(g0: RidiculousCourt, guilty: Boolean): RidiculousCourt {
    var g = openVote(g0)
    val v = g.view()
    check(v.step == Step.BALLOT)
    val move = if (guilty) Move.GUILTY else Move.NOT_GUILTY
    return g.act(v.revision, v.actor, move)
}

/** Drive briefs/speeches then every juror votes not guilty. */
private fun playCaseNotGuilty(g0: RidiculousCourt): RidiculousCourt {
    var g = g0
    check(g.view().step == Step.BRIEF)
    g = next(g)
    check(g.view().step == Step.PROSECUTION)
    g = next(g)
    check(g.view().step == Step.DEFENCE)
    g = next(g)
    while (g.view().step == Step.HANDOFF) {
        g = ballot(g, guilty = false)
    }
    check(g.view().step == Step.FEEDBACK)
    return g
}

private fun playToResults(initial: RidiculousCourt): RidiculousCourt {
    var g = initial
    var guard = 0
    while (g.view().stage != Stage.RESULTS) {
        require(++guard <= 20_000) { "Game did not finish" }
        val v = g.view()
        g = when (v.step) {
            Step.BRIEF, Step.PROSECUTION, Step.DEFENCE, Step.FEEDBACK ->
                g.act(v.revision, v.actor, Move.NEXT)
            Step.HANDOFF -> g.act(v.revision, v.actor, Move.OPEN)
            Step.BALLOT -> {
                // Alternate votes by revision for variety while staying deterministic.
                val move = if (v.revision % 2 == 0) Move.GUILTY else Move.NOT_GUILTY
                g.act(v.revision, v.actor, move)
            }
            else -> error("Unexpected step ${v.step}")
        }
    }
    check(g.view().winners.isNotEmpty())
    return g
}

private fun setupTests() {
    listOf(Rules(), Rules(cases = 3), Rules(cases = 12)).forEach { rules ->
        RidiculousCourt.start(roster(3), rules, 0).roundTrip()
        RidiculousCourt.start(roster(12), rules.copy(cases = minOf(rules.cases, 12)), 3).roundTrip()
    }

    val base = roster(3)
    listOf<() -> Unit>(
        { RidiculousCourt.start(roster(2), seed = 0) },
        { RidiculousCourt.start(roster(13), seed = 0) },
        { RidiculousCourt.start(base, Rules(cases = 2), 0) },
        { RidiculousCourt.start(base, Rules(cases = 13), 0) },
        { RidiculousCourt.start(listOf(Player("a", "Ada"), Player("a", "Bea"), Player("c", "Cy")), seed = 0) },
        { RidiculousCourt.start(listOf(Player("a", "Ada"), Player("b", "ADA"), Player("c", "Cy")), seed = 0) },
        { RidiculousCourt.start(listOf(Player("", "Ada"), Player("b", "Bea"), Player("c", "Cy")), seed = 0) },
        { RidiculousCourt.start(listOf(Player("a", "  "), Player("b", "Bea"), Player("c", "Cy")), seed = 0) },
    ).forEach { rejected(it) }

    val mutable = roster(4).toMutableList()
    val game = RidiculousCourt.start(mutable, Rules(cases = 4), 9)
    mutable.clear()
    check(game.roster == roster(4))
    check(game.view().stage == Stage.CASE && game.view().step == Step.BRIEF)
    check(game.view().actor == null)
    check(game.view().standings.all { it.points == 0 })
}

private fun documentedExample() {
    val players = listOf(Player("a", "Ada"), Player("b", "Bo"), Player("c", "Cy"))
    val rules = Rules(cases = 3)
    var a = RidiculousCourt.start(players, rules, 1)
    var b = RidiculousCourt.start(players, rules, 1)
    check(a.checkpoint() == b.checkpoint())
    check(a.view().charge == "Giving life advice to houseplants")
    check(a.view().defendantId == "a")
    check(a.view().prosecutorId == "b")

    a = next(a)
    b = next(b)
    check(a.view().step == Step.PROSECUTION && a.view().actor == "b")
    a = next(a)
    b = next(b)
    check(a.view().step == Step.DEFENCE && a.view().actor == "a")
    a = next(a)
    b = next(b)
    check(a.view().step == Step.HANDOFF && a.view().actor == "c")
    a = ballot(a, guilty = false)
    b = ballot(b, guilty = false)
    check(a.view().step == Step.FEEDBACK)
    check(a.view().guiltyCount == 0 && a.view().notGuiltyCount == 1)
    check(a.view().awardedId == "a")
    check(a.view().standings.map { it.points } == listOf(1, 0, 0))
    check(a.checkpoint() == b.checkpoint())

    a = next(a)
    check(a.view().step == Step.BRIEF && a.view().caseNumber == 2)
}

private fun contentPack() {
    val charges = EnglishContent.charges
    check(charges.size >= 40)
    check(charges.distinctBy { it.id }.size == charges.size)
    check(charges.distinctBy { it.text }.size == charges.size)
    check(charges.all { it.id.isNotBlank() && it.text.isNotBlank() })
    check(charges.none { it.text.contains("bet", ignoreCase = true) })
    check(charges.none { it.text.contains("drink", ignoreCase = true) })
    check(charges.none { it.text.contains("wager", ignoreCase = true) })
}

private fun interruptions() {
    var g = RidiculousCourt.start(roster(3), Rules(cases = 3), 11)
    val start = g.checkpoint()
    rejected { g.act(0, "p0", Move.OPEN) }
    rejected { g.act(0, "p0", Move.NEXT) }
    rejected { g.act(1, null, Move.NEXT) }
    check(g.checkpoint() == start)

    g = next(g) // prosecution
    g = next(g) // defence
    g = next(g) // first handoff
    check(g.view().step == Step.HANDOFF && g.view().actor != null)
    g = openVote(g)
    check(g.view().choices.toSet() == setOf(Move.GUILTY, Move.NOT_GUILTY))
    val opened = g.checkpoint()
    g = g.pause()
    check(g.view().step == Step.COVERED)
    check(g.view().charge == null)
    check(g.view().standings.isEmpty())
    check(g.view().choices.isEmpty())
    check(g.checkpoint() == opened)
    rejected { g.act(g.view().revision, g.view().actor, Move.GUILTY) }
    rejected { g.resume("wrong") }
    g = g.resume(g.view().actor)
    check(g.view().step == Step.BALLOT)
    g = g.act(g.view().revision, g.view().actor, Move.GUILTY)

    // Mid-ballot restore covers secrets.
    if (g.view().step == Step.HANDOFF) {
        g = openVote(g)
        val mid = g.checkpoint()
        var restored = RidiculousCourt.restore(mid)
        check(restored.view().step == Step.COVERED)
        check(restored.view().charge == null)
        check(restored.view().choices.isEmpty())
        g = restored.resume(restored.view().actor)
        check(g.view().step == Step.BALLOT)
    }

    fun corrupt(from: String, to: String) {
        val changed = opened.replaceFirst(from, to)
        check(changed != opened)
        rejected { RidiculousCourt.restore(changed) }
    }
    corrupt("\"version\":1", "\"version\":999")
    corrupt("\"game\":\"ridiculous-court\"", "\"game\":\"bussen\"")
    corrupt("\"cases\":3", "\"cases\":0")
    corrupt("OPEN", "TYPO")
    rejected { RidiculousCourt.restore("{") }
    rejected { RidiculousCourt.restore("x".repeat(128_001)) }
}

private fun pauseRestoreCoversSecrets() {
    var g = RidiculousCourt.start(roster(4), Rules(cases = 3), 7)
    g = playCaseNotGuilty(g)
    check(g.view().step == Step.FEEDBACK)
    val feedback = g.checkpoint()
    var restored = RidiculousCourt.restore(feedback)
    check(restored.view().step == Step.COVERED)
    check(restored.view().guiltyCount == null)
    g = restored.resume(null)
    check(g.view().step == Step.FEEDBACK)
    check(g.view().guiltyCount != null)

    g = next(g)
    g = next(g)
    g = next(g)
    g = next(g) // into vote
    g = openVote(g)
    val liveBallot = g.view()
    check(liveBallot.step == Step.BALLOT && liveBallot.choices.isNotEmpty())
    restored = RidiculousCourt.restore(g.checkpoint())
    check(restored.view().step == Step.COVERED)
    check(restored.view().choices.isEmpty())
    check(restored.view().charge == null)
    rejected { restored.act(restored.view().revision, restored.view().actor, Move.GUILTY) }
}

private fun replayMatrix() {
    for (n in 3..12) {
        for (seed in listOf(Int.MIN_VALUE, -1, 0, 5, 42, Int.MAX_VALUE)) {
            val rules = Rules(cases = n.coerceIn(3, 12))
            var a = RidiculousCourt.start(roster(n), rules, seed)
            var b = RidiculousCourt.start(roster(n), rules, seed)
            check(a.checkpoint() == b.checkpoint())
            a = playToResults(a)
            b = playToResults(b)
            check(a.view().stage == Stage.RESULTS)
            check(a.checkpoint() == b.checkpoint())
            check(a.view().winners.isNotEmpty())
            rejected { a.act(a.view().revision, null, Move.NEXT) }
        }
    }
    val same = RidiculousCourt.start(roster(3), Rules(cases = 3), 42).let { playToResults(it).checkpoint() }
    val other = RidiculousCourt.start(roster(3), Rules(cases = 3), 43).let { playToResults(it).checkpoint() }
    check(same != other)
}

private fun independentForks() {
    val ready = RidiculousCourt.start(roster(3), Rules(cases = 3), 99)
    var path = playCaseNotGuilty(ready)
    val mid = path.checkpoint()
    var fork = RidiculousCourt.restore(mid).resume(null)
    check(fork.view().step == Step.FEEDBACK)
    path = next(path)
    fork = next(fork)
    check(path.checkpoint() == fork.checkpoint())
}

fun main() {
    setupTests()
    documentedExample()
    contentPack()
    interruptions()
    pauseRestoreCoversSecrets()
    replayMatrix()
    independentForks()
    println("Ridiculous Court: all checks passed")
}

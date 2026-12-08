package app.bazilo.games.hiddentreasure

private fun rejected(action: () -> Unit) {
    try {
        action()
    } catch (_: IllegalArgumentException) {
        return
    }
    error("Expected an invalid action or checkpoint")
}

private fun roster(n: Int) = List(n) { Player("p$it", "Player $it") }

private fun balancedTeams(n: Int): List<Team> {
    require(n in 4..12 && n % 2 == 0)
    val half = n / 2
    return listOf(
        Team("alpha", "Alpha", (0 until half).map { "p$it" }),
        Team("beta", "Beta", (half until n).map { "p$it" }),
    )
}

/** Odd counts put the extra seat on Beta so both sides stay ≥2. */
private fun teamsFor(n: Int): List<Team> {
    require(n in 4..12)
    if (n % 2 == 0) return balancedTeams(n)
    val alphaSize = n / 2
    return listOf(
        Team("alpha", "Alpha", (0 until alphaSize).map { "p$it" }),
        Team("beta", "Beta", (alphaSize until n).map { "p$it" }),
    )
}

private fun HiddenTreasure.roundTrip(): HiddenTreasure {
    val raw = checkpoint()
    return HiddenTreasure.restore(raw).also { restored ->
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

private fun stash(initial: HiddenTreasure, holderId: String): HiddenTreasure {
    var g = initial
    var v = g.view()
    check(v.stage == Stage.HIDE && v.step == Step.HANDOFF)
    g = g.act(v.revision, v.actor, Move.OPEN)
    v = g.view()
    check(v.myHolder == null && Move.STASH in v.choices && holderId in v.targets)
    g = g.act(v.revision, v.actor, Move.STASH, holderId)
    v = g.view()
    check(v.myHolder == holderId)
    g = g.act(v.revision, v.actor, Move.NEXT)
    check(g.view().stage == Stage.GUESS && g.view().holderId == null)
    return g
}

private fun call(initial: HiddenTreasure, move: Move, targetId: String): HiddenTreasure {
    val v = initial.view()
    check(v.stage == Stage.GUESS && v.step == Step.CHOICE)
    check(move in v.choices && targetId in v.targets)
    return initial.act(v.revision, null, move, targetId)
}

private fun nextFeedback(initial: HiddenTreasure): HiddenTreasure {
    val v = initial.view()
    check(v.step == Step.FEEDBACK)
    return initial.act(v.revision, v.actor, Move.NEXT)
}

private fun finishRound(initial: HiddenTreasure): HiddenTreasure {
    var g = initial
    while (g.view().stage == Stage.GUESS) {
        check(g.view().step == Step.FEEDBACK || g.view().found != null)
        g = nextFeedback(g)
    }
    check(g.view().stage == Stage.ROUND)
    return g
}

private fun setupTests() {
    listOf(
        Rules(),
        Rules(rounds = 1, emptyLimit = 1),
        Rules(rounds = 5, emptyLimit = 5),
    ).forEach { rules ->
        HiddenTreasure.start(roster(4), balancedTeams(4), rules, 0).roundTrip()
        HiddenTreasure.start(roster(12), balancedTeams(12), rules, 3).roundTrip()
    }

    val players = roster(4)
    val teams = balancedTeams(4)
    listOf<() -> Unit>(
        { HiddenTreasure.start(roster(3), teamsFor(4).take(2), seed = 0) },
        { HiddenTreasure.start(roster(13), teamsFor(12), seed = 0) },
        { HiddenTreasure.start(players, teams, Rules(rounds = 0), 0) },
        { HiddenTreasure.start(players, teams, Rules(rounds = 6), 0) },
        { HiddenTreasure.start(players, teams, Rules(emptyLimit = 0), 0) },
        { HiddenTreasure.start(players, teams, Rules(emptyLimit = 6), 0) },
        { HiddenTreasure.start(listOf(Player("a", "Ada"), Player("b", "Bea"), Player("c", "Cy"), Player("a", "Dee")), teams, seed = 0) },
        { HiddenTreasure.start(listOf(Player("a", "Ada"), Player("b", "Bea"), Player("c", "ADA"), Player("d", "Dee")), teams, seed = 0) },
        { HiddenTreasure.start(players, listOf(teams[0]), seed = 0) },
        {
            HiddenTreasure.start(
                players,
                listOf(
                    Team("alpha", "Alpha", listOf("p0")),
                    Team("beta", "Beta", listOf("p1", "p2", "p3")),
                ),
                seed = 0,
            )
        },
        {
            HiddenTreasure.start(
                players,
                listOf(
                    Team("p0", "Alpha", listOf("p0", "p1")),
                    Team("beta", "Beta", listOf("p2", "p3")),
                ),
                seed = 0,
            )
        },
        {
            HiddenTreasure.start(
                players,
                listOf(
                    Team("alpha", "Alpha", listOf("p0", "p1")),
                    Team("beta", "Beta", listOf("p2")),
                ),
                seed = 0,
            )
        },
    ).forEach { rejected(it) }

    val mutablePlayers = roster(4).toMutableList()
    val mutableTeams = balancedTeams(4).toMutableList()
    val game = HiddenTreasure.start(mutablePlayers, mutableTeams, Rules(rounds = 1), 9)
    mutablePlayers.clear()
    mutableTeams.clear()
    check(game.roster == roster(4))
    check(game.teams == balancedTeams(4))
    check(game.view().round == 1)
    check(game.view().stage == Stage.HIDE)
}

private fun documentedExample() {
    val players = listOf(
        Player("a", "Ada"),
        Player("b", "Bea"),
        Player("c", "Cy"),
        Player("d", "Dee"),
    )
    val teams = listOf(
        Team("alpha", "Alpha", listOf("a", "b")),
        Team("beta", "Beta", listOf("c", "d")),
    )
    val rules = Rules(rounds = 1, emptyLimit = 3)
    var a = HiddenTreasure.start(players, teams, rules, 1)
    var b = HiddenTreasure.start(players, teams, rules, 1)
    check(a.checkpoint() == b.checkpoint())
    check(a.view().hidingTeamId == "beta")
    check(a.view().actor == "c")

    a = stash(a, "d")
    b = stash(b, "d")
    check(a.checkpoint() == b.checkpoint())
    check(a.view().remaining == listOf("c", "d"))
    check(a.view().holderId == null)

    a = call(a, Move.EMPTY, "c")
    b = call(b, Move.EMPTY, "c")
    check(a.view().step == Step.FEEDBACK)
    check(a.view().eliminated == listOf("c"))
    check(a.view().found == null)
    a = nextFeedback(a)
    b = nextFeedback(b)

    a = call(a, Move.TREASURE, "d")
    b = call(b, Move.TREASURE, "d")
    check(a.view().found == true)
    check(a.view().holderId == "d")
    check(a.view().awards == mapOf("alpha" to 1))
    a = nextFeedback(a)
    b = nextFeedback(b)
    check(a.view().stage == Stage.ROUND)
    check(a.view().standings.map { it.points } == listOf(1, 0))
    check(a.checkpoint() == b.checkpoint())
    a = a.act(a.view().revision, null, Move.NEXT)
    check(a.view().stage == Stage.RESULTS)
    check(a.view().winners == listOf("alpha"))
    rejected { a.act(a.view().revision, null, Move.NEXT) }
}

private fun interruptions() {
    val players = roster(4)
    val teams = balancedTeams(4)
    var g = HiddenTreasure.start(players, teams, Rules(rounds = 1, emptyLimit = 3), 11)
    val start = g.checkpoint()
    val captain = requireNotNull(g.view().actor)
    rejected { g.act(0, captain, Move.STASH, "p0") }
    rejected { g.act(0, null, Move.TREASURE, "p0") }
    rejected { g.act(1, captain, Move.OPEN) }
    check(g.checkpoint() == start)

    g = g.act(0, captain, Move.OPEN)
    val opened = g.checkpoint()
    g = g.pause()
    check(g.view().step == Step.COVERED && g.view().myHolder == null && g.view().remaining.isEmpty())
    check(g.checkpoint() == opened)
    rejected { g.act(g.view().revision, captain, Move.STASH, "p0") }
    rejected { g.resume("nope") }
    g = g.resume(captain)
    val holder = g.view().targets.first { it != captain }
    g = g.act(g.view().revision, captain, Move.STASH, holder)
    check(g.view().myHolder == holder)

    val midStash = g.checkpoint()
    var restored = HiddenTreasure.restore(midStash)
    check(restored.view().step == Step.COVERED)
    check(restored.view().myHolder == null)
    g = restored.resume(captain)
    check(g.view().myHolder == holder)
    g = g.act(g.view().revision, captain, Move.NEXT)
    check(g.view().stage == Stage.GUESS && g.view().holderId == null)

    val midGuess = g.checkpoint()
    restored = HiddenTreasure.restore(midGuess)
    check(restored.view().step == Step.COVERED)
    check(restored.view().remaining.isEmpty())
    g = restored.resume(null)
    check(g.view().holderId == null)
    g = call(g, Move.TREASURE, holder)
    g = finishRound(g)
    restored = g.roundTrip()
    check(restored.view().step == Step.COVERED)
    g = restored.resume(null)
    g = g.act(g.view().revision, null, Move.NEXT)
    check(g.view().stage == Stage.RESULTS)
    check(g.roundTrip().view().stage == Stage.RESULTS)

    rejected { HiddenTreasure.restore("{") }
    rejected {
        HiddenTreasure.restore(
            """{"version":1,"game":"horse-race","players":[],"teams":[],"rules":{},"seed":0,"events":[]}""",
        )
    }
    rejected { HiddenTreasure.restore("x".repeat(128_001)) }
}

private fun scoringPaths() {
    val players = listOf(
        Player("a", "Ada"),
        Player("b", "Bea"),
        Player("c", "Cy"),
        Player("d", "Dee"),
    )
    val teams = listOf(
        Team("alpha", "Alpha", listOf("a", "b")),
        Team("beta", "Beta", listOf("c", "d")),
    )

    // Clean treasure on seed 1 (Beta hides): +2 to Alpha.
    var g = stash(HiddenTreasure.start(players, teams, Rules(rounds = 1), 1), "d")
    g = call(g, Move.TREASURE, "d")
    check(g.view().awards == mapOf("alpha" to 2))

    // Empty on holder → miss, Beta +1.
    g = stash(HiddenTreasure.start(players, teams, Rules(rounds = 1), 1), "d")
    g = call(g, Move.EMPTY, "d")
    check(g.view().found == false)
    check(g.view().awards == mapOf("beta" to 1))

    // Wrong treasure → miss.
    g = stash(HiddenTreasure.start(players, teams, Rules(rounds = 1), 1), "d")
    g = call(g, Move.TREASURE, "c")
    check(g.view().found == false)
    check(g.view().awards == mapOf("beta" to 1))

    // Empty then Treasure on last fist → +1; roles flip next round.
    g = stash(HiddenTreasure.start(players, teams, Rules(rounds = 2, emptyLimit = 3), 1), "d")
    g = call(g, Move.EMPTY, "c")
    check(g.view().found == null)
    g = nextFeedback(g)
    check(g.view().choices == listOf(Move.TREASURE))
    g = call(g, Move.TREASURE, "d")
    check(g.view().found == true)
    check(g.view().awards == mapOf("alpha" to 1))
    g = nextFeedback(g)
    g = g.act(g.view().revision, null, Move.NEXT)
    check(g.view().stage == Stage.HIDE)
    check(g.view().hidingTeamId == "alpha")
    check(g.view().actor == "a")

    // Miss keeps hiders.
    g = stash(HiddenTreasure.start(players, teams, Rules(rounds = 2), 1), "c")
    g = call(g, Move.TREASURE, "d")
    g = nextFeedback(g)
    g = g.act(g.view().revision, null, Move.NEXT)
    check(g.view().hidingTeamId == "beta")

    // Empty allowance exhausted → only Treasure.
    g = HiddenTreasure.start(
        roster(6),
        listOf(
            Team("alpha", "Alpha", listOf("p0", "p1", "p2")),
            Team("beta", "Beta", listOf("p3", "p4", "p5")),
        ),
        Rules(rounds = 1, emptyLimit = 1),
        2,
    )
    val cap = g.view().actor!!
    val hiding = requireNotNull(g.view().hidingTeamId)
    val members = g.teams.first { it.id == hiding }.members
    val holder = members.last()
    g = stash(g, holder)
    val emptyTarget = g.view().remaining.first { it != holder }
    g = call(g, Move.EMPTY, emptyTarget)
    g = nextFeedback(g)
    check(g.view().choices == listOf(Move.TREASURE))
    check(Move.EMPTY !in g.view().choices)
}

private fun replayMatrix() {
    val seeds = listOf(Int.MIN_VALUE, -1, 0, 5, 42, Int.MAX_VALUE)
    for (n in 4..12) {
        val players = roster(n)
        val teams = teamsFor(n)
        for (seed in seeds) {
            var a = HiddenTreasure.start(players, teams, Rules(rounds = 1, emptyLimit = 3), seed)
            var b = HiddenTreasure.start(players, teams, Rules(rounds = 1, emptyLimit = 3), seed)
            check(a.checkpoint() == b.checkpoint())
            val holder = a.view().let { v ->
                val cap = v.actor!!
                a = a.act(v.revision, cap, Move.OPEN)
                b = b.act(v.revision, cap, Move.OPEN)
                val pick = a.view().targets.first()
                a = a.act(a.view().revision, cap, Move.STASH, pick)
                b = b.act(b.view().revision, cap, Move.STASH, pick)
                a = a.act(a.view().revision, cap, Move.NEXT)
                b = b.act(b.view().revision, cap, Move.NEXT)
                pick
            }
            a = call(a, Move.TREASURE, holder)
            b = call(b, Move.TREASURE, holder)
            check(a.checkpoint() == b.checkpoint())
            a = nextFeedback(a)
            b = nextFeedback(b)
            a = a.act(a.view().revision, null, Move.NEXT)
            b = b.act(b.view().revision, null, Move.NEXT)
            check(a.view().stage == Stage.RESULTS)
            check(a.checkpoint() == b.checkpoint())
            a.roundTrip()
            rejected { a.act(a.view().revision, null, Move.NEXT) }
        }
    }
}

private fun seedPicksFirstHiders() {
    val players = roster(4)
    val teams = balancedTeams(4)
    val first = HiddenTreasure.start(players, teams, Rules(rounds = 1), 1).view().hidingTeamId
    val other = (0..64).map { seed ->
        HiddenTreasure.start(players, teams, Rules(rounds = 1), seed).view().hidingTeamId
    }.toSet()
    check(first != null)
    check(other.size == 2) { "Expected both teams to start across seeds, got $other" }
}

fun main() {
    setupTests()
    documentedExample()
    interruptions()
    scoringPaths()
    seedPicksFirstHiders()
    replayMatrix()
    println("hidden-treasure OK")
}

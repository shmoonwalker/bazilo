package app.bazilo.games.codecrackers

private fun rejected(action: () -> Unit) {
    try {
        action()
    } catch (_: IllegalArgumentException) {
        return
    }
    error("Expected an invalid action or checkpoint")
}

private fun roster(n: Int) = List(n) { Player("p$it", "Player $it") }

private fun CodeCrackers.roundTrip(): CodeCrackers {
    val raw = checkpoint()
    return CodeCrackers.restore(raw).also {
        check(it.publicView() == publicView())
        check(it.checkpoint() == raw)
    }
}

private fun twoTeams() = Config(
    players = roster(4),
    teams = listOf(
        Team("alpha", "Alpha", listOf("p0", "p1")),
        Team("beta", "Beta", listOf("p2", "p3")),
    ),
)

private fun setupTests() {
    val base = Config(roster(2))
    listOf(
        base,
        base.copy(players = roster(12), rounds = 5, difficulty = Difficulty.HARD),
        twoTeams().copy(rounds = 1),
        Config(roster(3), teams = listOf(Team("t", "Together", listOf("p0", "p1", "p2"))), codeSource = CodeSource.APP),
    ).forEach { CodeCrackers.start(it, 1).roundTrip() }

    listOf(
        base.copy(players = roster(1)),
        base.copy(players = roster(13)),
        base.copy(rounds = 0),
        base.copy(rounds = 6),
        base.copy(players = roster(2) + Player("p0", "Other")),
        base.copy(players = roster(2) + Player("z", "PLAYER 0")),
        base.copy(players = roster(2) + Player("", "Other")),
        base.copy(players = roster(2) + Player("z", "  ")),
        twoTeams().copy(teams = twoTeams().teams + Team("gamma", "Gamma", listOf("p0"))),
        twoTeams().copy(teams = listOf(twoTeams().teams.first())),
        twoTeams().copy(teams = listOf(Team("p0", "Bad", listOf("p0", "p1")), Team("beta", "Beta", listOf("p2", "p3")))),
        twoTeams().copy(teams = listOf(Team("alpha", "Alpha", listOf("p0")), Team("beta", "Beta", listOf("p2", "p3")))),
    ).forEach { rejected { CodeCrackers.start(it, 0) } }

    val players = roster(3).toMutableList()
    val game = CodeCrackers.start(Config(players), 9)
    players.clear()
    check(game.publicView().players == roster(3))
}

private fun scoreHelpers() {
    check(scoreCode(listOf(4, 2, 7, 1), listOf(1, 2, 3, 4)) == (1 to 2))
    check(scoreCode(listOf(1, 2, 3), listOf(1, 2, 3)) == (3 to 0))
    check(scoreCode(listOf(1, 2, 3), listOf(3, 1, 2)) == (0 to 3))
    check(scoreCode(listOf(1, 2, 3), listOf(4, 5, 6)) == (0 to 0))
    rejected { requireCode(listOf(1, 2), 3) }
    rejected { requireCode(listOf(1, 2, 2), 3) }
    rejected { requireCode(listOf(1, 2, 10), 3) }
}

private fun codesOf(length: Int): List<List<Int>> {
    fun go(left: List<Int>, n: Int): List<List<Int>> {
        if (n == 0) return listOf(emptyList())
        return left.flatMapIndexed { i, d ->
            go(left.filterIndexed { j, _ -> j != i }, n - 1).map { listOf(d) + it }
        }
    }
    return go((0..9).toList(), length)
}

private fun discoverAppCode(config: Config, seed: Int): List<Int> {
    val side = CodeCrackers.crackerSideIds(config).first()
    for (candidate in codesOf(config.difficulty.codeLength)) {
        val trial = CodeCrackers.start(config, seed).guess(side, candidate)
        if (trial.publicView().last?.crackedBy == side) return candidate
    }
    error("App-set code not found for seed $seed")
}

private fun enterCode(initial: CodeCrackers, code: List<Int>): CodeCrackers {
    var game = initial
    check(game.publicView().phase == Phase.SETTER_PASS)
    val setter = requireNotNull(game.publicView().setterId)
    rejected { game.setCode(setter, code) }
    val opened = game.openSetter()
    check(opened.setterId == setter)
    check(opened.session.publicView().secretOpen)
    check(!game.publicView().secretOpen)
    game = opened.session.setCode(setter, code)
    check(game.publicView().phase == Phase.GUESSING && !game.publicView().secretOpen)
    check(code.joinToString() !in game.publicView().toString())
    return game
}

private fun fullSetterGame() {
    val config = Config(roster(3), rounds = 2, difficulty = Difficulty.EASY)
    var a = CodeCrackers.start(config, 42)
    var b = CodeCrackers.start(config, 42)
    check(a.checkpoint() == b.checkpoint())

    // Round 1: p0 sets 1-2-3; crackers fail all 8 guesses → setter scores 8.
    val code = listOf(1, 2, 3)
    a = enterCode(a, code)
    b = enterCode(b, code)
    val wrong = listOf(
        listOf(4, 5, 6), listOf(4, 5, 7), listOf(4, 5, 8), listOf(4, 5, 9),
        listOf(4, 0, 6), listOf(4, 0, 7), listOf(4, 0, 8), listOf(4, 0, 9),
    )
    for (guess in wrong) {
        check(a.publicView().actorSideId == "crackers")
        a = a.guess("crackers", guess)
        b = b.guess("crackers", guess)
        check(a.checkpoint() == b.checkpoint())
    }
    check(a.publicView().phase == Phase.ROUND_RESULT)
    check(a.publicView().last?.crackedBy == null)
    check(a.publicView().last?.points == mapOf("p0" to 8))
    check(a.publicView().scores["p0"] == 8)
    a = a.roundTrip()
    b = b.roundTrip()

    a = a.nextRound()
    b = b.nextRound()
    check(a.publicView().setterId == "p1")

    // Round 2: crack on first guess → crackers get 8.
    a = enterCode(a, listOf(9, 8, 7))
    b = enterCode(b, listOf(9, 8, 7))
    a = a.guess("crackers", listOf(9, 8, 7))
    b = b.guess("crackers", listOf(9, 8, 7))
    check(a.publicView().phase == Phase.FINISHED)
    check(a.publicView().last?.crackedBy == "crackers")
    check(a.publicView().scores["crackers"] == 8)
    check(a.publicView().scores["p0"] == 8)
    check(a.publicView().ranking.map { it.first }.toSet() == a.publicView().scores.keys)
    check(a.checkpoint() == b.checkpoint())
    rejected { a.nextRound() }
    rejected { a.guess("crackers", listOf(1, 2, 3)) }
}

private fun twoTeamAlternating() {
    val config = twoTeams().copy(rounds = 1, codeSource = CodeSource.APP, difficulty = Difficulty.EASY)
    val probe = CodeCrackers.start(config, 7)
    val discovered = discoverAppCode(config, 7)
    var game = CodeCrackers.start(config, 7)
    check(game.publicView().actorSideId == "alpha")
    rejected { game.guess("beta", discovered) }
    val decoy = listOf(0, 1, 2).let { if (it == discovered) listOf(0, 1, 3) else it }
    game = game.guess("alpha", decoy)
    check(game.publicView().phase == Phase.GUESSING)
    check(game.publicView().actorSideId == "beta")
    check(game.publicView().clueLog.size == 1)
    game = game.guess("beta", discovered)
    check(game.publicView().phase == Phase.FINISHED)
    check(game.publicView().last?.crackedBy == "beta")
    check(game.publicView().scores.getValue("beta") > 0)
    check(CodeCrackers.start(config, 7).checkpoint() == probe.checkpoint())
}

private fun appSetDeterminism() {
    val config = Config(roster(2), rounds = 1, codeSource = CodeSource.APP, difficulty = Difficulty.HARD)
    val code = discoverAppCode(config, -3)
    val a = CodeCrackers.start(config, -3).guess("crackers", code)
    val b = CodeCrackers.start(config, -3).guess("crackers", code)
    check(a.publicView().phase == Phase.FINISHED)
    check(a.publicView().clueLog == b.publicView().clueLog)
    check(a.checkpoint() == b.checkpoint())
    val otherCode = discoverAppCode(config, 99)
    check(otherCode != code)
    val other = CodeCrackers.start(config, 99).guess("crackers", otherCode)
    check(other.checkpoint() != a.checkpoint())
}

private fun interruptions() {
    var g = CodeCrackers.start(Config(roster(3), rounds = 1), 11)
    val start = g.checkpoint()
    rejected { g.setCode("p0", listOf(1, 2, 3)) }
    rejected { g.guess("crackers", listOf(1, 2, 3)) }
    rejected { g.nextRound() }
    check(g.checkpoint() == start)

    val opened = g.openSetter()
    rejected { g.setCode("p0", listOf(1, 2, 3)) } // covered parent
    g = opened.session
    check(g.publicView().secretOpen)
    check(g.checkpoint() == start) // open overlay is not durable
    val reopened = CodeCrackers.restore(g.checkpoint())
    check(!reopened.publicView().secretOpen)
    rejected { reopened.setCode("p0", listOf(1, 2, 3)) }
    g = reopened.openSetter().session.pause()
    check(g.publicView().paused && !g.publicView().secretOpen)
    g = g.roundTrip()
    rejected { g.openSetter() }
    rejected { g.setCode("p0", listOf(1, 2, 3)) }
    g = g.resume()
    g = g.openSetter().session.setCode("p0", listOf(4, 5, 6))
    check(g.publicView().phase == Phase.GUESSING)

    // Mid-game checkpoint → restore identical public state and continue.
    g = g.guess("crackers", listOf(0, 1, 2))
    val mid = g.checkpoint()
    val restored = CodeCrackers.restore(mid)
    check(restored.publicView() == g.publicView())
    check(restored.checkpoint() == mid)
    g = restored.guess("crackers", listOf(4, 5, 6))
    check(g.publicView().phase == Phase.FINISHED)
    check(g.publicView().last?.crackedBy == "crackers")

    // Corrupt saves
    fun corrupt(from: String, to: String) {
        val changed = mid.replaceFirst(from, to)
        check(changed != mid)
        rejected { CodeCrackers.restore(changed) }
    }
    corrupt("\"version\":1", "\"version\":999")
    corrupt("\"game\":\"code-crackers\"", "\"game\":\"other\"")
    corrupt("\"rounds\":1", "\"rounds\":0")
    corrupt("SET_CODE", "TYPO")
    rejected { CodeCrackers.restore("{") }
    rejected { CodeCrackers.restore("x".repeat(200_001)) }
}

private fun illegalGuesses() {
    var g = enterCode(CodeCrackers.start(Config(roster(2), rounds = 1), 3), listOf(1, 2, 3))
    rejected { g.guess("crackers", listOf(1, 2)) }
    rejected { g.guess("crackers", listOf(1, 2, 2)) }
    rejected { g.guess("crackers", listOf(1, 2, 10)) }
    rejected { g.guess("missing", listOf(4, 5, 6)) }
    rejected { g.guess("p0", listOf(4, 5, 6)) }
    val before = g.checkpoint()
    rejected { g.guess("crackers", listOf(1, 2, 2)) }
    check(g.checkpoint() == before)
}

private fun v1CheckpointFixture() {
    // Frozen v1: setter p0 confirmed code 1-2-3; first wrong guess logged.
    val saved =
        """{"game":"code-crackers","version":1,"config":{"players":[{"id":"p0","name":"Player 0"},{"id":"p1","name":"Player 1"}],"teams":[],"rounds":1,"difficulty":"EASY","codeSource":"SETTER"},"seed":3,"moves":[{"kind":"SET_CODE","round":1,"actor":"p0","digits":[1,2,3]},{"kind":"GUESS","round":1,"actor":"crackers","digits":[4,5,6]}],"paused":false}"""
    val restored = CodeCrackers.restore(saved)
    check(restored.checkpoint() == saved)
    check(restored.publicView().phase == Phase.GUESSING)
    check(restored.publicView().clueLog.single().let { it.exact == 0 && it.close == 0 && it.guess == listOf(4, 5, 6) })
    check(!restored.publicView().secretOpen)
    val done = restored.guess("crackers", listOf(1, 2, 3))
    check(done.publicView().phase == Phase.FINISHED)
    check(done.publicView().last?.crackedBy == "crackers")
}

fun main() {
    scoreHelpers()
    setupTests()
    fullSetterGame()
    twoTeamAlternating()
    appSetDeterminism()
    interruptions()
    illegalGuesses()
    v1CheckpointFixture()
    println("Code Crackers checks passed")
}

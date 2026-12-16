package app.bazilo.games.outsider

import kotlin.test.Test

private fun rejected(action: () -> Unit) {
    try { action() } catch (_: IllegalArgumentException) { return }
    error("Expected an invalid action or checkpoint")
}
private fun roster(n: Int) = List(n) { Player("p$it", "Player $it") }
private fun Outsider.actor() = requireNotNull(publicView().actor)
private fun Outsider.roundTrip(): Outsider {
    val raw = checkpoint()
    return Outsider.restore(raw).also {
        check(it.publicView() == publicView())
        check(it.checkpoint() == raw)
    }
}
private fun configTests() {
    val c = Config(roster(3))
    listOf(c, c.copy(players = roster(10), clueLaps = 2, rounds = 5), c.copy(timerSeconds = 0, lastChance = false)).forEach { it.validate() }
    listOf(
        c.copy(players = roster(2)), c.copy(players = roster(11)), c.copy(rounds = 0),
        c.copy(rounds = 6), c.copy(clueLaps = 0), c.copy(clueLaps = 3), c.copy(timerSeconds = 30), c.copy(timerSeconds = -1),
        c.copy(teams = listOf(emptyList())), c.copy(teams = listOf(listOf("p0", "p1"))),
        c.copy(players = roster(2) + Player("p0", "Third")), c.copy(players = roster(2) + Player("", "Third")),
        c.copy(players = roster(2) + Player("p2", "PLAYER 0")), c.copy(players = roster(2) + Player("p2", " ")),
        c.copy(players = roster(2) + Player("p2", "a".repeat(49))),
    ).forEach { rejected { Outsider.start(it, 1) } }
    val mutable = roster(3).toMutableList()
    val game = Outsider.start(Config(mutable), 5)
    mutable.clear()
    check(game.publicView().players == roster(3))
    val deck = englishDeck()
    check(deck.map { it.word }.distinct().size == deck.size)
    for (theme in Theme.values()) {
        for (difficulty in Difficulty.values()) {
            check(
                deck.count {
                    it.theme == theme && it.difficulty == difficulty &&
                        it.language == "en" && it.classification == Classification.FAMILY
                } >= 5,
            )
        }
    }
}

private data class Deal(val outsider: String, val word: String, val starter: String)
private fun learn(initial: Outsider): Pair<Outsider, Deal> {
    var game = initial
    val view = game.publicView()
    val roles = view.players.map { p ->
        check(game.actor() == p.id)
        val before = game.publicView()
        val opened = game.openPrivate(p.id)
        val role = opened.view as PrivateView.Role
        check(role.actor == p.id && before == opened.session.publicView())
        game = opened.session.hideAndPass(p.id)
        role
    }
    return game to Deal(roles.single { it.word == null }.actor, roles.mapNotNull { it.word }.distinct().single(), game.actor())
}
private fun votePhase(initial: Outsider): Outsider {
    var game = initial
    val v = game.publicView()
    val ids = v.players.map { it.id }
    val start = ids.indexOf(game.actor())
    repeat(v.clueLaps * ids.size) { i ->
        check(game.actor() == ids[(start + i) % ids.size])
        check(game.publicView().lap == i / ids.size + 1)
        game = game.finishClue(game.actor())
    }
    check(game.publicView().phase == Phase.DISCUSS)
    game.roundTrip()
    return game.startVote()
}
private fun runRound(initial: Outsider, verdict: Verdict): Pair<Outsider, Deal> {
    val (clues, deal) = learn(initial)
    var game = clues
    val ids = game.publicView().players.map { it.id }
    val previous = game.publicView().scores
    check(deal.word !in game.publicView().toString())
    game = votePhase(game)
    val caught = verdict == Verdict.CAUGHT || verdict == Verdict.GUESSED
    val suspect = if (caught) deal.outsider else ids.first { it != deal.outsider }
    ids.forEachIndexed { i, voter ->
        check(game.actor() == voter && game.publicView().result == null && game.publicView().scores == previous)
        val opened = game.openPrivate(voter)
        val ballot = opened.view as PrivateView.Ballot
        check(ballot.candidates == ids - voter)
        val target = if (verdict == Verdict.SPLIT || suspect == voter) ids[(i + 1) % ids.size] else suspect
        game = opened.session.castVote(voter, target)
    }
    if (caught) {
        // Last chance: the outsider is unmasked but nobody scores until the table judges the guess.
        val pending = game.publicView()
        check(pending.phase == Phase.GUESS && pending.result?.verdict == Verdict.CAUGHT && pending.scores == previous)
        check(pending.result!!.points.values.all { it == 0 })
        rejected { game.nextRound() }
        game = game.roundTrip().judgeGuess(verdict == Verdict.GUESSED)
        rejected { game.judgeGuess(true) }
    }
    val v = game.publicView()
    val r = requireNotNull(v.result)
    check(r.verdict == verdict && r.outsider == deal.outsider && r.word == deal.word && r.tally.values.sum() == ids.size)
    for (id in ids) {
        val expected = if (verdict == Verdict.CAUGHT) {
            (if (id == deal.outsider) 0 else 1)
        } else {
            (if (id == deal.outsider) 2 else 0)
        }
        check(r.points[id] == expected && v.scores[id] == previous.getValue(id) + expected)
    }
    return game to deal
}
private fun matches() {
    for (verdict in Verdict.values()) {
        val (last, deal) = runRound(Outsider.start(Config(roster(3), rounds = 1), -17), verdict)
        // The final reveal stays on the table until someone moves on.
        check(last.publicView().phase == Phase.ROUND_RESULT && last.publicView().winners.isEmpty())
        val g = last.nextRound()
        val v = g.roundTrip().publicView()
        check(v.phase == Phase.FINISHED && v.result == last.publicView().result)
        check(v.winners == if (verdict == Verdict.CAUGHT) roster(3).map { it.id } - deal.outsider else listOf(deal.outsider))
        rejected { g.nextRound() }
        rejected { g.startVote() }
    }
    val c = Config(roster(10), rounds = 5, clueLaps = 2, theme = Theme.MAKING, difficulty = Difficulty.TRICKY)
    var a = Outsider.start(c, Int.MIN_VALUE)
    var b = Outsider.start(c, Int.MIN_VALUE)
    val words = mutableSetOf<String>()
    repeat(5) { r ->
        val verdict = Verdict.values()[r % 4]
        val (nextA, deal) = runRound(a, verdict)
        val (nextB, repeatDeal) = runRound(b, verdict)
        a = nextA
        b = nextB
        check(repeatDeal == deal && words.add(deal.word))
        check(englishDeck().any { it.word == deal.word && it.theme == c.theme && it.difficulty == c.difficulty })
        b = b.roundTrip()
        check(a.checkpoint() == b.checkpoint())
        check(a.publicView().phase == Phase.ROUND_RESULT && a.publicView().winners.isEmpty())
        if (r < 4) {
            val prior = a
            val saved = prior.checkpoint()
            a = prior.nextRound(); b = b.nextRound()
            // Advancing sibling deals cannot consume a shared deck or RNG position.
            check(learn(prior.nextRound()).second == learn(a).second)
            check(prior.checkpoint() == saved && prior.publicView().phase == Phase.ROUND_RESULT)
            check(a.publicView().result == null && a.publicView().round == r + 2)
        }
    }
    a = a.nextRound()
    check(a.publicView().phase == Phase.FINISHED)
    rejected { a.nextRound() }
    val draws = (-5..15).map { learn(Outsider.start(Config(roster(4)), it)).second }
    check(draws.map { it.outsider }.distinct().size > 1 && draws.map { it.word }.distinct().size > 1)
}

private fun votePrivacyAndPlurality() {
    val config = Config(roster(4), rounds = 1)
    val root = Outsider.start(config, 27)
    val rootSave = root.checkpoint()
    val (clues, deal) = learn(root)
    val fork = votePhase(clues)
    val forkSave = fork.checkpoint()
    var a = fork
    var b = fork
    val ids = config.players.map { it.id }
    val others = ids - deal.outsider
    // Both branches look identical publicly until resolution. A catches 2:1:1;
    // B splits 1:1:1:1. Even the current voter's options do not expose history.
    for (id in ids) {
        val openA = a.openPrivate(id)
        val openB = b.openPrivate(id)
        check(a.publicView() == b.publicView() && openA.view == openB.view)
        val target = when (id) {
            deal.outsider -> others[0]
            others[0], others[1] -> deal.outsider
            else -> others[1]
        }
        a = openA.session.castVote(id, target)
        b = openB.session.castVote(id, ids[(ids.indexOf(id) + 1) % ids.size])
    }
    check(a.publicView().result?.verdict == Verdict.CAUGHT && a.publicView().phase == Phase.GUESS)
    check(b.publicView().result?.verdict == Verdict.SPLIT && b.publicView().phase == Phase.ROUND_RESULT)
    check(fork.publicView().phase == Phase.VOTE_PASS && fork.actor() == ids.first())
    check(fork.publicView().result == null && fork.publicView().scores.values.all { it == 0 })
    check(fork.checkpoint() == forkSave && root.checkpoint() == rootSave)
    check(root.publicView().phase == Phase.ROLE_PASS && root.actor() == ids.first())
    check(a.roundTrip().checkpoint() != b.roundTrip().checkpoint())
}

private fun interruptions() {
    var g = Outsider.start(Config(roster(4)), Int.MAX_VALUE)
    val start = g.checkpoint()
    rejected { g.openPrivate("p1") }; rejected { g.hideAndPass("p0") }
    rejected { g.finishClue("p0") }; rejected { g.startVote() }; rejected { g.nextRound() }
    check(g.checkpoint() == start)
    val reveal = g.openPrivate("p0")
    rejected { g.hideAndPass("p0") } // source is still covered
    val first = reveal.view
    g = reveal.session
    rejected { g.openPrivate("p0") }
    check(g.checkpoint() == start)
    g = g.roundTrip()
    rejected { g.hideAndPass("p0") }
    val reopened = g.openPrivate("p0")
    check(reopened.view == first)
    g = reopened.session.pause()
    check(!reopened.session.publicView().paused && g.publicView().paused)
    g = g.roundTrip()
    rejected { g.openPrivate("p0") }; rejected { g.hideAndPass("p0") }
    g = g.resume()
    rejected { g.hideAndPass("p0") }
    val resumed = g.openPrivate("p0")
    check(resumed.view == first)
    g = resumed.session.hideAndPass("p0")
    rejected { g.hideAndPass("p0") }
    repeat(3) { val id = g.actor(); g = g.openPrivate(id).session.hideAndPass(id) }
    rejected { g.openPrivate(g.actor()) }
    g = g.roundTrip()
    g = votePhase(g).openPrivate("p0").session
    rejected { g.castVote("p0", "p0") }; rejected { g.castVote("p0", "absent") }
    rejected { g.castVote("p1", "p2") }
    g = g.castVote("p0", "p1")
    rejected { g.castVote("p0", "p2") }
    g = g.openPrivate("p1").session.cover()
    rejected { g.castVote("p1", "p2") }
    g = g.openPrivate("p1").session
    g = g.roundTrip()
    rejected { g.castVote("p1", "p2") }
    check(g.publicView().result == null)
    val saved = g.checkpoint()
    fun corrupt(from: String, to: String) {
        val changed = saved.replaceFirst(from, to)
        check(changed != saved)
        rejected { Outsider.restore(changed) }
    }
    corrupt("\"version\":3", "\"version\":999"); corrupt("\"version\":3", "\"version\":2")
    corrupt("\"timerSeconds\":120", "\"timerSeconds\":7"); corrupt("\"game\":\"outsider\"", "\"game\":\"other\"")
    corrupt("\"rounds\":3", "\"rounds\":0"); corrupt("\"actor\":\"p0\"", "\"actor\":\"p3\"")
    corrupt("\"round\":1", "\"round\":2"); corrupt("\"target\":\"p1\"", "\"target\":\"p0\"")
    corrupt("HIDE_ROLE", "VOTE"); corrupt("HIDE_ROLE", "TYPO")
    rejected { Outsider.restore("{") }; rejected { Outsider.restore("x".repeat(200_001)) }
    listOf("p1", "p2", "p3").forEach { g = g.openPrivate(it).session.castVote(it, "p0") }
    check(g.publicView().result?.tally == mapOf("p0" to 3, "p1" to 1, "p2" to 0, "p3" to 0))
}

private const val V1_SAVE = """{"game":"outsider","version":1,"config":{"players":[{"id":"p0","name":"Player 0"},{"id":"p1","name":"Player 1"},{"id":"p2","name":"Player 2"}],"rounds":3,"clueLaps":1,"theme":"EVERYDAY","difficulty":"EASY","teams":[]},"seed":-2147483648,"moves":[{"kind":"HIDE_ROLE","round":1,"actor":"p0","target":null}],"paused":false}"""

private fun checkpointFixtures() {
    // v1 and v2 saves are rejected cleanly (the host shows them as incompatible); the same deal under v3 still replays.
    rejected { Outsider.restore(V1_SAVE) }
    val saved = """{"game":"outsider","version":3,"config":{"players":[{"id":"p0","name":"Player 0"},{"id":"p1","name":"Player 1"},{"id":"p2","name":"Player 2"}],"rounds":3,"clueLaps":1,"theme":"EVERYDAY","difficulty":"EASY","timerSeconds":120,"lastChance":true,"teams":[]},"seed":-2147483648,"moves":[{"kind":"HIDE_ROLE","round":1,"actor":"p0","target":null,"guessed":null}],"paused":false,"discussLeft":null,"discussFull":null}"""
    rejected { Outsider.restore(saved.replace("\"version\":3", "\"version\":2")) }
    val restored = Outsider.restore(saved)
    check(restored.checkpoint() == saved && restored.actor() == "p1")
    rejected { restored.hideAndPass("p1") }
    val p1 = restored.openPrivate("p1")
    check(p1.view == PrivateView.Role("p1", "Lunchbox"))
    val p2 = p1.session.hideAndPass("p1").openPrivate("p2")
    check(p2.view == PrivateView.Role("p2", null))
    check(p2.session.hideAndPass("p2").actor() == "p2")
    rejected { Outsider.restore(saved.replace("\"guessed\":null", "\"guessed\":true")) }
}

private fun lastChance() {
    // Off: a catch scores at once, with no guess.
    val off = runRound(Outsider.start(Config(roster(4), lastChance = false), 11), Verdict.SPLIT).first
    check(off.publicView().phase == Phase.ROUND_RESULT)
    rejected { off.judgeGuess(true) }
    var g = learn(Outsider.start(Config(roster(4), rounds = 1, lastChance = false), 11)).let { (clues, deal) ->
        var game = votePhase(clues)
        val ids = roster(4).map { it.id }
        for (id in ids) game = game.openPrivate(id).session.castVote(id, if (id == deal.outsider) ids.first { it != id } else deal.outsider)
        game
    }
    val v = g.publicView()
    check(v.phase == Phase.ROUND_RESULT && v.result?.verdict == Verdict.CAUGHT && v.scores.values.sum() == 3)
    rejected { g.judgeGuess(false) }
    g = g.nextRound()
    check(g.publicView().phase == Phase.FINISHED && g.publicView().winners.size == 3)
    // On: a right guess steals the round for the outsider.
    val (stolen, deal) = runRound(Outsider.start(Config(roster(4)), 11), Verdict.GUESSED)
    check(stolen.publicView().scores == roster(4).associate { it.id to if (it.id == deal.outsider) 2 else 0 })
}

private fun discussClock() {
    val (clues, _) = learn(Outsider.start(Config(roster(3), timerSeconds = 60), 4))
    var g = clues
    repeat(3) { g = g.finishClue(g.actor()) }
    check(g.publicView().discussLeft == 60 && g.publicView().discussFull == 60)
    // 20 seconds gone, then +30s: pause and a restored save both continue from 70 of 90.
    g = g.discussClock(40, 60).discussClock(70, 90)
    val paused = g.pause().roundTrip()
    check(paused.publicView().discussLeft == 70 && paused.publicView().discussFull == 90)
    check(paused.resume().publicView().discussLeft == 70)
    // Out-of-range values from a file are clamped; the next round starts a fresh clock.
    val clamped = Outsider.restore(g.checkpoint().replace("\"discussLeft\":70", "\"discussLeft\":999"))
    check(clamped.publicView().discussLeft == 90)
    val voting = g.startVote()
    check(voting.publicView().discussLeft == 60 && voting.discussClock(5, 60).checkpoint() == voting.checkpoint())
}

/** The game-lab checks (docs/games/outsider/test-scenarios.md), one test per group. */
class OutsiderRulesTest {
    @Test fun checkpointVersions() = checkpointFixtures()

    @Test fun discussTimerSurvivesPauseAndSave() = discussClock()

    @Test fun lastChanceGuess() = lastChance()

    @Test fun setupAndContent() = configTests()

    @Test fun dealsProgressionAndScoring() = matches()

    @Test fun branchIndependenceAndPrivacy() = votePrivacyAndPlurality()

    @Test fun interruptionsAndInvalidSaves() = interruptions()
}

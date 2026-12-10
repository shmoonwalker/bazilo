package app.bazilo.games.lastpebble

private var assertions = 0
private fun verify(value: Boolean) { assertions++; check(value) }
private fun rejected(action: () -> Unit) {
    assertions++
    try { action() } catch (_: IllegalArgumentException) { return }
    error("Expected rejection")
}
private fun roster(n: Int) = List(n) { Player("p$it", "Player $it") }
private fun config(n: Int = 2) = Config(roster(n), if (n == 2) emptyList() else listOf(Team("a", "Alpha", roster(n).filterIndexed { i, _ -> i % 2 == 0 }.map { it.id }), Team("b", "Beta", roster(n).filterIndexed { i, _ -> i % 2 == 1 }.map { it.id })))
private fun LastPebble.step(): LastPebble {
    val v = view()
    return if (v.phase == Phase.ROUND_RESULT) nextRound() else v.legalTakes.first().let { take(v.round, turn, v.actorId!!, it.pile, it.count) }
}
private fun LastPebble.roundTrip(): LastPebble = LastPebble.restore(checkpoint()).also { verify(it.view() == view()); verify(it.checkpoint() == checkpoint()) }
private fun setup() {
    listOf(config(), config(12), config(3).copy(bestOf = 7)).forEach { LastPebble.start(it, 0).roundTrip() }
    val c = config()
    listOf(c.copy(players = roster(1)), c.copy(players = roster(13)), c.copy(players = roster(3)), c.copy(bestOf = 2), c.copy(bestOf = 9), c.copy(boards = emptyList()), c.copy(boards = listOf(Board.TAKE_THREE, Board.TAKE_THREE)), c.copy(players = listOf(Player("p", "A"), Player("p", "B"))), c.copy(players = listOf(Player("p", "A"), Player("q", "a"))), c.copy(players = listOf(Player("", "A"), Player("q", "B"))), c.copy(players = listOf(Player("p", " A"), Player("q", "B"))), config(12).copy(teams = listOf(Team("t", "T", listOf("p0")))), config(3).copy(teams = listOf(Team("a", "A", listOf("p0")), Team("b", "B", listOf("p0", "p1"))))).forEach { rejected { LastPebble.start(it, 0) } }
    val players = roster(2).toMutableList()
    val game = LastPebble.start(Config(players), 0)
    players.clear()
    verify(game.settings.players.size == 2)
}
private fun completeGames() {
    for (board in Board.entries) for (seed in -4..4) {
        var a = LastPebble.start(config(12).copy(boards = listOf(board), advisorRound = true), seed)
        var b = LastPebble.start(a.settings, seed)
        var steps = 0
        while (a.view().phase != Phase.FINISHED) {
            verify(a.checkpoint() == b.checkpoint())
            verify(!a.secretOnScreen())
            a = a.step().roundTrip(); b = b.step()
            verify(++steps <= 160)
        }
        verify(a.view().scores.values.sum() == a.view().round)
        verify(a.view().scores.values.max() == 3)
        verify(a.view().winnerIds.size == 1)
        rejected { a.nextRound() }
        rejected { a.take(a.view().round, a.turn, "p0", 0, 1) }
    }
}
private fun illegalMovesAndPause() {
    var g = LastPebble.start(config(), 99)
    val v = g.view(); val saved = g.checkpoint()
    for (pile in listOf(-1, 1, Int.MAX_VALUE)) rejected { g.take(1, 0, v.actorId!!, pile, 1) }
    for (n in listOf(-1, 0, 4, Int.MAX_VALUE)) rejected { g.take(1, 0, v.actorId!!, 0, n) }
    rejected { g.take(0, 0, v.actorId!!, 0, 1) }
    rejected { g.take(1, 1, v.actorId!!, 0, 1) }
    rejected { g.take(1, 0, "p1", 0, 1) }
    rejected { g.nextRound() }
    verify(g.checkpoint() == saved)
    g = g.step().pause().roundTrip()
    rejected { g.step() }
    verify(g.pause().checkpoint() == g.checkpoint())
    g = g.resume().roundTrip()
    verify(!g.view().paused)
    while (g.view().phase == Phase.PLAYING) g = g.step()
    rejected { g.take(g.view().round, g.turn, "p0", 0, 1) }
    verify(g.nextRound().view().sideId == "p1")
}
private fun variantsAndRotation() {
    var g = LastPebble.start(config(12).copy(boards = listOf(Board.NO_REPEAT), advisorRound = true), 8)
    g = g.step()
    verify(g.view().legalTakes.none { it.count == 1 })
    rejected { g.take(1, g.turn, g.view().actorId!!, 0, 1) }
    val actors = mutableSetOf<String>()
    while (g.view().phase == Phase.PLAYING) { actors += g.view().actorId!!; g = g.step() }
    verify(actors.size > 2)
    g = g.nextRound()
    verify(g.view().advisor && g.view().lastTake == null)
    // Reach a repeat-ban dead end: one left after taking one. Taking last must still lose.
    var witnessed = false
    for (seed in 0..50) {
        var h = LastPebble.start(config().copy(bestOf = 1, boards = listOf(Board.NO_REPEAT)), seed * 10000000)
        while (h.view().phase == Phase.PLAYING) {
            val v = h.view()
            if (v.piles == listOf(1) && v.lastTake == 1) {
                verify(v.legalTakes == listOf(Take(0, 1)))
                verify(h.step().view().loserId == v.sideId); witnessed = true
            }
            h = h.step()
        }
    }
    verify(witnessed)
    val two = LastPebble.start(config().copy(boards = listOf(Board.TWO_PILES)), 1)
    verify(two.view().piles.size == 2)
    verify(two.step().view().piles[1] == two.view().piles[1])
    verify(LastPebble.start(config().copy(boards = listOf(Board.TAKE_FOUR)), 1).view().legalTakes.any { it.count == 4 })
}
private fun corruption() {
    val g = LastPebble.start(config(), 1).step()
    val raw = g.checkpoint()
    for ((from, to) in listOf("\"version\":1" to "\"version\":2", "last-pebble" to "wrong", "\"round\":1" to "\"round\":2", "\"turn\":0" to "\"turn\":1", "\"actor\":\"p0\"" to "\"actor\":null", "\"pile\":0" to "\"pile\":9", "\"count\":1" to "\"count\":0", "TAKE\"" to "NEXT\"", "\"bestOf\":5" to "\"bestOf\":0", "\"paused\":false" to "\"paused\":3")) {
        val changed = raw.replaceFirst(from, to); verify(changed != raw); rejected { LastPebble.restore(changed) }
    }
    rejected { LastPebble.restore(raw.dropLast(1) + ",\"unknown\":0}") }
    rejected { LastPebble.restore(raw.replace("\"paused\":false", "")) }
    rejected { LastPebble.restore("{") }; rejected { LastPebble.restore("x".repeat(65537)) }
}
fun main() {
    setup(); completeGames(); illegalMovesAndPause(); variantsAndRotation(); corruption()
    println("Last Pebble: 5 scenario groups, $assertions assertions passed")
}

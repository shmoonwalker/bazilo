package app.bazilo.games.twinspot

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject

private var assertions = 0
private fun verify(value: Boolean) { assertions++; check(value) }
private fun rejected(body: () -> Unit) { assertions++; try { body() } catch (_: IllegalArgumentException) { return }; error("Expected rejection") }
private fun roster(n: Int) = List(n) { Player("p$it", "Player $it") }
private val base = Config(roster(2), matches = 4)
private fun TwinSpot.roundTrip(now: Long): TwinSpot {
    val paused = pause(now); val raw = checkpoint(now)
    return TwinSpot.restore(raw).also { verify(it.view() == paused.view()); verify(it.checkpoint(0) == raw) }
}
private fun View.matches() = previous.size >= lookBack && shape == previous.first()
private fun setup() {
    for (n in 2..4) TwinSpot.start(base.copy(players = roster(n)), 0).roundTrip(0)
    val teams = listOf(Team("a", "Alpha", roster(12).take(6).map { it.id }), Team("b", "Beta", roster(12).drop(6).map { it.id }))
    TwinSpot.start(base.copy(players = roster(12), teams = teams), 0).roundTrip(0)
    for (c in listOf(base.copy(players = roster(1)), base.copy(players = roster(5)), base.copy(players = roster(13)), base.copy(matches = 3), base.copy(matches = 21), base.copy(lookBack = 0), base.copy(lookBack = 3), base.copy(mode = Mode.CALL_OUT), base.copy(players = listOf(Player("p", "A"), Player("p", "B"))), base.copy(players = listOf(Player("p", "A"), Player("q", "a"))), base.copy(players = listOf(Player("", "A"), Player("q", "B"))), base.copy(teams = listOf(Team("t", "T", listOf("p0")))), base.copy(teams = listOf(Team("a", "A", listOf("p0")), Team("b", "B", listOf("p0")))))) rejected { TwinSpot.start(c, 0) }
    val players = roster(2).toMutableList(); val g = TwinSpot.start(base.copy(players = players), 0); players.clear(); verify(g.settings.players.size == 2)
}
private fun completeGames() {
    for (pace in Pace.entries) for (depth in 1..2) for (seed in listOf(Int.MIN_VALUE, -1, 0, 10000000, Int.MAX_VALUE)) {
        val config = base.copy(pace = pace, lookBack = depth)
        var a = TwinSpot.start(config, seed).show(0)
        var b = TwinSpot.start(config, seed).show(0)
        var now = 0L; var matches = 0; var cards = 0
        while (a.view().phase != Phase.FINISHED) {
            val card = a.view().card
            verify(a.view() == b.view()); verify(!a.secretOnScreen())
            if (a.view().matches()) {
                matches++
                a = a.submit(card, listOf(Tap("p0", now + 1)), now + 1)
                b = b.submit(card, listOf(Tap("p0", now + 1)), now + 1)
            }
            // Pause/restore/resume both at each card; rebased clocks preserve remaining time.
            a = a.roundTrip(now + 2).resume(0); b = b.pause(now + 2).resume(0)
            now = if (pace == Pace.HOLD) 10 else a.view().remainingMs.toLong()
            a = if (pace == Pace.HOLD) a.advance(card, now) else a.tick(card, now)
            b = if (pace == Pace.HOLD) b.advance(card, now) else b.tick(card, now)
            verify(++cards <= 3 * config.matches + 3)
        }
        verify(matches == config.matches)
        verify(a.view().scores == mapOf("p0" to 4, "p1" to 0))
        verify(a.checkpoint(0) == b.checkpoint(0)); a.roundTrip(0)
        rejected { a.show(0) }; rejected { a.resume(0) }; rejected { a.submit(cards, listOf(Tap("p0", 0)), 0) }
    }
}
private fun findMatch(config: Config = base.copy(pace = Pace.HOLD)): TwinSpot {
    var g = TwinSpot.start(config, 7).show(0)
    while (!g.view().matches()) g = if (config.mode == Mode.CALL_OUT) g.judge(g.view().card, null, 0) else g.advance(g.view().card, 0)
    return g
}
private fun arbitration() {
    val g = findMatch(base.copy(players = roster(4), pace = Pace.HOLD))
    val card = g.view().card
    val touches = listOf(Tap("p2", 30), Tap("p1", 10), Tap("p3", 20))
    val a = g.submit(card, touches, 40).advance(card, 40)
    val b = g.submit(card, touches.reversed(), 40).advance(card, 40)
    verify(a.view() == b.view()); verify(a.view().scores.getValue("p1") == 1)
    val ties = roster(4).map { Tap(it.id, 1) }
    val tied = g.submit(card, ties.reversed(), 1).advance(card, 2)
    verify(tied.view().scores.getValue(g.view().priority.first()) == 1)
    val batches = g.submit(card, listOf(Tap("p2", 10)), 10).submit(card, listOf(Tap("p1", 10)), 10).advance(card, 20)
    val together = g.submit(card, listOf(Tap("p1", 10), Tap("p2", 10)), 10).advance(card, 20)
    verify(batches.view() == together.view())
    var wrong = TwinSpot.start(base.copy(pace = Pace.HOLD), 7).show(0)
    wrong = wrong.submit(1, listOf(Tap("p0", 0), Tap("p1", 0)), 0)
    rejected { wrong.submit(1, listOf(Tap("p0", 1)), 1) }
    wrong = wrong.advance(1, 1)
    verify(wrong.view().scores.values.all { it == -1 })
}
private fun illegalAndTiming() {
    val ready = TwinSpot.start(base, 42)
    rejected { ready.submit(1, listOf(Tap("p0", 0)), 0) }; rejected { ready.tick(1, 0) }; rejected { ready.resume(0) }; rejected { ready.show(-1) }
    val g = ready.show(100)
    rejected { g.show(100) }; rejected { g.resume(0) }; rejected { g.tick(2, 100) }; rejected { g.tick(1, 99) }
    rejected { g.advance(1, 100) }; rejected { g.judge(1, "p0", 100) }
    for (taps in listOf(emptyList(), listOf(Tap("bad", 101)), listOf(Tap("p0", 99)), listOf(Tap("p0", 102)), listOf(Tap("p0", 101), Tap("p0", 101)))) rejected { g.submit(1, taps, 101) }
    rejected { g.submit(2, listOf(Tap("p0", 101)), 101) }
    rejected { g.submit(1, listOf(Tap("p0", 2600)), 2600) }
    rejected { g.pause(99) }
    val frozen = g.pause(600).roundTrip(99999)
    verify(frozen.view().remainingMs == 2000)
    verify(frozen.pause(Long.MAX_VALUE).view() == frozen.view())
    rejected { frozen.tick(1, 0) }; rejected { frozen.submit(1, listOf(Tap("p0", 0)), 0) }; rejected { frozen.resume(-1) }
    val resumed = frozen.resume(0)
    verify(resumed.tick(1, 1999).view().card == 1)
    verify(resumed.tick(1, 2000).view().card == 2)
    verify(g.tick(1, Long.MAX_VALUE).view().card == 2)
    verify(g.pause(2600).view().let { it.phase == Phase.PAUSED && it.card == 2 && it.remainingMs == 2500 })
    verify(ready.view().phase == Phase.READY && g.view().remainingMs == 2500)
    verify(TwinSpot.start(base.copy(pace = Pace.RELAXED), 0).show(0).pause(100).view().remainingMs == 5900)
    val held = TwinSpot.start(base.copy(pace = Pace.HOLD), 0).show(0)
    rejected { held.tick(1, 100) }; verify(held.pause(10000).view().card == 1)
}
private fun callOut() {
    val config = base.copy(mode = Mode.CALL_OUT, pace = Pace.HOLD, lookBack = 2)
    var g = TwinSpot.start(config, 7).show(0)
    rejected { g.submit(1, listOf(Tap("p0", 1)), 1) }; rejected { g.advance(1, 0) }; rejected { g.judge(1, "bad", 0) }; rejected { g.judge(2, null, 0) }
    g = g.judge(1, "p1", 0)
    verify(g.view().scores.getValue("p1") == -1)
    while (g.view().phase != Phase.FINISHED) {
        g = g.roundTrip(0).resume(0)
        g = g.judge(g.view().card, if (g.view().matches()) "p0" else null, 0)
    }
    verify(g.view().scores == mapOf("p0" to 4, "p1" to -1))
    rejected { g.judge(g.view().card, null, 0) }
}
private fun corruptSaves() {
    val ready = Json.parseToJsonElement(TwinSpot.start(base, 42).checkpoint(0)).jsonObject
    fun bad(s: JsonObject, key: String, value: JsonElement) = rejected { TwinSpot.restore(JsonObject(s + (key to value)).toString()) }
    bad(ready, "game", JsonPrimitive("wrong")); bad(ready, "version", JsonPrimitive(2)); bad(ready, "phase", JsonPrimitive("LIVE")); bad(ready, "phase", JsonPrimitive("FINISHED")); bad(ready, "elapsedMs", JsonPrimitive(-1)); bad(ready, "elapsedMs", JsonPrimitive(1)); bad(ready, "unknown", JsonPrimitive(0))
    val conf = ready.getValue("config").jsonObject
    bad(ready, "config", JsonObject(conf - "matches")); bad(ready, "config", JsonObject(conf + ("matches" to JsonPrimitive(0))))
    for (key in ready.keys) rejected { TwinSpot.restore(JsonObject(ready - key).toString()) }
    val pending = TwinSpot.start(base, 1).show(0).submit(1, listOf(Tap("p0", 1)), 1).pause(2)
    val saved = Json.parseToJsonElement(pending.checkpoint(0)).jsonObject
    bad(saved, "elapsedMs", JsonPrimitive(0)); bad(saved, "elapsedMs", JsonPrimitive(2500))
    fun attempt(id: String, at: Int) = JsonObject(mapOf("sideId" to JsonPrimitive(id), "elapsedMs" to JsonPrimitive(at)))
    for (a in listOf(listOf(attempt("bad", 1)), listOf(attempt("p0", -1)), listOf(attempt("p0", 3)), listOf(attempt("p0", 1), attempt("p0", 1)), listOf(attempt("p1", 1), attempt("p0", 1)))) bad(saved, "attempts", JsonArray(a))
    bad(saved, "completed", JsonArray(List(100) { JsonObject(mapOf("attempts" to JsonArray(emptyList()))) }))
    rejected { TwinSpot.restore("{") }; rejected { TwinSpot.restore("x".repeat(65537)) }
}
fun main() {
    setup(); completeGames(); arbitration(); illegalAndTiming(); callOut(); corruptSaves()
    println("Twin Spot: 6 scenario groups, $assertions assertions passed")
}

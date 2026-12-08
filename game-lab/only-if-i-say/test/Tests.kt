package app.bazilo.games.onlyifisay

import kotlinx.serialization.json.*

private val base = Config(
    listOf(Player("a", "Ada"), Player("b", "Bo"), Player("c", "Cy"), Player("d", "Dee")),
    cards = 8,
)

private fun rejected(body: () -> Unit) {
    try {
        body()
    } catch (_: IllegalArgumentException) {
        return
    }
    error("Invalid input accepted")
}

private fun json(g: OnlyIfISay, now: Long) = Json.parseToJsonElement(g.checkpoint(now)).jsonObject

private fun restored(g: OnlyIfISay, now: Long): OnlyIfISay {
    val wire = g.checkpoint(now)
    return OnlyIfISay.restore(wire).also {
        check(it.checkpoint(0) == wire)
        check(it.settings == g.settings)
    }
}

private fun setup() {
    val twelve = (1..12).map { Player("p$it", "Seat $it") }
    for (c in listOf(base, base.copy(cards = 8), base.copy(cards = 24), base.copy(players = twelve, cards = 12))) {
        restored(OnlyIfISay.start(c, -1), 0)
    }
    val wrong = listOf(
        base.copy(players = base.players.take(2)),
        base.copy(players = twelve + Player("p13", "Seat 13")),
        base.copy(cards = 7),
        base.copy(cards = 25),
        base.copy(players = base.players + Player("a", "Other")),
        base.copy(players = base.players + Player("z", "ADA")),
        base.copy(players = base.players + Player("", "Other")),
        base.copy(players = base.players + Player("z", "  ")),
        base.copy(teams = listOf(listOf("a", "b"))),
    )
    wrong.forEach { rejected { OnlyIfISay.start(it, 0) } }
    val players = base.players.toMutableList()
    val g = OnlyIfISay.start(base.copy(players = players), 42)
    players.clear()
    check(g.settings == base)
}

private fun fullGame() {
    var g = OnlyIfISay.start(base.copy(cards = 8, pace = Pace.TAP), 42)
    check(g.view().phase == Phase.READY)
    for (card in 1..8) {
        check(g.view().card == card)
        g = g.show(card, 1_000L * card)
        check(g.view().phase == Phase.LIVE && g.view().line != null)
        check(g.view().phrase.isNotBlank())
        g = g.advance(card, 1_000L * card + 10)
        check(g.view().phase == Phase.MARKING && g.view().line == null)
        val slipped = when (card) {
            2 -> setOf("b", "c")
            5 -> setOf("d")
            7 -> setOf("b")
            else -> emptySet()
        }
        g = g.confirmMarks(slipped)
    }
    check(g.view().phase == Phase.FINISHED)
    check(g.view().standings.map { it.marks } == listOf(0, 2, 1, 1))
    check(g.view().winnerIds == listOf("a"))
    check(restored(g, 0).view() == g.view())
}

private fun illegalMoves() {
    var g = OnlyIfISay.start(base.copy(pace = Pace.STANDARD), 42)
    rejected { g.advance(1, 0) }
    rejected { g.resume(1, 0) }
    rejected { g.confirmMarks(emptySet()) }
    rejected { g.show(2, 0) }
    rejected { g.show(1, -1) }
    g = g.show(1, 100)
    rejected { g.show(1, 100) }
    rejected { g.confirmMarks(setOf("a")) }
    rejected { g.advance(2, 200) }
    rejected { g.resume(1, 200) }
    g = g.advance(1, 200)
    rejected { g.advance(1, 200) }
    rejected { g.confirmMarks(setOf("stranger")) }
    g = g.confirmMarks(setOf("a"))
    check(g.view().phase == Phase.READY && g.view().card == 2)
}

private fun timing() {
    var g = OnlyIfISay.start(base.copy(cards = 8, pace = Pace.STANDARD), 42)
    g = g.show(1, 1_000)
    val line = g.view().line
    check(line != null)
    val fuse = json(g, 1_000).getValue("remainingMs").jsonPrimitive.int
    check(fuse in Pace.STANDARD.lowMs..Pace.STANDARD.highMs)

    val liveSnapshot = restored(g, 2_000)
    check(g.view().phase == Phase.LIVE && liveSnapshot.view().phase == Phase.PAUSED && liveSnapshot.view().line == null)
    g = g.pause(2_000).pause(3_000)
    check(g.checkpoint(3_000) == liveSnapshot.checkpoint(0))

    for (paused in listOf(g, liveSnapshot)) {
        var copy = paused.tick(1, Long.MAX_VALUE)
        check(copy.view().phase == Phase.PAUSED)
        rejected { copy.advance(1, 0) }
        rejected { copy.resume(2, 0) }
        copy = copy.resume(1, 100)
        check(copy.view().line == line)
        copy = copy.tick(1, 99) // stale
        val remaining = json(copy, 100).getValue("remainingMs").jsonPrimitive.int
        copy = copy.tick(1, 100L + remaining - 1)
        check(copy.view().phase == Phase.LIVE)
        copy = copy.tick(1, 100L + remaining)
        check(copy.view().phase == Phase.MARKING)
        copy = copy.confirmMarks(emptySet())
        check(copy.view().phase == Phase.READY)
    }

    // Expiry vs advance race, and checkpoint sampling that expires.
    for (first in 0..2) {
        val live = OnlyIfISay.start(base.copy(cards = 8), 42).show(1, 0)
        val fuseMs = json(live, 0).getValue("remainingMs").jsonPrimitive.int
        val race = when (first) {
            0 -> live.tick(1, fuseMs.toLong()).also { ended -> rejected { ended.advance(1, fuseMs.toLong()) } }
            1 -> live.advance(1, fuseMs.toLong() + 1)
            else -> restored(live, Long.MAX_VALUE).also { check(live.view().phase == Phase.LIVE) }
        }
        check(race.view().phase == Phase.MARKING)
    }
}

private fun pauseResumeTap() {
    var g = OnlyIfISay.start(base.copy(pace = Pace.TAP), 7).show(1, 0)
    g = g.pause(10).pause(20)
    check(g.view().phase == Phase.PAUSED)
    g = g.resume(1, 0)
    check(g.view().phase == Phase.LIVE && g.view().remainingMs == 0)
    g = g.advance(1, 5)
    check(g.view().phase == Phase.MARKING)
}

private fun contentAndDraws() {
    val actions = EnglishContent.actions
    val phrases = EnglishContent.phrases
    check(actions.size >= 40)
    check(actions.distinctBy { it.id }.size == actions.size)
    check(actions.distinctBy { it.standing }.size == actions.size)
    check(actions.all {
        it.classification == Classification.FAMILY &&
            it.standing.isNotBlank() && it.seated.isNotBlank() &&
            it.standing != it.seated
    })
    check(phrases.size >= 8 && phrases.distinct().size == phrases.size && phrases.all { it.isNotBlank() })

    fun sequence(c: Config, seed: Int): List<Triple<String, Boolean, Int>> {
        var g = OnlyIfISay.start(c, seed)
        return (1..c.cards).map { card ->
            g = g.show(card, 0)
            val v = g.view()
            val fuse = json(g, 0).getValue("remainingMs").jsonPrimitive.int
            if (c.pace == Pace.TAP) check(fuse == 0) else check(fuse in c.pace.lowMs..c.pace.highMs)
            val line = checkNotNull(v.line)
            val real = checkNotNull(v.real)
            check(v.phrase.isNotBlank())
            if (real) check(line.startsWith("${v.phrase}:"))
            else check(!line.startsWith("${v.phrase}:"))
            val body = if (c.preferSeated) {
                EnglishContent.actions.count { it.seated == line || "${v.phrase}: ${it.seated}" == line }
            } else {
                EnglishContent.actions.count { it.standing == line || "${v.phrase}: ${it.standing}" == line }
            }
            check(body == 1)
            g = restored(g, 0).resume(card, 0)
            check(g.view().line == line)
            g = if (c.pace == Pace.TAP) g.advance(card, 1) else g.tick(card, fuse.toLong())
            g = g.confirmMarks(emptySet())
            Triple(line, real, fuse)
        }
    }

    for (pace in Pace.values()) for (seated in listOf(false, true)) {
        val c = base.copy(cards = 24, pace = pace, preferSeated = seated)
        val result = sequence(c, 42)
        check(result == sequence(c, 42))
        check(result != sequence(c, -1))
        check(result.map { it.first }.zipWithNext().none { it.first == it.second })
    }
}

private fun corruptSaves() {
    val g = OnlyIfISay.start(base, 42)
    val ready = json(g, 0)
    fun bad(s: JsonObject, key: String, value: JsonElement) = rejected {
        OnlyIfISay.restore(JsonObject(s + (key to value)).toString())
    }
    bad(ready, "version", JsonPrimitive(2))
    bad(ready, "game", JsonPrimitive("other-game"))
    bad(ready, "phase", JsonPrimitive("LIVE"))
    bad(ready, "phase", JsonPrimitive("FINISHED"))
    bad(ready, "phase", JsonPrimitive("INVALID"))
    bad(ready, "remainingMs", JsonPrimitive(1))
    bad(ready, "cardIndex", JsonPrimitive(-1))
    bad(ready, "extra", JsonPrimitive(true))
    bad(ready, "completed", JsonArray(listOf(JsonArray(listOf(JsonPrimitive("stranger"))))))
    val c = ready.getValue("config").jsonObject
    bad(ready, "config", JsonObject(c + ("players" to JsonArray(emptyList()))))
    bad(ready, "config", JsonObject(c - "cards"))
    for (wire in listOf("garbage", "{}", ready.toString().dropLast(1), " ".repeat(65537))) {
        rejected { OnlyIfISay.restore(wire) }
    }
    val paused = json(g.show(1, 0), 0)
    bad(paused, "remainingMs", JsonPrimitive(0))
    bad(paused, "remainingMs", JsonPrimitive(9_001))
    bad(paused, "completed", JsonArray(List(8) { JsonArray(emptyList()) }))
}

private fun independentForks() {
    val ready = OnlyIfISay.start(base.copy(cards = 8), 42)
    val live = ready.show(1, 0)
    val before = live.view()
    val wireAtStart = live.checkpoint(0)
    val advanced = live.advance(1, 1_000)
    val frozen = live.pause(1_000)
    val expired = live.tick(1, json(live, 0).getValue("remainingMs").jsonPrimitive.int.toLong())
    check(advanced.view().phase == Phase.MARKING && expired.view().phase == Phase.MARKING)
    check(frozen.view().phase == Phase.PAUSED && frozen.view().line == null)
    val resumed = frozen.resume(1, 0)
    val remaining = json(resumed, 0).getValue("remainingMs").jsonPrimitive.int
    check(resumed.tick(1, remaining.toLong() - 1L).view().phase == Phase.LIVE)
    check(resumed.tick(1, remaining.toLong()).view().phase == Phase.MARKING)
    check(ready.view().phase == Phase.READY)
    check(before.phase == Phase.LIVE && before.card == 1 && before.line != null)
    check(live.view() == before && live.checkpoint(0) == wireAtStart)
    check(OnlyIfISay.restore(wireAtStart).view().phase == Phase.PAUSED)

    // Mid-game restore continues with identical subsequent state.
    var path = OnlyIfISay.start(base.copy(cards = 8, pace = Pace.TAP), 99)
    path = path.show(1, 0).advance(1, 1).confirmMarks(setOf("a"))
    path = path.show(2, 0)
    val mid = path.checkpoint(5)
    var fork = OnlyIfISay.restore(mid).resume(2, 0).advance(2, 1).confirmMarks(setOf("b"))
    path = path.advance(2, 1).confirmMarks(setOf("b"))
    check(fork.checkpoint(0) == path.checkpoint(0))
    check(fork.view().standings == path.view().standings)
}

fun main() {
    setup()
    fullGame()
    illegalMoves()
    timing()
    pauseResumeTap()
    contentAndDraws()
    corruptSaves()
    independentForks()
    println("Only If I Say: all checks passed")
}

package app.bazilo.games.timebomb

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test

/** Seed 42, rhymes, Standard pace: the first card and fuse pin the generator and deck order. */
private const val GOLDEN_PROMPT = "RHYME-6"
private const val GOLDEN_FUSE = 42_237

private val base = Config(listOf(Player("a", "Ada"), Player("b", "Bo")), prompts = Kind.RHYME)
private val teams = listOf(Team("x", "Comets", listOf("a", "b")), Team("y", "Moons", listOf("c", "d")))
private val squad = base.copy(players = base.players + listOf(Player("c", "Cy"), Player("d", "Dee")), teams = teams)

private fun rejected(body: () -> Unit) {
    try { body() } catch (_: IllegalArgumentException) { return }
    error("Invalid input accepted")
}
private fun json(g: TimeBomb, now: Long) = Json.parseToJsonElement(g.checkpoint(now)).jsonObject
private fun restored(g: TimeBomb, now: Long): TimeBomb {
    val wire = g.checkpoint(now)
    return TimeBomb.restore(wire).also { check(it.checkpoint(0) == wire && it.settings == g.settings) }
}

private fun setup() {
    val twelve = (1..12).map { Player("p$it", "Seat $it") }
    val boundary = base.copy(
        players = twelve,
        rounds = 12,
        teams = twelve.chunked(3).mapIndexed { i, ps -> Team("t$i", "Team $i", ps.map { it.id }) },
    )
    for (c in listOf(base.copy(rounds = 1), base, boundary, squad)) restored(TimeBomb.start(c, -1), 0)
    val wrong = listOf(
        base.copy(players = emptyList()), base.copy(players = base.players.take(1)),
        base.copy(players = twelve + Player("p13", "Seat 13")), base.copy(rounds = 0), base.copy(rounds = 13),
        base.copy(players = base.players + Player("a", "Other")), base.copy(players = base.players + Player("z", "ADA")),
        base.copy(players = base.players + Player("", "Other")), base.copy(players = base.players + Player("z", "  ")),
        base.copy(teams = listOf(Team("x", "Only", listOf("a", "b")))), squad.copy(teams = teams + teams + teams),
        squad.copy(teams = listOf(teams.first(), teams.last().copy(members = listOf("d")))),
        base.copy(teams = listOf(Team("x", "X", listOf("a")), Team("y", "Y", listOf("b")))),
        squad.copy(teams = listOf(teams.first(), teams.last().copy(id = "x"))),
        squad.copy(teams = listOf(teams.first(), teams.last().copy(name = "COMETS"))),
        squad.copy(teams = listOf(teams.first(), teams.last().copy(members = listOf("a", "d")))),
        squad.copy(teams = listOf(teams.first(), teams.last().copy(members = listOf("c", "stranger")))),
    )
    wrong.forEach { rejected { TimeBomb.start(it, 0) } }
    val members = mutableListOf("a", "b")
    val players = squad.players.toMutableList()
    val g = TimeBomb.start(squad.copy(players = players, teams = listOf(teams[0].copy(members = members), teams[1])), 42)
    players.clear(); members.clear()
    check(g.settings == squad)
}

private fun timing() {
    var g = TimeBomb.start(base.copy(rounds = 2), 42)
    check(g.view().phase == Phase.READY && g.view().holder.id == "a")
    rejected { g.pass(Turn(1, 0), 0) }; rejected { g.resume(1, 0) }; rejected { g.arm(2, 0) }
    rejected { g.arm(1, -1) }; rejected { g.next(1) }
    g = g.arm(1, 1_000)
    rejected { g.arm(1, 1_000) }; rejected { g.pass(Turn(1, 0), 999) }
    val prompt = g.view().prompt
    val fuse = json(g, 1_000).getValue("remainingMs").jsonPrimitive.int
    check(prompt?.id == GOLDEN_PROMPT && fuse == GOLDEN_FUSE)
    check(g.view().heat == 0f)
    g = g.pass(Turn(1, 0), 2_000)
    rejected { g.pass(Turn(1, 0), 2_000) }
    check(g.view().holder.id == "b")
    val liveSnapshot = restored(g, 5_000)
    check(g.view().phase == Phase.LIVE && liveSnapshot.view().phase == Phase.PAUSED && liveSnapshot.view().prompt == null)
    g = g.pause(5_000).pause(7_000)
    check(g.checkpoint(7_000) == liveSnapshot.checkpoint(0))
    for (paused in listOf(g, liveSnapshot)) {
        var copy = paused.tick(1, Long.MAX_VALUE)
        rejected { copy.pass(Turn(1, 1), 0) }
        rejected { copy.resume(2, 0) }
        copy = copy.resume(1, 100)
        check(copy.view().prompt == prompt)
        copy = copy.tick(1, 99) // stale pre-resume sample
        check(copy.view().heat == 4_000f / Pace.STANDARD.highMs)
        copy = copy.pass(Turn(1, 1), fuse - 3_901L) // one ms left
        copy = copy.pass(Turn(1, 2), fuse - 3_900L) // exactly at expiry: Ada still holds
        check(copy.view().phase == Phase.RECAP && copy.view().holder.id == "a")
        check(copy.view().standings.map { it.marks } == listOf(1, 0))
        copy = copy.tick(1, Long.MAX_VALUE).pause(Long.MAX_VALUE)
        check(restored(copy, 0).view() == copy.view())
        rejected { copy.next(2) }; copy = copy.next(1); rejected { copy.next(1) }
        check(copy.view().holder.id == "b")
        copy = copy.arm(2, 100)
        val fuse2 = json(copy, 100).getValue("remainingMs").jsonPrimitive.int
        copy = copy.tick(1, Long.MAX_VALUE)
        check(copy.view().phase == Phase.LIVE)
        copy = copy.pause(100L + fuse2) // expiry also beats pause
        // The last round still shows its BOOM and standings before the results.
        check(copy.view().phase == Phase.RECAP && copy.view().winnerIds.isEmpty() && copy.view().holder.id == "b")
        check(restored(copy, 0).view() == copy.view())
        rejected { copy.arm(3, 0) }; rejected { copy.next(1) }
        copy = copy.next(2)
        check(copy.view().phase == Phase.FINISHED && copy.view().winnerIds == listOf("a", "b"))
        check(restored(copy, 0).view() == copy.view())
        rejected { copy.next(2) }; rejected { copy.arm(3, 0) }
    }
    // Both callback orderings, and timeout detected by the save operation itself.
    for (first in 0..2) {
        val live = TimeBomb.start(base.copy(rounds = 1), 42).arm(1, 0)
        val f = GOLDEN_FUSE.toLong()
        val race = when (first) {
            0 -> live.tick(1, f).also { ended -> rejected { ended.pass(Turn(1, 0), f) } }
            1 -> live.pass(Turn(1, 0), f + 1).tick(1, f + 1)
            else -> restored(live, Long.MAX_VALUE).also { check(live.view().phase == Phase.LIVE) }
        }
        check(race.view().phase == Phase.RECAP && race.view().standings.sumOf { it.marks } == 1)
        check(race.next(1).view().winnerIds == listOf("b"))
    }
}

private fun teamGame() {
    var g = TimeBomb.start(squad.copy(rounds = 3), 42)
    for ((i, passes) in listOf(2, 0, 3).withIndex()) {
        val r = i + 1
        g = g.arm(r, 0)
        check(g.view().holder.id == listOf("a", "c", "b")[i])
        repeat(passes) { g = g.pass(g.view().turn, 1_000L + it) }
        g = g.tick(r, 80_000)
        check(g.view().holder.id == listOf("b", "c", "c")[i])
        g = g.next(r)
    }
    check(g.view().standings.map { it.marks } == listOf(1, 2) && g.view().winnerIds == listOf("x"))
    // Soot stays with the player even though marks count for the team.
    check(g.view().playerMarks == mapOf("b" to 1, "c" to 2))
}

private val banned = Regex("drink|juice|beer|wine|milk|\\btea\\b|coffee|soda|\\bcup\\b|glass|bottle|\\bshot\\b|cocktail|\\bbar\\b", RegexOption.IGNORE_CASE)

private fun contentAndDraws() {
    val all = EnglishContent.prompts
    check(all.size >= 80 && all.distinctBy { it.id }.size == all.size && all.distinctBy { it.text }.size == all.size)
    check(all.all { it.classification == Classification.FAMILY && it.text.isNotBlank() && !banned.containsMatchIn(it.text) })
    check(Kind.entries.all { k -> all.count { it.kind == k } >= 15 })
    check(all.filter { it.kind == Kind.LETTER || it.kind == Kind.RHYME }.all { !it.cue.isNullOrBlank() })
    fun sequence(c: Config, seed: Int): List<Pair<String, Int>> {
        var g = TimeBomb.start(c.copy(rounds = 12), seed)
        return (1..12).map { r ->
            g = g.arm(r, 0)
            val card = checkNotNull(g.view().prompt)
            check(c.prompts == null || c.prompts == card.kind)
            val fuse = json(g, 0).getValue("remainingMs").jsonPrimitive.int
            check(fuse in c.pace.lowMs..c.pace.highMs)
            g = restored(g, 0).resume(r, 0)
            check(g.view().prompt == card)
            g = g.tick(r, fuse.toLong()).next(r)
            card.id to fuse
        }
    }
    for (kind in listOf(null) + Kind.entries) {
        for (pace in Pace.entries) {
            val c = base.copy(prompts = kind, pace = pace)
            val result = sequence(c, 42)
            check(result == sequence(c, 42) && result != sequence(c, -1))
            val ids = result.map { it.first }
            // Every deck has more than 12 cards: no repeats in a 12-round game.
            check(ids.distinct().size == ids.size)
        }
    }
}

private fun corruptSaves() {
    val g = TimeBomb.start(base, 42)
    val ready = json(g, 0)
    fun bad(s: JsonObject, key: String, value: JsonElement) = rejected {
        TimeBomb.restore(JsonObject(s + (key to value)).toString())
    }
    bad(ready, "version", JsonPrimitive(1)); bad(ready, "version", JsonPrimitive(3)); bad(ready, "game", JsonPrimitive("other-game"))
    bad(ready, "phase", JsonPrimitive("LIVE")); bad(ready, "phase", JsonPrimitive("FINISHED"))
    bad(ready, "phase", JsonPrimitive("RECAP")); bad(ready, "phase", JsonPrimitive("INVALID"))
    bad(ready, "remainingMs", JsonPrimitive(1)); bad(ready, "passes", JsonPrimitive(-1))
    bad(ready, "passes", JsonPrimitive(1)); bad(ready, "extra", JsonPrimitive(true))
    bad(ready, "completed", JsonArray(List(6) { JsonPrimitive(0) })); bad(ready, "completed", JsonArray(listOf(JsonPrimitive(-1))))
    val c = ready.getValue("config").jsonObject
    bad(ready, "config", JsonObject(c + ("players" to JsonArray(emptyList()))))
    bad(ready, "config", JsonObject(c - "rounds"))
    for (wire in listOf("garbage", "{}", ready.toString().dropLast(1), " ".repeat(65537))) rejected { TimeBomb.restore(wire) }
    val live = json(g.arm(1, 0), 0)
    bad(live, "remainingMs", JsonPrimitive(0)); bad(live, "remainingMs", JsonPrimitive(GOLDEN_FUSE + 1))
    bad(live, "completed", JsonArray(List(5) { JsonPrimitive(0) }))
}

private fun independentForks() {
    val ready = TimeBomb.start(base.copy(rounds = 1), 42)
    val live = ready.arm(1, 0)
    val before = live.view()
    val wireAtStart = live.checkpoint(0)
    val passed = live.pass(before.turn, 1_000)
    val frozen = live.pause(5_000)
    val f = GOLDEN_FUSE.toLong()
    val untouchedResult = live.tick(1, f)
    val passedResult = passed.tick(1, f)
    check(untouchedResult.next(1).view().winnerIds == listOf("b") && passedResult.next(1).view().winnerIds == listOf("a"))
    check(passed.view().turn == Turn(1, 1) && passed.view().phase == Phase.LIVE)
    val resumed = frozen.resume(1, 0)
    check(resumed.tick(1, f - 5_001).view().phase == Phase.LIVE)
    check(resumed.tick(1, f - 5_000).view() == untouchedResult.view())
    check(frozen.view().phase == Phase.PAUSED && frozen.view().prompt == null)
    check(ready.view().phase == Phase.READY && ready.view().turn == Turn(1, 0))
    check(before.phase == Phase.LIVE && before.turn == Turn(1, 0) && before.holder.id == "a")
    check(before.prompt != null && before.standings.map { it.marks } == listOf(0, 0) && before.winnerIds.isEmpty())
    check(live.view() == before && live.checkpoint(0) == wireAtStart)
    check(TimeBomb.restore(wireAtStart).view().phase == Phase.PAUSED)
}

/** The game-lab checks (docs/games/time-bomb/test-scenarios.md), one test per group. */
class TimeBombRulesTest {
    @Test fun setupAndBoundaries() = setup()

    @Test fun timingPauseExpiryAndRestore() = timing()

    @Test fun teamRelayAndScoring() = teamGame()

    @Test fun contentAndDeterministicDraws() = contentAndDraws()

    @Test fun corruptSavesRejected() = corruptSaves()

    @Test fun branchIndependence() = independentForks()
}

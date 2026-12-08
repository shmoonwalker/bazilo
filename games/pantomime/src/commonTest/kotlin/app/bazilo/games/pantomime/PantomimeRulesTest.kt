package app.bazilo.games.pantomime

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test

private fun people(n: Int) = List(n) { Player("p$it", "Player $it") }
private fun teams(n: Int, k: Int): Config {
    val p = people(n)
    return Config(p, Mode.TEAMS, List(k) { t -> Team("t$t", "Team $t", p.filterIndexed { i, _ -> i % k == t }.map { it.id }) })
}
private fun rejected(f: () -> Unit) {
    try { f() } catch (_: IllegalArgumentException) { return }
    error("Expected rejection")
}
private fun Pantomime.denies(f: () -> Unit) {
    val before = view()
    val save = checkpoint()
    rejected(f)
    check(view() == before && checkpoint() == save)
}
private fun Pantomime.revealToActor(): Pantomime {
    val v = view()
    return reveal(v.turn, v.seat!!.actor)
}
private fun play(config: Config, seed: Int, action: (View, Prompt) -> Outcome): View {
    var g = Pantomime.start(config, seed)
    while (g.view().phase != Phase.FINISHED) {
        val v = g.view()
        val reading = g.revealToActor()
        val card = reading.view().prompt!!
        g = reading.startActing(v.turn)
        g = when (action(v, card)) {
            Outcome.CORRECT -> g.correct(v.turn)
            Outcome.PASS -> g.pass(v.turn)
            Outcome.TIMEOUT -> g.elapse(v.turn, Long.MAX_VALUE)
        }
        check(g.view().prompt == null)
        g = g.advance(v.turn)
    }
    return g.view()
}

private fun configurations() {
    val base = Config(people(2))
    val group = teams(5, 2)
    for (n in 2..12) Config(people(n)).validate()
    for (n in listOf(0, 1, 13)) rejected { Config(people(n)).validate() }
    for (seconds in listOf(30, 60, 90)) for (cycles in 1..3) base.copy(seconds = seconds, cycles = cycles).validate()
    val a = group.teams[0]; val b = group.teams[1]
    val invalid = listOf(
        base.copy(teams = group.teams), base.copy(mode = Mode.TEAMS), base.copy(seconds = 59),
        base.copy(cycles = 0), base.copy(cycles = 4), base.copy(players = listOf(Player("a", "Sam"), Player("A", "Lee"))),
        base.copy(players = listOf(Player("a", "Sam"), Player("b", "sAM"))),
        base.copy(players = listOf(Player("a", ""), Player("b", "Lee"))),
        group.copy(teams = listOf(a)), teams(10, 5), teams(3, 2),
        group.copy(teams = listOf(a, b.copy(id = a.id))), group.copy(teams = listOf(a, b.copy(name = a.name))),
        group.copy(teams = listOf(a, b.copy(members = a.members.take(2)))),
        group.copy(teams = listOf(a.copy(members = a.members.drop(1)), b)),
        group.copy(teams = listOf(a, b.copy(members = listOf("p1", "unknown")))),
        Config(people(6), Mode.TEAMS, listOf(Team("a", "A", listOf("p0", "p1")), Team("b", "B", listOf("p2", "p3", "p4", "p5")))),
    )
    invalid.forEach { rejected { Pantomime.start(it, 0) } }
    val mutableRoster = people(4).toMutableList()
    val mutableTeam = mutableListOf("p0", "p1")
    val g = Pantomime.start(Config(mutableRoster, Mode.TEAMS, listOf(Team("a", "A", mutableTeam), Team("b", "B", listOf("p2", "p3")))), 0)
    mutableRoster.clear(); mutableTeam.clear()
    check(g.settings().players.size == 4 && g.settings().teams.first().members == listOf("p0", "p1"))
}

private fun schedulingAndScores() {
    for (n in 2..12) {
        val solo = mutableListOf<Seat>()
        val end = play(Config(people(n), cycles = 2), 0) { v, _ -> solo.add(v.seat!!); Outcome.CORRECT }
        check(end.scores == people(n).associate { it.id to 2 } && end.winners.size == n)
        check(solo.map { it.actor } == (people(n) + people(n)).map { it.id })
        check(solo.map { it.guesser } == solo.map { it.actor }.let { it.drop(1) + it.take(1) })
        for (k in 2..4) {
            if (n >= k * 2) {
                val c = teams(n, k).copy(cycles = 3)
                val seats = mutableListOf<Seat>()
                val scores = play(c, 9) { v, _ ->
                    val s = v.seat!!
                    seats.add(s)
                    if (s.scoringId == "t0") Outcome.CORRECT else Outcome.PASS
                }
                val slots = c.teams.maxOf { it.members.size } * c.cycles
                check(scores.winners == listOf("t0") && scores.scores.getValue("t0") == slots)
                check(seats.map { it.scoringId } == List(slots * k) { "t${it % k}" })
                c.teams.forEach { team ->
                    val rotations = seats.filter { it.scoringId == team.id }
                    check(rotations.size == slots)
                    rotations.forEachIndexed { i, s ->
                        check(s.actor == team.members[i % team.members.size] && s.guesser == team.members[(i + 1) % team.members.size])
                        check(s.actor != s.guesser)
                    }
                }
            }
        }
    }
    val draw = play(teams(5, 2), 4) { _, _ -> Outcome.TIMEOUT }
    check(draw.winners == listOf("t0", "t1") && draw.scores.values.all { it == 0 })
}

private fun contentAndSeed() {
    check(cards.size == 36 && cards.distinctBy { it.id }.size == cards.size && cards.distinctBy { it.text }.size == cards.size)
    fun ids(seed: Int, theme: Theme?, difficulty: Difficulty?): List<String> {
        val got = mutableListOf<String>()
        play(Config(people(12), cycles = 3, theme = theme, difficulty = difficulty), seed) { _, p ->
            check((theme == null || p.theme == theme) && (difficulty == null || p.difficulty == difficulty))
            check(p.audience == Audience.FAMILY); got.add(p.id); Outcome.PASS
        }
        val size = cards.count { (theme == null || it.theme == theme) && (difficulty == null || it.difficulty == difficulty) }
        check(got.chunked(size).all { bag -> bag.size == bag.distinct().size })
        check(got.zipWithNext().none { it.first == it.second })
        return got
    }
    for (t in listOf(null) + Theme.values().toList()) for (d in listOf(null) + Difficulty.values().toList()) ids(-1, t, d)
    check(ids(42, Theme.EVERYDAY, Difficulty.EASY).take(3) == listOf("day-e-2", "day-e-3", "day-e-1"))
    check(ids(Int.MIN_VALUE, null, null) == ids(Int.MIN_VALUE, null, null))
    check(ids(1, null, null) != ids(2, null, null))
}

private fun interruptions() {
    val c = Config(people(2), seconds = 30)
    val g = Pantomime.start(c, 4)
    fun restored(source: Pantomime): Pantomime {
        val json = source.checkpoint()
        check(cards.none { it.text in json || it.id in json })
        val copy = Pantomime.restore(json)
        check(copy.settings() == c && copy.checkpoint() == json && copy.view().prompt == null)
        return copy
    }
    val h = restored(g)
    check(h.view().paused); h.denies { h.reveal(1, "p0") }
    g.denies { g.resume() }; g.denies { g.correct(1) }; g.denies { g.reveal(1, "p1") }
    g.denies { g.startActing(1) }; g.denies { g.advance(1) }; g.denies { g.pass(1) }
    val reading = g.revealToActor()
    val prompt = reading.view().prompt!!
    check(restored(reading).resume().revealToActor().view().prompt == prompt)
    reading.denies { reading.elapse(1, 1000) }; reading.denies { reading.correct(1) }
    val acting = reading.startActing(1); check(acting.view().prompt == null)
    acting.denies { acting.elapse(1, -1) }; acting.denies { acting.correct(2) }
    val nearlyExpired = acting.elapse(1, 0).elapse(1, 29999)
    val timed = restored(nearlyExpired)
    val paused = nearlyExpired.pause().pause()
    check(timed.view() == paused.view() && timed.view().remainingMs == 1)
    val uninterrupted = nearlyExpired.elapse(1, 1)
    val recaps = listOf(timed, paused).map { runner ->
        runner.denies { runner.elapse(1, Long.MAX_VALUE) }
        val gate = runner.resume()
        gate.denies { gate.elapse(1, 1) }
        val reread = gate.revealToActor()
        check(reread.view().prompt == prompt)
        val recap = reread.startActing(1).elapse(1, 1)
        check(recap.view().outcome == Outcome.TIMEOUT && recap.view().remainingMs == 0)
        recap.denies { recap.correct(1) }; recap.denies { recap.pass(1) }
        check(recap.checkpoint() == uninterrupted.checkpoint())
        recap
    }
    val nextCard = uninterrupted.advance(1).revealToActor().view().prompt!!
    for (recap in recaps + restored(uninterrupted).resume()) {
        check(recap.view() == uninterrupted.view())
        val next = recap.advance(1)
        check(next.view().remainingMs == 30000); next.denies { next.reveal(1, "p0") }
        val secondRead = next.revealToActor().pause().resume().revealToActor()
        check(secondRead.view().prompt == nextCard)
        val finalRecap = secondRead.startActing(2).elapse(2, 29999).correct(2)
        val finished = finalRecap.advance(2)
        check(finished.view() == restored(finalRecap).resume().advance(2).view() && finished.view().winners == listOf("p1"))
        check(restored(finished).view() == finished.view())
        finished.denies { finished.advance(2) }; finished.denies { finished.pause() }
    }
    val skipped = Pantomime.start(c, 0).revealToActor().pass(1)
    check(skipped.view().outcome == Outcome.PASS && skipped.view().scores.values.all { it == 0 })
}

private fun independentBranches() {
    val root = Pantomime.start(teams(5, 2), 734)
    val rootView = root.view()
    val rootSave = root.checkpoint()
    val reading = root.revealToActor()
    val secretView = reading.view()
    val acting = reading.startActing(1)
    val actingView = acting.view()
    val tick = acting.elapse(1, 12000)
    val tickSave = tick.checkpoint()
    val branches = listOf(tick.correct(1), tick.pass(1), tick.elapse(1, Long.MAX_VALUE))
    val snapshots = branches.map { it.checkpoint() }
    val covered = tick.pause()
    check(covered.view().paused && covered.view().prompt == null && covered.view().remainingMs == 48000)
    check(covered.resume().revealToActor().view().prompt == secretView.prompt)
    check(branches.map { it.view().outcome } == listOf(Outcome.CORRECT, Outcome.PASS, Outcome.TIMEOUT))
    check(branches.map { it.view().scores["t0"] } == listOf(1, 0, 0))
    check(branches.map { it.advance(1).revealToActor().view().prompt!! }.distinct().size == 1)
    check(branches.map { it.checkpoint() } == snapshots)
    check(root.view() == rootView && root.checkpoint() == rootSave && rootView.phase == Phase.HANDOFF)
    check(reading.view() == secretView && secretView.prompt != null)
    check(acting.view() == actingView && actingView.remainingMs == 60000 && actingView.prompt == null)
    check(tick.checkpoint() == tickSave && tick.view().phase == Phase.ACTING && !tick.view().paused)
}

private fun corruptCheckpoints() {
    val valid = Json.parseToJsonElement(Pantomime.start(Config(people(2)), 5).checkpoint()).jsonObject
    val atLimit = valid.toString().padEnd(65_536)
    check(Pantomime.restore(atLimit).view().paused)
    rejected { Pantomime.restore(atLimit + " ") }
    fun bad(vararg mods: Pair<String, JsonElement>) = rejected { Pantomime.restore(JsonObject(valid + mods.toMap()).toString()) }
    bad("game" to JsonPrimitive("other")); bad("version" to JsonPrimitive(2))
    for (p in listOf("PRIVATE", "ACTING", "RECAP", "FINISHED", "FUTURE")) bad("phase" to JsonPrimitive(p))
    bad("remainingMs" to JsonPrimitive(60001)); bad("remainingMs" to JsonPrimitive(0))
    bad("outcomes" to JsonArray(List(2) { JsonPrimitive("PASS") }))
    bad("outcomes" to JsonArray(listOf(JsonPrimitive("BONUS"))))
    bad("config" to JsonObject(valid.getValue("config").jsonObject + ("cycles" to JsonPrimitive(0))))
    bad("extra" to JsonPrimitive(false))
    rejected { Pantomime.restore("{") }; rejected { Pantomime.restore(JsonObject(valid - "version").toString()) }
}

/** The game-lab checks (docs/games/pantomime/test-scenarios.md), one test per group. */
class PantomimeRulesTest {
    @Test fun setupAndBoundaries() = configurations()

    @Test fun fairnessAndScoring() = schedulingAndScores()

    @Test fun contentAndDeterministicDraws() = contentAndSeed()

    @Test fun timingPauseAndRestore() = interruptions()

    @Test fun branchIndependence() = independentBranches()

    @Test fun corruptSavesRejected() = corruptCheckpoints()
}

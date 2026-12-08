package app.bazilo.games.bussen

import kotlin.test.Test

private val pair = listOf(Player("a", "Ada", "plum"), Player("b", "Bea", "pink"))
private fun reject(block: () -> Unit) {
    try { block() } catch (_: IllegalArgumentException) { return }
    error("Expected an invalid request to be rejected")
}
private fun Bussen.go(move: Move): Bussen = act(view().revision, view().actor, move)

private fun setup() {
    for (n in listOf(0, 1, 9)) reject { Bussen.start(List(n) { Player("$it", "Seat $it") }, seed = 0) }
    for (bad in listOf(
        Player("a", "Other"),
        Player(" ", "C"),
        Player("c", "  "),
        Player("c", " aDa "),
        Player("x".repeat(65), "C"),
        Player("c", "x".repeat(65)),
        Player("c", "C", "x".repeat(49)),
    )) {
        reject { Bussen.start(listOf(pair[0], bad), seed = 0) }
    }
    for (r in listOf(Rules(1), Rules(6), Rules(stops = 0), Rules(stops = 6))) reject { Bussen.start(pair, r, 1) }
    for (t in listOf(listOf(emptyList<String>()), listOf(listOf("a", "b")), listOf(listOf("a"), listOf("a", "ghost")))) {
        reject { Bussen.start(pair, seed = 0, teams = t) }
    }
    val roster = pair.toMutableList()
    val s = Bussen.start(roster, seed = 1)
    roster.clear()
    check(s.roster == pair && s.rules == Rules())
    val v = s.view()
    check(v.stage == Stage.DEAL && v.step == Step.HANDOFF && v.actor == "a" && v.question == 1)
    val ready = s.go(Move.OPEN)
    reject { ready.act(0, "a", Move.RED) }
    reject { ready.act(1, "b", Move.RED) }
    reject { ready.act(1, null, Move.RED) }
    reject { ready.go(Move.OPEN) }
    reject { ready.go(Move.FLIP) }
    reject { s.go(Move.RED) }
    check(s.view() == v && ready.go(Move.RED).view().correct == true)
    check(ready.go(Move.BLACK).view().correct == false)
    check(ready.view().reveal == null && ready.view().standings.all { it.points == 0 })
}

private fun roundTrip(s: Bussen) {
    val initial = s.view()
    val encoded = s.checkpoint()
    val paused = s.pause()
    val restored = Bussen.restore(encoded)
    check(restored.checkpoint() == encoded && restored.view() == paused.view())
    check(restored.rules == s.rules && restored.roster == s.roster)
    if (initial.stage != Stage.RESULTS) {
        val mask = restored.view()
        check(
            mask.step == Step.COVERED && mask.references.isEmpty() && mask.reveal == null &&
                mask.awards.isEmpty() && mask.correct == null && mask.choices.isEmpty() && mask.standings.isEmpty(),
        )
        reject { restored.go(Move.NEXT) }
        reject { restored.resume("unknown") }
        check(paused.pause().view() == mask)
        val confirmed = restored.resume(initial.actor)
        check(confirmed.view() == initial)
        reject { confirmed.resume(initial.actor) }
        check(confirmed.go(initial.choices.last()).view() == s.go(initial.choices.last()).view())
    } else {
        check(restored.view() == initial)
        reject { restored.go(Move.NEXT) }
    }
}

private fun corrupt() {
    val base = Bussen.start(pair, Rules(2, 1), seed = 21).go(Move.OPEN).checkpoint()
    fun corruptOne(old: String, new: String) {
        check(old in base)
        reject { Bussen.restore(base.replace(old, new)) }
    }
    corruptOne("\"version\":1", "\"version\":2")
    corruptOne("\"bussen\"", "\"pantomime\"")
    corruptOne("\"pyramidRows\":2", "\"pyramidRows\":9")
    corruptOne("\"name\":\"Bea\"", "\"name\":\"ada\"")
    corruptOne("\"OPEN\"", "\"FLIP\"")
    corruptOne("\"OPEN\"", "\"TYPO\"")
    corruptOne("\"actor\":\"a\"", "\"actor\":null")
    corruptOne("\"seed\":21", "\"extra\":0,\"seed\":21")
    corruptOne("\"OPEN\"}", "\"OPEN\"}," + List(301) { """{"actor":"a","move":"RED"}""" }.joinToString(","))
    reject { Bussen.restore(base.dropLast(3)) }
    reject { Bussen.restore(" ".repeat(128001)) }
}

// Independent accounting from visible cards: reproduce ranks, awards and conditions, never read the seed/deck from saves.
private fun play(players: List<Player>, rules: Rules, seed: Int, recover: Boolean = false): View {
    var s = Bussen.start(players, rules, seed)
    val hands = players.associate { it.id to mutableListOf<Card>() }
    val dealt = mutableSetOf<Card>()
    val hits = mutableMapOf<String, Int>()
    val score = mutableMapOf<String, Int>()
    val bus = mutableMapOf<String, Int>()
    val seenRiders = mutableListOf<String>()
    var previousBus: Card? = null
    var guesses = 0; var tiles = 0; var busTurns = 0
    val order = players.map { it.id }
    val rows = (1..rules.pyramidRows).flatMap { row -> List(rules.pyramidRows - row + 1) { row } }
    while (true) {
        val v = s.view()
        if (recover) roundTrip(s)
        check(v.revision <= 246)
        if (v.stage == Stage.RESULTS) {
            check(guesses == players.size * 4 && tiles == rows.size)
            val most = hands.values.maxOf { it.size }
            val riders = order.filter { most > 0 && hands.getValue(it).size == most }
            check(v.riders == riders && seenRiders == riders && busTurns == riders.size * rules.stops)
            check(v.standings.map { it.player.id } == order)
            for (p in v.standings) {
                val id = p.player.id
                check(p.predictions == (hits[id] ?: 0) && p.pyramid == (score[id] ?: 0) && p.busHits == (bus[id] ?: 0))
                check(p.remaining == hands.getValue(id).size && p.points == p.predictions + p.pyramid)
            }
            check(v.winners == order.filter { id -> (hits[id] ?: 0) + (score[id] ?: 0) == v.standings.maxOf { it.points } })
            check(v.choices.isEmpty() && v.reveal == null)
            reject { s.go(Move.OPEN) }
            return v
        }
        val move = when (v.step) {
            Step.HANDOFF -> {
                check(v.references.isEmpty() && v.reveal == null && v.choices == listOf(Move.OPEN))
                Move.OPEN
            }

            Step.FEEDBACK -> Move.NEXT

            Step.CHOICE -> v.choices[(v.revision + (seed and 7)) % v.choices.size]

            else -> error("Unexpected $v")
        }
        s = s.go(move)
        val after = s.view()
        if (v.step != Step.CHOICE) continue
        val c = checkNotNull(after.reveal)
        check(after.step == Step.FEEDBACK && v.reveal == null)
        if (v.stage != Stage.BUS) check(dealt.add(c))
        if (v.stage == Stage.PYRAMID) {
            check(v.pyramidRow == rows[tiles++] && v.actor == null)
            val awards = mutableMapOf<String, Int>()
            for ((id, hand) in hands) {
                val n = hand.count { it.rank == c.rank }
                hand.removeAll { it.rank == c.rank }
                if (n > 0) { awards[id] = n * v.pyramidRow; score[id] = (score[id] ?: 0) + awards.getValue(id) }
            }
            check(after.awards == awards && after.correct == null)
            continue
        }
        val id = checkNotNull(v.actor)
        if (v.stage == Stage.DEAL) {
            check(id == order[guesses % players.size] && v.question == guesses / players.size + 1)
            check(v.references == hands.getValue(id))
            check(
                v.choices == when (v.question) {
                    1 -> listOf(Move.RED, Move.BLACK)

                    2 -> listOf(Move.HIGHER, Move.LOWER)

                    3 -> listOf(Move.INSIDE, Move.OUTSIDE)

                    else -> if (rules.fourth == Fourth.FAMILIAR_SUIT) {
                        listOf(Move.SEEN, Move.NEW)
                    } else {
                        listOf(Move.HEARTS, Move.DIAMONDS, Move.CLUBS, Move.SPADES)
                    }
                },
            )
            guesses++
            hands.getValue(id).add(c)
        } else {
            check(v.stop == busTurns % rules.stops + 1 && v.references.size == 1)
            if (v.stop == 1) seenRiders.add(id) else check(v.references.single() == previousBus)
            previousBus = c
            busTurns++
        }
        val ranks = v.references.map { it.rank }.sorted()
        val ok = when (move) {
            Move.RED -> c.suit in listOf(Suit.HEARTS, Suit.DIAMONDS)
            Move.BLACK -> c.suit in listOf(Suit.CLUBS, Suit.SPADES)
            Move.HIGHER -> ranks.first() < c.rank
            Move.LOWER -> ranks.first() > c.rank
            Move.INSIDE -> c.rank in (ranks[0] + 1) until ranks[1]
            Move.OUTSIDE -> c.rank !in ranks[0]..ranks[1]
            Move.SEEN -> c.suit in v.references.map { it.suit }
            Move.NEW -> c.suit !in v.references.map { it.suit }
            else -> move.name == c.suit.name
        }
        check(after.correct == ok && after.references == v.references)
        check(after.awards == if (ok && v.stage == Stage.DEAL) mapOf(id to 1) else emptyMap())
        if (ok) { val counter = if (v.stage == Stage.DEAL) hits else bus; counter[id] = (counter[id] ?: 0) + 1 }
    }
}

private fun examples() {
    var s = Bussen.start(pair, Rules(2, 1), seed = 1)
    val answers = listOf(Move.RED, Move.BLACK, Move.LOWER, Move.LOWER, Move.INSIDE, Move.OUTSIDE, Move.SEEN, Move.NEW)
    val ranks = listOf(9, 13, 2, 7, 4, 5, 9, 10)
    for ((i, answer) in answers.withIndex()) {
        s = s.go(Move.OPEN).go(answer)
        check(s.view().reveal!!.rank == ranks[i] && s.view().correct == true)
        s = s.go(Move.NEXT)
    }
    for (award in listOf(mapOf("b" to 1), emptyMap(), mapOf("a" to 4))) {
        s = s.go(Move.FLIP)
        check(s.view().awards == award)
        s = s.go(Move.NEXT)
    }
    s = s.go(Move.OPEN)
    check(s.view().actor == "b" && s.view().references == listOf(Card(Suit.HEARTS, 8)))
    s = s.go(Move.HIGHER)
    check(s.view().reveal == Card(Suit.SPADES, 9))
    val result = s.go(Move.NEXT).view()
    check(result.winners == listOf("a") && result.standings.map { it.points } == listOf(8, 5))
    check(result.standings[1].busHits == 1)

    // Both seats deliberately miss every question. Seed 2: equal sixes in Bea's second
    // AND third questions; neither HIGHER nor OUTSIDE wins. The pyramid has no matches.
    var tie = Bussen.start(pair, Rules(2, 2), seed = 2)
    for (m in listOf(Move.BLACK, Move.BLACK, Move.LOWER, Move.HIGHER, Move.INSIDE, Move.OUTSIDE, Move.SEEN, Move.NEW)) {
        tie = tie.go(Move.OPEN).go(m)
        check(tie.view().correct == false)
        tie = tie.go(Move.NEXT)
    }
    while (tie.view().stage != Stage.RESULTS) tie = tie.go(tie.view().choices.first())
    check(tie.view().riders == listOf("a", "b") && tie.view().winners == listOf("a", "b"))
    val noBus = play(pair, Rules(5, 5), 8)
    check(noBus.riders.isEmpty() && noBus.standings.all { it.remaining == 0 })
}

private fun recoverAndReplay() {
    val a = play(pair, Rules(2, 2), 2, recover = true)
    check(play(pair, Rules(2, 2), 2) == a)
}

private fun allSizesAndSeeds() {
    for (n in 2..8) {
        for (fourth in Fourth.entries) {
            for (seed in listOf(Int.MIN_VALUE, -1, 0, 5, Int.MAX_VALUE)) {
                play(List(n) { Player("id-$it", "Seat ${it + 1}") }, Rules(5, 5, fourth), seed)
            }
        }
    }
}

/** The game-lab checks (docs/games/bussen/test-scenarios.md), one test per group. */
class BussenRulesTest {
    @Test fun setupAndBoundaries() = setup()

    @Test fun corruptSavesRejected() = corrupt()

    @Test fun documentedExamples() = examples()

    @Test fun recoveryAndDeterminism() = recoverAndReplay()

    @Test fun exhaustiveSizesAndSeeds() = allSizesAndSeeds()
}

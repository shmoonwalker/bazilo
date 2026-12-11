package app.bazilo.playthrough

import app.bazilo.core.ThemeMode
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Scripted play-throughs of every bundled game, tapped the way a person would.
 * `./gradlew :composeApp:recordPlaythroughs` records them; plain `jvmTest` just plays them.
 */
class PlaythroughTest {
    @Test fun outsider() = playthrough("outsider") {
        openGame("Outsider")
        setUp(listOf("Ada", "Bea", "Cy", "Dan")) {
            repeat(2) { tap("Decrease Rounds", then = 300) }
        }
        playUntilResults(
            listOf("^Confirm vote for", "^I'm .*: (show my card|open my ballot)", "^Hide and pass", "^Clue done", "^Start the vote", "^Next round", "^(Ada|Bea|Cy|Dan)$")
                .map(::Regex),
            onMove = keyFirst(
                "^I'm Ada: show my card" to "secret-card",
                "^Hide and pass" to "pass-the-phone",
                "^Clue done" to "clues",
                "^Start the vote" to "vote-pass",
                "^(Ada|Bea|Cy|Dan)$" to "ballot",
                "^Confirm vote for" to "after-vote",
            ) then { n, _ -> if (n == 1) pauseAndResume() },
        )
        results()
    }

    /** Time Bomb v2: light the fuse, pass the ticking bomb round the table, BOOM, standings, podium. */
    @Test fun timeBomb() = playthrough("time-bomb") {
        openGame("Time Bomb")
        setUp(listOf("Ada", "Bea", "Cy", "Dan")) {
            repeat(3) { tap("Decrease Rounds", then = 300) }
        }
        playTimeBomb()
        results()
    }

    /** Time Bomb in teams (team colours, team totals, team podium), dark theme. */
    @Test fun timeBombTeams() = playthrough("time-bomb-teams", seed = 11, theme = ThemeMode.DARK) {
        openGame("Time Bomb")
        setUp(listOf("Ada", "Bea", "Cy", "Dan")) {
            tap("^Edit teams")
            tap("^2 teams", then = 400)
            tap("^Balance teams", then = 400)
            key("teams")
            tap("^Done")
            repeat(3) { tap("Decrease Rounds", then = 300) }
        }
        playTimeBomb()
        results()
    }

    /**
     * Plays Time Bomb like a nervous table: light the fuse, pass about once a second until the BOOM, then the next
     * round. Key frames: the starter, the prompt card, a pass mid-slide, the bomb late in a round, BOOM, standings.
     */
    private fun Playthrough.playTimeBomb() {
        val seen = mutableSetOf<String>()
        fun once(step: String) {
            if (seen.add(step)) key(step)
        }
        fun boom() = has("Next round") || descriptions("See results").isNotEmpty()
        var passes = 0
        repeat(400) {
            if (has("Play again")) return
            when {
                boom() -> {
                    tapFirst(listOf(Regex("^Next round"), Regex("^Results")), then = 900)
                }

                has("LIGHT IT") -> {
                    once("ready")
                    tap("^LIGHT IT", then = 700)
                    once("prompt-card")
                    passes = 0
                }

                tapFirst(listOf(Regex("^Continue")), then = 600) != null -> once("continued")

                tapFirst(listOf(Regex("^PASS")), then = 0) != null -> {
                    hold(200)
                    once("pass-slide")
                    passes++
                    if (passes == 2 && "paused" !in seen) {
                        hold(300)
                        tap("^Pause")
                        once("paused")
                        tap("^Resume")
                        once("resumed")
                    }
                    // Wait about a second, watching for the BOOM so it is caught mid-burst.
                    repeat(9) {
                        if (boom()) return@repeat
                        hold(100)
                    }
                    if (passes == 8) once("bomb-mid-round")
                    if (boom()) {
                        hold(250)
                        once("boom")
                        hold(1600)
                        once("standings")
                    }
                }

                else -> hold(100)
            }
        }
        error("Time Bomb did not finish")
    }

    @Test fun pantomime() = playthrough("pantomime") {
        openGame("Pantomime")
        setUp(listOf("Ada", "Bea", "Cy")) {
            tap("^30 seconds", then = 300)
        }
        var turn = 0
        playUntilResults(
            listOf("^I'm .*: reveal the scene", "^Start acting", "^Correct", "^Pass\$", "^Next turn", "^See results").map(::Regex),
            // Act for 4 s so the countdown shows; the second turn lets the clock run out.
            hold = { if (it.startsWith("Start acting")) (if (turn++ == 1) 31_000 else 4_000) else 900 },
            onMove = keyFirst(
                "^I'm Ada: reveal" to "secret-scene",
                "^Start acting" to "acting-countdown",
                "^Correct" to "recap-correct",
                "^Next turn" to "next-handoff",
            ) then { n, _ ->
                if (n == 1) pauseAndResume()
                if (has("Time's up")) key("time-up")
            },
        )
        results()
    }

    /** Bussen v2: deal, pyramid with a match, a bus ride that has to start over, the end. */
    @Test fun bussen() = playthrough("bussen", seed = 6) {
        openGame("Bussen")
        setUp(listOf("Ada", "Bea", "Cy")) {
            tap("Decrease Bus length", then = 300)
        }
        val seen = playBussen()
        assertTrue("match" in seen, "a pyramid card matched a hand")
        assertTrue("pick" in seen && "keep" in seen, "a match was played (with a target) and one kept")
        assertTrue("restart" in seen, "the bus had to start over")
        results()
    }

    /** Bussen v2 at a big table in the dark theme: 12 players (two decks), 5 rows, Hard order, Hard bus. */
    @Test fun bussenTwelveHard() = playthrough("bussen-12-hard", seed = 3, theme = ThemeMode.DARK) {
        openGame("Bussen")
        setUp(List(12) { listOf("Ada", "Bea", "Cy", "Dan", "Eve", "Fay", "Gus", "Hal", "Ivy", "Jo", "Kai", "Lou")[it] }) {
            tap("Increase Pyramid rows", then = 300)
            tap("^Hard: bottom first", then = 300)
            tap("^Hard: all four questions", then = 300)
        }
        val seen = playBussen(dealHold = 1150)
        assertTrue("match" in seen && "pick" in seen)
        results()
    }

    /**
     * Plays Bussen by reading the table like a person: the first picture in the deal, Flip, Play and Keep in turn
     * (a played card goes to the next chip in turn), and on the bus the better odds from the cards in view.
     * Returns what happened ("match", "keep", "pick", "restart").
     */
    private fun Playthrough.playBussen(dealHold: Long = 1300): Set<String> {
        val seen = mutableSetOf<String>()
        fun once(name: String, step: String = name) {
            if (seen.add(name)) key(step)
        }
        var deals = 0
        var choices = 0
        repeat(1500) {
            if (has("Play again")) return seen
            when {
                tapFirst(listOf(Regex("^To the bus$")), then = 0) != null -> {
                    once("pyramid-done")
                    hold(900)
                    once("bus", "bus-start")
                }

                has("Start over") -> {
                    once("restart", "bus-wrong-shake")
                    tap("^Start over$", then = 700)
                    once("bus-reshuffled")
                }

                has("Next rider") || (has("Finish") && descriptions("Bus card").isNotEmpty()) -> tap("^(Next rider|Finish)$")

                descriptions("pick a player").isNotEmpty() -> {
                    once("pick", "pyramid-pick-target")
                    // Chips are the only clickable names; take them in turn so the picker sometimes picks themselves.
                    val chips = clickableLabels().filter { it.matches(Regex("^[A-Z][a-z]+$")) && it !in setOf("Flip", "Pause", "Keep", "Play") }
                    tap("^${chips[choices % chips.size]}$", then = 450)
                    once("pick-banner", "pyramid-pick-banner")
                    hold(500)
                }

                has("Keep") -> {
                    once("match", "pyramid-play-or-keep")
                    if (choices++ % 3 == 1) {
                        tap("^Keep$", then = 500)
                        once("keep", "pyramid-kept")
                    } else {
                        tap("^Play$", then = 350)
                        once("flying", "pyramid-play-flying")
                        hold(500)
                    }
                }

                has("Flip") || has("Finish") -> {
                    tap("^(Flip|Finish)$", then = 900)
                    if (!has("Flip") && !has("Keep")) once("pyramid-all-turned")
                }

                descriptions("Bus card").isNotEmpty() -> {
                    once("bus-question")
                    tap("^${busGuess()}$", then = 450)
                    if (has("Next rider") || has("Finish")) once("arrived", "bus-arrived-confetti")
                    hold(450)
                }

                else -> {
                    if (deals == 0) key("deal-question")
                    if (descriptions("Hearts").isNotEmpty()) once("suits", "deal-suit-buttons")
                    tapFirst(listOf("^Red$", "^Higher$", "^Inside$", "^Hearts$").map(::Regex), then = 700) ?: error("No Bussen move:\n" + descriptions(""))
                    if (deals == 0) key("deal-card-lands")
                    hold(dealHold - 700)
                    if (++deals == 3) pauseAndResume()
                }
            }
        }
        error("Bussen did not finish")
    }

    /** The better guess from the bus cards on screen ("Start card: 8 of hearts", "Bus card 2: face down"). */
    private fun Playthrough.busGuess(): String {
        fun rank(d: String) = when (val r = d.substringAfter(": ").substringBefore(" of")) {
            "Jack" -> 11
            "Queen" -> 12
            "King" -> 13
            "Ace" -> 14
            else -> r.toInt()
        }
        val open = descriptions("Bus card").filter { "face down" !in it }
        val start = descriptions("Start card")
        return when {
            has("Red") -> "Red"
            has("Higher") -> if (rank(open.ifEmpty { start }.last()) <= 8) "Higher" else "Lower"
            has("Inside") -> open.takeLast(2).map(::rank).let { if (it.max() - it.min() > 6) "Inside" else "Outside" }
            else -> "Hearts"
        }
    }

    /** Home → Explore → Party → details → setup → play → pause → resume → save and continue → results → Settings. */
    @Test fun shellTour() = tour("shell-tour", ThemeMode.LIGHT)

    @Test fun shellTourDark() = tour("shell-tour-dark", ThemeMode.DARK)

    private fun tour(flow: String, theme: ThemeMode) = playthrough(flow, theme = theme) {
        key("home")
        tap("^Explore")
        key("explore")
        tap("^Party")
        key("party-empty")
        tap("^Add player") // opens Players
        repeat(3) { tap("^Add player", then = 400) }
        listOf("Ada", "Bea", "Cy").forEachIndexed { i, name -> type(i, name) }
        key("party-players")
        tap("^Done")
        key("party")
        tap("^Explore")
        tap("^Outsider")
        key("game-details")
        tap("^Play$")
        repeat(2) { tap("Decrease Rounds", then = 300) }
        key("setup")
        tap("^Start")
        playUntilResults(
            listOf("^Confirm vote for", "^I'm .*: (show my card|open my ballot)", "^Hide and pass", "^Clue done", "^Start the vote", "^(Ada|Bea|Cy)$")
                .map(::Regex),
            onMove = { n, _ ->
                if (n == 0) {
                    key("gameplay")
                    pauseAndResume()
                    // Save and exit, then pick the game up again from Home's Continue card.
                    tap("^Pause")
                    tap("^Save and exit")
                    key("home-continue")
                    tap("^Resume")
                    key("continued")
                }
            },
        )
        results()
        tap("^Home")
        key("home-after-game")
        tap("Settings")
        key("settings")
    }

    /** Explore → game details → Rules → Set up. */
    private fun Playthrough.openGame(name: String) {
        key("home")
        tap("^Explore")
        tap("^$name")
        key("game-details")
        tap("^Rules")
        key("rules")
        tap("^Set up")
    }

    /** Players from setup ("Edit players"), then [settings], then Start. */
    private fun Playthrough.setUp(players: List<String>, settings: Playthrough.() -> Unit) {
        key("setup-empty")
        tap("^Edit players")
        repeat(players.size) { tap("^Add player", then = 400) }
        players.forEachIndexed { i, name -> type(i, name) }
        key("players")
        tap("^Done")
        settings()
        key("setup")
        tap("^Start")
    }

    private fun Playthrough.pauseAndResume() {
        tap("^Pause")
        key("paused")
        tap("^Resume")
        key("resumed")
    }

    private fun Playthrough.results() {
        hold(1500)
        key("results")
        assertTrue(has("Play again"))
    }

    private infix fun ((Int, String) -> Unit).then(next: (Int, String) -> Unit): (Int, String) -> Unit = { n, label ->
        this(n, label)
        next(n, label)
    }

    /** Key frame of the screen a tap leads to, the first time each label pattern is tapped. */
    private fun Playthrough.keyFirst(vararg steps: Pair<String, String>): (Int, String) -> Unit {
        val left = steps.map { Regex(it.first) to it.second }.toMutableList()
        return { _, label ->
            left.firstOrNull { it.first.containsMatchIn(label) }?.let {
                left.remove(it)
                key(it.second)
            }
        }
    }
}

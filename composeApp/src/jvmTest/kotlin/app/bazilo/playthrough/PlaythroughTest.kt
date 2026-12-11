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

    @Test fun timeBomb() = playthrough("time-bomb") {
        openGame("Time Bomb")
        setUp(listOf("Ada", "Bea", "Cy")) {
            repeat(3) { tap("Decrease Rounds", then = 300) }
        }
        key("ready")
        var pausedOnce = false
        playUntilResults(
            listOf("^I'm .*: start round", "^Continue", "^Pass to next player", "^Next round").map(::Regex),
            // Passing every 1.2 s until the hidden fuse stops the round; long waits are recorded at 5 fps.
            hold = { if (it.startsWith("Pass")) 1200 else 900 },
            onMove = { n, label ->
                if (n == 0) key("live-prompt")
                if (label.startsWith("Pass") && !pausedOnce) {
                    pausedOnce = true
                    pauseAndResume()
                }
                if (has("received a mark") && !has("Play again")) key("round-stopped")
            },
        )
        results()
    }

    /**
     * Pantomime v2, three named teams, one round: a hard card guessed, a turn with helpers, a pause and a foul,
     * then an easy card whose sand runs out. No player names anywhere.
     */
    @Test fun pantomime() = playthrough("pantomime") {
        openGame("Pantomime")
        key("setup")
        tap("^3 teams", then = 400)
        repeat(2) { tap("Decrease Rounds", then = 300) }
        key("setup-teams")
        assertTrue(!has("Edit players"), "no players for a teams-only game")
        tap("^Start")
        // Turn 1: the Cats pick a hard card for the Owls, who get it.
        key("card-pick")
        (1..3).forEach { tap("^Flip card $it", then = 500) }
        key("cards-flipped")
        tap("^Give.*10 points")
        key("hand-the-phone")
        tap("^I'm the actor")
        key("peek-hidden")
        pressPeek(1200, "actor-peek")
        tap("^Let's go")
        hold(8000, every = 2)
        key("timer-mid-turn")
        tap("^Got it", then = 450)
        key("got-it")
        hold(1800)
        key("scoreboard")
        // Turn 2: the Owls pick for the Noodles; a free new word, the topic, a pause, then a foul.
        tap("^Next")
        tap("^Flip card 2", then = 500)
        tap("^Give")
        tap("^I'm the actor")
        tap("^Let's go")
        hold(3000, every = 2)
        tap("^New word", then = 500)
        tap("^Topic", then = 500)
        key("helpers-topic")
        pauseAndResume()
        key("resume-gate")
        tap("^I'm the actor")
        tap("^Let's go")
        hold(2000, every = 2)
        tap("^Foul", then = 350)
        key("foul")
        hold(1800)
        key("foul-scoreboard")
        // Turn 3: an easy card, and the sand runs out.
        tap("^Next")
        (1..3).forEach { tap("^Flip card $it", then = 400) }
        tap("^Give.*3 points")
        tap("^I'm the actor")
        tap("^Let's go")
        holdUntilSecondsLeft(7)
        key("timer-last-seconds")
        holdUntilSecondsLeft(0, every = 2)
        hold(600)
        key("time-up")
        hold(1200)
        tap("^See the podium")
        results()
    }

    /** Speed (Rush): 120 s word after word, green scores, red skips; the second team fouls but keeps its words. */
    @Test fun pantomimeRush() = playthrough("pantomime-rush", seed = 11) {
        openGame("Pantomime")
        tap("^Speed", then = 300)
        repeat(2) { tap("Decrease Rounds", then = 300) }
        key("setup")
        tap("^Start")
        key("hand-the-phone")
        tap("^I'm the actor")
        tap("^Let's go")
        repeat(4) { n ->
            hold(2500, every = 2)
            if (n == 2) tap("^Skip", then = 350) else tap("^Got it", then = 350)
            if (n == 1) key("rush-got-it")
            if (n == 2) key("rush-skip")
        }
        hold(1200)
        key("rush-words")
        holdUntilSecondsLeft(0, every = 6)
        hold(1000)
        key("rush-time-up")
        hold(1500)
        key("rush-scoreboard")
        tap("^Next")
        tap("^I'm the actor")
        tap("^Let's go")
        repeat(3) {
            hold(2000, every = 2)
            tap("^Got it", then = 350)
        }
        tap("^Foul", then = 350)
        key("rush-foul")
        hold(1800)
        key("rush-foul-scoreboard")
        tap("^See the podium")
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

    /** Lets the sand run (taps can also move the test clock) until the timer shows [n] seconds or less, or the turn ends. */
    private fun Playthrough.holdUntilSecondsLeft(n: Int, every: Int = 5) {
        repeat(300) {
            val left = descriptions("seconds left").firstOrNull()?.substringBefore(" ")?.toIntOrNull() ?: return
            if (left <= n) return
            hold(1000, every)
        }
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

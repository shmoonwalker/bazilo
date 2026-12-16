package app.bazilo.playthrough

import app.bazilo.core.ThemeMode
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Scripted play-throughs of every bundled game, tapped the way a person would.
 * `./gradlew :composeApp:recordPlaythroughs` records them; plain `jvmTest` just plays them.
 */
class PlaythroughTest {
    /**
     * Outsider v2 with four players and two rounds: peek gates (word and mask), the clue ring, the discussion
     * timer, stamped ballots, then round 1 catches the outsider (who misses the last-chance guess) and round 2
     * lets them escape. Ends on the podium.
     */
    @Test fun outsider() = playthrough("outsider") {
        openGame("Outsider")
        setUp(listOf("Ada", "Bea", "Cy", "Dan")) {
            tap("Decrease Rounds", then = 300)
        }
        val names = listOf("Ada", "Bea", "Cy", "Dan")
        val shot = mutableSetOf<String>()
        fun once(step: String) {
            if (shot.add(step)) key(step)
        }
        for (round in 0..1) {
            // Peeks: every player in seat order, the phone handed over at a "Give to" gate.
            var outsider = ""
            for (i in names.indices) {
                if (round == 0 && i == 0) once("reveal-gate")
                tap("^I'm ${names[i]}$", then = 600)
                once("peek-closed")
                press("Your card", ms = 700) {
                    val mask = descriptions("Your card").any { "outsider" in it }
                    if (mask) outsider = names[i]
                    once(if (mask) "peek-outsider" else "peek-word")
                }
                if (round == 0 && i == 1) {
                    // Pausing covers the card: back to Bea's gate, and she peeks again.
                    pauseAndResume()
                    tap("^I'm ${names[i]}$", then = 600)
                    press("Your card", ms = 500)
                }
                tap("^Pass on$", then = 600)
            }
            check(outsider.isNotEmpty()) { "nobody saw the mask" }
            // Clues round the ring.
            once("clue-ring")
            repeat(names.size) { n ->
                tap("^Next$", then = 700)
                if (n == 0) once("clue-ring-next")
            }
            hold(2500)
            once("discuss-timer")
            tap("^Vote now$")
            // Round 1: everyone points at the outsider. Round 2: at the first word-holder (who points elsewhere).
            val innocent = names.first { it != outsider }
            for (voter in names) {
                once(if (voter == names[0]) "vote-gate" else "vote-gate-stamped")
                tap("^I'm $voter$", then = 600)
                val suspect = when {
                    round == 0 && voter != outsider -> outsider
                    round == 1 && voter != innocent -> innocent
                    else -> names.first { it != voter && it != outsider }
                }
                once("ballot")
                tap("^$suspect$", then = 500)
                once("ballot-picked")
                tap("^Stamp vote$", then = 700)
            }
            // The unmasking: drum roll, votes fly in one by one, the mask flips.
            if (round == 0) once("reveal-drumroll")
            hold(2200)
            if (round == 0) once("reveal-votes-flying")
            hold(3000)
            key(if (round == 0) "reveal-caught" else "reveal-escaped")
            if (round == 0) {
                check(has("One guess")) { "the caught outsider gets a last chance" }
                tap("^Show word$")
                key("last-chance-word")
                tap("^Missed", then = 1200)
                key("round-scores")
            }
            tap("^(Next round|Podium)$")
        }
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

    /** Classic with named teams, a fast guess, a word change, a foul and a timeout. */
    @Test fun pantomime() = playthrough("pantomime") {
        openGame("Pantomime")
        assertTrue("Start" !in clickableLabels())
        key("setup-no-rounds")
        tap("Increase team count", then = 400)
        tap("Increase Rounds", then = 300)
        key("setup-teams")
        tap("^Start$")
        key("category-cards")
        tap("Animals")
        key("level-cards")
        tap("Hard")
        key("hand-the-phone")
        tap("^Show word$")
        key("private-word")
        tap("^Start$")
        hold(25_000, every = 20)
        key("timer-mid-turn")
        tap("^Got it", then = 2000)
        assertTrue(has("fast!"))
        key("fast-guess")
        tap("^Next team$")
        tap("Food")
        tap("Easy")
        tap("^Show word$")
        tap("^Start$")
        tap("^Change word", then = 500)
        assertTrue(clickableLabels().none { it.startsWith("Change word") })
        key("word-changed")
        pauseAndResume()
        key("resume-gate")
        tap("^Show word$")
        tap("^Foul$", then = 2000)
        key("foul")
        tap("^Next team$")
        tap("Animals")
        tap("Easy")
        tap("^Show word$")
        tap("^Start$")
        holdUntilSecondsLeft(7)
        key("timer-last-seconds")
        holdUntilSecondsLeft(0, every = 20)
        hold(1500)
        key("time-up")
        tap("^See the podium$")
        results()
    }

    /** Ten teams: the setup list, the scrolling score strip and the race after one turn. */
    @Test fun pantomimeTenTeams() = playthrough("pantomime-ten-teams", seed = 5) {
        openGame("Pantomime")
        repeat(8) { tap("Increase team count", then = 300) }
        tap("Increase Rounds", then = 300)
        key("setup-ten-teams")
        tap("^Start$")
        key("ten-teams-category")
        tap("Movies")
        tap("Medium")
        tap("^Show word$")
        tap("^Start$")
        tap("^Got it", then = 1800)
        key("ten-teams-race")
    }

    /** Shuffle mode with no names yet asks for names, never for an impossible team count. */
    @Test fun pantomimeShuffleEmptyRoster() = playthrough("pantomime-shuffle-empty", seed = 3) {
        openGame("Pantomime")
        tap("Shuffle us")
        assertTrue(has("Add at least four names, one per line."))
        assertTrue(!has("2147483647"))
    }

    /** Speed with shuffled teams, a skip, all three time bands and a foul that keeps the turn going. */
    @Test fun pantomimeRush() = playthrough("pantomime-rush", seed = 11) {
        openGame("Pantomime")
        tap("Shuffle us")
        type(0, "Ada\nBea\nCy\nDee")
        tap("Shuffle again")
        key("shuffled-teams")
        tap("^Speed$", then = 300)
        tap("1 minute")
        tap("Increase Rounds", then = 300)
        tap("^Start$")
        tap("^Mix$")
        key("hand-the-phone")
        tap("^Show word$")
        tap("^Start$")
        assertTrue(has("Easy"))
        key("speed-easy")
        holdUntilSecondsLeft(38, every = 20)
        tap("^Skip")
        assertTrue(has("Medium"))
        key("speed-medium")
        holdUntilSecondsLeft(18, every = 20)
        tap("^Got it")
        assertTrue(has("Hard") || has("Expert"))
        key("speed-hard")
        tap("^Foul$")
        assertTrue(clickableLabels().contains("Foul"))
        assertTrue(has("Foul −1"))
        key("speed-foul")
        holdUntilSecondsLeft(0, every = 20)
        hold(1500)
        key("speed-time-up")
        tap("^Next team$")
        tap("Food")
        tap("^Show word$")
        tap("^Start$")
        tap("^Got it")
        holdUntilSecondsLeft(0, every = 20)
        tap("^See the podium$")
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
            listOf("^Stamp vote$", "^Pass on$", "^Your card", "^I'm ", "^Next$", "^Vote now$", "^(Ada|Bea|Cy)$", "^Missed", "^Show word$", "^(Next round|Podium)$")
                .map(::Regex),
            // The last ballot starts the unmasking; wait for it to play out.
            hold = { if (it.startsWith("Stamp")) 6000 else 900 },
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

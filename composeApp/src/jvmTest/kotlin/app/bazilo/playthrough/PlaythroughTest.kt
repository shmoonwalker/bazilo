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

    @Test fun bussen() = playthrough("bussen") {
        openGame("Bussen")
        setUp(listOf("Ada", "Bea")) {
            tap("Decrease Pyramid height", then = 300)
            repeat(2) { tap("Decrease Bus stops", then = 300) }
        }
        playUntilResults(
            listOf(
                "^I'm .*: ready",
                "^I'm ",
                "^Table ready",
                "^Flip next card",
                "^(Red|Higher|Inside|Familiar suit)\\b",
                "^Continue",
            ).map(::Regex),
            onMove = keyFirst(
                "^I'm Ada: ready" to "deal-question",
                "^Red" to "deal-feedback",
                "^Higher" to "higher-lower-feedback",
                "^Inside" to "inside-outside-feedback",
                "^Flip next card" to "pyramid-flip",
            ) then { n, _ -> if (n == 2) pauseAndResume() },
        )
        results()
    }

    /** Home → Explore → Party → details → setup → play → pause → resume → results → Settings. */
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
        tap("^Set up")
        repeat(2) { tap("Decrease Rounds", then = 300) }
        key("setup")
        tap("^Start")
        playUntilResults(
            listOf("^Confirm vote for", "^I'm .*: (show my card|open my ballot)", "^Hide and pass", "^Clue done", "^Start the vote", "^(Ada|Bea|Cy)$")
                .map(::Regex),
            onMove = { n, _ -> if (n == 0) key("gameplay").also { pauseAndResume() } },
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

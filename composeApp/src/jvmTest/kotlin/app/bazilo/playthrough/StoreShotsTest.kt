package app.bazilo.playthrough

import androidx.compose.ui.geometry.Size
import app.bazilo.core.Party
import app.bazilo.core.Player
import app.bazilo.core.Team
import java.io.File
import kotlin.test.Test

/** Raw captures go here; unset (plain `jvmTest`) means the test does nothing. */
private val storeShots: File? = System.getProperty("bazilo.storeShots")?.let(::File)

private val NAMES = listOf("Mia", "Leo", "Sara", "Omid", "Nina", "Kai")

private val PARTY = Party(
    players = NAMES.mapIndexed { i, n -> Player("p$i", n, i) },
    teams = listOf(
        Team("t0", "Silent Owls", 0, listOf("p0", "p1", "p2")),
        Team("t1", "Wiggly Noodles", 1, listOf("p3", "p4", "p5")),
    ),
)

/**
 * App screens for the store listings (docs/store). `./gradlew :composeApp:storeShots` writes them to
 * docs/store/screenshots/raw/<device>/; scripts/store-screenshots.py frames them.
 */
class StoreShotsTest {
    @Test fun phone() = shots("phone", PHONE)

    /** 11" iPad layout (834 dp wide) filling the 13" screenshot size, 2064 x 2752 px. */
    @Test fun tablet() = shots("tablet", Size(2064f, 2752f), density = 2064f / 834)

    private fun shots(device: String, size: Size, density: Float = 2f) {
        val out = storeShots?.resolve(device) ?: return
        playthrough("store-$device", size = size, density = density, party = PARTY) {
            fun shot(name: String) = save(out.resolve("$name.png"))
            hold(1500)
            shot("01-home")
            setup("Pantomime", details = { shot("02-pantomime-details") }) {
                repeat(2) { tap("Increase Rounds", then = 300) }
                shot("03-pantomime-setup")
            }
            setup("Time Bomb") { shot("04-time-bomb-setup") }
            setup("Outsider") { shot("05-outsider-setup") }
            setup("Bussen") { shot("06-bussen-setup") }
            tap("^Home")
            tap("Settings")
            shot("07-settings")
        }
    }

    /** Explore → game → Set up, [then], and back to Explore. */
    private fun Playthrough.setup(game: String, details: Playthrough.() -> Unit = {}, then: Playthrough.() -> Unit) {
        tap("^Explore")
        tap("^$game")
        details()
        tap("^Set up|^Play$")
        hold(600)
        then()
        tap("Back")
        tap("Back")
    }
}

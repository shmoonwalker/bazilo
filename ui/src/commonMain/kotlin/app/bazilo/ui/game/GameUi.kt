package app.bazilo.ui.game

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.bazilo.core.GameId
import app.bazilo.core.GameSession
import app.bazilo.ui.audio.Sound

/**
 * A game's Compose side (architecture doc §3). The shell owns setup, pause, results and saving;
 * the game owns everything drawn inside [Play].
 */
interface GameUi {
    val gameId: GameId

    /** Artwork for details and cards; decorative, so it needs no content description. */
    @Composable
    fun Cover(modifier: Modifier)

    /**
     * Full-screen gameplay. Call [onChange] with the new session after every move; the host keeps it,
     * detects completion and saves on pause and background. Moves of the game's own session type are
     * called here only.
     */
    @Composable
    fun Play(session: GameSession, onChange: (GameSession) -> Unit, effects: GameEffects)

    /** Optional game detail under the shared results summary, e.g. the last round's reveal. Never individual secrets. */
    @Composable
    fun Results(session: GameSession) = Unit
}

/**
 * Host-provided cues and clock (FR-12). The host skips sound/vibration the player turned off.
 * [nowMs] is the same monotonic foreground clock used for pause and checkpoints (needed by timed games).
 */
interface GameEffects {
    fun sound(cue: Cue)

    /** A named effect. The host drops it when Sounds is off. Default keeps older games compiling. */
    fun play(sound: Sound) = Unit

    fun vibrate()

    /** Host monotonic milliseconds; default 0 for previews and games that ignore time. */
    fun nowMs(): Long = 0L

    enum class Cue { TAP, SUCCESS, ALERT }

    /** For previews and tests. */
    object None : GameEffects {
        override fun sound(cue: Cue) = Unit
        override fun vibrate() = Unit
    }
}

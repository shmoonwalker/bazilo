package app.bazilo.core

import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable

/** Stable game identifier, e.g. "outsider". Never reused once published. */
@Serializable
@JvmInline
value class GameId(val value: String) {
    init {
        require(GAME_ID_PATTERN.matches(value)) { "Invalid game id: '$value'" }
    }

    override fun toString(): String = value
}

private val GAME_ID_PATTERN = Regex("[a-z0-9]+(-[a-z0-9]+)*")

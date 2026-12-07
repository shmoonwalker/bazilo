package app.bazilo.core

import kotlin.jvm.JvmInline

/** Stable game identifier, e.g. "outsider". Never reused once published. */
@JvmInline
value class GameId(val value: String) {
    init {
        require(PATTERN.matches(value)) { "Invalid game id: '$value'" }
    }

    override fun toString(): String = value

    private companion object {
        val PATTERN = Regex("[a-z0-9]+(-[a-z0-9]+)*")
    }
}

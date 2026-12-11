package app.bazilo.games.timebomb

import app.bazilo.ui.audio.Sound
import app.bazilo.ui.game.GameEffects

/**
 * Moments the table can hear. [BEAT] is the secret fuse's picture and must stay silent:
 * a tick would tell the table when the bomb is about to go.
 */
internal enum class BombMoment {
    LIGHT,
    PASS,
    BOOM,
    BEAT,
}

/** Null means play nothing. */
internal fun BombMoment.sound(): Sound? = when (this) {
    BombMoment.LIGHT -> Sound.FUSE
    BombMoment.PASS -> Sound.WHOOSH
    BombMoment.BOOM -> Sound.BOOM
    BombMoment.BEAT -> null
}

internal fun GameEffects.play(moment: BombMoment) {
    moment.sound()?.let(::play)
}

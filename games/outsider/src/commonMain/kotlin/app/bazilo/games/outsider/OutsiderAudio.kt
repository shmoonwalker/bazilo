package app.bazilo.games.outsider

import app.bazilo.ui.audio.Sound
import app.bazilo.ui.game.GameEffects

/** Moments the table can hear. The discussion timer is visible, so its last seconds tick. */
internal enum class OutsiderMoment {
    FLIP,
    PASS,
    DRUM,
    VOTE,
    CAUGHT,
    ESCAPED,
    JINGLE,
    TICK,
    TIME_UP,
}

internal fun OutsiderMoment.sound(): Sound = when (this) {
    OutsiderMoment.FLIP -> Sound.FLIP
    OutsiderMoment.PASS -> Sound.WHOOSH
    OutsiderMoment.DRUM -> Sound.DRUM_ROLL
    OutsiderMoment.VOTE -> Sound.POP
    OutsiderMoment.CAUGHT -> Sound.CAUGHT
    OutsiderMoment.ESCAPED -> Sound.ESCAPED
    OutsiderMoment.JINGLE -> Sound.JINGLE
    OutsiderMoment.TICK -> Sound.TICK
    OutsiderMoment.TIME_UP -> Sound.TIME_UP
}

/**
 * What one second of the visible discussion clock should play.
 * Ticks only for the last 10 seconds, then time-up at zero. Earlier seconds stay quiet.
 */
internal fun discussTick(secondsLeft: Int): OutsiderMoment? = when (secondsLeft) {
    in 1..10 -> OutsiderMoment.TICK
    0 -> OutsiderMoment.TIME_UP
    else -> null
}

/** Caught, including a stolen last guess, stings one way. A wrong suspect or a split is an escape. */
internal fun Verdict.sting(): OutsiderMoment = when (this) {
    Verdict.CAUGHT, Verdict.GUESSED -> OutsiderMoment.CAUGHT
    Verdict.WRONG_SUSPECT, Verdict.SPLIT -> OutsiderMoment.ESCAPED
}

internal fun GameEffects.play(moment: OutsiderMoment) {
    play(moment.sound())
}

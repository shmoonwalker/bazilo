package app.bazilo.games.pantomime

import app.bazilo.ui.audio.Sound
import app.bazilo.ui.game.GameEffects

/**
 * Moments the table can hear. A moment names the action, never the secret word or its level,
 * so two cards always sound the same.
 */
internal enum class MimeMoment {
    FLIP,
    TAP,
    START,
    GOT,
    GOT_SPEED,
    SKIP,
    CHANGE,
    FOUL,
    TICK,
    TIME_UP,
}

internal fun MimeMoment.sound(): Sound = when (this) {
    MimeMoment.FLIP -> Sound.FLIP
    MimeMoment.TAP -> Sound.TAP
    MimeMoment.START -> Sound.DING
    MimeMoment.GOT -> Sound.CHEER
    MimeMoment.GOT_SPEED -> Sound.DING
    MimeMoment.SKIP -> Sound.WHOOSH
    MimeMoment.CHANGE -> Sound.SWOOSH
    MimeMoment.FOUL -> Sound.BUZZER
    MimeMoment.TICK -> Sound.TICK
    MimeMoment.TIME_UP -> Sound.TIME_UP
}

/** The cheer, the buzzer and the bell are the big moments. A fast Got it only dings. */
internal val MimeMoment.vibrates: Boolean
    get() = this == MimeMoment.GOT || this == MimeMoment.FOUL || this == MimeMoment.TIME_UP

/**
 * What one second of the acting clock should play.
 * Ticks only for the last 10 seconds, then the bell at zero. Earlier seconds stay quiet.
 */
internal fun actingTick(secondsLeft: Int): MimeMoment? = when (secondsLeft) {
    in 1..10 -> MimeMoment.TICK
    0 -> MimeMoment.TIME_UP
    else -> null
}

/** Classic Got it cheers. Speed dings, because that button is pressed again and again. */
internal fun gotIt(speed: Boolean): MimeMoment = if (speed) MimeMoment.GOT_SPEED else MimeMoment.GOT

internal fun GameEffects.play(moment: MimeMoment) {
    play(moment.sound())
    if (moment.vibrates) vibrate()
}

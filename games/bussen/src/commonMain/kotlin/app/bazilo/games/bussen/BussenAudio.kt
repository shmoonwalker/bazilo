package app.bazilo.games.bussen

import app.bazilo.ui.audio.Sound
import app.bazilo.ui.game.GameEffects

/**
 * What one action should play. [correct] is the guess this action resolved, or null when the
 * action was not a guess. [justArrived] is a rider finishing the bus on this action.
 * A deal flips a card and slides it onto the hand. The pyramid only speaks when a card is turned.
 */
internal fun bussenSounds(stage: Stage, move: Move, correct: Boolean?, justArrived: Boolean): List<Sound> = buildList {
    when (stage) {
        Stage.DEAL -> {
            add(Sound.FLIP)
            add(Sound.SLIDE)
            when (correct) {
                true -> add(Sound.DING)
                false -> add(Sound.THUD)
                null -> Unit
            }
        }

        Stage.PYRAMID -> if (move == Move.FLIP) add(Sound.PYRAMID)

        Stage.BUS -> {
            when (correct) {
                true -> add(Sound.DING)
                false -> add(Sound.THUD)
                null -> Unit
            }
            if (justArrived) add(Sound.HORN)
        }

        Stage.RESULTS -> Unit
    }
}

internal fun GameEffects.play(sounds: List<Sound>) {
    sounds.forEach(::play)
    if (Sound.HORN in sounds) vibrate()
}

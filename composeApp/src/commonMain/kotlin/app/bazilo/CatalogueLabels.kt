package app.bazilo

import app.bazilo.core.Category
import app.bazilo.core.Difficulty
import app.bazilo.core.GameFormat
import app.bazilo.core.GameMetadata

/** Human labels for catalogue enums — presentation only, not domain logic. */
fun Category.label(): String = when (this) {
    Category.CARDS -> "Cards"
    Category.ACTING_GUESSING -> "Acting & Guessing"
    Category.BLUFF_DEDUCTION -> "Bluff & Deduction"
    Category.SPEED_REACTION -> "Speed & Reaction"
    Category.DICE_LUCK -> "Dice & Luck"
    Category.STRATEGY_LOGIC -> "Strategy & Logic"
    Category.SOCIAL_CREATIVE -> "Social & Creative"
    Category.TRIVIA_WORDS -> "Trivia & Words"
}

fun Category.toRouteId(): String = name.lowercase()

fun categoryFromRouteId(id: String): Category? =
    Category.entries.find { it.name.equals(id, ignoreCase = true) }

fun Difficulty.label(): String = when (this) {
    Difficulty.EASY -> "Easy"
    Difficulty.MEDIUM -> "Medium"
    Difficulty.HARD -> "Hard"
}

fun GameFormat.label(): String = when (this) {
    GameFormat.INDIVIDUAL -> "Individual"
    GameFormat.TEAMS -> "Teams"
    GameFormat.COOPERATIVE -> "Cooperative"
    GameFormat.MIXED -> "Mixed"
}

/** Card caption: player range and duration (FR-02). */
fun GameMetadata.cardMetadata(): String {
    val players = if (players.min == players.max) {
        "${players.min} players"
    } else {
        "${players.min}–${players.max} players"
    }
    val duration = if (durationMinutes.first == durationMinutes.last) {
        "${durationMinutes.first} min"
    } else {
        "${durationMinutes.first}–${durationMinutes.last} min"
    }
    return "$players · $duration"
}

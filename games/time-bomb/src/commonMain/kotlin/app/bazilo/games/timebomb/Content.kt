package app.bazilo.games.timebomb

import kotlinx.serialization.Serializable

@Serializable enum class Theme { EVERYDAY, OUTDOORS, MAKE_BELIEVE }

@Serializable enum class Difficulty { EASY, TRICKY }
enum class Classification { FAMILY }

data class Prompt(
    val id: String,
    val theme: Theme,
    val difficulty: Difficulty,
    val text: String,
    val classification: Classification = Classification.FAMILY,
)

/** Original English copy. Keep IDs and order stable within checkpoint version 1. */
object EnglishContent {
    val prompts: List<Prompt> get() = cards.toList()
    private val cards = buildList {
        fun pack(t: Theme, d: Difficulty, vararg lines: String) {
            lines.forEachIndexed { i, text -> add(Prompt("${t.name}-${d.name}-${i + 1}", t, d, text)) }
        }
        pack(
            Theme.EVERYDAY,
            Difficulty.EASY,
            "What could hide under a sofa cushion?",
            "What might you carry in a picnic basket?",
            "Name something that can make a doorway noisy.",
            "What could you fold before putting it away?",
        )
        pack(
            Theme.EVERYDAY,
            Difficulty.TRICKY,
            "What job could a single sock do besides warming a foot?",
            "Give a use for a spoon that doesn't involve food.",
            "How could you mark a page without folding paper?",
            "Invent a label for a drawer full of mismatched things.",
        )
        pack(
            Theme.OUTDOORS,
            Difficulty.EASY,
            "What might leave a mark in wet sand?",
            "Name something you could spot beside a puddle.",
            "What might sway on a windy walk?",
            "Name something you might hear before you see it outside.",
        )
        pack(
            Theme.OUTDOORS,
            Difficulty.TRICKY,
            "What could shelter a beetle during a shower?",
            "Describe a sign of wind without using the word 'wind'.",
            "What might make a trail easier to follow in the dark?",
            "Name a way a garden changes overnight.",
        )
        pack(
            Theme.MAKE_BELIEVE,
            Difficulty.EASY,
            "What would a cloud keep in its pocket?",
            "Name a snack for a tiny moon mouse.",
            "What could roll out of a giant's toy box?",
            "Who might knock on a treehouse door in a fairy tale?",
        )
        pack(
            Theme.MAKE_BELIEVE,
            Difficulty.TRICKY,
            "Invent a job on a ship that sails through dreams.",
            "Why might a mountain request a day off?",
            "Give a polite complaint a ghost might send to a hotel.",
            "Invent a shop sign for a city built inside a clock.",
        )
    }
}

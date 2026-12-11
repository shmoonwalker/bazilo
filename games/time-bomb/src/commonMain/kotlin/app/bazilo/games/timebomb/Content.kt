package app.bazilo.games.timebomb

import kotlinx.serialization.Serializable

/** What the holder has to come up with. Each kind has its own picture on the prompt card. */
@Serializable enum class Kind { CATEGORY, LETTER, RHYME, SOMETHING }

enum class Classification { FAMILY }

/**
 * One prompt card. [text] is read aloud; [cue] is the giant part of the card (the letters, or the word to rhyme
 * with), null when the kind's picture says it.
 */
data class Prompt(
    val id: String,
    val kind: Kind,
    val text: String,
    val cue: String? = null,
    val classification: Classification = Classification.FAMILY,
)

/** Original English, PEGI 3 copy (no drinks, nothing scary). Keep IDs and order stable within checkpoint version 2. */
object EnglishContent {
    val prompts: List<Prompt> get() = cards.toList()
    private val cards = buildList {
        fun pack(kind: Kind, vararg lines: Pair<String, String?>) {
            lines.forEachIndexed { i, (text, cue) -> add(Prompt("${kind.name}-${i + 1}", kind, text, cue)) }
        }
        fun plain(vararg lines: String) = lines.map { it to null }.toTypedArray()
        pack(
            Kind.CATEGORY,
            *plain(
                "Fruits", "Animals with four legs", "Things in a kitchen", "Zoo animals", "Vegetables", "Toys",
                "Things that fly", "Sea creatures", "Colours", "Things in a school bag", "Sports",
                "Musical instruments", "Clothes", "Pizza toppings", "Breakfast foods", "Bugs and creepy-crawlies",
                "Things in a bathroom", "Jobs", "Things at the beach", "Farm animals", "Things with wheels",
                "Fairy-tale characters", "Birds", "Desserts", "Things in a park", "Things that are tall",
            ),
        )
        pack(
            Kind.LETTER,
            "Words starting with B" to "B", "Words starting with S" to "S", "Words starting with P" to "P",
            "Words starting with T" to "T", "Words starting with M" to "M", "Words starting with C" to "C",
            "Words starting with F" to "F", "Words starting with D" to "D", "Words starting with G" to "G",
            "Words starting with L" to "L", "Words starting with R" to "R", "Words starting with H" to "H",
            "Words with OO inside" to "OO", "Words with EE inside" to "EE", "Words ending in ING" to "-ING",
            "Words with SH in them" to "SH", "Words with CH in them" to "CH", "Animals starting with B" to "B",
            "Food starting with P" to "P", "Names starting with A" to "A", "Words ending in Y" to "-Y",
            "Words with a double L" to "LL", "Words starting with ST" to "ST", "Words with TH in them" to "TH",
        )
        pack(
            Kind.RHYME,
            *listOf(
                "CAT", "BEE", "CAKE", "MOON", "RING", "SNOW", "BED", "FUN", "DAY", "NIGHT", "CAR", "FISH", "BALL",
                "SHOE", "BEAR", "GOAT", "DOG", "PIG", "LOCK", "SAND",
            ).map { "Rhymes with $it" to it }.toTypedArray(),
        )
        pack(
            Kind.SOMETHING,
            *plain(
                "Something sticky", "Something round", "Something that bounces", "Something cold", "Something soft",
                "Something that makes a noise", "Something you can open", "Something green",
                "Something that smells nice", "Something bigger than a car", "Something smaller than a coin",
                "Something with buttons", "Something you wear on your head", "Something hot", "Something that spins",
                "Something you plug in", "Something that grows", "Something yellow", "Something you pack for a trip",
                "Something with a tail", "Something squishy", "Something with stripes",
            ),
        )
    }
}

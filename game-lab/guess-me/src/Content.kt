package app.bazilo.games.guessme

/** Original English everyday prompt. IDs stay stable within checkpoint version 1. */
data class Prompt(val id: String, val text: String)

/** Family pack separate from rules logic. No celebrity, brand or adult content. */
object EnglishContent {
    val prompts: List<Prompt> get() = deck.toList()

    private val deck = listOf(
        Prompt("apple", "apple"),
        Prompt("bicycle", "bicycle"),
        Prompt("candle", "candle"),
        Prompt("dragon", "dragon"),
        Prompt("elephant", "elephant"),
        Prompt("feather", "feather"),
        Prompt("guitar", "guitar"),
        Prompt("hammer", "hammer"),
        Prompt("igloo", "igloo"),
        Prompt("jungle", "jungle"),
        Prompt("kangaroo", "kangaroo"),
        Prompt("ladder", "ladder"),
        Prompt("mountain", "mountain"),
        Prompt("notebook", "notebook"),
        Prompt("octopus", "octopus"),
        Prompt("penguin", "penguin"),
        Prompt("quilt", "quilt"),
        Prompt("rainbow", "rainbow"),
        Prompt("sandwich", "sandwich"),
        Prompt("telescope", "telescope"),
        Prompt("umbrella", "umbrella"),
        Prompt("volcano", "volcano"),
        Prompt("whale", "whale"),
        Prompt("xylophone", "xylophone"),
        Prompt("yogurt", "yogurt"),
        Prompt("zebra", "zebra"),
        Prompt("balloon", "balloon"),
        Prompt("camera", "camera"),
        Prompt("dolphin", "dolphin"),
        Prompt("envelope", "envelope"),
        Prompt("firework", "firework"),
        Prompt("globe", "globe"),
        Prompt("helicopter", "helicopter"),
        Prompt("island", "island"),
        Prompt("jellyfish", "jellyfish"),
        Prompt("kite", "kite"),
        Prompt("lighthouse", "lighthouse"),
        Prompt("magnet", "magnet"),
        Prompt("nest", "nest"),
        Prompt("orchestra", "orchestra"),
        Prompt("pineapple", "pineapple"),
        Prompt("robot", "robot"),
        Prompt("spaceship", "spaceship"),
        Prompt("tractor", "tractor"),
        Prompt("unicorn", "unicorn"),
        Prompt("violin", "violin"),
        Prompt("waterfall", "waterfall"),
        Prompt("yo-yo", "yo-yo"),
    )
}

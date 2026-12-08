package app.bazilo.games.outsider

enum class Theme { EVERYDAY, OUTDOORS, MAKING }
enum class Difficulty { EASY, TRICKY }
enum class Classification { FAMILY }

data class WordCard(
    val word: String,
    val theme: Theme,
    val difficulty: Difficulty,
    val classification: Classification = Classification.FAMILY,
    val language: String = "en",
)

// Original English selections. Order and spelling are part of the v1 deal contract.
private fun pack(theme: Theme, level: Difficulty, vararg words: String) =
    words.map { WordCard(it, theme, level) }

internal fun englishDeck() =
    pack(Theme.EVERYDAY, Difficulty.EASY, "Lunchbox", "Doorbell", "Umbrella", "Pillow", "Teapot") +
        pack(Theme.EVERYDAY, Difficulty.TRICKY, "Hinge", "Bookend", "Coaster", "Doormat", "Keyhole") +
        pack(Theme.OUTDOORS, Difficulty.EASY, "Puddle", "Pebble", "Acorn", "Cloud", "Leaf") +
        pack(Theme.OUTDOORS, Difficulty.TRICKY, "Headwind", "Dewdrop", "Tree ring", "Tide pool", "Sandbar") +
        pack(Theme.MAKING, Difficulty.EASY, "Ribbon", "Crayon", "Button", "Paintbrush", "Bead") +
        pack(Theme.MAKING, Difficulty.TRICKY, "Stencil", "Crease", "Hem", "Spool", "Pigment")

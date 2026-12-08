package app.bazilo.games.pantomime

enum class Theme { EVERYDAY, WILDLIFE, WORKSHOP, FANTASY }
enum class Difficulty { EASY, MEDIUM, HARD }
enum class Audience { FAMILY }

data class Prompt(val id: String, val theme: Theme, val difficulty: Difficulty, val text: String, val audience: Audience = Audience.FAMILY)

// Original English material. Order, identifiers and wording belong to checkpoint/content v1.
private fun group(prefix: String, theme: Theme, level: Difficulty, vararg scenes: String) =
    scenes.mapIndexed { i, scene -> Prompt("$prefix-${i + 1}", theme, level, scene) }

internal val cards = listOf(
    group("day-e", Theme.EVERYDAY, Difficulty.EASY, "Peeling a long banana", "Folding a bath towel", "Zipping up a coat"),
    group("day-m", Theme.EVERYDAY, Difficulty.MEDIUM, "Chasing a runaway shopping cart", "Shaking crumbs from a picnic blanket", "Unrolling a rug that curls back up"),
    group("day-h", Theme.EVERYDAY, Difficulty.HARD, "Packing a suitcase while its wheels keep rolling", "Catching falling toast with a plate", "Hanging washing as the line slowly sags"),
    group("wild-e", Theme.WILDLIFE, Difficulty.EASY, "A rabbit washing its ears", "A duck shaking off water", "A sleepy bear stretching"),
    group("wild-m", Theme.WILDLIFE, Difficulty.MEDIUM, "A crab trying on a larger shell", "A heron waiting for a fish", "A squirrel burying its last acorn"),
    group("wild-h", Theme.WILDLIFE, Difficulty.HARD, "A penguin guarding an egg on slippery ice", "An octopus untangling its own arms", "A moth following a light that keeps moving"),
    group("shop-e", Theme.WORKSHOP, Difficulty.EASY, "Rolling out a lump of clay", "Painting a fence post", "Polishing a round mirror"),
    group("shop-m", Theme.WORKSHOP, Difficulty.MEDIUM, "Measuring a wobbly table leg", "Untying knots in a ball of yarn", "Sanding a lopsided wooden wheel"),
    group("shop-h", Theme.WORKSHOP, Difficulty.HARD, "Mending an umbrella that keeps springing open", "Building a shelf in a shrinking room", "Tuning a piano with a sticky key"),
    group("myth-e", Theme.FANTASY, Difficulty.EASY, "Flapping tiny dragon wings", "Waving a magic wand", "Riding a bouncing broom"),
    group("myth-m", Theme.FANTASY, Difficulty.MEDIUM, "Knitting a scarf for a giant", "Walking an invisible puppy", "Gathering stars in a jar"),
    group("myth-h", Theme.FANTASY, Difficulty.HARD, "Teaching a cloud to hold an umbrella", "Unpacking a castle from a tiny box", "Delivering letters to a door in the sky"),
).flatten()

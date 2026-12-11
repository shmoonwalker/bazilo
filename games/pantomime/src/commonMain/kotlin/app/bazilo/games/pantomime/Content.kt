package app.bazilo.games.pantomime

/** The six card categories; the picture on each card is drawn from this. */
enum class Category(val label: String) {
    ACTION("Action"),
    OBJECT("Object"),
    ANIMAL("Animal"),
    JOB("Job"),
    STORY("Movie or story"),
    SAYING("Proverb or sentence"),
}

/** Difficulty sets the stars shown, the points scored and the clock (pantomin.ir: 3/5/10 points, 60/70/90 s). */
enum class Level(val stars: Int, val points: Int, val seconds: Int) {
    EASY(1, 3, 60),
    MEDIUM(2, 5, 70),
    HARD(3, 10, 90),
}

data class Prompt(val id: String, val category: Category, val level: Level, val text: String)

// Original English, PEGI 3, no drink-related words. Ids belong to checkpoint v2: append, never reorder or reuse.
private fun group(prefix: String, category: Category, level: Level, vararg texts: String) =
    texts.mapIndexed { i, text -> Prompt("$prefix-${i + 1}", category, level, text) }

internal val cards: List<Prompt> = listOf(
    group(
        "act-e", Category.ACTION, Level.EASY,
        "Brushing your teeth", "Jumping rope", "Riding a bike", "Swimming", "Clapping", "Sleeping",
        "Eating spaghetti", "Combing your hair", "Kicking a ball", "Waving goodbye", "Climbing a ladder", "Sneezing",
    ),
    group(
        "act-m", Category.ACTION, Level.MEDIUM,
        "Ice skating", "Flying a kite", "Building a snowman", "Blowing up a balloon", "Walking a dog",
        "Taking a selfie", "Baking a cake", "Carrying heavy shopping", "Planting a tree", "Juggling",
    ),
    group(
        "act-h", Category.ACTION, Level.HARD,
        "Walking on a tightrope", "Surfing a giant wave", "Putting on tights", "Doing a magic trick",
        "Escaping from a sticky web", "Opening a stuck jar", "Wrapping a present that keeps unfolding", "Catching a fly",
    ),
    group(
        "obj-e", Category.OBJECT, Level.EASY,
        "Umbrella", "Scissors", "Telephone", "Toothbrush", "Ladder", "Guitar",
        "Hammer", "Camera", "Pillow", "Sunglasses", "Clock", "Bicycle bell",
    ),
    group(
        "obj-m", Category.OBJECT, Level.MEDIUM,
        "Vacuum cleaner", "Trampoline", "Washing machine", "Lawn mower", "Hairdryer",
        "Piano", "Backpack", "Fire extinguisher", "Swing", "Typewriter",
    ),
    group(
        "obj-h", Category.OBJECT, Level.HARD,
        "Compass", "Chandelier", "Escalator", "Parachute", "Revolving door", "Microscope", "Windmill", "Sewing machine",
    ),
    group(
        "ani-e", Category.ANIMAL, Level.EASY,
        "Cat", "Dog", "Elephant", "Monkey", "Snake", "Rabbit", "Fish", "Bird", "Frog", "Lion", "Horse", "Duck",
    ),
    group(
        "ani-m", Category.ANIMAL, Level.MEDIUM,
        "Kangaroo", "Penguin", "Crab", "Giraffe", "Octopus", "Owl", "Gorilla", "Butterfly", "Crocodile", "Chicken",
    ),
    group(
        "ani-h", Category.ANIMAL, Level.HARD,
        "Flamingo", "Sloth", "Peacock", "Hedgehog", "Jellyfish", "Chameleon", "Woodpecker", "Seahorse",
    ),
    group(
        "job-e", Category.JOB, Level.EASY,
        "Doctor", "Teacher", "Firefighter", "Chef", "Police officer", "Painter",
        "Pilot", "Farmer", "Dentist", "Hairdresser", "Singer", "Photographer",
    ),
    group(
        "job-m", Category.JOB, Level.MEDIUM,
        "Astronaut", "Lifeguard", "Plumber", "Postal worker", "Magician", "Builder",
        "Taxi driver", "Zookeeper", "Librarian", "Window cleaner",
    ),
    group(
        "job-h", Category.JOB, Level.HARD,
        "Beekeeper", "Orchestra conductor", "Archaeologist", "Referee", "Sculptor", "Weather presenter", "Puppeteer", "Deep-sea diver",
    ),
    group(
        "sto-e", Category.STORY, Level.EASY,
        "Cinderella", "Little Red Riding Hood", "The Three Little Pigs", "Jack and the Beanstalk", "Snow White", "Peter Pan",
        "Robin Hood", "Pinocchio", "Goldilocks and the Three Bears", "The Ugly Duckling", "Sleeping Beauty", "Hansel and Gretel",
    ),
    group(
        "sto-m", Category.STORY, Level.MEDIUM,
        "The Tortoise and the Hare", "Rapunzel", "Aladdin", "The Frog Prince", "Treasure Island", "Alice in Wonderland",
        "The Gingerbread Man", "The Little Mermaid", "Puss in Boots", "Rumpelstiltskin", "The Wizard of Oz",
    ),
    group(
        "sto-h", Category.STORY, Level.HARD,
        "The Emperor's New Clothes", "Gulliver's Travels", "Robinson Crusoe", "The Pied Piper",
        "Around the World in Eighty Days", "The Boy Who Cried Wolf", "King Midas and the Golden Touch", "The Princess and the Pea",
    ),
    group(
        "say-e", Category.SAYING, Level.EASY,
        "The early bird catches the worm", "I'm so hungry", "It's raining cats and dogs", "Look before you leap",
        "Happy birthday to you", "I lost my keys", "Time flies", "Practice makes perfect", "My shoes are too small",
        "Better late than never", "Where is the remote?", "Two heads are better than one",
    ),
    group(
        "say-m", Category.SAYING, Level.MEDIUM,
        "Don't count your chickens before they hatch", "A picture is worth a thousand words", "Actions speak louder than words",
        "Every cloud has a silver lining", "The ball is in your court", "Break a leg", "Let sleeping dogs lie",
        "When pigs fly", "Hit the nail on the head", "An apple a day keeps the doctor away",
    ),
    group(
        "say-h", Category.SAYING, Level.HARD,
        "Birds of a feather flock together", "Don't put all your eggs in one basket", "Rome wasn't built in a day",
        "Don't judge a book by its cover", "A rolling stone gathers no moss", "Every dog has its day",
        "The grass is always greener on the other side", "You can't have your cake and eat it",
    ),
).flatten()

internal val cardsById = cards.associateBy { it.id }

package app.bazilo.games.wordcategories

/**
 * Original English category pack for Word Categories v1.
 * Not copied from Scattergories, Stadt Land Fluss apps, or Esm-o Famil lists.
 */
data class Category(val id: String, val label: String)

object EnglishContent {
    val classic: List<Category> = listOf(
        Category("city", "City"),
        Category("country", "Country"),
        Category("river", "River"),
        Category("first-name", "First name"),
        Category("animal", "Animal"),
        Category("job", "Job"),
        Category("food", "Food"),
        Category("colour", "Colour"),
        Category("object", "Object"),
        Category("sport", "Sport"),
        Category("fruit", "Fruit"),
        Category("movie", "Movie or show"),
    )

    val easyLetters: List<Char> = ('A'..'Z').filter { it !in setOf('Q', 'X', 'Z') }
    val allLetters: List<Char> = ('A'..'Z').toList()
}

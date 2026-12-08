package app.bazilo.core

/**
 * The bundled games, in catalogue order. Being in this list means published (FR-02).
 * Construction fails fast on broken metadata so a bad entry fails CI, not a player's phone.
 */
class GameRegistry(definitions: List<GameDefinition>) {
    private val byId: Map<GameId, GameDefinition>

    init {
        val ids = definitions.map { it.metadata.id }
        require(ids.toSet().size == ids.size) { "Duplicate game ids: ${ids.groupBy { it }.filterValues { it.size > 1 }.keys}" }
        definitions.forEach { checkMetadata(it) }
        byId = definitions.associateBy { it.metadata.id }
    }

    val games: List<GameMetadata> = definitions.map { it.metadata }

    /** Null means "unknown game": the UI shows a message and returns to a safe origin. */
    fun find(id: GameId): GameDefinition? = byId[id]

    private fun checkMetadata(definition: GameDefinition) {
        val m = definition.metadata
        fun check(ok: Boolean, problem: String) = require(ok) { "Game ${m.id}: $problem" }
        val p = m.players
        check(m.name.isNotBlank() && m.shortDescription.isNotBlank(), "name and short description are required")
        check(p.min in 1..p.max, "player range ${p.min}..${p.max} is invalid")
        check(p.recommended.first >= p.min && p.recommended.last <= p.max && !p.recommended.isEmpty(), "recommended players must be within min..max")
        check(m.categories.isNotEmpty(), "needs at least one category")
        check(m.durationMinutes.first > 0 && !m.durationMinutes.isEmpty(), "duration range is invalid")
        check(m.stateVersion >= 1, "stateVersion starts at 1")
        val t = p.teams
        if (t.mode != TeamMode.NONE) {
            check(t.teamCount.first >= 2 && !t.teamCount.isEmpty(), "teams need a count of at least 2")
            check(t.minPerTeam >= 1 && t.teamCount.first * t.minPerTeam <= p.max, "team rules cannot be met within the player range")
        }
        val keys = definition.settings.map { it.key }
        check(keys.toSet().size == keys.size, "setting keys must be unique")
        definition.settings.forEach { check(it.accepts(it.default), "default of setting '${it.key}' is invalid") }
    }
}

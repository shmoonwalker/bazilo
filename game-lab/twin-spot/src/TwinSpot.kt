package app.bazilo.games.twinspot

import kotlinx.serialization.Required
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable data class Player(val id: String, val name: String)
@Serializable data class Team(val id: String, val name: String, val members: List<String>)
@Serializable enum class Pace(val durationMs: Int) { STANDARD(2500), RELAXED(6000), HOLD(0) }
@Serializable enum class Mode { TAP, CALL_OUT }
@Serializable enum class Shape(val label: String) { CIRCLE("Circle"), TRIANGLE("Triangle"), SQUARE("Square"), STAR("Star"), DIAMOND("Diamond"), CROSS("Cross") }
@Serializable data class Config(
    val players: List<Player>,
    @Required val teams: List<Team> = emptyList(),
    @Required val matches: Int = 12,
    @Required val lookBack: Int = 1,
    @Required val pace: Pace = Pace.STANDARD,
    @Required val mode: Mode = Mode.TAP,
) {
    fun validate() {
        require(players.size in 2..12 && matches in 4..20 && lookBack in 1..2)
        named(players.map { it.id to it.name })
        if (teams.isEmpty()) require(players.size <= 4) { "Use 2–4 teams above four players." }
        else {
            require(teams.size in 2..4 && teams.all { it.members.isNotEmpty() })
            named(teams.map { it.id to it.name })
            val ids = players.map { it.id }; val members = teams.flatMap { it.members }
            require(members.size == ids.size && members.toSet() == ids.toSet())
            require(teams.none { it.id in ids })
        }
        require(mode != Mode.CALL_OUT || pace == Pace.HOLD) { "Call-out mode holds cards for the referee." }
    }
    internal fun detached() = copy(players = players.toList(), teams = teams.map { it.copy(members = it.members.toList()) })
}
private fun named(entries: List<Pair<String, String>>) {
    require(entries.all { (id, name) -> listOf(id, name).all { it.isNotBlank() && it == it.trim() && it.length <= 64 && it.none(Char::isISOControl) } })
    require(entries.distinctBy { it.first }.size == entries.size && entries.distinctBy { it.second.lowercase() }.size == entries.size)
}
@Serializable enum class Phase { READY, LIVE, PAUSED, FINISHED }
data class Tap(val sideId: String, val atMs: Long)
@Serializable private data class Attempt(val sideId: String, val elapsedMs: Int)
@Serializable private data class Outcome(val attempts: List<Attempt>)
@Serializable private data class Save(
    val game: String,
    val version: Int,
    val config: Config,
    val seed: Int,
    val phase: Phase,
    val completed: List<Outcome>,
    val attempts: List<Attempt>,
    val elapsedMs: Int,
)
data class View(
    val phase: Phase,
    val card: Int,
    val shape: Shape?,
    val previous: List<Shape>,
    val lookBack: Int,
    val remainingMs: Int,
    val scores: Map<String, Int>,
    val attemptedSides: List<String>,
    val priority: List<String>,
    val ranking: List<Pair<String, Int>>,
)
private val codec = Json { encodeDefaults = true }
private fun deck(c: Config, seed: Int): List<Shape> {
    var rng = seed
    fun draw(): Shape { rng = rng * 1664525 + 1013904223; return Shape.entries[(rng.toUInt().toLong() * Shape.entries.size / 4294967296L).toInt()] }
    val cards = mutableListOf<Shape>()
    var matches = 0
    while (matches < c.matches) {
        val index = cards.size
        val shape = if (index >= c.lookBack && index % 3 == 2) cards[index - c.lookBack] else draw()
        if (index >= c.lookBack && shape == cards[index - c.lookBack]) matches++
        cards += shape
    }
    return cards
}

/** Host batches touches before a tick closes a card. Arrival order never breaks timestamp ties. */
class TwinSpot private constructor(private val s: Save, private val cards: List<Shape>, private val lastMs: Long? = null) {
    private val c get() = s.config
    val settings get() = c.detached()
    private val sides get() = if (c.teams.isEmpty()) c.players.map { it.id } else c.teams.map { it.id }
    private val index get() = s.completed.size
    private fun successor(save: Save, nowMs: Long? = lastMs) = TwinSpot(save, cards, nowMs)
    private fun matching(i: Int) = i >= c.lookBack && cards[i] == cards[i - c.lookBack]
    private fun priority(i: Int) = sides.drop(i % sides.size) + sides.take(i % sides.size)
    private fun winner(i: Int, attempts: List<Attempt>): String? {
        if (!matching(i)) return null
        val order = priority(i)
        return attempts.minWithOrNull(compareBy<Attempt> { it.elapsedMs }.thenBy { order.indexOf(it.sideId) })?.sideId
    }
    fun view(): View {
        val scores = sides.associateWith { 0 }.toMutableMap()
        s.completed.forEachIndexed { i, outcome ->
            val winner = winner(i, outcome.attempts)
            if (matching(i)) { if (winner != null) scores[winner] = scores.getValue(winner) + 1 }
            else outcome.attempts.forEach { scores[it.sideId] = scores.getValue(it.sideId) - 1 }
        }
        val visible = s.phase == Phase.LIVE || s.phase == Phase.PAUSED
        return View(s.phase, (index + 1).coerceAtMost(cards.size), if (visible) cards[index] else null,
            cards.take(index).takeLast(c.lookBack), c.lookBack,
            if (visible && c.pace != Pace.HOLD) c.pace.durationMs - s.elapsedMs else 0,
            scores.toMap(), s.attempts.map { it.sideId }, priority(index),
            if (s.phase == Phase.FINISHED) scores.toList().sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { sides.indexOf(it.first) }) else emptyList())
    }
    fun secretOnScreen() = false
    fun show(nowMs: Long): TwinSpot {
        require(s.phase == Phase.READY && nowMs >= 0)
        return successor(s.copy(phase = Phase.LIVE), nowMs)
    }
    private fun elapsed(nowMs: Long): Long {
        require(s.phase == Phase.LIVE && nowMs >= requireNotNull(lastMs)) { "Invalid phase or backwards clock." }
        val delta = nowMs - lastMs
        return if (delta > Int.MAX_VALUE - s.elapsedMs.toLong()) Int.MAX_VALUE.toLong() else s.elapsedMs + delta
    }
    fun submit(card: Int, taps: List<Tap>, nowMs: Long): TwinSpot {
        require(c.mode == Mode.TAP && card == index + 1 && taps.isNotEmpty())
        val at = elapsed(nowMs)
        require(c.pace == Pace.HOLD || at < c.pace.durationMs) { "Close the expired card before accepting touches." }
        require(at < Int.MAX_VALUE)
        val attempts = taps.map {
            require(it.atMs >= lastMs!! && it.atMs <= nowMs)
            Attempt(it.sideId, (s.elapsedMs + (it.atMs - lastMs)).toInt())
        }
        val all = (s.attempts + attempts).sortedWith(compareBy<Attempt> { it.elapsedMs }.thenBy { sides.indexOf(it.sideId) })
        validateAttempts(all, c, sides, at.toInt())
        return successor(s.copy(attempts = all.sortedWith(compareBy<Attempt> { it.elapsedMs }.thenBy { sides.indexOf(it.sideId) }), elapsedMs = at.toInt()), nowMs)
    }
    private fun finishCard(nowMs: Long): TwinSpot {
        val completed = s.completed + Outcome(s.attempts)
        return successor(s.copy(completed = completed, attempts = emptyList(), elapsedMs = 0,
            phase = if (completed.size == cards.size) Phase.FINISHED else Phase.LIVE), nowMs)
    }
    fun tick(card: Int, nowMs: Long): TwinSpot {
        require(card == index + 1 && c.pace != Pace.HOLD)
        val at = elapsed(nowMs)
        // At most one flip; delayed frames must never skip unseen cards.
        return if (at >= c.pace.durationMs) finishCard(nowMs) else successor(s.copy(elapsedMs = at.toInt()), nowMs)
    }
    fun advance(card: Int, nowMs: Long): TwinSpot {
        require(c.pace == Pace.HOLD && c.mode == Mode.TAP && card == index + 1)
        elapsed(nowMs)
        return finishCard(nowMs)
    }
    fun judge(card: Int, sideId: String?, nowMs: Long): TwinSpot {
        require(c.mode == Mode.CALL_OUT && card == index + 1 && (sideId == null || sideId in sides))
        elapsed(nowMs)
        return successor(s.copy(attempts = if (sideId == null) emptyList() else listOf(Attempt(sideId, 0)))).finishCard(nowMs)
    }
    fun pause(nowMs: Long): TwinSpot {
        if (s.phase != Phase.LIVE) return this
        val at = elapsed(nowMs)
        // Resolve an expired card first, then freeze the next card at its full duration.
        if (c.pace != Pace.HOLD && at >= c.pace.durationMs) return finishCard(nowMs).pause(nowMs)
        require(at < Int.MAX_VALUE)
        return successor(s.copy(phase = Phase.PAUSED, elapsedMs = at.toInt()), null)
    }
    fun resume(nowMs: Long): TwinSpot {
        require(s.phase == Phase.PAUSED && nowMs >= 0)
        return successor(s.copy(phase = Phase.LIVE), nowMs)
    }
    fun checkpoint(nowMs: Long): String = codec.encodeToString(pause(nowMs).s)
    companion object {
        private fun validateAttempts(attempts: List<Attempt>, c: Config, sides: List<String>, elapsed: Int) {
            require(attempts.size <= sides.size && attempts.distinctBy { it.sideId }.size == attempts.size)
            require(attempts.all { it.sideId in sides && it.elapsedMs in 0..elapsed && (c.pace == Pace.HOLD || it.elapsedMs < c.pace.durationMs) })
            if (c.mode == Mode.CALL_OUT) require(attempts.size <= 1 && attempts.all { it.elapsedMs == 0 })
            require(attempts == attempts.sortedWith(compareBy<Attempt> { it.elapsedMs }.thenBy { sides.indexOf(it.sideId) }))
        }
        fun start(config: Config, seed: Int): TwinSpot {
            config.validate()
            val c = config.detached()
            return TwinSpot(Save("twin-spot", 1, c, seed, Phase.READY, emptyList(), emptyList(), 0), deck(c, seed))
        }
        fun restore(json: String): TwinSpot {
            require(json.length <= 65536)
            val save = codec.decodeFromString<Save>(json)
            require(save.game == "twin-spot" && save.version == 1)
            save.config.validate()
            val cards = deck(save.config, save.seed)
            val game = TwinSpot(save, cards)
            require(save.completed.size <= cards.size && save.elapsedMs in 0 until Int.MAX_VALUE)
            save.completed.forEach { validateAttempts(it.attempts, save.config, game.sides, if (save.config.pace == Pace.HOLD) Int.MAX_VALUE - 1 else save.config.pace.durationMs - 1) }
            validateAttempts(save.attempts, save.config, game.sides, save.elapsedMs)
            when (save.phase) {
                Phase.LIVE -> throw IllegalArgumentException("Live checkpoint needs a paused clock.")
                Phase.READY -> require(save.completed.isEmpty() && save.attempts.isEmpty() && save.elapsedMs == 0)
                Phase.PAUSED -> {
                    require(save.completed.size < cards.size)
                    require(save.config.pace == Pace.HOLD || save.elapsedMs < save.config.pace.durationMs)
                    if (save.config.mode == Mode.CALL_OUT) require(save.attempts.isEmpty())
                }
                Phase.FINISHED -> require(save.completed.size == cards.size && save.attempts.isEmpty() && save.elapsedMs == 0)
            }
            return game
        }
    }
}

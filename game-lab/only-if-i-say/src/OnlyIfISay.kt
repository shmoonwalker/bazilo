package app.bazilo.games.onlyifisay

import kotlinx.serialization.Required
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable data class Player(val id: String, val name: String)

@Serializable enum class Pace(val lowMs: Int, val highMs: Int) {
    /** Inclusive fuse window in milliseconds. TAP uses no fuse. */
    STANDARD(2_500, 4_500),
    RELAXED(5_000, 9_000),
    TAP(0, 0),
}

@Serializable data class Config(
    val players: List<Player>,
    @Required val cards: Int = 12,
    @Required val pace: Pace = Pace.STANDARD,
    @Required val preferSeated: Boolean = false,
    @Required val teams: List<List<String>> = emptyList(),
) {
    fun validate() {
        require(players.size in 3..12) { "Choose 3–12 players." }
        require(cards in 8..24) { "Choose 8–24 cards." }
        require(players.all { it.id.isNotBlank() && it.id == it.id.trim() && it.id.length <= 64 && it.id.none(Char::isISOControl) })
        require(players.all { it.name.isNotBlank() && it.name == it.name.trim() && it.name.length <= 48 && it.name.none(Char::isISOControl) })
        require(players.map { it.id }.distinct().size == players.size) { "IDs must be unique." }
        require(players.map { it.name.lowercase() }.distinct().size == players.size) { "Use distinct names." }
        require(teams.isEmpty()) { "Only If I Say does not use setup teams." }
    }

    internal fun detached() = copy(players = players.toList(), teams = emptyList())
}

@Serializable enum class Phase { READY, LIVE, PAUSED, MARKING, FINISHED }

data class Standing(val id: String, val label: String, val marks: Int)

data class View(
    val phase: Phase,
    val card: Int,
    val cards: Int,
    val phrase: String,
    val line: String?,
    val real: Boolean?,
    val remainingMs: Int,
    val standings: List<Standing>,
    val winnerIds: List<String>,
)

@Serializable private data class Save(
    val game: String,
    val version: Int,
    val config: Config,
    val seed: Int,
    val phase: Phase,
    val completed: List<List<String>>,
    val cardIndex: Int,
    val remainingMs: Int,
)

private data class Deal(val action: Action, val real: Boolean, val phrase: String, val fuseMs: Int)

private fun plan(c: Config, seed: Int): List<Deal> {
    var state = seed
    fun draw(bound: Int): Int {
        state = state * 1664525 + 1013904223
        return (state.toUInt().toLong() * bound / 4294967296L).toInt()
    }
    val pool = EnglishContent.actions
    val phrases = EnglishContent.phrases
    val deck = mutableListOf<Action>()
    var previous: Action? = null
    var phrase = phrases[draw(phrases.size)]
    return List(c.cards) { index ->
        if (index > 0 && index % 4 == 0) phrase = phrases[draw(phrases.size)]
        if (deck.isEmpty()) {
            deck.addAll(pool)
            for (i in deck.lastIndex downTo 1) {
                val j = draw(i + 1)
                val tmp = deck[i]; deck[i] = deck[j]; deck[j] = tmp
            }
            if (deck.last() == previous && deck.size > 1) {
                val tmp = deck[0]; deck[0] = deck.last(); deck[deck.lastIndex] = tmp
            }
        }
        val action = deck.removeAt(deck.lastIndex)
        previous = action
        val real = draw(5) != 0 // about 80% real, 20% trick
        val fuse = if (c.pace == Pace.TAP) 0 else c.pace.lowMs + draw(c.pace.highMs - c.pace.lowMs + 1)
        Deal(action, real, phrase, fuse)
    }
}

private class Match(c: Config, seed: Int) {
    val deals = plan(c, seed)
    val byId = c.players.associateBy { it.id }
}

/** Persistent state value. Commands return successors; a clock sample is never obtained implicitly. */
class OnlyIfISay private constructor(
    private val s: Save,
    private val match: Match,
    private val lastMs: Long? = null,
) {
    private val c get() = s.config
    private fun successor(save: Save, clock: Long? = lastMs) = OnlyIfISay(save, match, clock)
    private fun cardNumber() = s.cardIndex + 1
    private fun deal() = match.deals[s.cardIndex]
    val settings: Config get() = c.detached()

    fun view(): View {
        val marks = c.players.map { p ->
            Standing(p.id, p.name, s.completed.count { p.id in it })
        }
        val live = s.phase == Phase.LIVE
        val line = if (live) {
            val d = deal()
            val body = if (c.preferSeated) d.action.seated else d.action.standing
            if (d.real) "${d.phrase}: $body" else body
        } else null
        val winners = if (s.phase == Phase.FINISHED) {
            val best = marks.minOf { it.marks }
            marks.filter { it.marks == best }.map { it.id }
        } else emptyList()
        val phrase = if (s.cardIndex < match.deals.size) match.deals[s.cardIndex].phrase
        else match.deals.last().phrase
        return View(
            phase = s.phase,
            card = cardNumber().coerceAtMost(c.cards),
            cards = c.cards,
            phrase = phrase,
            line = line,
            real = if (live) deal().real else null,
            remainingMs = if (s.phase == Phase.LIVE || s.phase == Phase.PAUSED) s.remainingMs else 0,
            standings = marks,
            winnerIds = winners,
        )
    }

    fun show(card: Int, now: Long): OnlyIfISay {
        require(s.phase == Phase.READY && card == cardNumber() && now >= 0)
        require(s.cardIndex < c.cards)
        return successor(s.copy(phase = Phase.LIVE, remainingMs = deal().fuseMs), now)
    }

    fun resume(card: Int, now: Long): OnlyIfISay {
        require(s.phase == Phase.PAUSED && card == cardNumber() && now >= 0)
        return successor(s.copy(phase = Phase.LIVE), now)
    }

    private fun settle(now: Long): OnlyIfISay {
        if (c.pace == Pace.TAP) return this
        val last = checkNotNull(lastMs)
        require(now >= last) { "Clock moved backwards." }
        val elapsed = now - last
        if (elapsed >= s.remainingMs) {
            return successor(s.copy(phase = Phase.MARKING, remainingMs = 0), null)
        }
        return if (elapsed == 0L) this else successor(s.copy(remainingMs = s.remainingMs - elapsed.toInt()), now)
    }

    fun tick(card: Int, now: Long): OnlyIfISay =
        if (s.phase == Phase.LIVE && card == cardNumber() && c.pace != Pace.TAP &&
            lastMs != null && now >= lastMs
        ) settle(now) else this

    fun advance(card: Int, now: Long): OnlyIfISay {
        require(s.phase == Phase.LIVE && card == cardNumber())
        if (c.pace == Pace.TAP) {
            require(now >= 0)
            return successor(s.copy(phase = Phase.MARKING, remainingMs = 0), null)
        }
        val at = settle(now)
        return if (at.s.phase == Phase.LIVE) at.successor(at.s.copy(phase = Phase.MARKING, remainingMs = 0), null) else at
    }

    fun pause(now: Long): OnlyIfISay {
        if (s.phase != Phase.LIVE) return this
        if (c.pace == Pace.TAP) return successor(s.copy(phase = Phase.PAUSED), null)
        val at = settle(now)
        return if (at.s.phase == Phase.LIVE) at.successor(at.s.copy(phase = Phase.PAUSED), null) else at
    }

    fun confirmMarks(playerIds: Set<String>): OnlyIfISay {
        require(s.phase == Phase.MARKING)
        require(playerIds.all { it in match.byId }) { "Unknown player mark." }
        val completed = s.completed + listOf(playerIds.toList().sorted())
        return if (completed.size == c.cards) {
            successor(s.copy(phase = Phase.FINISHED, completed = completed, remainingMs = 0), null)
        } else {
            successor(
                s.copy(phase = Phase.READY, completed = completed, cardIndex = s.cardIndex + 1, remainingMs = 0),
                null,
            )
        }
    }

    fun checkpoint(now: Long): String = codec.encodeToString(pause(now).s)

    companion object {
        private val codec = Json { encodeDefaults = true }

        fun start(config: Config, seed: Int): OnlyIfISay {
            config.validate()
            val c = config.detached()
            return OnlyIfISay(Save("only-if-i-say", 1, c, seed, Phase.READY, emptyList(), 0, 0), Match(c, seed))
        }

        fun restore(json: String): OnlyIfISay {
            require(json.length <= 65536) { "Checkpoint too large." }
            val save = codec.decodeFromString<Save>(json)
            require(save.game == "only-if-i-say" && save.version == 1) { "Incompatible checkpoint." }
            save.config.validate()
            require(save.cardIndex in 0 until save.config.cards ||
                (save.phase == Phase.FINISHED && save.cardIndex == save.config.cards - 1))
            require(save.completed.size <= save.config.cards)
            require(save.completed.all { marks -> marks.all { id -> save.config.players.any { it.id == id } } })
            val match = Match(save.config, save.seed)
            when (save.phase) {
                Phase.LIVE -> throw IllegalArgumentException("Uncovered live checkpoint.")
                Phase.READY -> require(
                    save.completed.size == save.cardIndex &&
                        save.cardIndex < save.config.cards &&
                        save.remainingMs == 0,
                )
                Phase.PAUSED -> {
                    require(save.completed.size == save.cardIndex && save.cardIndex < save.config.cards)
                    if (save.config.pace == Pace.TAP) require(save.remainingMs == 0)
                    else require(save.remainingMs in 1..match.deals[save.cardIndex].fuseMs)
                }
                Phase.MARKING -> require(
                    save.completed.size == save.cardIndex &&
                        save.cardIndex < save.config.cards &&
                        save.remainingMs == 0,
                )
                Phase.FINISHED -> require(
                    save.completed.size == save.config.cards &&
                        save.cardIndex == save.config.cards - 1 &&
                        save.remainingMs == 0,
                )
            }
            return OnlyIfISay(save, match)
        }
    }
}

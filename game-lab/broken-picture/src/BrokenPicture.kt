package app.bazilo.games.brokenpicture

import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable data class Player(val id: String, val name: String, val color: String = "")

@Serializable
data class Rules(
    val rounds: Int = 1,
)

/** Normalized canvas mark in inclusive 0..1 space. */
@Serializable
data class Mark(val x: Float, val y: Float)

@Serializable
data class Stroke(val marks: List<Mark>)

@Serializable
data class Drawing(val strokes: List<Stroke> = emptyList())

@Serializable
enum class Move {
    OPEN,
    NEXT,
    SUBMIT_DRAWING,
    SUBMIT_GUESS,
}

enum class Stage { CHAIN, REVEAL, RESULTS }

enum class Step { HANDOFF, PRIVATE, REVEAL_LINK, FINISHED, COVERED }

enum class Expecting { DRAW, GUESS }

enum class LinkKind { PROMPT, DRAWING, GUESS }

data class View(
    val stage: Stage,
    val step: Step,
    val revision: Int,
    val actor: String?,
    val roundNumber: Int,
    val rounds: Int,
    val linkIndex: Int,
    val chainLength: Int,
    val choices: List<Move>,
    val expecting: Expecting?,
    val promptOrText: String?,
    val drawing: Drawing?,
    val revealKind: LinkKind?,
    val winners: List<String>,
)

@Serializable private data class Event(
    val actor: String?,
    val move: Move,
    val guess: String = "",
    val drawing: Drawing = Drawing(),
)

@Serializable private data class Save(
    val version: Int,
    val game: String,
    val players: List<Player>,
    val rules: Rules,
    val seed: Int,
    val events: List<Event>,
)

private val wire = Json { encodeDefaults = true }

internal const val MAX_STROKES = 16
internal const val MAX_MARKS = 24
internal const val MAX_GUESS = 80

/** V1 replay contract: Park–Miller 16807 and descending Fisher–Yates (Bussen pattern). */
private class Shuffle(seed: Int) {
    private var state = ((seed.toLong() - Int.MIN_VALUE) % 2147483646L) + 1

    fun nextBound(bound: Int): Int {
        require(bound > 0)
        state = (state * 16807L) % 2147483647L
        return ((state - 1) % bound).toInt()
    }

    fun <T> shuffle(items: MutableList<T>) {
        for (i in items.lastIndex downTo 1) {
            val j = nextBound(i + 1)
            val tmp = items[i]
            items[i] = items[j]
            items[j] = tmp
        }
    }
}

private data class RoundPlan(val prompt: Prompt, val starter: Int)

private fun planRounds(playerCount: Int, rounds: Int, seed: Int): List<RoundPlan> {
    val shuffle = Shuffle(seed)
    val deck = EnglishContent.prompts.toMutableList()
    require(deck.size >= rounds) { "Need at least $rounds prompts." }
    shuffle.shuffle(deck)
    val start = shuffle.nextBound(playerCount)
    return List(rounds) { index ->
        RoundPlan(deck[index], (start + index) % playerCount)
    }
}

fun validateDrawing(drawing: Drawing) {
    require(drawing.strokes.isNotEmpty()) { "Drawing needs at least one stroke." }
    require(drawing.strokes.size <= MAX_STROKES) { "Too many strokes." }
    for (stroke in drawing.strokes) {
        require(stroke.marks.isNotEmpty()) { "Stroke needs at least one mark." }
        require(stroke.marks.size <= MAX_MARKS) { "Too many marks in a stroke." }
        for (mark in stroke.marks) {
            require(mark.x in 0f..1f && mark.y in 0f..1f) { "Mark out of range." }
        }
    }
}

fun validateGuess(guess: String): String {
    val trimmed = guess.trim()
    require(trimmed.isNotEmpty()) { "Guess cannot be blank." }
    require(trimmed.length <= MAX_GUESS) { "Guess is too long." }
    return trimmed
}

/** Immutable session. Retain the returned successor only after its checkpoint was saved. */
class BrokenPicture private constructor(private val machine: Machine) {
    val rules get() = machine.rules
    val roster get() = machine.roster()
    fun view(): View = machine.view()
    fun checkpoint(): String = machine.checkpoint()
    fun act(
        revision: Int,
        actor: String?,
        move: Move,
        guess: String = "",
        drawing: Drawing = Drawing(),
    ): BrokenPicture = BrokenPicture(machine.fork().apply { act(revision, actor, move, guess, drawing) })
    fun pause(): BrokenPicture = BrokenPicture(machine.fork().apply { pause() })
    fun resume(actor: String?): BrokenPicture = BrokenPicture(machine.fork().apply { resume(actor) })

    companion object {
        fun start(players: List<Player>, rules: Rules = Rules(), seed: Int): BrokenPicture =
            BrokenPicture(Machine.start(players, rules, seed))

        fun restore(json: String): BrokenPicture = BrokenPicture(Machine.restore(json))
    }
}

private class Machine private constructor(
    private val players: List<Player>,
    val rules: Rules,
    private val seed: Int,
) {
    companion object {
        private const val VERSION = 1
        private const val MAX_EVENTS = 800
        private const val MAX_CHECKPOINT = 512_000

        fun start(players: List<Player>, rules: Rules = Rules(), seed: Int): Machine {
            require(players.size in 3..12) { "Choose 3 to 12 players." }
            require(
                players.all {
                    it.id.isNotBlank() && it.id.length <= 64 &&
                        it.name.isNotBlank() && it.name.length <= 64 &&
                        it.color.length <= 48
                },
            )
            require(players.distinctBy { it.id }.size == players.size) { "Duplicate player ID." }
            require(players.distinctBy { it.name.trim().lowercase() }.size == players.size) {
                "Give each seat a distinct name."
            }
            require(rules.rounds in 1..3) { "Choose 1–3 rounds." }
            require(EnglishContent.prompts.size >= rules.rounds) { "Not enough prompts for the round count." }
            return Machine(players.map { it.copy(name = it.name.trim()) }, rules, seed)
        }

        fun restore(json: String): Machine {
            require(json.length <= MAX_CHECKPOINT) { "Checkpoint is too large." }
            val s = wire.decodeFromString<Save>(json)
            require(s.version == VERSION && s.game == "broken-picture") {
                "Unsupported Broken Picture checkpoint."
            }
            require(s.events.size <= MAX_EVENTS)
            val engine = start(s.players, s.rules, s.seed)
            for (event in s.events) {
                engine.act(engine.events.size, event.actor, event.move, event.guess, event.drawing)
            }
            engine.pause()
            return engine
        }
    }

    private val plan = planRounds(players.size, rules.rounds, seed)
    private val events = mutableListOf<Event>()
    private var roundIndex = 0
    private var linkIndex = 0
    private var stage = Stage.CHAIN
    private var step = Step.HANDOFF
    private var covered = false
    private var submitted = false
    private val drawings = Array(rules.rounds) { arrayOfNulls<Drawing>(players.size) }
    private val guesses = Array(rules.rounds) { arrayOfNulls<String>(players.size) }
    private var revealCursor = 0 // 0 = prompt; 1..n = contributions

    fun roster() = players.toList()

    fun fork(): Machine = Machine(players, rules, seed).also { next ->
        for ((i, event) in events.withIndex()) {
            next.act(i, event.actor, event.move, event.guess, event.drawing)
        }
        next.covered = covered
    }

    private fun chainLength(): Int = players.size

    private fun seatFor(link: Int): Int {
        val starter = plan[roundIndex].starter
        return (starter + link) % players.size
    }

    private fun expectingAt(link: Int): Expecting =
        if (link % 2 == 0) Expecting.DRAW else Expecting.GUESS

    private fun actor(): String? = when {
        stage == Stage.RESULTS || step == Step.REVEAL_LINK -> null
        else -> players[seatFor(linkIndex)].id
    }

    private fun choices(): List<Move> = when {
        covered || step == Step.FINISHED -> emptyList()
        step == Step.HANDOFF -> listOf(Move.OPEN)
        step == Step.PRIVATE && !submitted && expectingAt(linkIndex) == Expecting.DRAW ->
            listOf(Move.SUBMIT_DRAWING)
        step == Step.PRIVATE && !submitted && expectingAt(linkIndex) == Expecting.GUESS ->
            listOf(Move.SUBMIT_GUESS)
        step == Step.PRIVATE && submitted -> listOf(Move.NEXT)
        step == Step.REVEAL_LINK -> listOf(Move.NEXT)
        else -> emptyList()
    }

    private fun previousText(link: Int): String? = when {
        link == 0 -> plan[roundIndex].prompt.text
        expectingAt(link) == Expecting.DRAW -> guesses[roundIndex][link - 1]
        else -> null
    }

    private fun previousDrawing(link: Int): Drawing? =
        if (link > 0 && expectingAt(link) == Expecting.GUESS) drawings[roundIndex][link - 1] else null

    fun view(): View {
        val privateOpen = !covered && step == Step.PRIVATE
        val revealOpen = !covered && step == Step.REVEAL_LINK
        val expecting = if (privateOpen) expectingAt(linkIndex) else null
        var promptOrText: String? = null
        var drawing: Drawing? = null
        var revealKind: LinkKind? = null
        when {
            privateOpen && !submitted && expecting == Expecting.DRAW ->
                promptOrText = previousText(linkIndex)
            privateOpen && !submitted && expecting == Expecting.GUESS ->
                drawing = previousDrawing(linkIndex)
            privateOpen && submitted && expectingAt(linkIndex) == Expecting.DRAW ->
                drawing = drawings[roundIndex][linkIndex]
            privateOpen && submitted && expectingAt(linkIndex) == Expecting.GUESS ->
                promptOrText = guesses[roundIndex][linkIndex]
            revealOpen -> when (revealCursor) {
                0 -> {
                    revealKind = LinkKind.PROMPT
                    promptOrText = plan[roundIndex].prompt.text
                }
                else -> {
                    val link = revealCursor - 1
                    if (expectingAt(link) == Expecting.DRAW) {
                        revealKind = LinkKind.DRAWING
                        drawing = drawings[roundIndex][link]
                    } else {
                        revealKind = LinkKind.GUESS
                        promptOrText = guesses[roundIndex][link]
                    }
                }
            }
            stage == Stage.RESULTS && !covered -> {
                // Full chain is known; host may re-walk from a stored transcript.
                // View keeps winners empty (NoScore) and does not dump every link here.
            }
        }
        return View(
            stage = stage,
            step = if (covered) Step.COVERED else step,
            revision = events.size,
            actor = if (covered) actor() else actor(),
            roundNumber = roundIndex + 1,
            rounds = rules.rounds,
            linkIndex = if (stage == Stage.REVEAL) revealCursor else linkIndex,
            chainLength = chainLength(),
            choices = choices(),
            expecting = expecting,
            promptOrText = promptOrText,
            drawing = drawing,
            revealKind = revealKind,
            winners = emptyList(),
        )
    }

    fun checkpoint(): String =
        wire.encodeToString(Save(VERSION, "broken-picture", players, rules, seed, events.toList()))

    fun pause() {
        covered = stage != Stage.RESULTS
    }

    fun resume(actor: String?) {
        require(covered && actor == this.actor()) { "Confirm the current seat before resuming." }
        covered = false
    }

    fun act(
        revision: Int,
        actor: String?,
        move: Move,
        guess: String = "",
        drawing: Drawing = Drawing(),
    ) {
        require(revision == events.size && actor == this.actor() && move in choices()) {
            "Stale, out-of-turn or unsupported action."
        }
        val storedGuess = if (move == Move.SUBMIT_GUESS) validateGuess(guess) else ""
        val storedDrawing = if (move == Move.SUBMIT_DRAWING) {
            validateDrawing(drawing)
            drawing
        } else {
            Drawing()
        }
        when (move) {
            Move.OPEN -> open()
            Move.SUBMIT_DRAWING -> submitDrawing(storedDrawing)
            Move.SUBMIT_GUESS -> submitGuess(storedGuess)
            Move.NEXT -> advance()
        }
        events.add(Event(actor, move, storedGuess, storedDrawing))
    }

    private fun open() {
        require(step == Step.HANDOFF)
        submitted = false
        step = Step.PRIVATE
    }

    private fun submitDrawing(drawing: Drawing) {
        require(step == Step.PRIVATE && !submitted && expectingAt(linkIndex) == Expecting.DRAW)
        validateDrawing(drawing)
        drawings[roundIndex][linkIndex] = drawing
        submitted = true
    }

    private fun submitGuess(guess: String) {
        require(step == Step.PRIVATE && !submitted && expectingAt(linkIndex) == Expecting.GUESS)
        val trimmed = validateGuess(guess)
        guesses[roundIndex][linkIndex] = trimmed
        submitted = true
    }

    private fun advance() {
        when (step) {
            Step.PRIVATE -> {
                require(submitted)
                submitted = false
                if (linkIndex + 1 >= chainLength()) {
                    stage = Stage.REVEAL
                    step = Step.REVEAL_LINK
                    revealCursor = 0
                } else {
                    linkIndex += 1
                    step = Step.HANDOFF
                    stage = Stage.CHAIN
                }
            }
            Step.REVEAL_LINK -> {
                if (revealCursor < chainLength()) {
                    revealCursor += 1
                    step = Step.REVEAL_LINK
                } else if (roundIndex + 1 < rules.rounds) {
                    roundIndex += 1
                    linkIndex = 0
                    revealCursor = 0
                    submitted = false
                    stage = Stage.CHAIN
                    step = Step.HANDOFF
                } else {
                    stage = Stage.RESULTS
                    step = Step.FINISHED
                }
            }
            else -> error("No NEXT here")
        }
    }
}

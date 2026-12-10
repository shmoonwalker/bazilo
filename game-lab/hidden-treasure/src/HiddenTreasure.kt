package app.bazilo.games.hiddentreasure

import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable data class Player(val id: String, val name: String, val color: String = "")

@Serializable data class Team(val id: String, val name: String, val members: List<String>)

@Serializable
data class Rules(
    val rounds: Int = 3,
    val emptyLimit: Int = 3,
)

@Serializable
enum class Move {
    OPEN,
    NEXT,
    STASH,
    EMPTY,
    TREASURE,
}

enum class Stage { HIDE, GUESS, ROUND, RESULTS }

enum class Step { HANDOFF, CHOICE, FEEDBACK, FINISHED, COVERED }

data class TeamStanding(val team: Team, val points: Int)

data class View(
    val stage: Stage,
    val step: Step,
    val revision: Int,
    val actor: String?,
    val round: Int,
    val rounds: Int,
    val emptyLimit: Int,
    val emptiesLeft: Int,
    val hidingTeamId: String?,
    val guessingTeamId: String?,
    val choices: List<Move>,
    val targets: List<String>,
    val remaining: List<String>,
    val eliminated: List<String>,
    val lastCall: Move?,
    val lastTarget: String?,
    val found: Boolean?,
    val holderId: String?,
    val awards: Map<String, Int>,
    val standings: List<TeamStanding>,
    val winners: List<String>,
    val myHolder: String?,
)

@Serializable private data class Event(val actor: String?, val move: Move, val targetId: String? = null)

@Serializable private data class Save(
    val version: Int,
    val game: String,
    val players: List<Player>,
    val teams: List<Team>,
    val rules: Rules,
    val seed: Int,
    val events: List<Event>,
)

/** V1 replay contract: Park–Miller 16807 (Bussen / Horse Race pattern). */
private class Stream(seed: Int) {
    private var state = ((seed.toLong() - Int.MIN_VALUE) % 2147483646L) + 1

    fun draw(size: Int): Int {
        require(size > 0)
        state = (state * 16807L) % 2147483647L
        return ((state - 1) % size).toInt()
    }
}

/** Immutable session. Retain the returned successor only after its checkpoint was saved. */
class HiddenTreasure private constructor(private val machine: Machine) {
    val rules get() = machine.rules
    val roster get() = machine.roster()
    val teams get() = machine.teams()
    fun view(): View = machine.view()
    fun checkpoint(): String = machine.checkpoint()
    fun act(revision: Int, actor: String?, move: Move, targetId: String? = null): HiddenTreasure =
        HiddenTreasure(machine.fork().apply { act(revision, actor, move, targetId) })
    fun pause(): HiddenTreasure = HiddenTreasure(machine.fork().apply { pause() })
    fun resume(actor: String?): HiddenTreasure = HiddenTreasure(machine.fork().apply { resume(actor) })

    companion object {
        fun start(
            players: List<Player>,
            teams: List<Team>,
            rules: Rules = Rules(),
            seed: Int,
        ): HiddenTreasure = HiddenTreasure(Machine.start(players, teams, rules, seed))

        fun restore(json: String): HiddenTreasure = HiddenTreasure(Machine.restore(json))
    }
}

private class Machine private constructor(
    private val players: List<Player>,
    private val teams: List<Team>,
    val rules: Rules,
    private val seed: Int,
) {
    companion object {
        private const val VERSION = 1
        private const val MAX_EVENTS = 800

        fun start(
            players: List<Player>,
            teams: List<Team>,
            rules: Rules = Rules(),
            seed: Int,
        ): Machine {
            require(players.size in 4..12) { "Choose 4 to 12 players." }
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
            require(teams.size == 2) { "Hidden Treasure needs exactly two teams." }
            require(teams.all { it.id.isNotBlank() && it.id.length <= 64 && it.name.isNotBlank() && it.name.length <= 64 })
            require(teams.distinctBy { it.id }.size == 2) { "Duplicate team ID." }
            require(teams.distinctBy { it.name.trim().lowercase() }.size == 2) { "Give each team a distinct name." }
            require(teams.none { it.id in players.map { p -> p.id } }) { "Team IDs must differ from player IDs." }
            require(teams.all { it.members.size >= 2 }) { "Each team needs at least two players." }
            val assigned = teams.flatMap { it.members }
            require(assigned.size == players.size && assigned.toSet() == players.map { it.id }.toSet()) {
                "Put every player on exactly one team."
            }
            require(assigned.distinct().size == assigned.size) { "A player can join only one team." }
            require(rules.rounds in 1..5) { "Choose 1–5 rounds." }
            require(rules.emptyLimit in 1..5) { "Choose an empty limit of 1–5." }
            return Machine(
                players.map { it.copy(name = it.name.trim()) },
                teams.map { it.copy(name = it.name.trim(), members = it.members.toList()) },
                rules,
                seed,
            )
        }

        fun restore(json: String): Machine {
            require(json.length <= 128_000) { "Checkpoint is too large." }
            val s = Json.decodeFromString<Save>(json)
            require(s.version == VERSION && s.game == "hidden-treasure") {
                "Unsupported Hidden Treasure checkpoint."
            }
            require(s.events.size <= MAX_EVENTS)
            val engine = start(s.players, s.teams, s.rules, s.seed)
            for (event in s.events) engine.act(engine.events.size, event.actor, event.move, event.targetId)
            engine.pause()
            return engine
        }
    }

    private val events = mutableListOf<Event>()
    private val scores = IntArray(2)
    private var stage = Stage.HIDE
    private var step = Step.HANDOFF
    private var covered = false
    private var round = 1
    private var hidingTeamIndex = Stream(seed).draw(2)
    private var holderId: String? = null
    private val remaining = mutableListOf<String>()
    private val eliminated = mutableListOf<String>()
    private var emptiesUsed = 0
    private var lastCall: Move? = null
    private var lastTarget: String? = null
    private var found: Boolean? = null
    private val awards = mutableMapOf<String, Int>()

    init {
        beginRound(resetHolder = true)
    }

    fun roster() = players.toList()
    fun teams() = teams.map { it.copy(members = it.members.toList()) }

    fun fork(): Machine = Machine(players, teams, rules, seed).also { next ->
        for ((i, event) in events.withIndex()) next.act(i, event.actor, event.move, event.targetId)
        next.covered = covered
    }

    private fun teamMembers(index: Int): List<String> {
        val ids = teams[index].members.toSet()
        return players.map { it.id }.filter { it in ids }
    }

    private fun captain(): String = teamMembers(hidingTeamIndex).first()

    private fun effectiveEmptyCap(): Int =
        minOf(rules.emptyLimit, (teamMembers(hidingTeamIndex).size - 1).coerceAtLeast(0))

    private fun emptiesLeft(): Int = (effectiveEmptyCap() - emptiesUsed).coerceAtLeast(0)

    private fun beginRound(resetHolder: Boolean) {
        if (resetHolder) holderId = null
        remaining.clear()
        remaining += teamMembers(hidingTeamIndex)
        eliminated.clear()
        emptiesUsed = 0
        lastCall = null
        lastTarget = null
        found = null
        awards.clear()
        stage = Stage.HIDE
        step = Step.HANDOFF
    }

    private fun actor(): String? = when (stage) {
        Stage.HIDE -> captain()
        Stage.GUESS, Stage.ROUND, Stage.RESULTS -> null
    }

    private fun choices(): List<Move> = when {
        covered || step == Step.FINISHED -> emptyList()
        step == Step.HANDOFF -> listOf(Move.OPEN)
        step == Step.FEEDBACK -> listOf(Move.NEXT)
        stage == Stage.HIDE && step == Step.CHOICE -> listOf(Move.STASH)
        stage == Stage.GUESS && step == Step.CHOICE -> buildList {
            if (emptiesLeft() > 0 && remaining.size > 1) add(Move.EMPTY)
            add(Move.TREASURE)
        }
        stage == Stage.ROUND && step == Step.CHOICE -> listOf(Move.NEXT)
        else -> emptyList()
    }

    private fun targetsFor(move: Move): List<String> = when {
        covered || step != Step.CHOICE -> emptyList()
        stage == Stage.HIDE && move == Move.STASH -> teamMembers(hidingTeamIndex)
        stage == Stage.GUESS && move in listOf(Move.EMPTY, Move.TREASURE) -> remaining.toList()
        else -> emptyList()
    }

    fun view(): View {
        val settledFeedback = stage == Stage.GUESS && step == Step.FEEDBACK && found != null
        val exposeHolder = !covered && (stage == Stage.ROUND || stage == Stage.RESULTS || settledFeedback)
        val exposeMy = !covered && stage == Stage.HIDE &&
            (step == Step.CHOICE || step == Step.FEEDBACK) && holderId != null
        val winners = if (stage == Stage.RESULTS && !covered) {
            val best = scores.maxOrNull() ?: 0
            teams.indices.filter { scores[it] == best }.map { teams[it].id }
        } else {
            emptyList()
        }
        val activeTargets = when {
            covered || step != Step.CHOICE -> emptyList()
            stage == Stage.HIDE -> teamMembers(hidingTeamIndex)
            stage == Stage.GUESS -> remaining.toList()
            else -> emptyList()
        }
        return View(
            stage = stage,
            step = if (covered) Step.COVERED else step,
            revision = events.size,
            actor = actor(),
            round = round,
            rounds = rules.rounds,
            emptyLimit = rules.emptyLimit,
            emptiesLeft = if (covered || stage != Stage.GUESS) 0 else emptiesLeft(),
            hidingTeamId = if (covered) null else teams[hidingTeamIndex].id,
            guessingTeamId = if (covered) null else teams[1 - hidingTeamIndex].id,
            choices = choices(),
            targets = activeTargets,
            remaining = if (covered || stage == Stage.HIDE) emptyList() else remaining.toList(),
            eliminated = if (covered || stage == Stage.HIDE) emptyList() else eliminated.toList(),
            lastCall = if (!covered && step == Step.FEEDBACK && stage == Stage.GUESS) lastCall else null,
            lastTarget = if (!covered && step == Step.FEEDBACK && stage == Stage.GUESS) lastTarget else null,
            found = if (exposeHolder) found else null,
            holderId = if (exposeHolder) holderId else null,
            awards = if (exposeHolder) awards.toMap() else emptyMap(),
            standings = if (covered) {
                emptyList()
            } else {
                teams.indices.map { TeamStanding(teams[it].copy(members = teams[it].members.toList()), scores[it]) }
            },
            winners = winners,
            myHolder = if (exposeMy) holderId else null,
        )
    }

    fun checkpoint(): String =
        Json.encodeToString(
            Save(VERSION, "hidden-treasure", players, teams, rules, seed, events.toList()),
        )

    fun pause() {
        covered = stage != Stage.RESULTS
    }

    fun resume(actor: String?) {
        require(covered && actor == this.actor()) { "Confirm the current seat before resuming." }
        covered = false
    }

    fun act(revision: Int, actor: String?, move: Move, targetId: String? = null) {
        require(revision == events.size && actor == this.actor() && move in choices()) {
            "Stale, out-of-turn or unsupported action."
        }
        when (move) {
            Move.OPEN -> {
                require(stage == Stage.HIDE && step == Step.HANDOFF)
                step = Step.CHOICE
            }
            Move.STASH -> {
                require(stage == Stage.HIDE && step == Step.CHOICE)
                require(targetId != null && targetId in targetsFor(Move.STASH)) { "Choose a teammate." }
                holderId = targetId
                step = Step.FEEDBACK
            }
            Move.EMPTY, Move.TREASURE -> call(move, targetId)
            Move.NEXT -> advance()
        }
        events.add(Event(actor, move, targetId))
    }

    private fun call(move: Move, targetId: String?) {
        require(stage == Stage.GUESS && step == Step.CHOICE)
        require(targetId != null && targetId in remaining) { "Choose a remaining fist." }
        lastCall = move
        lastTarget = targetId
        val holder = requireNotNull(holderId)
        when (move) {
            Move.EMPTY -> {
                require(emptiesLeft() > 0 && remaining.size > 1)
                if (targetId == holder) {
                    settle(foundTreasure = false)
                } else {
                    remaining.remove(targetId)
                    eliminated += targetId
                    emptiesUsed++
                    step = Step.FEEDBACK
                }
            }
            Move.TREASURE -> {
                if (targetId == holder) {
                    settle(foundTreasure = true)
                } else {
                    settle(foundTreasure = false)
                }
            }
            else -> error("not a call")
        }
    }

    private fun settle(foundTreasure: Boolean) {
        found = foundTreasure
        awards.clear()
        val hiders = teams[hidingTeamIndex].id
        val guessers = teams[1 - hidingTeamIndex].id
        if (foundTreasure) {
            val gain = if (emptiesUsed == 0) 2 else 1
            awards[guessers] = gain
            scores[1 - hidingTeamIndex] += gain
        } else {
            awards[hiders] = 1
            scores[hidingTeamIndex] += 1
        }
        step = Step.FEEDBACK
    }

    private fun advance() {
        when (stage) {
            Stage.HIDE -> {
                require(holderId != null)
                stage = Stage.GUESS
                step = Step.CHOICE
                lastCall = null
                lastTarget = null
            }
            Stage.GUESS -> {
                lastCall = null
                lastTarget = null
                if (found != null) {
                    stage = Stage.ROUND
                    step = Step.CHOICE
                } else {
                    step = Step.CHOICE
                }
            }
            Stage.ROUND -> {
                if (round >= rules.rounds) {
                    stage = Stage.RESULTS
                    step = Step.FINISHED
                } else {
                    // Guessers who found take the next hide; misses keep the same hiders.
                    if (found == true) hidingTeamIndex = 1 - hidingTeamIndex
                    round++
                    beginRound(resetHolder = true)
                }
            }
            Stage.RESULTS -> error("Finished")
        }
    }
}

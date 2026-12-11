package app.bazilo.games.outsider

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.bazilo.core.GameSession
import app.bazilo.ui.component.BaziloPrimaryButton
import app.bazilo.ui.component.BaziloSecondaryButton
import app.bazilo.ui.game.GameEffects
import app.bazilo.ui.game.GameUi
import app.bazilo.ui.table.CardInk
import app.bazilo.ui.table.CardPaper
import app.bazilo.ui.table.Confetti
import app.bazilo.ui.table.CountdownRing
import app.bazilo.ui.table.FlipCard
import app.bazilo.ui.table.OnFelt
import app.bazilo.ui.table.OnFeltMuted
import app.bazilo.ui.table.PictureButton
import app.bazilo.ui.table.Podium
import app.bazilo.ui.table.PodiumEntry
import app.bazilo.ui.table.RoundHeader
import app.bazilo.ui.table.SeatAvatar
import app.bazilo.ui.table.SeatRing
import app.bazilo.ui.table.StampMark
import app.bazilo.ui.table.TurnArrow
import app.bazilo.ui.table.VerdictBadge
import app.bazilo.ui.table.breathing
import app.bazilo.ui.table.felt
import app.bazilo.ui.table.holdToPeek
import app.bazilo.ui.table.reducedMotion
import app.bazilo.ui.table.seat
import app.bazilo.ui.table.seatColors
import app.bazilo.ui.table.seatOffset
import app.bazilo.ui.table.verdict
import app.bazilo.ui.theme.BaziloIllustration
import app.bazilo.ui.theme.BaziloTheme
import kotlinx.coroutines.delay
import kotlin.math.sin

private const val DRUM_MS = 1600L
private const val VOTE_MS = 450L

/**
 * The party table of docs/games/outsider/game-design.md: peek gate, clue ring, discussion timer, stamped
 * ballots and the unmasking. The only place the engine's moves are called. Seat colours follow roster order.
 */
object OutsiderUi : GameUi {
    override val gameId = OutsiderGame.metadata.id

    @Composable
    override fun Cover(modifier: Modifier) {
        Box(modifier.background(BaziloIllustration.plum), contentAlignment = Alignment.Center) {
            MaskPicture(Modifier.fillMaxSize(0.62f))
        }
    }

    @Composable
    override fun Play(session: GameSession, onChange: (GameSession) -> Unit, effects: GameEffects) {
        val s = session as OutsiderSession
        val v = s.game.publicView()
        val actor = v.actor
        val seat = v.players.indexOfFirst { it.id == actor }

        // A paused (or restored-while-paused) engine refuses moves; the host has already resumed play.
        fun move(next: Outsider.() -> OutsiderSession) {
            effects.sound(GameEffects.Cue.TAP)
            onChange((if (s.game.publicView().paused) s.game.resume() else s.game).next())
        }
        fun open() = move {
            val opened = openPrivate(actor!!)
            OutsiderSession(opened.session, opened.view)
        }

        when (val card = s.card) {
            is PrivateView.Role -> Peek(v, seat, card, effects) { move { OutsiderSession(hideAndPass(actor!!)) } }

            is PrivateView.Ballot -> Ballot(v, seat, card, s.game) { target ->
                move { OutsiderSession(if (target == null) cover() else castVote(actor!!, target)) }
            }

            null -> when (v.phase) {
                Phase.ROLE_PASS -> Gate(v, seat, voting = false, onReady = ::open)

                Phase.VOTE_PASS -> Gate(v, seat, voting = true, onReady = ::open)

                Phase.CLUES -> Clues(v, seat) { move { OutsiderSession(finishClue(actor!!)) } }

                Phase.DISCUSS -> Discuss(v, effects) { move { OutsiderSession(startVote()) } }

                Phase.GUESS, Phase.ROUND_RESULT, Phase.FINISHED -> Reveal(
                    v,
                    effects,
                    onJudge = { guessed -> move { OutsiderSession(judgeGuess(guessed)) } },
                    onNext = { move { OutsiderSession(nextRound()) } },
                )
            }
        }
    }

    /** The podium by total points; everyone else below. Never an individual ballot. */
    @Composable
    override fun Results(session: GameSession) {
        val v = (session as OutsiderSession).game.publicView()
        val ranked = v.players.withIndex().sortedByDescending { v.scores.getValue(it.value.id) }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Podium(ranked.map { (i, p) -> PodiumEntry(p.name, i) { ScorePill(v.scores.getValue(p.id)) } })
            ranked.drop(3).forEach { (i, p) ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(BaziloTheme.colors.surface).padding(12.dp)
                        .semantics(mergeDescendants = true) {},
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SeatAvatar(p.name, i, 40.dp)
                    Text(p.name, Modifier.weight(1f), style = BaziloTheme.typography.title, color = BaziloTheme.colors.text)
                    ScorePill(v.scores.getValue(p.id))
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Table frame

/** The felt with the round header (round and theme picture), the scene in the middle and the [actions] at the bottom. */
@Composable
private fun Table(v: PublicView, actions: @Composable RowScope.() -> Unit = {}, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(start = 12.dp, end = 12.dp, bottom = 12.dp).felt(dark = BaziloTheme.colors.dark).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RoundHeader("Round ${v.round}/${v.rounds}", key = v.round) {
            Box(Modifier.semantics { contentDescription = "${v.theme.label} words" }) { ThemePicture(v.theme, Modifier.size(30.dp)) }
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}

@Composable
private fun Big(text: String, modifier: Modifier = Modifier) = Text(
    text,
    modifier.semantics { heading() },
    style = BaziloTheme.typography.headline.copy(fontWeight = FontWeight.ExtraBold),
    color = OnFelt,
    textAlign = TextAlign.Center,
)

// ---------------------------------------------------------------- Pass-the-phone gate

/** "Give to Cy": the next player's face, big, and one button for them. Voting gates first stamp the last ballot. */
@Composable
private fun Gate(v: PublicView, seat: Int, voting: Boolean, onReady: () -> Unit) {
    val name = v.players[seat].name
    val pulse = breathing()
    Table(v, actions = { BaziloPrimaryButton("I'm $name", onClick = onReady, modifier = Modifier.weight(1f)) }) {
        if (voting && seat > 0) {
            StampMark(key = seat, label = "Vote in", size = 84.dp)
        } else if (voting) {
            BallotPicture(Modifier.size(84.dp))
        } else {
            Box(Modifier.graphicsLayer { rotationZ = -8f }) { app.bazilo.ui.table.CardBack(60.dp) }
        }
        Big("Give to $name")
        Box(
            Modifier.graphicsLayer {
                val s = 1f + 0.04f * pulse
                scaleX = s
                scaleY = s
            }.clip(CircleShape).background(seatColors(seat).first.copy(alpha = 0.18f + 0.12f * pulse)).padding(14.dp),
        ) { SeatAvatar(name, seat, 128.dp) }
        Progress(v, seat)
    }
}

/** Everyone in seat order; those already done are ticked. Who comes next is obvious without counting. */
@Composable
private fun Progress(v: PublicView, current: Int) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = "${current + 1} of ${v.players.size}" },
    ) {
        v.players.forEachIndexed { i, p ->
            Box(Modifier.graphicsLayer { alpha = if (i == current) 1f else 0.55f }) {
                SeatAvatar(p.name, i, 26.dp)
                if (i < current) VerdictBadge(true, Modifier.align(Alignment.BottomEnd).offset(4.dp, 4.dp).clearAndSetSemantics {}, 14.dp)
            }
        }
    }
}

// ---------------------------------------------------------------- Secret peek

/** Hold the card to peek; it closes on release. "Pass on" shows once the card has been seen. */
@Composable
private fun Peek(v: PublicView, seat: Int, card: PrivateView.Role, effects: GameEffects, onDone: () -> Unit) {
    var open by remember(card) { mutableStateOf(false) }
    var seen by remember(card) { mutableStateOf(false) }
    val name = v.players[seat].name
    val secret = card.word?.let { "Your card: the word is $it" } ?: "Your card: you are the outsider. Blend in."
    Table(v, actions = { if (seen) BaziloPrimaryButton("Pass on", onClick = onDone, modifier = Modifier.weight(1f)) }) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SeatAvatar(name, seat, 40.dp)
            Text(name, style = BaziloTheme.typography.titleLarge, color = OnFelt)
        }
        FlipCard(
            faceUp = open,
            width = 240.dp,
            description = if (open) secret else "Your card. Hold to peek",
            modifier = Modifier.holdToPeek(open) {
                if (it && !open) effects.vibrate()
                open = it
                if (it) seen = true
            },
        ) {
            if (card.word != null) WordFace(card.word, v.theme, 240.dp) else MaskFace(240.dp)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HoldPicture(Modifier.size(28.dp), OnFelt)
            Text("Hold to peek", style = BaziloTheme.typography.title, color = OnFelt)
        }
    }
}

/** Paper card: the theme picture and the secret word, big. */
@Composable
private fun WordFace(word: String, theme: Theme, width: Dp) {
    val shape = RoundedCornerShape(width * 0.1f)
    val sp = with(LocalDensity.current) { (width * if (word.length > 8) 0.12f else 0.16f).toSp() }
    Column(
        Modifier.size(width, width * 1.4f).clip(shape).background(CardPaper).border(3.dp, BaziloIllustration.plum, shape).padding(width * 0.08f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        ThemePicture(theme, Modifier.size(width * 0.3f))
        Text(
            word,
            style = BaziloTheme.typography.display.copy(fontSize = sp, lineHeight = sp, fontWeight = FontWeight.ExtraBold),
            color = CardInk,
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
        Text(theme.label, style = BaziloTheme.typography.label, color = BaziloIllustration.plum)
    }
}

/** Plum card with the party mask and OUTSIDER. */
@Composable
private fun MaskFace(width: Dp, name: String? = null) {
    val shape = RoundedCornerShape(width * 0.1f)
    val sp = with(LocalDensity.current) { (width * 0.12f).toSp() }
    Column(
        Modifier.size(width, width * 1.4f).clip(shape).background(BaziloIllustration.plum).border(4.dp, BaziloIllustration.pink, shape).padding(width * 0.07f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        MaskPicture(Modifier.size(width * 0.72f))
        Text(
            name ?: "OUTSIDER",
            style = BaziloTheme.typography.display.copy(fontSize = sp, lineHeight = sp, fontWeight = FontWeight.ExtraBold),
            color = BaziloIllustration.lime,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (name == null) Text("Blend in", style = BaziloTheme.typography.title, color = OnFelt)
    }
}

// ---------------------------------------------------------------- Clue ring and discussion

@Composable
private fun RingSeat(v: PublicView, i: Int, turn: Boolean, pulse: Float, modifier: Modifier = Modifier, badge: @Composable BoxScope.() -> Unit = {}) {
    val p = v.players[i]
    Box(modifier) {
        Column(
            Modifier.width(76.dp).seat(i, turn, if (turn) pulse else 0f).padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            val big = v.players.size <= 6
            SeatAvatar(p.name, i, if (turn) (if (big) 52.dp else 44.dp) else (if (big) 46.dp else 38.dp))
            Text(p.name, style = BaziloTheme.typography.label, color = BaziloTheme.colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        badge()
    }
}

/** Open table: the ring of seats, the speaker glowing and the arrow swinging on to the next. */
@Composable
private fun Clues(v: PublicView, speaker: Int, onNext: () -> Unit) {
    val pulse = breathing()
    val name = v.players[speaker].name
    Table(v, actions = { BaziloPrimaryButton("Next", onClick = onNext, modifier = Modifier.weight(1f)) }) {
        SeatRing(
            v.players.size,
            center = { radius ->
                TurnArrow(speaker, v.players.size, radius * 0.62f)
                Box(Modifier.size(56.dp).clip(CircleShape).background(CardPaper).padding(10.dp)) { ThemePicture(v.theme, Modifier.fillMaxSize()) }
            },
        ) { i -> RingSeat(v, i, i == speaker, pulse) }
        Big("$name's clue", Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        if (v.clueLaps > 1) Laps(v.lap ?: 1, v.clueLaps)
    }
}

@Composable
private fun Laps(lap: Int, of: Int) = Row(
    Modifier.semantics(mergeDescendants = true) { contentDescription = "Lap $lap of $of" },
    horizontalArrangement = Arrangement.spacedBy(8.dp),
) {
    repeat(of) { Box(Modifier.size(12.dp).clip(CircleShape).background(if (it < lap) BaziloIllustration.lime else OnFeltMuted.copy(alpha = 0.3f))) }
}

/**
 * Talk it over: the big countdown (or the mask, timer off) in the ring, "+30s" and "Vote now". The timer only
 * nudges: at 0:00 it chimes once and the button breathes; it never moves the game on.
 * shortcut: the countdown restarts after a pause (it lives in this screen only); keep its start in the session if players mind.
 */
@Composable
private fun Discuss(v: PublicView, effects: GameEffects, onVote: () -> Unit) {
    val total = v.timerSeconds
    var left by remember(v.round) { mutableIntStateOf(total) }
    var full by remember(v.round) { mutableIntStateOf(total) }
    var extra by remember(v.round) { mutableIntStateOf(0) }
    LaunchedEffect(v.round, extra) {
        if (total == 0) return@LaunchedEffect
        while (left > 0) {
            delay(1000)
            left--
        }
        effects.sound(GameEffects.Cue.ALERT)
        effects.vibrate()
    }
    val pulse = breathing()
    val timeUp = total > 0 && left == 0
    Table(
        v,
        actions = {
            if (total > 0) {
                BaziloSecondaryButton("+30s", modifier = OnPaper, onClick = {
                    left += 30
                    full = maxOf(full, left)
                    extra++ // restarts the ticker if it had run out
                })
            }
            BaziloPrimaryButton(
                "Vote now",
                onClick = onVote,
                modifier = Modifier.weight(1f).graphicsLayer {
                    val s = if (timeUp) 1f + 0.05f * pulse else 1f
                    scaleX = s
                    scaleY = s
                },
            )
        },
    ) {
        SeatRing(
            v.players.size,
            center = { radius ->
                if (total > 0) {
                    CountdownRing(
                        left / full.toFloat(),
                        urgent = left <= 10,
                        size = radius * 1.3f,
                        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = "${left / 60} minutes ${left % 60} seconds left" },
                    ) {
                        Text(
                            "${left / 60}:${(left % 60).toString().padStart(2, '0')}",
                            style = BaziloTheme.typography.display.copy(fontWeight = FontWeight.ExtraBold),
                            color = OnFelt,
                        )
                    }
                } else {
                    Box(Modifier.size(radius * 1.1f).clip(CircleShape).background(BaziloIllustration.plum).padding(radius * 0.18f)) {
                        MaskPicture(Modifier.fillMaxSize())
                    }
                }
            },
        ) { i -> RingSeat(v, i, false, pulse) }
        Big(if (timeUp) "Time! Vote now" else "Who's bluffing?")
    }
}

// ---------------------------------------------------------------- Private ballot

/** Tap a face, then stamp it. The pending pick lives only here, keyed to the engine state, so pause drops it. */
@Composable
private fun Ballot(v: PublicView, seat: Int, card: PrivateView.Ballot, game: Outsider, onDone: (target: String?) -> Unit) {
    var choice by remember(game) { mutableStateOf<String?>(null) }
    val voter = v.players[seat].name
    Table(
        v,
        actions = {
            BaziloSecondaryButton("Hide", onClick = { onDone(null) }, modifier = OnPaper)
            BaziloPrimaryButton("Stamp vote", onClick = { onDone(choice) }, modifier = Modifier.weight(1f), enabled = choice != null)
        },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SeatAvatar(voter, seat, 36.dp)
            Big("Who's the outsider?")
        }
        val columns = if (card.candidates.size > 6) 3 else 2
        card.candidates.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { id ->
                    val i = v.players.indexOfFirst { it.id == id }
                    Suspect(v.players[i].name, i, choice == id, Modifier.weight(1f)) { choice = id }
                }
                repeat(columns - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun Suspect(name: String, i: Int, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = BaziloTheme.colors
    val shape = RoundedCornerShape(22.dp)
    val seatColor = seatColors(i).first
    Box(modifier) {
        Column(
            Modifier.fillMaxWidth().heightIn(min = 104.dp).clip(shape)
                .background(if (selected) colors.surfaceRaised else colors.surface)
                .border(if (selected) 5.dp else 1.dp, if (selected) seatColor else colors.outlineSubtle, shape)
                .selectable(selected, role = Role.RadioButton, onClick = onClick)
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
        ) {
            SeatAvatar(name, i, 52.dp)
            Text(name, style = BaziloTheme.typography.title, color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (selected) StampMark(name, label = "Picked", modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).clearAndSetSemantics {}, size = 34.dp)
    }
}

// ---------------------------------------------------------------- Reveal

/** One vote token per ballot, dealt round the table so the leaders fill up last: the suspense builds. */
private fun voteOrder(tally: List<Int>): List<Int> {
    val left = tally.toMutableList()
    val order = mutableListOf<Int>()
    while (left.any { it > 0 }) {
        // Each pass drops one token on every seat that still has some, fewest-left first.
        left.indices.filter { left[it] > 0 }.sortedBy { left[it] }.forEach {
            order += it
            left[it]--
        }
    }
    return order
}

/**
 * The unmasking, on the table: drum roll, the votes fly onto the seats one by one, the outsider's mask flips,
 * confetti for the winners. Then the last chance (if caught) or the word, the score track and the next round.
 * Reduced motion: everything at once.
 */
@Composable
private fun Reveal(v: PublicView, effects: GameEffects, onJudge: (Boolean) -> Unit, onNext: () -> Unit) {
    val r = v.result ?: return
    val ids = v.players.map { it.id }
    val tally = ids.map { r.tally.getValue(it) }
    val order = remember(v.round) { voteOrder(tally) }
    val unmaskAt = order.size + 1
    val reduced = reducedMotion()
    var step by remember(v.round) { mutableIntStateOf(if (reduced) unmaskAt + 1 else 0) }
    LaunchedEffect(v.round) {
        if (step > unmaskAt) return@LaunchedEffect
        delay(DRUM_MS)
        for (k in order.indices) {
            step = k + 1
            effects.sound(GameEffects.Cue.TAP)
            delay(VOTE_MS)
        }
        delay(600)
        step = unmaskAt
        effects.vibrate()
        delay(1100)
        step = unmaskAt + 1
    }
    val landed = step.coerceAtMost(order.size)
    val unmasked = step >= unmaskAt
    val done = step > unmaskAt
    val outsider = ids.indexOf(r.outsider)
    val leaders = ids.indices.filter { tally[it] == tally.max() }
    val tableWins = r.verdict == Verdict.CAUGHT
    val judged = v.phase != Phase.GUESS
    var wordShown by remember(v.round) { mutableStateOf(v.phase != Phase.GUESS) }
    val pulse = breathing()

    Box(Modifier.fillMaxSize()) {
        Table(
            v,
            actions = {
                when {
                    !done -> Unit

                    !judged && !wordShown -> BaziloPrimaryButton("Show word", onClick = { wordShown = true }, modifier = Modifier.weight(1f))

                    !judged -> {
                        PictureButton("Got it", onClick = { onJudge(true) }, modifier = Modifier.weight(1f)) { VerdictBadge(true, Modifier, 40.dp) }
                        PictureButton("Missed", onClick = { onJudge(false) }, modifier = Modifier.weight(1f)) { VerdictBadge(false, Modifier, 40.dp) }
                    }

                    else -> BaziloPrimaryButton(if (v.round == v.rounds) "Podium" else "Next round", onClick = onNext, modifier = Modifier.weight(1f))
                }
            },
        ) {
            SeatRing(
                v.players.size,
                seatSize = 76.dp,
                center = { radius ->
                    when {
                        step == 0 -> Drum()

                        !unmasked -> Flying(order[landed - 1], v.players.size, radius, landed)

                        else -> FlipCard(true, radius * 0.68f, "${v.players[outsider].name} was the outsider") {
                            MaskFace(radius * 0.68f, v.players[outsider].name)
                        }
                    }
                },
            ) { i ->
                val votes = order.take(landed).count { it == i }
                val glow: Boolean? = when {
                    !unmasked -> null
                    i == outsider -> tableWins || r.verdict == Verdict.GUESSED
                    i in leaders -> false
                    else -> null
                }
                RingSeat(
                    v,
                    i,
                    turn = unmasked && i == outsider,
                    pulse = pulse,
                    modifier = Modifier.verdict(glow, key = v.round to r.verdict, corner = 18.dp)
                        .semantics(mergeDescendants = true) { contentDescription = "${v.players[i].name}: $votes ${if (votes == 1) "vote" else "votes"}" },
                ) {
                    if (votes > 0) VoteCount(votes, Modifier.align(Alignment.TopEnd).offset(6.dp, (-6).dp))
                    if (unmasked && i == outsider) MaskPicture(Modifier.align(Alignment.TopStart).offset((-8).dp, (-10).dp).size(34.dp))
                }
            }
            when {
                step == 0 -> Big("Who is it?")
                !unmasked -> Big("Votes are in…")
                else -> Verdict(r.verdict, leaders.size > 1, judged)
            }
            if (done) {
                if (!judged) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        SeatAvatar(v.players[outsider].name, outsider, 48.dp)
                        Big("One guess!")
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    FlipCard(wordShown, 96.dp, if (wordShown) "The word was ${r.word}" else "The word, face down") { WordFace(r.word, v.theme, 96.dp) }
                    if (judged) ScoreTrack(v, r.points, Modifier.weight(1f))
                }
            }
        }
        // Confetti for whoever won the round, once it is settled (a pending last chance waits).
        if (unmasked && judged) Confetti(v.round to r.verdict, Modifier.fillMaxSize())
    }
}

@Composable
private fun Drum() {
    val reduced = reducedMotion()
    val wobble by rememberInfiniteTransition(label = "drum").animateFloat(0f, 1f, infiniteRepeatable(tween(120), RepeatMode.Reverse), label = "drum")
    DrumPicture(
        Modifier.size(110.dp).graphicsLayer {
            if (!reduced) {
                rotationZ = (wobble - 0.5f) * 8f
                translationY = sin(wobble * 3.14f) * -4f
            }
        },
        ink = CardInk,
    )
}

/** The newest vote token sliding from the middle of the table to its seat. */
@Composable
private fun Flying(toSeat: Int, count: Int, radius: Dp, key: Int) {
    val t = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { t.animateTo(1f, tween(VOTE_MS.toInt() - 80, easing = FastOutSlowInEasing)) }
    val to = seatOffset(toSeat, count, radius)
    BallotPicture(
        Modifier.size(40.dp).graphicsLayer {
            translationX = to.x.toPx() * t.value
            translationY = to.y.toPx() * t.value
            val s = 1.4f - 0.6f * t.value
            scaleX = s
            scaleY = s
            alpha = 1f - 0.6f * t.value * t.value
        },
    )
}

@Composable
private fun VoteCount(n: Int, modifier: Modifier) {
    val pop = remember(n) { Animatable(0.4f) }
    LaunchedEffect(n) { pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 500f)) }
    Box(
        modifier.size(28.dp).graphicsLayer {
            scaleX = pop.value
            scaleY = pop.value
        }.clip(CircleShape).background(CardPaper).border(2.dp, BaziloIllustration.plum, CircleShape),
        contentAlignment = Alignment.Center,
    ) { Text("$n", style = BaziloTheme.typography.label.copy(fontWeight = FontWeight.ExtraBold), color = CardInk) }
}

/** Caught! / Escaped! / Tie! with a ✓ when the table won and a ✗ when the outsider did. */
@Composable
private fun Verdict(verdict: Verdict, tie: Boolean, judged: Boolean) {
    val text = when (verdict) {
        Verdict.CAUGHT -> "Caught!"
        Verdict.GUESSED -> "Caught, but word stolen!"
        Verdict.WRONG_SUSPECT -> "Escaped!"
        Verdict.SPLIT -> if (tie) "Tie! Escaped!" else "Escaped!"
    }
    Row(
        Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (judged) VerdictBadge(verdict == Verdict.CAUGHT, Modifier.clearAndSetSemantics {}, 34.dp)
        Big(text)
    }
}

/** Each seat's points as pips; this round's new ones pop in pink with a +N. */
@Composable
private fun ScoreTrack(v: PublicView, points: Map<String, Int>, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        v.players.forEachIndexed { i, p ->
            val total = v.scores.getValue(p.id)
            val gained = points.getValue(p.id)
            Row(
                Modifier.semantics(mergeDescendants = true) { contentDescription = "${p.name}: $total points, plus $gained" },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                SeatAvatar(p.name, i, 26.dp)
                repeat(total) { k ->
                    val new = k >= total - gained
                    Box(Modifier.size(12.dp).clip(CircleShape).background(if (new) BaziloIllustration.pink else BaziloIllustration.lime))
                }
                if (gained > 0) PlusChip(gained)
            }
        }
    }
}

@Composable
private fun PlusChip(n: Int) {
    val reduced = reducedMotion()
    val pop = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(Unit) { if (!reduced) pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 400f)) }
    Text(
        "+$n",
        Modifier.graphicsLayer {
            scaleX = pop.value
            scaleY = pop.value
        }.clip(RoundedCornerShape(10.dp)).background(BaziloIllustration.pink).padding(horizontal = 6.dp),
        style = BaziloTheme.typography.label.copy(fontWeight = FontWeight.ExtraBold),
        color = BaziloIllustration.eyeInk,
    )
}

@Composable
private fun ScorePill(score: Int) = Text(
    "$score ${if (score == 1) "pt" else "pts"}",
    Modifier.clip(RoundedCornerShape(12.dp)).background(CardPaper).padding(horizontal = 10.dp, vertical = 4.dp),
    style = BaziloTheme.typography.label.copy(fontWeight = FontWeight.ExtraBold),
    color = CardInk,
)

/** Outlined buttons vanish on the felt; a paper pill behind keeps them readable. */
private val OnPaper = Modifier.clip(RoundedCornerShape(50)).background(CardPaper)

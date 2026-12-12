package app.bazilo.games.pantomime

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.bazilo.core.GameSession
import app.bazilo.ui.game.GameEffects
import app.bazilo.ui.game.GameUi
import app.bazilo.ui.table.CardInk
import app.bazilo.ui.table.CardPaper
import app.bazilo.ui.table.Confetti
import app.bazilo.ui.table.GuessBurst
import app.bazilo.ui.table.OnFelt
import app.bazilo.ui.table.OnFeltMuted
import app.bazilo.ui.table.RaceLane
import app.bazilo.ui.table.RaceTrack
import app.bazilo.ui.table.SandTimer
import app.bazilo.ui.table.SeatAvatar
import app.bazilo.ui.table.StarFlight
import app.bazilo.ui.table.StarRow
import app.bazilo.ui.table.VerdictBadge
import app.bazilo.ui.table.breathing
import app.bazilo.ui.table.felt
import app.bazilo.ui.table.reducedMotion
import app.bazilo.ui.table.seatColors
import app.bazilo.ui.theme.BaziloIllustration
import app.bazilo.ui.theme.BaziloTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

private val Pad = 16.dp
private val Go = Color(0xFF2FA866)
private val Buzz = Color(0xFFD7263D)

/** docs/games/pantomime/state-machine.md, drawn as a party game. The only place the engine's moves are called. */
object PantomimeUi : GameUi {
    override val gameId = PantomimeGame.metadata.id

    @Composable
    override fun Cover(modifier: Modifier) {
        BoxWithConstraints(modifier.background(BaziloIllustration.plum), contentAlignment = Alignment.Center) {
            val s = minOf(maxWidth, maxHeight)
            Row(horizontalArrangement = Arrangement.spacedBy(s * 0.06f), verticalAlignment = Alignment.CenterVertically) {
                SandTimer(0.6f, Modifier.size(s * 0.32f, s * 0.5f), running = true)
                MimeMask(Modifier.size(s * 0.5f))
            }
        }
    }

    @Composable
    override fun Play(session: GameSession, onChange: (GameSession) -> Unit, effects: GameEffects) {
        val s = session as PantomimeSession
        val v = s.game.view()
        val current by rememberUpdatedState(s)
        fun move(moment: MimeMoment = MimeMoment.TAP, block: Pantomime.(Int) -> Pantomime) {
            val before = current.game.view().phase
            val next = current.move(effects.nowMs(), block)
            onChange(next)
            val after = next.game.view()
            // A tap after the deadline does not score: the bell already owns that moment.
            val timedOut = before == Phase.ACTING && after.phase == Phase.RESULT && after.last?.end == End.TIME
            effects.play(if (timedOut) MimeMoment.TIME_UP else moment)
        }

        // A paused game only ever rests on a gate (no secret on screen), so coming back simply resumes it.
        LaunchedEffect(v.paused) { if (v.paused) onChange(PantomimeSession(current.game.resume())) }

        // The clock: sample the host's monotonic time while acting, so expiry settles without a tap.
        LaunchedEffect(v.phase, v.turn, v.paused) {
            if (v.phase != Phase.ACTING || v.paused) return@LaunchedEffect
            while (isActive) {
                delay(100)
                val latest = current
                if (latest.game.view().phase != Phase.ACTING) break
                val next = latest.flush(effects.nowMs())
                if (next.game !== latest.game) {
                    onChange(next)
                    if (next.game.view().phase == Phase.RESULT && next.game.view().last?.end == End.TIME) {
                        effects.play(MimeMoment.TIME_UP)
                    }
                }
            }
        }

        val seconds = (v.remainingMs + 999) / 1000
        LaunchedEffect(seconds, v.phase, v.paused) {
            if (v.phase == Phase.ACTING && !v.paused && actingTick(seconds) == MimeMoment.TICK) {
                effects.play(MimeMoment.TICK)
            }
        }

        val teams = s.game.config.teams
        val chips = remember { mutableStateMapOf<Int, Offset>() }
        var origin by remember { mutableStateOf(Offset.Zero) }
        Box(Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInRoot() }) {
            Column(Modifier.fillMaxSize()) {
                ScoreStrip(teams, v, chips)
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                    val room = maxHeight - Pad
                    val scroll = rememberScrollState()
                    LaunchedEffect(v.phase, v.turn) { scroll.scrollTo(0) }
                    Column(
                        Modifier.fillMaxWidth().verticalScroll(scroll).heightIn(min = maxHeight).padding(start = Pad, end = Pad, bottom = Pad),
                        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
                    ) {
                        CompositionLocalProvider(LocalRoom provides room) {
                            when (v.phase) {
                                Phase.PICK -> PickCategory(v, teams[v.actor]) { category -> move { pickCategory(it, category) } }

                                Phase.LEVEL -> PickLevel(v, teams[v.actor], back = { move { pickAnotherCategory(it) } }) { level ->
                                    move { pickLevel(it, level) }
                                }

                                Phase.HANDOFF -> Gate(v, teams[v.actor]) { move(MimeMoment.FLIP) { ready(it) } }

                                Phase.PEEK -> Peek(v, teams[v.actor], ::move)

                                Phase.ACTING -> Acting(v, ::move)

                                Phase.RESULT, Phase.FINISHED -> Result(v, teams) { move { next(it) } }
                            }
                        }
                    }
                }
            }
            Bursts(v, chips[v.actor]?.minus(origin))
        }
    }

    /** The podium of teams, then the final race. */
    @Composable
    override fun Results(session: GameSession) {
        val game = (session as PantomimeSession).game
        val v = game.view()
        val teams = game.config.teams
        // The shell already draws the podium; the race track shows how close it was.
        RaceTrack(lanes(teams, v.scores, v.scores, v.winners), goal(v.scores), key = "final", wrapNames = true)
    }
}

// ---------------------------------------------------------------- Always on top

/** Every team with its score; the acting team is outlined and breathes. */
@Composable
private fun ScoreStrip(teams: List<TeamSpec>, v: View, chips: MutableMap<Int, Offset>) {
    val pulse = breathing()
    val scroll = rememberLazyListState()
    LaunchedEffect(v.actor) {
        if (scroll.layoutInfo.visibleItemsInfo.none { it.index == v.actor }) scroll.scrollToItem(v.actor)
    }
    // Chips share the width when the teams fit; past that they keep a readable width and the strip scrolls.
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = Pad, vertical = 8.dp)) {
        val chipWidth = ((maxWidth - 8.dp * (teams.size - 1)) / teams.size).coerceIn(112.dp, 144.dp)
        LazyRow(
            Modifier.fillMaxWidth(),
            state = scroll,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            itemsIndexed(teams, key = { _, team -> team.id }) { i, t ->
                val turn = i == v.actor && v.phase != Phase.FINISHED
                val (seat, _) = seatColors(t.colorIndex)
                val shape = RoundedCornerShape(20.dp)
                Row(
                    Modifier.width(chipWidth).graphicsLayer {
                        val sc = if (turn) 1f + 0.03f * pulse else 1f
                        scaleX = sc
                        scaleY = sc
                    }.clip(shape).background(if (turn) seat.copy(alpha = 0.25f) else BaziloTheme.colors.surface)
                        .border(if (turn) 3.dp else 1.dp, if (turn) seat else BaziloTheme.colors.outlineSubtle.copy(alpha = 0.4f), shape)
                        .onGloballyPositioned { chips[i] = it.boundsInRoot().center }
                        .padding(horizontal = 6.dp, vertical = 5.dp)
                        .semantics(mergeDescendants = true) {
                            contentDescription = "${t.name}: ${v.scores[i]} points"
                            if (turn) stateDescription = "Acting now"
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SeatAvatar(t.name, t.colorIndex, 28.dp)
                    Column(Modifier.weight(1f)) {
                        Text(t.name, style = BaziloTheme.typography.caption, color = BaziloTheme.colors.text)
                        Text("${v.scores[i]}", style = BaziloTheme.typography.title.copy(fontWeight = FontWeight.ExtraBold), color = BaziloTheme.colors.text)
                    }
                }
            }
        }
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = Pad), horizontalArrangement = Arrangement.Center) {
        Text(
            "Round ${v.round} of ${v.rounds}",
            Modifier.semantics { heading() }.clip(RoundedCornerShape(16.dp)).background(BaziloIllustration.plum)
                .padding(horizontal = 16.dp, vertical = 5.dp),
            style = BaziloTheme.typography.label.copy(fontWeight = FontWeight.ExtraBold),
            color = Color.White,
        )
    }
    Spacer(Modifier.height(6.dp))
}

// ---------------------------------------------------------------- Pick

@Composable
private fun PickCategory(v: View, actor: TeamSpec, choose: (WordCategory?) -> Unit) {
    Panel {
        TeamTag(actor)
        Text("${actor.name}: send an actor", style = BaziloTheme.typography.title, color = OnFelt, textAlign = TextAlign.Center)
        Text("Choose a category", Modifier.semantics { heading() }, style = BaziloTheme.typography.titleLarge, color = OnFelt)
        val categories = if (v.kind == Kind.SPEED) listOf(null) + WordCategory.entries else WordCategory.entries
        categories.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { category ->
                    ChoiceCard(category?.label ?: "Mix", Modifier.weight(1f), onClick = { choose(category) }) {
                        CategoryIcon(category, Modifier.size(40.dp))
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun PickLevel(v: View, actor: TeamSpec, back: () -> Unit, choose: (WordLevel) -> Unit) {
    Panel(reserve = 68.dp) {
        TeamTag(actor)
        Text("${v.category?.label}: choose a level", Modifier.semantics { heading() }, style = BaziloTheme.typography.titleLarge, color = OnFelt)
        WordLevel.entries.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { level ->
                    ChoiceCard(level.label, Modifier.weight(1f), onClick = { choose(level) }) {
                        StarRow(level.ordinal + 1, count = 4, size = 14.dp)
                        Text("${level.points} points · ${level.seconds} s", style = BaziloTheme.typography.caption, color = CardInk, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
    GameButton("Change category", CardInk, Modifier.fillMaxWidth(), height = 60.dp, onClick = back)
}

@Composable
private fun ChoiceCard(label: String, modifier: Modifier, onClick: () -> Unit, decoration: @Composable () -> Unit) {
    Column(
        modifier.heightIn(min = 88.dp).clip(RoundedCornerShape(18.dp)).background(CardPaper)
            .clickable(role = Role.Button, onClick = onClick).padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        decoration()
        Text(label, style = BaziloTheme.typography.title, color = CardInk, textAlign = TextAlign.Center)
    }
}

// ---------------------------------------------------------------- Hand-off gate

@Composable
private fun Gate(v: View, actor: TeamSpec, ready: () -> Unit) {
    val (seat, ink) = seatColors(actor.colorIndex)
    val pulse = breathing()
    Column(
        Modifier.fillMaxWidth().heightIn(min = LocalRoom.current).clip(RoundedCornerShape(28.dp)).background(seat).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
    ) {
        Text(
            "Give the phone to another team",
            style = BaziloTheme.typography.headline.copy(fontWeight = FontWeight.ExtraBold),
            color = ink,
            textAlign = TextAlign.Center,
        )
        Box(Modifier.graphicsLayer { scaleX = 1f + 0.05f * pulse; scaleY = 1f + 0.05f * pulse }) { HandPhone(Modifier.size(190.dp), ink) }
        Row(
            Modifier.semantics(mergeDescendants = true) { heading() },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("${actor.name} is acting", style = BaziloTheme.typography.title, color = ink, textAlign = TextAlign.Center)
        }
        Text(
            if (v.remainingMs < v.totalMs) "${(v.remainingMs + 999) / 1000} s left" else "Holder: show the word privately to the actor. Keep the screen away from the guessing team.",
            style = BaziloTheme.typography.body,
            color = ink.copy(alpha = 0.8f),
        )
        GameButton("Show word", CardInk, Modifier.fillMaxWidth(), height = 72.dp, onClick = ready)
    }
}

/** A hand holding a phone, drawn in code. */
@Composable
private fun HandPhone(modifier: Modifier, ink: Color) = Canvas(modifier.clearAndSetSemantics {}) {
    val w = size.width
    val h = size.height
    drawRoundRect(ink, Offset(w * 0.3f, h * 0.08f), androidx.compose.ui.geometry.Size(w * 0.4f, h * 0.7f), androidx.compose.ui.geometry.CornerRadius(w * 0.07f))
    drawRoundRect(Color.White.copy(alpha = 0.92f), Offset(w * 0.34f, h * 0.14f), androidx.compose.ui.geometry.Size(w * 0.32f, h * 0.54f), androidx.compose.ui.geometry.CornerRadius(w * 0.04f))
    drawCircle(Color(0xFFFFC23D), w * 0.07f, Offset(w * 0.5f, h * 0.41f))
    // Fingers and thumb around the phone.
    val skin = Color(0xFFF1C7A5)
    drawRoundRect(skin, Offset(w * 0.18f, h * 0.55f), androidx.compose.ui.geometry.Size(w * 0.64f, h * 0.38f), androidx.compose.ui.geometry.CornerRadius(w * 0.18f))
    for (i in 0 until 3) drawRoundRect(skin, Offset(w * 0.62f, h * (0.38f + i * 0.09f)), androidx.compose.ui.geometry.Size(w * 0.2f, h * 0.075f), androidx.compose.ui.geometry.CornerRadius(w * 0.04f))
    drawRoundRect(skin, Offset(w * 0.16f, h * 0.42f), androidx.compose.ui.geometry.Size(w * 0.2f, h * 0.08f), androidx.compose.ui.geometry.CornerRadius(w * 0.04f))
}

// ---------------------------------------------------------------- Peek

@Composable
private fun Peek(v: View, actor: TeamSpec, move: (MimeMoment, Pantomime.(Int) -> Pantomime) -> Unit) {
    val card = v.card ?: return
    Panel(reserve = 90.dp) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) { TeamTag(actor) }
        Hint("Holder: let only the actor see the word.")
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { ChallengeFace(card, 250.dp) }
        if (v.kind == Kind.CLASSIC) ChangeWord(v, move)
    }
    GameButton("Start", Go, Modifier.fillMaxWidth(), height = 76.dp) { move(MimeMoment.START) { go(it) } }
}

// ---------------------------------------------------------------- Acting

@Composable
private fun Acting(v: View, move: (MimeMoment, Pantomime.(Int) -> Pantomime) -> Unit) {
    val card = v.card ?: return
    val reduced = reducedMotion()
    val urgent = v.remainingMs <= 10_000
    val pulse = if (reduced || !urgent) 0f else 1f - (v.remainingMs % 1000) / 1000f
    val seconds = (v.remainingMs + 999) / 1000
    Panel(reserve = 100.dp) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
            SandTimer(
                v.remainingMs.toFloat() / v.totalMs.coerceAtLeast(1),
                Modifier.size(140.dp, 220.dp).semantics { contentDescription = "$seconds seconds left" },
                urgent = urgent,
                pulse = pulse,
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "$seconds",
                    Modifier.clearAndSetSemantics {}.graphicsLayer { scaleX = 1f + 0.15f * pulse; scaleY = 1f + 0.15f * pulse },
                    style = BaziloTheme.typography.display.copy(fontSize = 72.sp, lineHeight = 72.sp, fontWeight = FontWeight.Black),
                    color = if (urgent) Color(0xFFFF6B6B) else OnFelt,
                )
                if (v.kind == Kind.SPEED) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Tally(true, v.guessed.size)
                        Tally(false, v.missed)
                    }
                    if (v.fouls > 0) {
                        Text(
                            "Foul −${v.fouls}",
                            style = BaziloTheme.typography.title.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color(0xFFFF8A8A),
                        )
                    }
                } else {
                    Text("seconds", style = BaziloTheme.typography.label, color = OnFeltMuted)
                }
            }
        }
        key(card.id) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                DealtIn { ChallengeFace(card, 270.dp, wide = true) }
            }
        }
        if (v.kind == Kind.CLASSIC) ChangeWord(v, move)
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        FoulBuzzer { move(MimeMoment.FOUL) { foul(it) } }
        if (v.kind == Kind.SPEED) {
            GameButton("Skip", Buzz.copy(alpha = 0.85f), Modifier.weight(1f), height = 84.dp, mark = false, description = "Skip: next word, no points") {
                move(MimeMoment.SKIP) { miss(it) }
            }
        }
        GameButton("Got it!", Go, Modifier.weight(1.4f), height = 84.dp, mark = true) { move(gotIt(v.kind == Kind.SPEED)) { got(it) } }
    }
}

@Composable
private fun ChangeWord(v: View, move: (MimeMoment, Pantomime.(Int) -> Pantomime) -> Unit) {
    Helper(if (v.canChange) "Change word" else "Word changed", "−2 points", Modifier.fillMaxWidth(), enabled = v.canChange) {
        move(MimeMoment.CHANGE) { change(it) }
    }
}

@Composable
private fun Helper(label: String, cost: String, modifier: Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier.heightIn(min = 60.dp).clip(shape).background(CardPaper.copy(alpha = if (enabled) 1f else 0.4f))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = "$label, $cost" }
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
    ) {
        Text(label, style = BaziloTheme.typography.label.copy(fontWeight = FontWeight.Bold), color = CardInk, maxLines = 1, softWrap = false)
        Text(
            cost,
            Modifier.clip(RoundedCornerShape(8.dp)).background(if (cost == "free") Go else Buzz).padding(horizontal = 5.dp, vertical = 1.dp),
            style = BaziloTheme.typography.caption.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** The opposing team's red buzzer. */
@Composable
private fun FoulBuzzer(onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(84.dp).clip(CircleShape).background(Buzz).border(5.dp, Color(0xFF8E1020), CircleShape)
                .clickable(role = Role.Button, onClick = onClick)
                .semantics { contentDescription = "Foul" },
            contentAlignment = Alignment.Center,
        ) {
            Text("FOUL", Modifier.clearAndSetSemantics {}, style = BaziloTheme.typography.title.copy(fontWeight = FontWeight.Black), color = Color.White)
        }
    }
}

@Composable
private fun Tally(right: Boolean, n: Int) = Row(
    Modifier.semantics(mergeDescendants = true) { contentDescription = "${if (right) "Got" else "Skipped"}: $n" },
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
) {
    VerdictBadge(right, Modifier.clearAndSetSemantics {}, 22.dp)
    Text("$n", Modifier.clearAndSetSemantics {}, style = BaziloTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = OnFelt)
}

/** A new Speed card drops in. */
@Composable
private fun DealtIn(content: @Composable () -> Unit) {
    val reduced = reducedMotion()
    val t = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(Unit) { if (!reduced) t.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 300f)) }
    Box(Modifier.graphicsLayer { translationY = (1 - t.value) * -80.dp.toPx(); rotationZ = (1 - t.value) * -10f; alpha = t.value.coerceIn(0f, 1f) }) { content() }
}

// ---------------------------------------------------------------- Turn result

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Result(v: View, teams: List<TeamSpec>, next: () -> Unit) {
    val last = v.last ?: return
    val team = teams[last.team]
    val (title, tone) = when (last.end) {
        End.GOT -> "Got it!" to Go
        End.FOUL -> "Foul!" to Buzz
        End.TIME -> (if (last.guessed.isEmpty()) "Time's up!" else "Time!") to (if (last.guessed.isEmpty()) Buzz else Go)
    }
    val reduced = reducedMotion()
    val pop = remember(v.turn) { Animatable(if (reduced) 1f else 0.3f) }
    LaunchedEffect(v.turn) { if (!reduced) pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 260f)) }
    Panel(reserve = (150 + minOf(teams.size, 3) * 76).dp) {
        Text(
            title,
            Modifier.fillMaxWidth().graphicsLayer { scaleX = pop.value; scaleY = pop.value }.semantics { heading(); liveRegion = LiveRegionMode.Polite },
            style = BaziloTheme.typography.display.copy(fontSize = 56.sp, lineHeight = 60.sp, fontWeight = FontWeight.Black),
            color = if (tone == Go) BaziloIllustration.lime else Color(0xFFFF8A8A),
            textAlign = TextAlign.Center,
        )
        if (v.kind == Kind.CLASSIC) {
            val word = (last.guessed + listOfNotNull(last.open)).single()
            if (last.end != End.GOT) Hint("The word was")
            Box {
                ChallengeFace(wordsById.getValue(word), 250.dp, wide = true)
                VerdictBadge(last.end == End.GOT, Modifier.align(Alignment.TopEnd).offset(12.dp, (-12).dp).clearAndSetSemantics {}, 30.dp)
            }
        } else {
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                last.guessed.forEach { MiniCard(wordsById.getValue(it), true) }
                last.open?.let { MiniCard(wordsById.getValue(it), false) }
            }
        }
        Row(
            Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SeatAvatar(team.name, team.colorIndex, 36.dp)
            Text(team.name, Modifier.weight(1f, fill = false), style = BaziloTheme.typography.title, color = OnFelt)
            PointsPill(last.points, signed = true)
        }
        if (v.kind == Kind.CLASSIC && last.bonus > 0) {
            Text("+${last.base} +${last.bonus} fast!", style = BaziloTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = BaziloIllustration.lime)
        }
        if (last.penalty > 0) {
            val why = when {
                last.end == End.FOUL -> "foul"
                v.kind == Kind.CLASSIC -> "changed word"
                last.penalty == 1 -> "foul"
                else -> "fouls"
            }
            Text("−${last.penalty} $why", style = BaziloTheme.typography.title, color = Color(0xFFFF8A8A))
        }
    }
    RaceTrack(lanes(teams, v.before, v.scores, emptyList()), goal(v.scores), key = v.turn, wrapNames = true)
    val label = if (v.phase == Phase.FINISHED || v.turn == v.turns) {
        "See the podium"
    } else {
        "Next team"
    }
    GameButton(label, CardInk, Modifier.fillMaxWidth(), height = 68.dp, onClick = next)
}

private fun lanes(teams: List<TeamSpec>, from: List<Int>, to: List<Int>, winners: List<Int>) =
    teams.mapIndexed { i, t -> RaceLane(t.name, t.colorIndex, from[i], to[i], leading = i in winners) }

/** The finish flag sits a little beyond the leader, so the race always has room to run. */
private fun goal(scores: List<Int>) = maxOf(15, (scores.max() * 5 + 3) / 4)

/** The whole-screen moments: the Got it burst with stars flying to the team, a red buzzer flash on a foul. */
@Composable
private fun Bursts(v: View, chip: Offset?) {
    val last = v.last
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (v.phase == Phase.RESULT && last != null) {
            when (last.end) {
                End.FOUL -> {
                    FoulFlash(v.turn, Modifier.fillMaxSize())
                    GuessBurst(false, "foul-${v.turn}", Modifier.fillMaxSize())
                }

                else -> GuessBurst(last.guessed.isNotEmpty(), "result-${v.turn}", Modifier.fillMaxSize())
            }
            if (last.guessed.isNotEmpty() && chip != null) {
                Confetti("confetti-${v.turn}", Modifier.fillMaxSize())
                StarFlight("stars-${v.turn}", Offset(constraints.maxWidth / 2f, constraints.maxHeight * 0.3f), chip, Modifier.fillMaxSize())
            }
        }
        if (v.phase == Phase.ACTING && v.kind == Kind.SPEED && v.fouls > 0) FoulFlash("speed-foul-${v.turn}-${v.fouls}", Modifier.fillMaxSize())
        if (v.phase == Phase.ACTING && v.kind == Kind.SPEED) SpeedFlash(v, chip, Offset(constraints.maxWidth / 2f, constraints.maxHeight * 0.6f))
    }
}

/** Speed: each Got it bursts green with stars to the team; each Skip flashes red. */
@Composable
private fun SpeedFlash(v: View, chip: Offset?, from: Offset) {
    val tally = v.guessed.size to v.missed
    var seen by remember(v.turn) { mutableStateOf(tally) }
    var got by remember(v.turn) { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(tally) {
        if (tally != seen) {
            got = tally.first > seen.first
            seen = tally
        }
    }
    val right = got ?: return
    key(seen) {
        GuessBurst(right, "speed-${v.turn}-$seen", Modifier.fillMaxSize())
        if (right && chip != null) StarFlight("speed-stars-${v.turn}-$seen", from, chip, Modifier.fillMaxSize(), count = 5)
    }
}

/** Two hard red flashes and a big ✗: the buzzer. Reduced motion: one still tint. */
@Composable
private fun FoulFlash(key: Any, modifier: Modifier) {
    val reduced = reducedMotion()
    val t = remember(key) { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(key) { if (!reduced) t.animateTo(1f, tween(1500, easing = LinearEasing)) }
    Canvas(modifier.clearAndSetSemantics {}) {
        val p = t.value
        if (p >= 1f) return@Canvas
        // Three hard pulses that fade: a buzzer, not a blink.
        val flash = kotlin.math.abs(kotlin.math.sin(p * 3 * kotlin.math.PI).toFloat()) * (1 - p * 0.6f)
        drawRect(Buzz.copy(alpha = 0.6f * flash))
    }
}

// ---------------------------------------------------------------- Pieces

/** The play area's height under the score strip, so the table can fill it instead of floating in it. */
private val LocalRoom = compositionLocalOf { 0.dp }

/** The felt table; it grows to the room left after [reserve] (the buttons under it) and centres its content. */
@Composable
private fun Panel(reserve: Dp = 0.dp, content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxWidth().heightIn(min = (LocalRoom.current - reserve).coerceAtLeast(0.dp)).felt().padding(Pad),
    verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
    horizontalAlignment = Alignment.CenterHorizontally,
    content = content,
)

@Composable
private fun Hint(text: String) = Text(text, style = BaziloTheme.typography.label, color = OnFeltMuted, textAlign = TextAlign.Center)

@Composable
private fun TeamTag(team: TeamSpec) {
    val (seat, ink) = seatColors(team.colorIndex)
    Row(
        Modifier.clip(RoundedCornerShape(20.dp)).background(seat).padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(team.name, style = BaziloTheme.typography.title.copy(fontWeight = FontWeight.ExtraBold), color = ink)
    }
}

/** A big tappable game button; [mark] adds a ✓ (true) or ✗ (false) picture. */
@Composable
private fun GameButton(
    label: String,
    color: Color,
    modifier: Modifier,
    height: Dp = 64.dp,
    mark: Boolean? = null,
    description: String? = null,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier.heightIn(min = height).clip(shape).background(color)
            .border(3.dp, Color.Black.copy(alpha = 0.15f), shape)
            .clickable(role = Role.Button, onClick = onClick)
            .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        mark?.let { VerdictBadge(it, Modifier.clearAndSetSemantics {}, 30.dp) }
        Text(label, style = BaziloTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = Color.White, maxLines = 1)
    }
}

@Composable
private fun PointsPill(points: Int, signed: Boolean = false) {
    val text = if (signed && points > 0) "+$points" else "$points"
    Text(
        text,
        Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFFFFC23D)).padding(horizontal = 10.dp, vertical = 2.dp)
            .semantics { contentDescription = "$points points" },
        style = BaziloTheme.typography.title.copy(fontWeight = FontWeight.Black),
        color = CardInk,
    )
}

/** A challenge card: category picture, stars, the challenge, and its points and time. */
@Composable
private fun ChallengeFace(card: WordPrompt, width: Dp, wide: Boolean = false) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        Modifier.width(width).heightIn(min = if (wide) 122.dp else 175.dp)
            .clip(shape).background(CardPaper).border(3.dp, seatColors(card.category.ordinal).first, shape).padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            CategoryIcon(card.category, Modifier.size(32.dp))
            Text(card.level.label, style = BaziloTheme.typography.label, color = CardInk)
        }
        Text(
            card.text,
            style = BaziloTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = CardInk,
            textAlign = TextAlign.Center,
        )
        Text("+${card.level.points} base", style = BaziloTheme.typography.label, color = CardInk)
    }
}

/** A small card in the turn result with its ✓ or ✗. */
@Composable
private fun MiniCard(card: WordPrompt, right: Boolean) {
    Box(Modifier.semantics(mergeDescendants = true) { contentDescription = "${if (right) "Guessed" else "Not guessed"}: ${card.spoken()}" }) {
        Column(
            Modifier.width(130.dp).clip(RoundedCornerShape(14.dp)).background(CardPaper).padding(8.dp).clearAndSetSemantics {},
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CategoryIcon(card.category, Modifier.size(24.dp))
                Text(card.level.label, style = BaziloTheme.typography.label, color = CardInk)
            }
            Text(card.text, style = BaziloTheme.typography.label.copy(fontWeight = FontWeight.Bold), color = CardInk, textAlign = TextAlign.Center)
        }
        VerdictBadge(right, Modifier.align(Alignment.TopEnd).padding(2.dp).clearAndSetSemantics {}, 24.dp)
    }
}

private fun WordPrompt.spoken() = "$text, ${category.label}, ${level.label}, ${level.points} points"

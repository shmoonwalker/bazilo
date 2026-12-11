package app.bazilo.games.timebomb

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.bazilo.core.GameSession
import app.bazilo.ui.game.GameEffects
import app.bazilo.ui.game.GameUi
import app.bazilo.ui.table.AroundTheTable
import app.bazilo.ui.table.BoomBurst
import app.bazilo.ui.table.CardInk
import app.bazilo.ui.table.CardPaper
import app.bazilo.ui.table.Flash
import app.bazilo.ui.table.OnFelt
import app.bazilo.ui.table.OnFeltMuted
import app.bazilo.ui.table.Podium
import app.bazilo.ui.table.PodiumEntry
import app.bazilo.ui.table.SootyAvatar
import app.bazilo.ui.table.breathing
import app.bazilo.ui.table.felt
import app.bazilo.ui.table.reducedMotion
import app.bazilo.ui.table.seatColors
import app.bazilo.ui.table.seatDirection
import app.bazilo.ui.table.shake
import app.bazilo.ui.theme.BaziloTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.sin

/** Gap between ticks: slow at the start, frantic later. Driven by elapsed time only (View.heat). */
internal fun tickGapMs(heat: Float) = (900 - 700 * heat.coerceIn(0f, 1f)).toLong()

private val Pad = 16.dp

/** Fixed so white text reads in both themes. */
private val NextBlue = Color(0xFF2F6FD6)

/** Every phase of docs/games/time-bomb/state-machine.md. The only place the engine's moves are called. */
object TimeBombUi : GameUi {
    override val gameId = TimeBombGame.metadata.id

    @Composable
    override fun Cover(modifier: Modifier) {
        Box(modifier.background(Color(0xFFFFC94D)), contentAlignment = Alignment.Center) {
            Bomb(Modifier.fillMaxSize(0.8f), lit = true, heat = 0.6f, flicker = 2, look = Offset(-0.6f, 0.2f))
        }
    }

    @Composable
    override fun Play(session: GameSession, onChange: (GameSession) -> Unit, effects: GameEffects) {
        val s = session as TimeBombSession
        val g = s.game
        val v = g.view()
        val current by rememberUpdatedState(s)

        /** Applies one move to the latest state; a BOOM it causes gets the alert and a buzz. */
        fun move(block: TimeBomb.() -> TimeBomb) {
            val before = current.game
            val next = before.block()
            if (before.view().phase == Phase.LIVE && next.view().phase != Phase.LIVE) {
                effects.play(BombMoment.BOOM)
                effects.vibrate()
            }
            onChange(TimeBombSession(next))
        }

        // Sample the host clock while live so the BOOM comes without a tap. Never show remaining time.
        LaunchedEffect(v.phase, v.turn.round) {
            if (v.phase != Phase.LIVE) return@LaunchedEffect
            while (isActive) {
                delay(100)
                val latest = current.game
                if (latest.view().phase != Phase.LIVE) break
                val next = latest.tick(latest.view().turn.round, effects.nowMs())
                if (next !== latest) move { tick(latest.view().turn.round, effects.nowMs()) }
            }
        }

        val seats = g.seats
        val teams = g.settings.teams
        val colorOf: (Player) -> Int = { p -> teams.firstOrNull { p.id in it.members }?.colorIndex ?: p.colorIndex }
        val holderSeat = seats.indexOfFirst { it.id == v.holder.id }
        val nextHolder = seats[(holderSeat + 1) % seats.size]

        when (v.phase) {
            Phase.READY, Phase.PAUSED -> Screen {
                val ready = v.phase == Phase.READY
                PromptCard(null, v.turn.round, g.settings.rounds) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SootyAvatar(v.holder.name, colorOf(v.holder), 40.dp, 0)
                        Text(
                            if (ready) "${v.holder.name} starts" else "Paused",
                            style = BaziloTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = CardInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Table(seats, holderSeat, colorOf, v.playerMarks, Modifier.weight(1f)) { BombOnTable(holderSeat, seats.size, lit = false) }
                BigButton(
                    if (ready) "LIGHT IT!" else "Continue",
                    if (ready) "Start round for ${v.holder.name}" else "Continue round for ${v.holder.name}",
                    Hot,
                    onClick = {
                        if (ready) effects.play(BombMoment.LIGHT)
                        effects.vibrate()
                        move { if (ready) arm(v.turn.round, effects.nowMs()) else resume(v.turn.round, effects.nowMs()) }
                    },
                ) { MiniBomb(56.dp, lit = true) }
                if (ready) {
                    Text(
                        "Hand it over. Never throw it.",
                        Modifier.fillMaxWidth(),
                        style = BaziloTheme.typography.caption,
                        color = BaziloTheme.colors.textMuted,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Phase.LIVE -> Screen {
                var beat by remember(v.turn.round) { mutableIntStateOf(0) }
                val heat by rememberUpdatedState(v.heat)
                // The beat is only a picture. The fuse is secret, so this loop must not play a tick.
                LaunchedEffect(v.turn.round) {
                    while (isActive) {
                        delay(tickGapMs(heat))
                        effects.play(BombMoment.BEAT)
                        beat++
                    }
                }
                PromptCard(v.prompt, v.turn.round, g.settings.rounds)
                Table(seats, holderSeat, colorOf, v.playerMarks, Modifier.weight(1f)) {
                    BombOnTable(holderSeat, seats.size, lit = true, heat = v.heat, beat = beat)
                }
                BigButton(
                    "PASS",
                    "Pass the bomb to ${nextHolder.name}",
                    Hot,
                    height = 120.dp,
                    onClick = {
                        // A second tap before recomposition must not pass twice (the engine would refuse it).
                        val latest = current.game.view()
                        if (latest.phase == Phase.LIVE && latest.turn == v.turn) {
                            effects.vibrate()
                            effects.play(BombMoment.PASS)
                            move { pass(v.turn, effects.nowMs()) }
                        }
                    },
                ) {
                    PassArrow()
                    SootyAvatar(nextHolder.name, colorOf(nextHolder), 52.dp, 0)
                }
            }

            Phase.RECAP, Phase.FINISHED -> Boom(v, g, seats, holderSeat, colorOf) { move { next(v.turn.round) } }
        }
    }

    /** The podium: fewest marks in the middle and highest; everyone else below. */
    @Composable
    override fun Results(session: GameSession) {
        val g = (session as TimeBombSession).game
        val v = g.view()
        val teams = g.settings.teams
        val entries = v.standings.sortedBy { it.marks }.map { st ->
            val team = teams.firstOrNull { it.id == st.id }
            val player = g.seats.firstOrNull { it.id == st.id }
            val members = team?.members?.mapNotNull { id -> g.seats.firstOrNull { it.id == id }?.name }?.joinToString(", ")
            Triple(st, PodiumEntry(st.label, team?.colorIndex ?: player?.colorIndex ?: 0, members) { Marks(st.marks, CardInk) }, members)
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Podium(entries.map { it.second })
            entries.drop(3).forEach { (st, entry, _) ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(BaziloTheme.colors.surface).padding(12.dp)
                        .semantics(mergeDescendants = true) {},
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SootyAvatar(st.label, entry.colorIndex, 40.dp, st.marks)
                    Text(st.label, Modifier.weight(1f), style = BaziloTheme.typography.title, color = BaziloTheme.colors.text)
                    Marks(st.marks, BaziloTheme.colors.text)
                }
            }
        }
    }
}

@Composable
private fun Screen(content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxSize().padding(start = Pad, end = Pad, bottom = Pad, top = 4.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    content = content,
)

/** The paper prompt card: the picture tile and the prompt in big letters. It pops in each round. */
@Composable
private fun PromptCard(prompt: Prompt?, round: Int, rounds: Int, covered: @Composable () -> Unit = {}) {
    val reduced = reducedMotion()
    val pop = remember(round, prompt == null) { Animatable(if (reduced || prompt == null) 1f else 0.3f) }
    LaunchedEffect(round, prompt == null) { if (pop.value < 1f) pop.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 300f)) }
    PaperCard(
        round,
        rounds,
        Modifier.graphicsLayer {
            scaleX = pop.value
            scaleY = pop.value
            rotationZ = if (prompt == null) 0f else -1.5f
        }.semantics(mergeDescendants = true) {
            heading()
            if (prompt != null) {
                contentDescription = "Round $round of $rounds. ${prompt.text}"
                liveRegion = LiveRegionMode.Polite
            }
        },
    ) {
        PromptTile(prompt, 80.dp)
        if (prompt == null) {
            covered()
        } else {
            Text(
                prompt.text,
                Modifier.weight(1f),
                style = TextStyle(fontSize = 28.sp, lineHeight = 31.sp, fontWeight = FontWeight.Black),
                color = CardInk,
            )
        }
    }
}

/** A paper card over the table, with the round in its corner. */
@Composable
private fun PaperCard(round: Int, rounds: Int, modifier: Modifier = Modifier, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Box(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().shadow(6.dp, RoundedCornerShape(22.dp)).clip(RoundedCornerShape(22.dp)).background(CardPaper)
                .heightIn(min = 104.dp).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            content = content,
        )
        RoundPill(round, rounds, Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 12.dp))
    }
}

/** "2/5": which round, small in the card's corner. */
@Composable
private fun RoundPill(round: Int, rounds: Int, modifier: Modifier) = Text(
    "$round/$rounds",
    modifier.semantics { contentDescription = "Round $round of $rounds" },
    style = BaziloTheme.typography.caption.copy(fontWeight = FontWeight.Bold),
    color = CardInk.copy(alpha = 0.55f),
)

/**
 * The felt with everyone around its edge in relay order and [center] in the middle. The holder is bigger, ringed
 * in their colour and breathing. Faces carry their soot from earlier BOOMs.
 */
@Composable
private fun Table(
    seats: List<Player>,
    holder: Int?,
    colorOf: (Player) -> Int,
    marks: Map<String, Int>,
    modifier: Modifier,
    showMarks: Boolean = false,
    center: @Composable () -> Unit,
) {
    val pulse = breathing()
    val small = seats.size > 6
    AroundTheTable(
        seats.size,
        modifier.fillMaxWidth().felt().padding(10.dp),
        center = { center() },
    ) { i ->
        val p = seats[i]
        val turn = i == holder
        val size = (if (small) 38.dp else 46.dp) * (if (turn) 1.2f else 1f)
        Column(
            Modifier.widthIn(max = 84.dp).semantics(mergeDescendants = true) {
                contentDescription = p.name + (marks[p.id]?.let { if (it == 1) ", 1 mark" else ", $it marks" } ?: "") + if (turn) ", has the bomb" else ""
            },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val ring = seatColors(colorOf(p)).first
            Box(
                Modifier.graphicsLayer {
                    val sc = if (turn) 1f + 0.06f * pulse else 1f
                    scaleX = sc
                    scaleY = sc
                }.then(if (turn) Modifier.border(3.dp, ring, RoundedCornerShape(18.dp)).padding(4.dp) else Modifier.padding(4.dp)),
            ) { SootyAvatar(p.name, colorOf(p), size, marks[p.id] ?: 0) }
            Text(
                p.name,
                style = (if (turn) BaziloTheme.typography.label.copy(fontWeight = FontWeight.ExtraBold) else BaziloTheme.typography.caption),
                color = if (turn) OnFelt else OnFeltMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (showMarks && (marks[p.id] ?: 0) > 0) Marks(marks.getValue(p.id), OnFelt, 18.dp)
        }
    }
}

/**
 * The bomb in the middle of the table, slid toward the holder and looking at them. Lit, it ticks on each [beat]
 * (a squash), wobbles and trembles harder as [heat] rises. Reduced motion: it only slides, without any spring.
 */
@Composable
private fun BombOnTable(holder: Int, count: Int, lit: Boolean, heat: Float = 0f, beat: Int = 0) {
    val reduced = reducedMotion()
    val dir = seatDirection(holder, count)
    val motion = if (reduced) tween<Float>(0) else spring(dampingRatio = 0.55f, stiffness = 260f)
    val dx by animateFloatAsState(dir.x, motion, label = "bombX")
    val dy by animateFloatAsState(dir.y, motion, label = "bombY")
    val wobble = if (reduced || !lit) {
        0f
    } else {
        rememberInfiniteTransition(label = "wobble").animateFloat(0f, 1f, infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Restart), label = "w").value
    }
    val flicker = if (reduced || !lit) 0 else (wobble * 6).toInt()
    val bump = remember { Animatable(1f) }
    LaunchedEffect(beat) {
        if (!reduced && lit && beat > 0) {
            bump.snapTo(1.08f + 0.05f * heat.coerceIn(0f, 1f))
            bump.animateTo(1f, tween(160))
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val side = minOf(maxWidth * 1.25f, maxHeight)
        val h = heat.coerceIn(0f, 1f)
        if (lit) HeatGlow(h, Modifier.size(side * 1.2f))
        Bomb(
            Modifier.size(side).graphicsLayer {
                translationX = dx * maxWidth.toPx() * 0.3f + sin(wobble * 2 * PI.toFloat() * 3) * h * 6.dp.toPx()
                translationY = dy * maxHeight.toPx() * 0.22f
                rotationZ = sin(wobble * 2 * PI.toFloat()) * (2f + 9f * h)
                scaleX = bump.value
                scaleY = bump.value
            },
            lit = lit,
            heat = heat,
            flicker = flicker,
            look = Offset(dx, dy),
        )
    }
}

/** BOOM: the burst over the table, the holder's face goes sooty, then the standings around the table. */
@Composable
private fun Boom(v: View, g: TimeBomb, seats: List<Player>, holderSeat: Int, colorOf: (Player) -> Int, onNext: () -> Unit) {
    val last = v.turn.round == g.settings.rounds
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().shake(v.turn.round).padding(start = Pad, end = Pad, bottom = Pad, top = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PaperCard(v.turn.round, g.settings.rounds) {
                Row(
                    Modifier.semantics(mergeDescendants = true) {
                        liveRegion = LiveRegionMode.Assertive
                        contentDescription = "BOOM! ${v.holder.name} gets a mark"
                    },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    SootyAvatar(v.holder.name, colorOf(v.holder), 80.dp, v.playerMarks[v.holder.id] ?: 1)
                    Text(
                        "${v.holder.name} +1",
                        style = TextStyle(fontSize = 34.sp, fontWeight = FontWeight.Black),
                        color = CardInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    MiniBomb(40.dp)
                }
            }
            Table(seats, holderSeat, colorOf, v.playerMarks, Modifier.weight(1f), showMarks = true) {
                BoomBurst(v.turn.round, Modifier.fillMaxSize())
            }
            if (g.settings.teams.isNotEmpty()) TeamTotals(v, g.settings.teams)
            BigButton(if (last) "Results" else "Next round", if (last) "See results" else "Next round", NextBlue, height = 72.dp, onClick = onNext) {}
        }
        Flash(v.turn.round, Modifier.fillMaxSize())
    }
}

/** Team mode: each team's colour, name and marks. */
@Composable
private fun TeamTotals(v: View, teams: List<Team>) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        teams.forEach { t ->
            val (bg, fg) = seatColors(t.colorIndex)
            val marks = v.standings.first { it.id == t.id }.marks
            Row(
                Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(bg).padding(horizontal = 10.dp, vertical = 8.dp)
                    .semantics(mergeDescendants = true) { contentDescription = "${t.name}: $marks ${if (marks == 1) "mark" else "marks"}" },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(t.name, Modifier.weight(1f), style = BaziloTheme.typography.label, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Marks(marks, fg, 18.dp)
            }
        }
    }
}

/** A little bomb and the count: "how many times it went off on you". */
@Composable
internal fun Marks(marks: Int, ink: Color, size: Dp = 22.dp) {
    Row(
        Modifier.semantics(mergeDescendants = true) { contentDescription = if (marks == 1) "1 mark" else "$marks marks" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        MiniBomb(size)
        Text("×$marks", style = BaziloTheme.typography.label.copy(fontWeight = FontWeight.ExtraBold), color = ink)
    }
}

/** A giant, round-cornered action with a picture. [description] is what a screen reader says. */
@Composable
private fun BigButton(text: String, description: String, color: Color, onClick: () -> Unit, height: Dp = 96.dp, picture: @Composable () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.95f else 1f, tween(BaziloTheme.motion.pressDuration), label = "press")
    val shape = RoundedCornerShape(30.dp)
    Row(
        Modifier.fillMaxWidth().height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(8.dp, shape).clip(shape).background(color)
            .border(4.dp, Color.White.copy(alpha = 0.35f), shape)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
    ) {
        Text(text, style = TextStyle(fontSize = if (height > 100.dp) 48.sp else 30.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp), color = Color.White)
        picture()
    }
}

/** A fat white arrow: "to the next one". */
@Composable
private fun PassArrow() = androidx.compose.foundation.Canvas(Modifier.size(width = 44.dp, height = 36.dp)) {
    val w = size.width
    val hgt = size.height
    val path = androidx.compose.ui.graphics.Path().apply {
        moveTo(0f, hgt * 0.32f)
        lineTo(w * 0.55f, hgt * 0.32f)
        lineTo(w * 0.55f, 0f)
        lineTo(w, hgt * 0.5f)
        lineTo(w * 0.55f, hgt)
        lineTo(w * 0.55f, hgt * 0.68f)
        lineTo(0f, hgt * 0.68f)
        close()
    }
    drawPath(path, Color.White)
}

/** A hot glow under the bomb that swells and reddens as the round goes on (elapsed time, never remaining). */
@Composable
private fun HeatGlow(heat: Float, modifier: Modifier) = androidx.compose.foundation.Canvas(modifier) {
    val glow = androidx.compose.ui.graphics.lerp(Color(0xFFFFD23F), Hot, heat)
    drawCircle(
        androidx.compose.ui.graphics.Brush.radialGradient(
            listOf(glow.copy(alpha = 0.25f + 0.45f * heat), Color.Transparent),
            center,
            size.minDimension * (0.3f + 0.2f * heat),
        ),
        size.minDimension * (0.3f + 0.2f * heat),
    )
}

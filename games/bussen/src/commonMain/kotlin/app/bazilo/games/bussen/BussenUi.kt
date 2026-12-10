package app.bazilo.games.bussen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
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
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp
import app.bazilo.core.GameSession
import app.bazilo.games.bussen.cards.CARD_RATIO
import app.bazilo.games.bussen.cards.CardBack
import app.bazilo.games.bussen.cards.CardFace
import app.bazilo.games.bussen.cards.CardInk
import app.bazilo.games.bussen.cards.CardPaper
import app.bazilo.games.bussen.cards.Confetti
import app.bazilo.games.bussen.cards.GuessBurst
import app.bazilo.games.bussen.cards.OnFelt
import app.bazilo.games.bussen.cards.OnFeltMuted
import app.bazilo.games.bussen.cards.PlayingCard
import app.bazilo.games.bussen.cards.VerdictBadge
import app.bazilo.games.bussen.cards.felt
import app.bazilo.games.bussen.cards.reducedMotion
import app.bazilo.games.bussen.cards.spoken
import app.bazilo.games.bussen.cards.verdict
import app.bazilo.ui.component.BaziloPlayerAvatar
import app.bazilo.ui.component.BaziloPrimaryButton
import app.bazilo.ui.game.GameEffects
import app.bazilo.ui.game.GameUi
import app.bazilo.ui.theme.BaziloIllustration
import app.bazilo.ui.theme.BaziloTheme
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/** How long a deal guess stays on the guesser's hand before the next seat (full motion only). */
private const val PRESENT_MS = 1100L
private val Pad = 16.dp

/**
 * The open card table of docs/games/bussen/game-design.md: the only place the engine's moves are called.
 * Everything is public, so there are no gates; the deck, pyramid and bus are face-down in the view itself.
 */
object BussenUi : GameUi {
    override val gameId = BussenGame.metadata.id

    @Composable
    override fun Cover(modifier: Modifier) {
        BoxWithConstraints(modifier.background(BaziloIllustration.plum), contentAlignment = Alignment.Center) {
            val w = minOf(maxWidth * 0.26f, maxHeight * 0.5f / CARD_RATIO)
            Box(Modifier.offset(x = -w * 0.7f, y = w * 0.08f).rotate(-14f)) { CardBack(w) }
            Box(Modifier.offset(x = w * 0.7f, y = w * 0.08f).rotate(14f)) { CardFace(Card(Suit.SPADES, 13), w) }
            Box(Modifier.offset(y = -w * 0.1f)) { CardFace(Card(Suit.HEARTS, 14), w) }
        }
    }

    @Composable
    override fun Play(session: GameSession, onChange: (GameSession) -> Unit, effects: GameEffects) {
        val s = session as BussenSession
        val v = s.game.view()
        fun act(move: Move, target: String?) {
            val next = s.game.act(v.revision, move, target)
            val guess = next.view().lastGuess?.takeIf { it.at == v.revision }
            when {
                guess == null -> effects.sound(GameEffects.Cue.TAP)

                guess.correct -> {
                    effects.sound(GameEffects.Cue.SUCCESS)
                    effects.vibrate()
                }

                else -> {
                    effects.sound(GameEffects.Cue.ALERT)
                    effects.vibrate()
                }
            }
            onChange(BussenSession(next))
        }
        Table(v, s.game.roster, s.game.rules, ::act)
    }

    /** Who rode the bus and how many tries; no scores, no winner. */
    @Composable
    override fun Results(session: GameSession) {
        val s = session as BussenSession
        val v = s.game.view()
        val roster = s.game.roster.associateBy { it.id }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("The bus", Modifier.semantics { heading() }, style = BaziloTheme.typography.title, color = BaziloTheme.colors.text)
            if (v.rides.isEmpty()) {
                Text("Nobody rode the bus: every hand was empty.", style = BaziloTheme.typography.body, color = BaziloTheme.colors.text)
            } else {
                Podium(v.rides, roster)
            }
            v.rides.drop(3).forEach { ride ->
                val p = roster.getValue(ride.player)
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(BaziloTheme.colors.surface).padding(12.dp)
                        .semantics(mergeDescendants = true) {},
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Avatar(p, 40.dp)
                    Text(p.name, Modifier.weight(1f), style = BaziloTheme.typography.title, color = BaziloTheme.colors.text)
                    TriesPill(ride.tries, total = true)
                }
            }
        }
    }
}

@Composable
private fun Table(v: View, roster: List<Player>, rules: Rules, act: (Move, String?) -> Unit) {
    val reduced = reducedMotion()
    val guess = v.lastGuess
    var presenting by remember(guess?.at) { mutableStateOf(guess != null && v.stage != Stage.BUS && !reduced) }
    LaunchedEffect(guess?.at) {
        if (presenting) {
            delay(PRESENT_MS)
            presenting = false
        }
    }
    val positions = remember { mutableStateMapOf<String, Rect>() }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val width = maxWidth
        val height = maxHeight
        val dealView = v.stage == Stage.DEAL || (presenting && v.stage == Stage.PYRAMID && v.lastFlip == null)
        Column(
            Modifier.fillMaxSize().padding(start = Pad, end = Pad, bottom = Pad),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StageSteps(if (dealView) Stage.DEAL else v.stage, if (dealView && v.stage == Stage.DEAL) v.question else 4)
            when {
                dealView -> DealStage(v, roster, if (presenting) guess else null, width)
                v.stage == Stage.PYRAMID -> PyramidStage(v, roster, rules, width, height, positions)
                v.stage == Stage.BUS -> BusStage(v, roster, rules, width)
                else -> Unit
            }
            Hands(v, roster, highlight = if (presenting) guess?.player else v.turn, positions, Modifier.weight(1f))
            Actions(v, roster, presenting, act)
        }
        if (v.stage == Stage.PYRAMID) FlyingMatches(v, positions)
        if (v.arrived) Confetti(v.lastGuess!!.at, Modifier.fillMaxSize())
        guess?.takeIf { it.at == v.revision - 1 }?.let { GuessBurst(it.correct, it.at, Modifier.fillMaxSize()) }
    }
}

/** Deal · Pyramid · Bus, the current one filled. */
@Composable
private fun StageSteps(stage: Stage, round: Int) {
    val colors = BaziloTheme.colors
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(Stage.DEAL to "Deal", Stage.PYRAMID to "Pyramid", Stage.BUS to "Bus").forEach { (s, name) ->
            val current = s == stage
            val done = s.ordinal < stage.ordinal
            val label = if (s == Stage.DEAL && current) "$name $round/4" else name
            Box(
                Modifier.weight(1f).height(32.dp).clip(RoundedCornerShape(16.dp))
                    .background(
                        if (current) {
                            colors.primary
                        } else if (done) {
                            colors.primaryContainer
                        } else {
                            colors.surfaceVariant
                        },
                    )
                    .semantics {
                        selected = current
                        if (s == Stage.DEAL && current) contentDescription = "Deal, round $round of 4"
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = BaziloTheme.typography.label,
                    color = if (current) {
                        colors.onPrimary
                    } else if (done) {
                        colors.onPrimaryContainer
                    } else {
                        colors.textMuted
                    },
                )
            }
        }
    }
}

@Composable
private fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) = Column(
    modifier.fillMaxWidth().felt().padding(Pad),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    content = content,
)

/**
 * The riders on a podium, fewest tries in the middle, with confetti. Tries are shown on every block; there is no
 * winner text. Riders after the third are listed below it.
 */
@Composable
private fun Podium(rides: List<Ride>, roster: Map<String, Player>) {
    val top = rides.sortedBy { it.tries }.take(3)
    val order = listOfNotNull(top.getOrNull(1), top.getOrNull(0), top.getOrNull(2))
    val heights = mapOf(top[0] to 112.dp) + (top.getOrNull(1)?.let { mapOf(it to 84.dp) } ?: emptyMap()) + (top.getOrNull(2)?.let { mapOf(it to 64.dp) } ?: emptyMap())
    Box(Modifier.fillMaxWidth().felt().padding(Pad)) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.Bottom) {
            order.forEach { ride ->
                val p = roster.getValue(ride.player)
                Column(
                    Modifier.weight(1f).semantics(mergeDescendants = true) {},
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Avatar(p, 52.dp)
                    Text(p.name, style = BaziloTheme.typography.title, color = OnFelt, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Box(
                        Modifier.fillMaxWidth().height(heights.getValue(ride)).clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                            .background(playerColor(p).first),
                        contentAlignment = Alignment.TopCenter,
                    ) { Box(Modifier.padding(top = 10.dp)) { TriesPill(ride.tries, total = true) } }
                }
            }
        }
        Confetti("podium", Modifier.matchParentSize())
    }
}

// ---------------------------------------------------------------- Deal

/** The seat whose turn it is, big; while [presenting] a guess, the guesser with the card landing. */
@Composable
private fun DealStage(v: View, roster: List<Player>, presenting: Guess?, width: Dp) {
    val focus = presenting?.player ?: v.turn!!
    val reduced = reducedMotion()
    AnimatedContent(
        targetState = focus,
        transitionSpec = {
            val ms = if (reduced) 0 else 260
            (slideInHorizontally(tween(ms)) { it / 3 } + fadeIn(tween(ms))) togetherWith fadeOut(tween(if (reduced) 0 else 120))
        },
        label = "seat",
    ) { id ->
        val seat = roster.indexOfFirst { it.id == id }
        val hand = v.hands[seat]
        val guess = presenting?.takeIf { it.player == id }
        val asking = if (guess == null && v.stage == Stage.DEAL) v.question else 0
        val cardW = minOf(76.dp, (width - Pad * 4 - 30.dp) / 4)
        Panel {
            RoundTitle(guess?.question ?: v.question)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Avatar(roster[seat], 44.dp)
                Text(
                    roster[seat].name,
                    Modifier.weight(1f).semantics { heading() },
                    style = BaziloTheme.typography.titleLarge,
                    color = OnFelt,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Deck(v.decks, v.deckLeft)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                for (i in 0 until 4) {
                    val card = hand.getOrNull(i)
                    val isNew = guess != null && i == guess.question - 1
                    when {
                        card == null -> EmptySlot(i + 1, active = i + 1 == asking, cardW)

                        isNew -> key(guess!!.at) {
                            Box {
                                PlayingCard(
                                    card,
                                    cardW,
                                    Modifier.verdict(guess.correct, guess.at, cardW * 0.14f, delayMs = 640),
                                    dealFrom = DpOffset((cardW + 10.dp) * (3 - i) + 8.dp, -cardW * 0.9f),
                                )
                                VerdictBadge(guess.correct, Modifier.align(Alignment.TopEnd).offset(8.dp, (-8).dp), 26.dp)
                            }
                        }

                        else -> PlayingCard(card, cardW, if (i < asking - 1) Modifier.ring(cardW) else Modifier)
                    }
                }
            }
        }
    }
}

/** The round's icon and a big title that pops in when the round changes. */
@Composable
private fun RoundTitle(question: Int) {
    val reduced = reducedMotion()
    val pop = remember(question) { Animatable(if (reduced) 1f else 0.6f) }
    LaunchedEffect(question) { if (!reduced) pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 320f)) }
    val title = when (question) {
        1 -> "Red or black?"
        2 -> "Higher or lower?"
        3 -> "Inside or outside?"
        else -> "Rainbow!"
    }
    Row(
        Modifier.fillMaxWidth().graphicsLayer {
            scaleX = pop.value
            scaleY = pop.value
        }.semantics(mergeDescendants = true) { heading() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
    ) {
        Box(Modifier.clip(RoundedCornerShape(14.dp)).background(CardPaper).padding(horizontal = 8.dp, vertical = 6.dp)) {
            QuestionPicture(question, Modifier.size(width = 52.dp, height = 30.dp))
        }
        Text(title, style = BaziloTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = OnFelt)
    }
}

/** Reference cards for the current question get a ring. */
@Composable
private fun Modifier.ring(cardW: Dp): Modifier {
    val color = BaziloIllustration.lime
    return drawBehind {
        val g = 4.dp.toPx()
        drawRoundRect(
            color,
            topLeft = Offset(-g, -g),
            size = androidx.compose.ui.geometry.Size(size.width + 2 * g, size.height + 2 * g),
            cornerRadius = CornerRadius(cardW.toPx() * 0.14f + g),
            style = Stroke(3.dp.toPx()),
        )
    }
}

/** A place for a card still to come, showing its question; the one being asked is a blank paper card. */
@Composable
private fun EmptySlot(question: Int, active: Boolean, cardW: Dp) {
    val colors = BaziloTheme.colors
    val corner = cardW * 0.14f
    Box(
        Modifier.size(cardW, cardW * CARD_RATIO)
            .drawBehind {
                val r = CornerRadius(corner.toPx())
                if (active) {
                    drawRoundRect(CardPaper, cornerRadius = r)
                    drawRoundRect(BaziloIllustration.lime, cornerRadius = r, style = Stroke(3.dp.toPx()))
                } else {
                    drawRoundRect(
                        OnFeltMuted,
                        cornerRadius = r,
                        style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))),
                    )
                }
            }
            .clearAndSetSemantics { contentDescription = if (active) "Card $question: being asked" else "Card $question: still to come" },
        contentAlignment = Alignment.Center,
    ) {
        QuestionPicture(question, Modifier.size(cardW * 0.62f, cardW * 0.44f), tint = if (active) null else OnFeltMuted)
    }
}

@Composable
private fun Deck(decks: Int, left: Int) {
    val w = 30.dp
    Box(Modifier.clearAndSetSemantics { contentDescription = "Deck: $left cards left" + if (decks > 1) ", $decks decks" else "" }) {
        Box(Modifier.padding(start = 6.dp, top = 0.dp)) { CardBack(w) }
        Box(Modifier.padding(start = 3.dp, top = 3.dp)) { CardBack(w) }
        Box(Modifier.padding(top = 6.dp)) { CardBack(w) }
        if (decks > 1) {
            Text(
                "×$decks",
                Modifier.align(Alignment.BottomEnd).offset(6.dp, 4.dp).clip(RoundedCornerShape(8.dp))
                    .background(BaziloTheme.colors.accent).padding(horizontal = 5.dp),
                style = BaziloTheme.typography.caption,
                color = BaziloTheme.colors.onAccent,
            )
        }
    }
}

// ---------------------------------------------------------------- Pyramid

@Composable
private fun PyramidStage(v: View, roster: List<Player>, rules: Rules, width: Dp, height: Dp, positions: MutableMap<String, Rect>) {
    val rows = rules.pyramidRows
    val gap = 8.dp
    val dotsW = 12.dp
    val byWidth = (width - Pad * 2 - dotsW * 2 - gap * (rows + 1)) / rows
    val byHeight = (height * 0.3f - gap * (rows - 1)) / rows / CARD_RATIO
    val cardW = minOf(64.dp, byWidth, byHeight)
    val active = v.nextSlot?.takeIf { v.turn == null }?.let { rules.rowFromTop(it) }
    val glow = pulse()
    Column(
        Modifier.fillMaxWidth().felt().padding(top = 18.dp, bottom = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        for (r in 0 until rows) {
            val value = rows - r
            Row(
                Modifier.drawBehind {
                    if (r != active) return@drawBehind
                    val g = 6.dp.toPx()
                    drawRoundRect(
                        BaziloIllustration.lime.copy(alpha = 0.18f + 0.14f * glow),
                        topLeft = Offset(-g, -g),
                        size = androidx.compose.ui.geometry.Size(size.width + 2 * g, size.height + 2 * g),
                        cornerRadius = CornerRadius(14.dp.toPx()),
                    )
                },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                Box(Modifier.width(dotsW).clearAndSetSemantics { contentDescription = "Row value $value" }, contentAlignment = Alignment.Center) {
                    Dots(value, dot = 6.dp, vertical = true, color = OnFelt)
                }
                for (k in 0..r) {
                    val slot = r * (r + 1) / 2 + k
                    PyramidSlot(v, slot, value, cardW, positions)
                }
                Text(
                    "×$value",
                    Modifier.width(dotsW * 2.6f).clip(RoundedCornerShape(10.dp)).background(Color.Black.copy(alpha = 0.25f))
                        .padding(vertical = 2.dp).clearAndSetSemantics {},
                    style = BaziloTheme.typography.label.copy(fontWeight = FontWeight.ExtraBold),
                    color = BaziloIllustration.lime,
                    textAlign = TextAlign.Center,
                )
            }
        }
        FlipBanner(v.lastFlip, v.turn != null, roster)
    }
}

/** 0..1..0 every 1.4 s; constant 1 with reduced motion. */
@Composable
private fun pulse(): Float {
    if (reducedMotion()) return 1f
    val t by rememberInfiniteTransition(label = "pulse").animateFloat(0f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "pulse")
    return t
}

@Composable
private fun PyramidSlot(v: View, slot: Int, value: Int, cardW: Dp, positions: MutableMap<String, Rect>) {
    val card = v.pyramid[slot]
    val next = slot == v.nextSlot
    val last = v.lastFlip?.takeIf { it.slot == slot }
    val colors = BaziloTheme.colors
    val corner = cardW * 0.14f
    Box(
        Modifier.onGloballyPositioned { positions["slot$slot"] = it.boundsInRoot() }
            .then(if (last != null) Modifier.verdict((last.matches.isNotEmpty() || v.turn != null).takeIf { it }, last.at, corner, delayMs = 500) else Modifier)
            .drawBehind {
                // Turned cards lie on the felt with a soft drop shadow.
                if (card != null) {
                    for (i in 1..3) {
                        drawRoundRect(
                            Color.Black.copy(alpha = 0.12f),
                            topLeft = Offset(i * 1.5.dp.toPx(), i * 2.dp.toPx()),
                            size = size,
                            cornerRadius = CornerRadius(corner.toPx()),
                        )
                    }
                }
                if (!next) return@drawBehind
                val g = 5.dp.toPx()
                drawRoundRect(
                    colors.accent,
                    topLeft = Offset(-g, -g),
                    size = androidx.compose.ui.geometry.Size(size.width + 2 * g, size.height + 2 * g),
                    cornerRadius = CornerRadius(corner.toPx() + g),
                    style = Stroke(4.dp.toPx()),
                )
            },
    ) {
        val label = "Row value $value: " + (card?.spoken() ?: "face down") + if (next) ", next to flip" else ""
        PlayingCard(card, cardW, description = label)
        if (slot == 0) Star(Modifier.align(Alignment.TopCenter).offset(y = (-14).dp).size(22.dp))
    }
}

/** A gold star on the top card of the pyramid. Decorative. */
@Composable
private fun Star(modifier: Modifier) = Canvas(modifier.clearAndSetSemantics {}) {
    val c = center
    val outer = size.minDimension / 2
    val path = androidx.compose.ui.graphics.Path()
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outer else outer * 0.45f
        val a = (-90 + i * 36) * PI.toFloat() / 180
        val p = Offset(c.x + r * kotlin.math.cos(a), c.y + r * sin(a))
        if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
    }
    path.close()
    drawPath(path, Color(0xFFFFC94D))
    drawPath(path, CardInk, style = Stroke(1.5.dp.toPx()))
}

/**
 * Who played on this card and whom they picked, with the asks as dots (row value per played card). One
 * fixed-height row that scrolls sideways when there are many plays, so it never grows into the hands below.
 */
@Composable
private fun FlipBanner(flip: Flip?, choosing: Boolean, roster: List<Player>) {
    val colors = BaziloTheme.colors
    val reduced = reducedMotion()
    Box(Modifier.fillMaxWidth().height(52.dp).clipToBounds().semantics { liveRegion = LiveRegionMode.Polite }, contentAlignment = Alignment.Center) {
        when {
            flip == null -> Text("Tap Flip to turn the glowing card", style = BaziloTheme.typography.body, color = OnFeltMuted)

            flip.matches.isEmpty() -> Text(
                flip.card.spoken() + if (choosing) ": match!" else ": no match",
                style = if (choosing) BaziloTheme.typography.title else BaziloTheme.typography.body,
                color = if (choosing) OnFelt else OnFeltMuted,
            )

            else -> {
                val pop = remember(flip.at, flip.matches.size) { Animatable(if (reduced) 1f else 0f) }
                LaunchedEffect(flip.at, flip.matches.size) { if (!reduced) pop.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 380f)) }
                LazyRow(
                    Modifier.fillMaxWidth().graphicsLayer {
                        scaleX = 0.7f + 0.3f * pop.value
                        scaleY = 0.7f + 0.3f * pop.value
                        alpha = pop.value.coerceIn(0f, 1f)
                    },
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    items(flip.matches, key = { it.player }) { m ->
                        val p = roster.first { it.id == m.player }
                        val to = roster.first { it.id == m.target }
                        Row(
                            Modifier.clip(RoundedCornerShape(24.dp)).background(colors.surfaceRaised).border(2.dp, colors.accent, RoundedCornerShape(24.dp))
                                .padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp)
                                .clearAndSetSemantics { contentDescription = "${p.name} picks ${to.name}: ${m.asks} asks" },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Avatar(p, 32.dp)
                            Chevron(Modifier.size(14.dp, 32.dp))
                            Avatar(to, 32.dp)
                            Text(to.name, style = BaziloTheme.typography.label, color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                repeat(m.cards.size) { Dots(flip.value, dot = 8.dp) }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Played cards fly from the player's hand to the turned pyramid card. Nothing with reduced motion. */
@Composable
private fun FlyingMatches(v: View, positions: Map<String, Rect>) {
    val flip = v.lastFlip
    if (flip == null || v.playing.isEmpty() || reducedMotion()) return
    val progress = remember(v.revision) { Animatable(0f) }
    LaunchedEffect(v.revision) {
        delay(150)
        progress.animateTo(1f, tween(1000, easing = FastOutSlowInEasing))
    }
    var origin by remember { mutableStateOf(Offset.Zero) }
    Box(Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInRoot() }) {
        val target = positions["slot${flip.slot}"] ?: return@Box
        val all = v.playing.map { v.turn!! to it }
        val stagger = minOf(0.12f, 0.4f / all.size)
        all.forEachIndexed { i, (player, card) ->
            val grid = positions["grid"]
            val from = positions["hand$player"]?.takeIf { grid == null || it.overlaps(grid) }
                ?: grid?.let { Rect(it.center.x, it.bottom, it.center.x, it.bottom) }
                ?: Rect(target.center.x, target.bottom + 400f, target.center.x, target.bottom + 400f)
            val t = ((progress.value - i * stagger) / 0.6f).coerceIn(0f, 1f)
            if (t <= 0f || t >= 1f) return@forEachIndexed
            val x = lerp(from.center.x, target.center.x, t) - origin.x
            val y = lerp(from.center.y, target.center.y, t) - origin.y - sin(t * PI.toFloat()) * 120f
            val w = lerp(28.dp, 44.dp, sin(t * PI.toFloat() / 2))
            Box(
                Modifier.offset { IntOffset((x - w.toPx() / 2).roundToInt(), (y - w.toPx() * CARD_RATIO / 2).roundToInt()) }
                    .graphicsLayer {
                        rotationZ = (1 - t) * 25f - 10f
                        alpha = if (t > 0.85f) (1 - t) / 0.15f else 1f
                    },
            ) { CardFace(card, w) }
        }
    }
}

// ---------------------------------------------------------------- Bus

@Composable
private fun BusStage(v: View, roster: List<Player>, rules: Rules, width: Dp) {
    val rider = roster.first { it.id == v.turn }
    val hard = rules.busMode == BusMode.HARD
    val count = rules.busLength + if (hard) 0 else 1
    val gap = 8.dp
    val cardW = minOf(76.dp, (width - Pad * 4 - gap * (count - 1) - 28.dp) / count)
    Panel {
        BusRoad(if (v.crashed) 0 else v.bus.count { it != null }, rules.busLength, rider = { Avatar(rider, 20.dp) })
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Avatar(rider, 44.dp)
            Text(
                rider.name,
                Modifier.weight(1f).semantics { heading() },
                style = BaziloTheme.typography.titleLarge,
                color = OnFelt,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (v.riders.size > 1) RiderQueue(v, roster)
            TriesPill(v.attempt)
        }
        key(rider.id, v.attempt) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally), verticalAlignment = Alignment.Top) {
                val from = DpOffset(-width * 0.6f, 0.dp)
                v.busStart?.let {
                    PlayingCard(it, cardW, description = "Start card: ${it.spoken()}", dealFrom = from)
                    Chevron(Modifier.size(20.dp, cardW * CARD_RATIO))
                }
                val shown = v.bus.count { it != null }
                v.bus.forEachIndexed { i, card ->
                    val guess = v.lastGuess?.takeIf { card != null && i == shown - 1 }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box {
                            PlayingCard(
                                card,
                                cardW,
                                Modifier.then(if (guess != null) Modifier.verdict(guess.correct, guess.at, cardW * 0.14f, delayMs = 340) else Modifier)
                                    .then(if (i == shown && !v.crashed && !v.arrived) Modifier.ring(cardW) else Modifier),
                                description = "Bus card ${i + 1}: " + (card?.spoken() ?: "face down"),
                                dealFrom = from,
                                dealDelayMs = 60L * (i + 1),
                            )
                            if (guess != null) VerdictBadge(guess.correct, Modifier.align(Alignment.TopEnd).offset(6.dp, (-6).dp), 22.dp)
                        }
                        if (hard) QuestionPicture(i % 4 + 1, Modifier.size(cardW * 0.6f, cardW * 0.4f), tint = if (i == shown) OnFelt else OnFeltMuted)
                    }
                }
            }
        }
    }
}

/** ↻ and the try number; bounces when it goes up. */
@Composable
private fun TriesPill(tries: Int, total: Boolean = false) {
    val colors = BaziloTheme.colors
    val reduced = reducedMotion()
    val bump = remember(tries) { Animatable(if (reduced || tries <= 1) 1f else 1.5f) }
    LaunchedEffect(tries) { if (!reduced) bump.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 300f)) }
    val text = if (total) (if (tries == 1) "1 try" else "$tries tries") else "$tries"
    Row(
        Modifier.graphicsLayer {
            scaleX = bump.value
            scaleY = bump.value
        }.clip(RoundedCornerShape(20.dp)).background(colors.secondary).padding(horizontal = 12.dp, vertical = 6.dp)
            .clearAndSetSemantics { contentDescription = if (total) text else "Try $tries" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        MovePicture(Move.NEXT, Modifier.size(22.dp))
        Text(text, style = BaziloTheme.typography.title, color = colors.onSecondary)
    }
}

@Composable
private fun RiderQueue(v: View, roster: List<Player>) {
    val done = v.rides.map { it.player }.toSet()
    Row(
        horizontalArrangement = Arrangement.spacedBy((-6).dp),
        modifier = Modifier.clearAndSetSemantics { contentDescription = "Rider ${v.rides.size + 1} of ${v.riders.size}" },
    ) {
        v.riders.forEach { id ->
            val p = roster.first { it.id == id }
            Box(Modifier.graphicsLayer { alpha = if (id == v.turn || id !in done) 1f else 0.5f }) { Avatar(p, 24.dp) }
        }
    }
}

// ---------------------------------------------------------------- Shared

/** The buttons at the bottom: picture guesses, Flip, Play/Keep, a target, Start over, Next. */
@Composable
private fun Actions(v: View, roster: List<Player>, presenting: Boolean, actWith: (Move, String?) -> Unit) {
    val act = { move: Move -> actWith(move, null) }
    when {
        presenting -> v.lastGuess?.let { DealVerdict(it) }

        v.stage == Stage.PYRAMID && v.turn != null -> MatchChoice(v, roster, act) { actWith(Move.PICK, it) }

        v.stage == Stage.PYRAMID -> {
            val done = v.nextSlot == null
            val label = when {
                !done -> "Flip"
                v.hands.any { it.isNotEmpty() } -> "To the bus"
                else -> "Finish"
            }
            BaziloPrimaryButton(label, onClick = { act(v.choices.single()) }, modifier = Modifier.fillMaxWidth())
        }

        v.stage == Stage.BUS && v.crashed -> BaziloPrimaryButton("Start over", onClick = { act(Move.NEXT) }, modifier = Modifier.fillMaxWidth())

        v.stage == Stage.BUS && v.arrived -> {
            val last = v.rides.size == v.riders.size
            BaziloPrimaryButton(if (last) "Finish" else "Next rider", onClick = { act(Move.NEXT) }, modifier = Modifier.fillMaxWidth())
        }

        v.choices.isNotEmpty() -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            v.choices.forEach { GuessButton(it, { act(it) }, Modifier.weight(1f)) }
        }
    }
}

/**
 * A holder of the turned rank chooses: Play (the cards go on the pyramid) or Keep (they stay for the bus).
 * After Play they pick any player, themselves included; the dots are the asks.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MatchChoice(v: View, roster: List<Player>, act: (Move) -> Unit, pick: (String) -> Unit) {
    val colors = BaziloTheme.colors
    val flip = v.lastFlip!!
    val seat = roster.indexOfFirst { it.id == v.turn }
    val player = roster[seat]
    val picking = v.playing.isNotEmpty()
    val cards = if (picking) v.playing else v.hands[seat].filter { it.rank == flip.card.rank }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            Modifier.fillMaxWidth().clearAndSetSemantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = if (picking) "${player.name}: pick a player for ${flip.value * cards.size} asks" else "${player.name}: play or keep"
            },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Avatar(player, 40.dp)
            Text(player.name, Modifier.weight(1f), style = BaziloTheme.typography.title, color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy((-14).dp)) { cards.forEach { PlayingCard(it, 30.dp) } }
            if (picking) Chevron(Modifier.size(16.dp, 32.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { repeat(cards.size) { Dots(flip.value, dot = 8.dp) } }
        }
        if (!picking) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                v.choices.forEach { GuessButton(it, { act(it) }, Modifier.weight(1f)) }
            }
        } else {
            FlowRow(
                Modifier.fillMaxWidth().heightIn(max = 172.dp).verticalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                roster.forEach { p -> TargetChip(p) { pick(p.id) } }
            }
        }
    }
}

@Composable
private fun TargetChip(p: Player, onClick: () -> Unit) {
    val colors = BaziloTheme.colors
    val shape = RoundedCornerShape(24.dp)
    Row(
        Modifier.heightIn(min = 48.dp).clip(shape).background(colors.surfaceRaised).border(2.dp, colors.primary.copy(alpha = 0.5f), shape)
            .clickable(role = Role.Button, onClick = onClick).padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Avatar(p, 32.dp)
        Text(p.name, style = BaziloTheme.typography.label, color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Big ✓/✗ while a dealt card lands on the guesser's hand. */
@Composable
private fun DealVerdict(guess: Guess) {
    val colors = BaziloTheme.colors
    val tone = if (guess.correct) colors.success else colors.error
    Row(
        Modifier.fillMaxWidth().height(96.dp).clip(RoundedCornerShape(24.dp)).background(tone.container)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        VerdictBadge(guess.correct, Modifier, 40.dp)
        Text(guess.move.label, style = BaziloTheme.typography.titleLarge, color = tone.onContainer)
    }
}

/** A small ▸ between the start card and the bus. */
@Composable
private fun Chevron(modifier: Modifier) {
    val color = OnFeltMuted
    Canvas(modifier.clearAndSetSemantics {}) {
        val cx = size.width / 2
        val cy = size.height / 2
        val d = size.width * 0.3f
        drawLine(color, Offset(cx - d / 2, cy - d), Offset(cx + d / 2, cy), 3.dp.toPx(), StrokeCap.Round)
        drawLine(color, Offset(cx + d / 2, cy), Offset(cx - d / 2, cy + d), 3.dp.toPx(), StrokeCap.Round)
    }
}

/** Every hand, face-up, in seat order; two columns for big tables. Scrolls to [highlight]. */
@Composable
private fun Hands(v: View, roster: List<Player>, highlight: String?, positions: MutableMap<String, Rect>, modifier: Modifier) {
    val two = roster.size > 6
    val state = rememberLazyGridState()
    val reduced = reducedMotion()
    LaunchedEffect(highlight) {
        val i = roster.indexOfFirst { it.id == highlight }
        // No turn (pyramid): back to the first seat, so no row starts cut off at the top.
        val target = i.coerceAtLeast(0)
        if (reduced) state.scrollToItem(target) else state.animateScrollToItem(target)
    }
    val showGuess = v.lastGuess?.takeIf { v.stage != Stage.BUS }
    val glow = pulse()
    val cardW = when {
        two -> 27.dp
        roster.size <= 4 -> 40.dp
        else -> 34.dp
    }
    LazyVerticalGrid(
        GridCells.Fixed(if (two) 2 else 1),
        modifier.onGloballyPositioned { positions["grid"] = it.boundsInRoot() },
        state = state,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        itemsIndexed(roster, key = { _, p -> p.id }) { i, p ->
            HandCell(p, v.hands[i], p.id == highlight, showGuess?.takeIf { it.player == p.id }, cardW, positions, if (p.id == highlight) glow else 0f)
        }
    }
}

@Composable
private fun HandCell(p: Player, hand: List<Card>, highlighted: Boolean, guess: Guess?, cardW: Dp, positions: MutableMap<String, Rect>, pulse: Float) {
    val colors = BaziloTheme.colors
    val shape = RoundedCornerShape(18.dp)
    val seat = playerColor(p).first
    DisposableEffect(p.id) { onDispose { positions.remove("hand${p.id}") } }
    Row(
        Modifier.fillMaxWidth()
            .graphicsLayer {
                // The turn breathes gently.
                val s = 1f + 0.015f * pulse
                scaleX = s
                scaleY = s
            }
            .clip(shape)
            .background(if (highlighted) seat.copy(alpha = 0.22f).compositeOver(colors.surface) else colors.surface)
            .border(if (highlighted) 3.dp else 1.dp, if (highlighted) seat else colors.outlineSubtle.copy(alpha = 0.4f), shape)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .semantics(mergeDescendants = true) { if (highlighted) stateDescription = "Turn" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Avatar(p, 40.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                p.name,
                style = BaziloTheme.typography.label,
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                Modifier.height(cardW * CARD_RATIO + 4.dp).padding(start = 4.dp).onGloballyPositioned { positions["hand${p.id}"] = it.boundsInRoot() },
                horizontalArrangement = Arrangement.spacedBy(-cardW * 0.12f),
            ) {
                if (hand.isEmpty()) {
                    Text("No cards", Modifier.align(Alignment.CenterVertically), style = BaziloTheme.typography.caption, color = colors.textMuted)
                }
                val mid = (hand.size - 1) / 2f
                hand.forEachIndexed { i, card ->
                    // A small fan: each card turns a little around its bottom, the outer ones sit a bit lower.
                    Box(
                        Modifier.graphicsLayer {
                            rotationZ = (i - mid) * 6f
                            translationY = kotlin.math.abs(i - mid) * 1.5.dp.toPx()
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                        },
                    ) {
                        PlayingCard(card, cardW)
                        if (guess != null && i == hand.lastIndex) VerdictBadge(guess.correct, Modifier.align(Alignment.TopEnd).offset(5.dp, (-5).dp), 16.dp)
                    }
                }
            }
        }
    }
}

/** Colour plus initial, always next to the name: identity never relies on colour alone. */
@Composable
private fun Avatar(p: Player, size: Dp) {
    val (bg, fg) = playerColor(p)
    BaziloPlayerAvatar(p.name, bg, fg, size = size, contentDescription = null)
}

/** The seat's colour and its ink: Party's palette, except pink for the 4th (primaryContainer would vanish). */
@Composable
private fun playerColor(p: Player): Pair<Color, Color> {
    val c = BaziloTheme.colors
    val pairs = listOf(c.primary to c.onPrimary, c.accent to c.onAccent, c.secondary to c.onSecondary, BaziloIllustration.pink to BaziloIllustration.eyeInk)
    return pairs[p.colorIndex.mod(pairs.size)]
}

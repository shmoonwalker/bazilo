package app.bazilo.games.bussen

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.bazilo.games.bussen.cards.CardInk
import app.bazilo.games.bussen.cards.CardPaper
import app.bazilo.games.bussen.cards.CardRed
import app.bazilo.games.bussen.cards.drawSuit
import app.bazilo.ui.theme.BaziloIllustration
import app.bazilo.ui.theme.BaziloTheme

internal val Move.label: String
    get() = when (this) {
        Move.RED -> "Red"
        Move.BLACK -> "Black"
        Move.HIGHER -> "Higher"
        Move.LOWER -> "Lower"
        Move.INSIDE -> "Inside"
        Move.OUTSIDE -> "Outside"
        Move.HEARTS -> "Hearts"
        Move.DIAMONDS -> "Diamonds"
        Move.CLUBS -> "Clubs"
        Move.SPADES -> "Spades"
        Move.FLIP -> "Flip"
        Move.NEXT -> "Next"
        Move.PLAY -> "Play"
        Move.KEEP -> "Keep"
        Move.PICK -> "Pick"
    }

/** The suit a round-4 guess names, or null. */
internal val Move.suit: Suit? get() = Suit.entries.firstOrNull { it.guess == this }

/** A picture for a guess on a small paper card, the same in both themes. Decorative: the label speaks. */
@Composable
internal fun MovePicture(move: Move, modifier: Modifier = Modifier) = Canvas(modifier) {
    drawRoundRect(CardPaper, cornerRadius = CornerRadius(size.height * 0.22f))
    drawMove(move)
}

/** The picture of question [question] (1..4), for empty hand slots and Hard bus cards. */
@Composable
internal fun QuestionPicture(question: Int, modifier: Modifier = Modifier, tint: Color? = null) = Canvas(modifier) {
    if (question != 4) return@Canvas drawMove(choicesFor(question).first(), tint)
    // Round 4: the four suits side by side.
    val s = minOf(size.width / 4.4f, size.height)
    Suit.entries.forEachIndexed { i, suit ->
        drawSuit(suit, Offset(size.width / 2 + (i - 2) * s * 1.1f, (size.height - s) / 2), s, tint ?: if (suit.red) CardRed else CardInk)
    }
}

private fun DrawScope.drawMove(move: Move, tint: Color? = null) {
    val w = size.width
    val h = size.height
    val s = minOf(w, h)
    val ink = tint ?: CardInk
    val plum = tint ?: BaziloIllustration.plum
    val stroke = s * 0.11f
    when (move) {
        Move.RED -> {
            drawSuit(Suit.HEARTS, Offset(w / 2 - s * 0.6f, h / 2 - s * 0.3f), s * 0.56f, tint ?: CardRed)
            drawSuit(Suit.DIAMONDS, Offset(w / 2 + s * 0.04f, h / 2 - s * 0.3f), s * 0.56f, tint ?: CardRed)
        }

        Move.BLACK -> {
            drawSuit(Suit.CLUBS, Offset(w / 2 - s * 0.6f, h / 2 - s * 0.3f), s * 0.56f, ink)
            drawSuit(Suit.SPADES, Offset(w / 2 + s * 0.04f, h / 2 - s * 0.3f), s * 0.56f, ink)
        }

        Move.HIGHER, Move.LOWER -> {
            val up = move == Move.HIGHER
            val tip = if (up) h * 0.16f else h * 0.84f
            val base = if (up) h * 0.84f else h * 0.16f
            val wing = if (up) tip + s * 0.3f else tip - s * 0.3f
            drawLine(plum, Offset(w / 2, base), Offset(w / 2, tip), stroke, StrokeCap.Round)
            drawLine(plum, Offset(w / 2 - s * 0.28f, wing), Offset(w / 2, tip), stroke, StrokeCap.Round)
            drawLine(plum, Offset(w / 2 + s * 0.28f, wing), Offset(w / 2, tip), stroke, StrokeCap.Round)
        }

        Move.INSIDE, Move.OUTSIDE -> {
            val inside = move == Move.INSIDE
            val gap = if (inside) s * 0.42f else s * 0.16f
            for (x in listOf(w / 2 - gap, w / 2 + gap)) drawLine(ink, Offset(x, h * 0.18f), Offset(x, h * 0.82f), stroke * 0.8f, StrokeCap.Round)
            val dots = if (inside) listOf(w / 2) else listOf(w / 2 - s * 0.48f, w / 2 + s * 0.48f)
            for (x in dots) drawCircle(plum, s * 0.12f, Offset(x, h / 2))
        }

        Move.HEARTS, Move.DIAMONDS, Move.CLUBS, Move.SPADES -> {
            val suit = move.suit!!
            drawSuit(suit, Offset(w / 2 - s * 0.42f, h / 2 - s * 0.42f), s * 0.84f, tint ?: if (suit.red) CardRed else CardInk)
        }

        Move.PLAY, Move.KEEP -> {
            // A card; Play lifts it with an up arrow, Keep holds it with a down arrow.
            val cw = s * 0.5f
            val ch = s * 0.7f
            val left = w / 2 - cw * 0.9f
            drawRoundRect(tint ?: CardInk, Offset(left, (h - ch) / 2), Size(cw, ch), CornerRadius(cw * 0.16f), style = Stroke(stroke * 0.6f))
            val x = w / 2 + cw * 0.55f
            val up = move == Move.PLAY
            val tip = if (up) h * 0.18f else h * 0.82f
            val wing = if (up) tip + s * 0.22f else tip - s * 0.22f
            drawLine(plum, Offset(x, if (up) h * 0.82f else h * 0.18f), Offset(x, tip), stroke, StrokeCap.Round)
            drawLine(plum, Offset(x - s * 0.2f, wing), Offset(x, tip), stroke, StrokeCap.Round)
            drawLine(plum, Offset(x + s * 0.2f, wing), Offset(x, tip), stroke, StrokeCap.Round)
        }

        Move.PICK -> Unit

        Move.FLIP, Move.NEXT -> {
            // ↻ for "start over".
            val r = s * 0.32f
            drawArc(plum, 300f, 290f, false, Offset(w / 2 - r, h / 2 - r), Size(2 * r, 2 * r), style = Stroke(stroke, cap = StrokeCap.Round))
            val tip = Offset(w / 2 + r * 0.5f, h / 2 - r * 0.87f)
            val path = Path().apply {
                moveTo(tip.x + s * 0.16f, tip.y - s * 0.02f)
                lineTo(tip.x - s * 0.06f, tip.y - s * 0.16f)
                lineTo(tip.x - s * 0.02f, tip.y + s * 0.14f)
                close()
            }
            drawPath(path, plum)
        }
    }
}

/** A big picture button. The label is what is spoken and tapped by name; suit buttons show only the suit. */
@Composable
internal fun GuessButton(move: Move, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val suit = move.suit
    val colors = BaziloTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.95f else 1f, tween(BaziloTheme.motion.pressDuration), label = "press")
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .heightIn(min = 96.dp)
            .clip(shape)
            .background(colors.primaryContainer)
            .border(2.dp, colors.primary.copy(alpha = 0.5f), shape)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .then(if (suit != null) Modifier.semantics { contentDescription = move.label } else Modifier)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
    ) {
        if (suit != null) {
            MovePicture(move, Modifier.size(64.dp))
        } else {
            MovePicture(move, Modifier.size(width = 72.dp, height = 48.dp))
            Text(move.label, style = BaziloTheme.typography.label, color = colors.onPrimaryContainer)
        }
    }
}

/** Dots for a row value or a number of asks. */
@Composable
internal fun Dots(count: Int, modifier: Modifier = Modifier, dot: Dp = 7.dp, color: Color = BaziloTheme.colors.primary, vertical: Boolean = false) =
    Canvas(if (vertical) modifier.size(dot, dot * (count * 1.6f - 0.6f)) else modifier.size(dot * (count * 1.6f - 0.6f), dot)) {
        val d = dot.toPx()
        repeat(count) {
            val c = d / 2 + it * d * 1.6f
            drawCircle(color, d / 2, if (vertical) Offset(d / 2, c) else Offset(c, d / 2))
        }
    }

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
        Move.RAINBOW -> "Rainbow"
        Move.NOT_RAINBOW -> "Not rainbow"
        Move.FLIP -> "Flip"
        Move.NEXT -> "Next"
    }

private val rainbow = listOf(Color(0xFFE5484D), Color(0xFFF5A524), Color(0xFF3DB46D), Color(0xFF3E8BE0))
private val muted = Color(0xFFB9AFC0)

/** A picture for a guess on a small paper card, the same in both themes. Decorative: the label speaks. */
@Composable
internal fun MovePicture(move: Move, modifier: Modifier = Modifier) = Canvas(modifier) {
    drawRoundRect(CardPaper, cornerRadius = CornerRadius(size.height * 0.22f))
    drawMove(move)
}

/** The picture of question [question] (1..4), for empty hand slots and Hard bus cards. */
@Composable
internal fun QuestionPicture(question: Int, modifier: Modifier = Modifier, tint: Color? = null) = Canvas(modifier) {
    drawMove(choicesFor(question).first(), tint)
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

        Move.RAINBOW, Move.NOT_RAINBOW -> {
            val colours = if (move == Move.RAINBOW && tint == null) rainbow else List(4) { tint ?: muted }
            val center = Offset(w / 2, h * 0.78f)
            colours.forEachIndexed { i, c ->
                val r = s * (0.5f - i * 0.1f)
                drawArc(c, 180f, 180f, false, Offset(center.x - r, center.y - r), Size(2 * r, 2 * r), style = Stroke(s * 0.09f, cap = StrokeCap.Round))
            }
            if (move == Move.NOT_RAINBOW) drawLine(tint ?: CardInk, Offset(w / 2 - s * 0.45f, h * 0.85f), Offset(w / 2 + s * 0.45f, h * 0.15f), stroke * 0.8f, StrokeCap.Round)
        }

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

/** A big picture button with a text label: the label is what is spoken and tapped by name. */
@Composable
internal fun GuessButton(move: Move, onClick: () -> Unit, modifier: Modifier = Modifier) {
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
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
    ) {
        MovePicture(move, Modifier.size(width = 72.dp, height = 48.dp))
        Text(move.label, style = BaziloTheme.typography.label, color = colors.onPrimaryContainer)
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

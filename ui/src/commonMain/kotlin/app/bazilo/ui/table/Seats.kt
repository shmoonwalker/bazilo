package app.bazilo.ui.table

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.bazilo.ui.component.BaziloPlayerAvatar
import app.bazilo.ui.theme.BaziloIllustration
import app.bazilo.ui.theme.BaziloTheme

/** A seat's colour and its ink: Party's palette, except pink for the 4th (primaryContainer would vanish on a turn). */
@Composable
fun seatColors(colorIndex: Int): Pair<Color, Color> {
    val c = BaziloTheme.colors
    val pairs = listOf(c.primary to c.onPrimary, c.accent to c.onAccent, c.secondary to c.onSecondary, BaziloIllustration.pink to BaziloIllustration.eyeInk)
    return pairs[colorIndex.mod(pairs.size)]
}

/** Colour plus initial, always next to the name: identity never relies on colour alone. Decorative for screen readers. */
@Composable
fun SeatAvatar(name: String, colorIndex: Int, size: Dp) {
    val (bg, fg) = seatColors(colorIndex)
    BaziloPlayerAvatar(name, bg, fg, size = size, contentDescription = null)
}

/** 0..1..0 every 1.4 s, for a gentle breathing turn; constant 1 with reduced motion. */
@Composable
fun breathing(): Float {
    if (reducedMotion()) return 1f
    val t by rememberInfiniteTransition(label = "pulse").animateFloat(0f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "pulse")
    return t
}

/**
 * A seat's place at the table. On its [turn] it is tinted and ringed in the seat colour and breathes with [pulse]
 * (from [breathing]); screen readers hear "Turn". Merges its content for screen readers.
 */
@Composable
fun Modifier.seat(colorIndex: Int, turn: Boolean, pulse: Float, shape: Shape = RoundedCornerShape(18.dp)): Modifier {
    val colors = BaziloTheme.colors
    val seat = seatColors(colorIndex).first
    return graphicsLayer {
        val s = 1f + 0.015f * pulse
        scaleX = s
        scaleY = s
    }
        .clip(shape)
        .background(if (turn) seat.copy(alpha = 0.22f).compositeOver(colors.surface) else colors.surface)
        .border(if (turn) 3.dp else 1.dp, if (turn) seat else colors.outlineSubtle.copy(alpha = 0.4f), shape)
        .semantics(mergeDescendants = true) { if (turn) stateDescription = "Turn" }
}

/** A tappable avatar-and-name chip, for picking a player (or a team). */
@Composable
fun PlayerChip(name: String, colorIndex: Int, onClick: () -> Unit) {
    val colors = BaziloTheme.colors
    val shape = RoundedCornerShape(24.dp)
    Row(
        Modifier.heightIn(min = 48.dp).clip(shape).background(colors.surfaceRaised).border(2.dp, colors.primary.copy(alpha = 0.5f), shape)
            .clickable(role = Role.Button, onClick = onClick).padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SeatAvatar(name, colorIndex, 32.dp)
        Text(name, style = BaziloTheme.typography.label, color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

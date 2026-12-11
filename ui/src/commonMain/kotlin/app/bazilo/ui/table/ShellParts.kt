package app.bazilo.ui.table

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.bazilo.ui.theme.BaziloIllustration
import app.bazilo.ui.theme.BaziloTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val Amber = Color(0xFFFFC94D)
private val Fuse = Color(0xFF8C5A34)

/** Code-drawn art for a game's tile and hero; [DICE] is for games without their own. */
enum class GameArt { CARDS, MASK, FUSE, QUESTION, DICE }

/** A game's picture on its own colour, filling [modifier]. Decorative: the game's name is always beside it. */
@Composable
fun GameArtwork(art: GameArt, modifier: Modifier) {
    val bg = when (art) {
        GameArt.CARDS -> BaziloIllustration.plum
        GameArt.MASK -> BaziloIllustration.pink
        GameArt.FUSE -> Amber
        GameArt.QUESTION -> BaziloIllustration.lavender
        GameArt.DICE -> BaziloIllustration.lime
    }
    BoxWithConstraints(modifier.background(bg).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
        val s = minOf(maxWidth, maxHeight)
        when (art) {
            GameArt.CARDS -> {
                val w = minOf(maxWidth * 0.24f, maxHeight * 0.55f / CARD_RATIO)
                Box(Modifier.offset(x = -w * 0.7f, y = w * 0.08f).rotate(-14f)) { CardBack(w) }
                Box(Modifier.offset(x = w * 0.7f, y = w * 0.08f).rotate(14f)) { CardFace(TableCard(CardSuit.SPADES, 13), w) }
                Box(Modifier.offset(y = -w * 0.1f)) { CardFace(TableCard(CardSuit.HEARTS, 14), w) }
            }

            GameArt.QUESTION -> {
                Canvas(Modifier.size(s * 0.8f)) { drawBubble() }
                Text(
                    "?",
                    Modifier.offset(y = -s * 0.04f),
                    style = BaziloTheme.typography.display.copy(fontWeight = FontWeight.ExtraBold, fontSize = BaziloTheme.typography.display.fontSize * (s.value / 110f)),
                    color = BaziloIllustration.plum,
                )
            }

            else -> Canvas(Modifier.size(s * 0.85f)) {
                when (art) {
                    GameArt.MASK -> drawMasks()
                    GameArt.FUSE -> drawBomb()
                    else -> drawDice()
                }
            }
        }
    }
}

private fun DrawScope.drawBubble() {
    val w = size.width * 0.8f
    val h = w * 0.72f
    val left = (size.width - w) / 2
    val top = (size.height - h) / 2 - size.height * 0.05f
    val tail = Path().apply {
        moveTo(left + w * 0.22f, top + h * 0.9f)
        lineTo(left + w * 0.12f, top + h * 1.22f)
        lineTo(left + w * 0.45f, top + h * 0.95f)
        close()
    }
    drawPath(tail, BaziloIllustration.eyeWhite)
    drawRoundRect(BaziloIllustration.eyeWhite, Offset(left, top), Size(w, h), CornerRadius(w * 0.24f))
}

/** Two theatre masks: a sad one behind, a happy one in front. */
private fun DrawScope.drawMasks() {
    val w = size.width * 0.52f
    rotate(14f, center + Offset(w * 0.32f, -w * 0.18f)) { drawMask(center + Offset(w * 0.32f, -w * 0.18f), w, BaziloIllustration.lavender, happy = false) }
    rotate(-10f, center + Offset(-w * 0.22f, w * 0.12f)) { drawMask(center + Offset(-w * 0.22f, w * 0.12f), w, BaziloIllustration.eyeWhite, happy = true) }
}

private fun DrawScope.drawMask(c: Offset, w: Float, fill: Color, happy: Boolean) {
    val h = w * 1.12f
    val l = c.x - w / 2
    val r = c.x + w / 2
    val t = c.y - h / 2
    val b = c.y + h / 2
    val face = Path().apply {
        moveTo(l, t + h * 0.12f)
        quadraticTo(c.x, t - h * 0.08f, r, t + h * 0.12f)
        cubicTo(r, t + h * 0.62f, c.x + w * 0.26f, b, c.x, b)
        cubicTo(c.x - w * 0.26f, b, l, t + h * 0.62f, l, t + h * 0.12f)
        close()
    }
    drawPath(face, fill)
    drawPath(face, BaziloIllustration.eyeInk, style = Stroke(w * 0.035f))
    val ink = BaziloIllustration.eyeInk
    for (side in listOf(-1, 1)) {
        drawOval(ink, Offset(c.x + side * w * 0.2f - w * 0.11f, c.y - h * 0.16f), Size(w * 0.22f, h * 0.11f))
    }
    val mouth = Size(w * 0.44f, h * 0.26f)
    if (happy) {
        drawArc(ink, 20f, 140f, false, Offset(c.x - mouth.width / 2, c.y - h * 0.02f), mouth, style = Stroke(w * 0.06f, cap = StrokeCap.Round))
        for (side in listOf(-1, 1)) drawCircle(BaziloIllustration.pink, w * 0.07f, Offset(c.x + side * w * 0.3f, c.y + h * 0.08f))
    } else {
        drawArc(ink, 200f, 140f, false, Offset(c.x - mouth.width / 2, c.y + h * 0.16f), mouth, style = Stroke(w * 0.06f, cap = StrokeCap.Round))
    }
}

/** A round bomb with a curling fuse and a spark. */
private fun DrawScope.drawBomb() {
    val r = size.minDimension * 0.3f
    val c = center + Offset(-r * 0.2f, r * 0.35f)
    val ink = BaziloIllustration.eyeInk
    drawCircle(ink, r, c)
    drawCircle(Color.White.copy(alpha = 0.3f), r * 0.2f, c + Offset(-r * 0.42f, -r * 0.42f))
    val cap = c + Offset(r * 0.7f, -r * 0.7f)
    rotate(45f, cap) { drawRoundRect(Color(0xFF5A4A62), cap - Offset(r * 0.24f, r * 0.2f), Size(r * 0.48f, r * 0.4f), CornerRadius(r * 0.08f)) }
    val start = cap + Offset(r * 0.14f, -r * 0.14f)
    val end = start + Offset(r * 0.55f, -r * 0.5f)
    val fuse = Path().apply {
        moveTo(start.x, start.y)
        cubicTo(start.x + r * 0.1f, start.y - r * 0.6f, end.x - r * 0.5f, end.y + r * 0.1f, end.x, end.y)
    }
    drawPath(fuse, Fuse, style = Stroke(r * 0.1f, cap = StrokeCap.Round))
    for (i in 0 until 8) {
        val a = i * PI / 4
        val len = if (i % 2 == 0) r * 0.34f else r * 0.22f
        drawLine(Color.White, end, end + Offset((cos(a) * len).toFloat(), (sin(a) * len).toFloat()), r * 0.07f, StrokeCap.Round)
    }
    drawCircle(CardRed, r * 0.12f, end)
    drawCircle(Color.White, r * 0.05f, end)
}

/** Two dice, showing five and three. */
private fun DrawScope.drawDice() {
    val d = size.minDimension * 0.42f
    fun die(c: Offset, angle: Float, pips: List<Pair<Int, Int>>) = rotate(angle, c) {
        drawRoundRect(BaziloIllustration.eyeWhite, c - Offset(d / 2, d / 2), Size(d, d), CornerRadius(d * 0.2f))
        drawRoundRect(BaziloIllustration.eyeInk, c - Offset(d / 2, d / 2), Size(d, d), CornerRadius(d * 0.2f), style = Stroke(d * 0.05f))
        pips.forEach { (x, y) -> drawCircle(BaziloIllustration.eyeInk, d * 0.09f, c + Offset(x * d * 0.26f, y * d * 0.26f)) }
    }
    die(center + Offset(-d * 0.45f, d * 0.2f), -12f, listOf(-1 to -1, 1 to -1, 0 to 0, -1 to 1, 1 to 1))
    die(center + Offset(d * 0.5f, -d * 0.25f), 16f, listOf(-1 to -1, 0 to 0, 1 to 1))
}

/** Small pictures for the shell's stats, steps and actions. */
enum class TableIcon { PLAYERS, TIME, LEVEL, PHONE, STAR, PAUSE, BOOK, RESTART, EXIT, SAVE, PLUS, SHUFFLE }

/** [icon] drawn in [color], round line style on a 24-unit box. Decorative: label it where it is used. */
@Composable
fun TableGlyph(icon: TableIcon, color: Color, modifier: Modifier = Modifier, size: Dp = 24.dp) {
    Canvas(modifier.size(size)) {
        val u = this.size.minDimension / 24f
        val line = Stroke(2.2f * u, cap = StrokeCap.Round)
        fun p(x: Float, y: Float) = Offset(x * u, y * u)
        when (icon) {
            TableIcon.PLAYERS -> {
                drawCircle(color, 3.4f * u, p(9f, 8f), style = line)
                drawArc(color, 180f, 180f, false, p(3f, 14f), Size(12f * u, 12f * u), style = line)
                drawCircle(color, 2.8f * u, p(17f, 9f), style = line)
                drawArc(color, 200f, 140f, false, p(13f, 15f), Size(9f * u, 9f * u), style = line)
            }

            TableIcon.TIME -> {
                drawCircle(color, 9f * u, p(12f, 12f), style = line)
                drawLine(color, p(12f, 12f), p(12f, 7f), line.width, StrokeCap.Round)
                drawLine(color, p(12f, 12f), p(15.5f, 14f), line.width, StrokeCap.Round)
            }

            TableIcon.LEVEL -> for (i in 0..2) drawLine(color, p(6f + i * 6f, 19f), p(6f + i * 6f, 15f - i * 4f), line.width * 1.4f, StrokeCap.Round)

            TableIcon.PHONE -> {
                drawRoundRect(color, p(7f, 3f), Size(10f * u, 18f * u), CornerRadius(2.5f * u), style = line)
                drawLine(color, p(10.5f, 17.5f), p(13.5f, 17.5f), line.width, StrokeCap.Round)
            }

            TableIcon.STAR -> drawPath(star(p(12f, 12.5f), 10f * u, 4.2f * u), color)

            TableIcon.PAUSE -> for (x in listOf(8.5f, 15.5f)) drawLine(color, p(x, 5f), p(x, 19f), line.width * 1.6f, StrokeCap.Round)

            TableIcon.BOOK -> {
                drawRoundRect(color, p(4f, 4f), Size(16f * u, 16f * u), CornerRadius(2f * u), style = line)
                drawLine(color, p(12f, 4f), p(12f, 20f), line.width, StrokeCap.Round)
                for (y in listOf(8.5f, 12f)) {
                    drawLine(color, p(6.5f, y), p(9.5f, y), line.width * 0.7f, StrokeCap.Round)
                    drawLine(color, p(14.5f, y), p(17.5f, y), line.width * 0.7f, StrokeCap.Round)
                }
            }

            TableIcon.RESTART -> {
                drawArc(color, -60f, 300f, false, p(4f, 4f), Size(16f * u, 16f * u), style = line)
                drawLine(color, p(17.5f, 3.5f), p(16f, 6.6f), line.width, StrokeCap.Round)
                drawLine(color, p(19.3f, 7.3f), p(16f, 6.6f), line.width, StrokeCap.Round)
            }

            TableIcon.EXIT -> {
                drawLine(color, p(10f, 4f), p(5f, 4f), line.width, StrokeCap.Round)
                drawLine(color, p(5f, 4f), p(5f, 20f), line.width, StrokeCap.Round)
                drawLine(color, p(5f, 20f), p(10f, 20f), line.width, StrokeCap.Round)
                drawLine(color, p(10f, 12f), p(20f, 12f), line.width, StrokeCap.Round)
                drawLine(color, p(16f, 8f), p(20f, 12f), line.width, StrokeCap.Round)
                drawLine(color, p(16f, 16f), p(20f, 12f), line.width, StrokeCap.Round)
            }

            TableIcon.SAVE -> {
                drawLine(color, p(12f, 3f), p(12f, 14f), line.width, StrokeCap.Round)
                drawLine(color, p(8f, 10f), p(12f, 14f), line.width, StrokeCap.Round)
                drawLine(color, p(16f, 10f), p(12f, 14f), line.width, StrokeCap.Round)
                drawRoundRect(color, p(4f, 15f), Size(16f * u, 5f * u), CornerRadius(1.5f * u), style = line)
            }

            TableIcon.PLUS -> {
                drawLine(color, p(12f, 5f), p(12f, 19f), line.width * 1.2f, StrokeCap.Round)
                drawLine(color, p(5f, 12f), p(19f, 12f), line.width * 1.2f, StrokeCap.Round)
            }

            TableIcon.SHUFFLE -> {
                drawLine(color, p(4f, 7f), p(9f, 7f), line.width, StrokeCap.Round)
                drawLine(color, p(9f, 7f), p(15f, 17f), line.width, StrokeCap.Round)
                drawLine(color, p(15f, 17f), p(20f, 17f), line.width, StrokeCap.Round)
                drawLine(color, p(4f, 17f), p(9f, 17f), line.width, StrokeCap.Round)
                drawLine(color, p(9f, 17f), p(15f, 7f), line.width, StrokeCap.Round)
                drawLine(color, p(15f, 7f), p(20f, 7f), line.width, StrokeCap.Round)
                drawLine(color, p(17.5f, 4.5f), p(20f, 7f), line.width, StrokeCap.Round)
                drawLine(color, p(17.5f, 19.5f), p(20f, 17f), line.width, StrokeCap.Round)
            }
        }
    }
}

private fun star(c: Offset, outer: Float, inner: Float) = Path().apply {
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outer else inner
        val a = -PI / 2 + i * PI / 5
        val pt = c + Offset((cos(a) * r).toFloat(), (sin(a) * r).toFloat())
        if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
    }
    close()
}

/** An icon-and-value pill ("3–8" with people); screen readers hear [spoken] ("3 to 8 players"). */
@Composable
fun StatChip(icon: TableIcon, value: String, spoken: String, modifier: Modifier = Modifier) {
    val colors = BaziloTheme.colors
    Row(
        modifier.clip(CircleShape).background(colors.primaryContainer).padding(start = 8.dp, end = 12.dp, top = 4.dp, bottom = 4.dp)
            .clearAndSetSemantics { contentDescription = spoken },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        TableGlyph(icon, colors.onPrimaryContainer, size = 18.dp)
        Text(value, style = BaziloTheme.typography.label, color = colors.onPrimaryContainer, maxLines = 1)
    }
}

/**
 * A big game tile: its [art] on top, then the [name] and [stats] (e.g. [StatChip]s). The whole tile is one
 * button, spoken and tapped by name first. [artModifier] decorates the art (e.g. a shared-element transition).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GameTile(
    name: String,
    art: GameArt,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    artModifier: Modifier = Modifier,
    artHeight: Dp = 132.dp,
    stats: @Composable FlowRowScope.() -> Unit = {},
) {
    val colors = BaziloTheme.colors
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier.shadow(6.dp, shape).clip(shape).background(colors.surface).clickable(role = Role.Button, onClick = onClick),
    ) {
        GameArtwork(art, artModifier.fillMaxWidth().height(artHeight))
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(name, style = BaziloTheme.typography.title.copy(fontWeight = FontWeight.ExtraBold), color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp), content = stats)
        }
    }
}

/** "How to play" in pictures: numbered [steps] (picture and a word or two), side by side. */
@Composable
fun PictureSteps(steps: List<Pair<TableIcon, String>>, modifier: Modifier = Modifier) {
    val colors = BaziloTheme.colors
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        steps.forEachIndexed { i, (icon, caption) ->
            val (seat, ink) = seatColors(i)
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(22.dp)).background(colors.surface).padding(vertical = 14.dp, horizontal = 6.dp)
                    .semantics(mergeDescendants = true) {},
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box {
                    Box(Modifier.size(64.dp).clip(CircleShape).background(seat), contentAlignment = Alignment.Center) { TableGlyph(icon, ink, size = 34.dp) }
                    Box(
                        Modifier.align(Alignment.TopStart).offset(x = (-4).dp, y = (-4).dp).size(24.dp).clip(CircleShape).background(CardPaper)
                            .border(2.dp, seat, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) { Text("${i + 1}", style = BaziloTheme.typography.caption.copy(fontWeight = FontWeight.Bold), color = CardInk) }
                }
                Text(caption, style = BaziloTheme.typography.label, color = colors.text, textAlign = TextAlign.Center)
            }
        }
    }
}

/**
 * A picture choice that stays chosen: [selected] fills it and adds a ✓. [radio] for one-of-many options,
 * otherwise an on/off switch. The [label] is spoken and tapped by name.
 */
@Composable
fun PictureToggle(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, radio: Boolean = true, picture: @Composable () -> Unit) {
    val colors = BaziloTheme.colors
    val shape = RoundedCornerShape(22.dp)
    val choose = if (radio) {
        Modifier.selectable(selected, role = Role.RadioButton, onClick = onClick)
    } else {
        Modifier.toggleable(selected, role = Role.Checkbox, onValueChange = { onClick() })
    }
    Box(modifier) {
        Column(
            Modifier.fillMaxWidth().heightIn(min = 88.dp).clip(shape).background(if (selected) colors.primary else colors.surface)
                .border(if (selected) 3.dp else 2.dp, if (selected) colors.primary else colors.outlineSubtle, shape)
                .then(choose).padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
        ) {
            picture()
            Text(label, style = BaziloTheme.typography.label, color = if (selected) colors.onPrimary else colors.text, textAlign = TextAlign.Center)
        }
        if (selected) VerdictBadge(true, Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-4).dp).clearAndSetSemantics {}, 22.dp)
    }
}

/** A team: its members in a group tinted with the team colour, with its [name] and avatar on top. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SeatGroup(name: String, colorIndex: Int, modifier: Modifier = Modifier, members: @Composable FlowRowScope.() -> Unit) {
    val colors = BaziloTheme.colors
    val seat = seatColors(colorIndex).first
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier.fillMaxWidth().clip(shape).background(seat.copy(alpha = 0.18f)).border(2.dp, seat, shape).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SeatAvatar(name, colorIndex, 28.dp)
            Text(name, style = BaziloTheme.typography.title, color = colors.text)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = members)
    }
}

/** A player at the table: avatar in their colour with the name under it ([ink]: [OnFelt] on the felt). */
@Composable
fun SeatTag(name: String, colorIndex: Int, modifier: Modifier = Modifier, size: Dp = 52.dp, ink: Color = BaziloTheme.colors.text) {
    Column(modifier.width(size + 20.dp).semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SeatAvatar(name, colorIndex, size)
        Text(name, style = BaziloTheme.typography.caption, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** One tap adds a seat: a dashed circle with a plus, sized like a [SeatTag]. Spoken as [label]. */
@Composable
fun AddSeat(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, label: String = "Add player", size: Dp = 52.dp) {
    val colors = BaziloTheme.colors
    val tone = if (enabled) colors.primary else colors.outlineSubtle
    Column(
        modifier.width(size + 20.dp).clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick).semantics { contentDescription = label },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(Modifier.size(size), contentAlignment = Alignment.Center) {
            Canvas(Modifier.matchParentSize()) {
                drawCircle(tone, this.size.minDimension / 2 - 2.dp.toPx(), style = Stroke(2.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 5.dp.toPx()))))
            }
            TableGlyph(TableIcon.PLUS, tone, size = size * 0.5f)
        }
        Box(Modifier.height(18.dp))
    }
}

/**
 * A sheet that rises over the table (from the bottom of its parent): a handle, then [content]. It springs up
 * once when shown; reduced motion shows it in place.
 */
@Composable
fun TableSheet(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val reduced = reducedMotion()
    val rise = remember { Animatable(if (reduced) 0f else 1f) }
    LaunchedEffect(Unit) { if (!reduced) rise.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 360f)) }
    val shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    Column(
        modifier.fillMaxWidth().graphicsLayer { translationY = size.height * rise.value }.shadow(18.dp, shape).clip(shape)
            .background(BaziloTheme.colors.surface).padding(start = 20.dp, end = 20.dp, bottom = 20.dp, top = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.align(Alignment.CenterHorizontally).size(width = 44.dp, height = 5.dp).clip(CircleShape).background(BaziloTheme.colors.outlineSubtle))
        content()
    }
}

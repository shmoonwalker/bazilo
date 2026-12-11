package app.bazilo.ui.table

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import app.bazilo.ui.theme.BaziloEasing
import app.bazilo.ui.theme.BaziloIllustration
import app.bazilo.ui.theme.BaziloTheme
import kotlinx.coroutines.delay

/** The four suits of a standard deck. Hearts and diamonds are red. */
enum class CardSuit {
    HEARTS,
    DIAMONDS,
    CLUBS,
    SPADES,
    ;

    val red: Boolean get() = this == HEARTS || this == DIAMONDS
}

/** A card as the table shows it: rank 2..14, ace high. Games map their own card type to this. */
data class TableCard(val suit: CardSuit, val rank: Int)

/** Card faces stay paper-white in both themes, like real cards. Red and ink both pass 4.5:1 on paper. */
val CardPaper = Color(0xFFFFFCF6)
val CardRed = Color(0xFFC8233F)
val CardInk = Color(0xFF241A2C)
private val CardEdge = Color(0x33241A2C)

const val CARD_RATIO = 1.4f

fun rankLabel(rank: Int) = when (rank) {
    11 -> "J"
    12 -> "Q"
    13 -> "K"
    14 -> "A"
    else -> rank.toString()
}

fun rankName(rank: Int) = when (rank) {
    11 -> "Jack"
    12 -> "Queen"
    13 -> "King"
    14 -> "Ace"
    else -> rank.toString()
}

/** "Queen of hearts". */
fun TableCard.spoken() = "${rankName(rank)} of ${suit.name.lowercase()}"

val CardSuit.ink get() = if (red) CardRed else CardInk

/** The full motion setting from the theme; reduced motion makes every change instant. */
@Composable
fun reducedMotion() = BaziloTheme.motion.enterDuration == 0

/**
 * A playing card, [width] wide. `card == null` is face-down. Turning from face-down to a card flips it (3D);
 * [dealFrom] also slides it in from that offset (the deck) the first time it is shown. Reduced motion: instant.
 */
@Composable
fun PlayingCard(
    card: TableCard?,
    width: Dp,
    modifier: Modifier = Modifier,
    description: String = card?.spoken() ?: "Face-down card",
    dealFrom: DpOffset? = null,
    dealDelayMs: Long = 0,
) {
    val reduced = reducedMotion()
    val animateIn = dealFrom != null && !reduced
    val rotation = remember { Animatable(if (card == null || animateIn) 180f else 0f) }
    val slide = remember { Animatable(if (animateIn) 0f else 1f) }
    LaunchedEffect(card) {
        if (reduced) {
            slide.snapTo(1f)
            rotation.snapTo(if (card == null) 180f else 0f)
            return@LaunchedEffect
        }
        if (slide.value < 1f) {
            delay(dealDelayMs)
            // A spring that overshoots a little: the card lands with a small bounce.
            slide.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 260f))
        }
        if (card == null) rotation.snapTo(180f) else rotation.animateTo(0f, tween(340, easing = BaziloEasing.standard))
    }
    val density = LocalDensity.current
    val height = width * CARD_RATIO
    Box(
        modifier
            .size(width, height)
            .graphicsLayer {
                val from = dealFrom ?: DpOffset.Zero
                translationX = (1 - slide.value) * from.x.toPx()
                translationY = (1 - slide.value) * from.y.toPx()
                rotationZ = (1 - slide.value) * -18f
                rotationY = rotation.value
                cameraDistance = 14f * density.density
            }
            .clearAndSetSemantics { contentDescription = description },
    ) {
        // The back is seen through a half-turn: mirror it back so the "B" reads right.
        if (rotation.value > 90f || card == null) Box(Modifier.graphicsLayer { scaleX = -1f }) { CardBack(width) } else CardFace(card, width)
    }
}

private fun shapeFor(width: Dp) = RoundedCornerShape(width * 0.14f)

@Composable
fun CardFace(card: TableCard, width: Dp) {
    val shape = shapeFor(width)
    val color = card.suit.ink
    val small = width < 44.dp
    Box(
        Modifier
            .size(width, width * CARD_RATIO)
            .shadow(if (small) 1.dp else 3.dp, shape)
            .clip(shape)
            .background(CardPaper)
            .border(1.dp, CardEdge, shape),
    ) {
        if (small) {
            Rank(card.rank, color, width * 0.46f, Modifier.align(Alignment.TopStart).padding(start = width * 0.1f, top = width * 0.02f))
            SuitMark(card.suit, Modifier.align(Alignment.BottomEnd).padding(width * 0.1f).size(width * 0.46f))
        } else {
            Corner(card, width, Modifier.align(Alignment.TopStart))
            SuitMark(card.suit, Modifier.align(Alignment.Center).size(width * 0.44f))
            Corner(card, width, Modifier.align(Alignment.BottomEnd).rotate(180f))
        }
    }
}

@Composable
private fun Corner(card: TableCard, width: Dp, modifier: Modifier) = Column(
    modifier.padding(start = width * 0.08f, top = width * 0.04f, end = width * 0.08f, bottom = width * 0.04f),
    horizontalAlignment = Alignment.CenterHorizontally,
) {
    Rank(card.rank, card.suit.ink, width * 0.27f)
    SuitMark(card.suit, Modifier.size(width * 0.17f))
}

@Composable
private fun Rank(rank: Int, color: Color, size: Dp, modifier: Modifier = Modifier) {
    val sp = with(LocalDensity.current) { size.toSp() }
    Text(
        rankLabel(rank),
        modifier,
        color = color,
        style = BaziloTheme.typography.title.copy(fontSize = sp, lineHeight = sp, fontWeight = FontWeight.ExtraBold),
        softWrap = false,
    )
}

@Composable
fun SuitMark(suit: CardSuit, modifier: Modifier, color: Color = suit.ink) = Canvas(modifier) { drawSuit(suit, Offset.Zero, size.minDimension, color) }

/**
 * A card back: bold pink stripes with lime pinstripes on plum, a paper frame and a "B" medallion. Same in both themes.
 * [height] defaults to a portrait card; a landscape back keeps its pattern scaled to the short side.
 */
@Composable
fun CardBack(width: Dp, height: Dp = width * CARD_RATIO) {
    val short = minOf(width, height)
    val shape = shapeFor(short)
    Box(Modifier.size(width, height).shadow(if (short < 44.dp) 1.dp else 3.dp, shape), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val m = size.minDimension
            val r = CornerRadius(m * 0.14f)
            drawRoundRect(BaziloIllustration.plum, cornerRadius = r)
            val inset = m * 0.08f
            val inner = Size(size.width - 2 * inset, size.height - 2 * inset)
            val innerR = CornerRadius(m * 0.08f)
            val frame = Path().apply {
                addRoundRect(androidx.compose.ui.geometry.RoundRect(inset, inset, inset + inner.width, inset + inner.height, innerR))
            }
            clipPath(frame) {
                val step = m / 2.6f
                var x = -size.height
                while (x < size.width + size.height) {
                    drawLine(BaziloIllustration.pink, Offset(x, 0f), Offset(x + size.height, size.height), strokeWidth = step * 0.4f)
                    drawLine(BaziloIllustration.lime, Offset(x + step / 2, 0f), Offset(x + step / 2 + size.height, size.height), strokeWidth = m * 0.03f)
                    x += step
                }
                drawCircle(BaziloIllustration.plum, m * 0.22f, center)
                drawCircle(BaziloIllustration.lime, m * 0.22f, center, style = Stroke(m * 0.04f))
            }
            drawRoundRect(CardPaper, topLeft = Offset(inset, inset), size = inner, cornerRadius = innerR, style = Stroke(m * 0.045f))
        }
        val sp = with(LocalDensity.current) { (short * 0.24f).toSp() }
        Text(
            "B",
            Modifier.clearAndSetSemantics {},
            color = BaziloIllustration.lime,
            style = BaziloTheme.typography.title.copy(fontSize = sp, lineHeight = sp, fontWeight = FontWeight.ExtraBold),
            softWrap = false,
        )
    }
}

/** Suit shapes in a unit square, scaled to [size] at [topLeft]. Drawn, so no font needs the suit glyphs. */
fun DrawScope.drawSuit(suit: CardSuit, topLeft: Offset, size: Float, color: Color) {
    translate(topLeft.x, topLeft.y) {
        fun p(x: Float, y: Float) = Offset(x * size, y * size)
        val path = Path()
        when (suit) {
            CardSuit.DIAMONDS -> path.apply {
                moveTo(0.5f * size, 0.02f * size)
                cubicTo(0.62f * size, 0.22f * size, 0.75f * size, 0.36f * size, 0.9f * size, 0.5f * size)
                cubicTo(0.75f * size, 0.64f * size, 0.62f * size, 0.78f * size, 0.5f * size, 0.98f * size)
                cubicTo(0.38f * size, 0.78f * size, 0.25f * size, 0.64f * size, 0.1f * size, 0.5f * size)
                cubicTo(0.25f * size, 0.36f * size, 0.38f * size, 0.22f * size, 0.5f * size, 0.02f * size)
                close()
            }

            CardSuit.HEARTS -> path.apply {
                moveTo(0.5f * size, 0.27f * size)
                cubicTo(0.44f * size, 0.06f * size, 0.04f * size, 0.04f * size, 0.04f * size, 0.36f * size)
                cubicTo(0.04f * size, 0.62f * size, 0.34f * size, 0.76f * size, 0.5f * size, 0.95f * size)
                cubicTo(0.66f * size, 0.76f * size, 0.96f * size, 0.62f * size, 0.96f * size, 0.36f * size)
                cubicTo(0.96f * size, 0.04f * size, 0.56f * size, 0.06f * size, 0.5f * size, 0.27f * size)
                close()
            }

            CardSuit.SPADES -> path.apply {
                moveTo(0.5f * size, 0.02f * size)
                cubicTo(0.36f * size, 0.24f * size, 0.04f * size, 0.38f * size, 0.04f * size, 0.6f * size)
                cubicTo(0.04f * size, 0.86f * size, 0.36f * size, 0.88f * size, 0.46f * size, 0.72f * size)
                lineTo(0.36f * size, 0.98f * size)
                lineTo(0.64f * size, 0.98f * size)
                lineTo(0.54f * size, 0.72f * size)
                cubicTo(0.64f * size, 0.88f * size, 0.96f * size, 0.86f * size, 0.96f * size, 0.6f * size)
                cubicTo(0.96f * size, 0.38f * size, 0.64f * size, 0.24f * size, 0.5f * size, 0.02f * size)
                close()
            }

            CardSuit.CLUBS -> {
                drawCircle(color, 0.22f * size, p(0.5f, 0.27f))
                drawCircle(color, 0.22f * size, p(0.26f, 0.58f))
                drawCircle(color, 0.22f * size, p(0.74f, 0.58f))
                drawCircle(color, 0.14f * size, p(0.5f, 0.52f))
                path.apply {
                    moveTo(0.5f * size, 0.5f * size)
                    lineTo(0.36f * size, 0.98f * size)
                    lineTo(0.64f * size, 0.98f * size)
                    close()
                }
            }
        }
        drawPath(path, color)
    }
}

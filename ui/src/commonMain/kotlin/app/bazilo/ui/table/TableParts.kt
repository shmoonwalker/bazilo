package app.bazilo.ui.table

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.bazilo.ui.audio.LocalAudio
import app.bazilo.ui.audio.Sound
import app.bazilo.ui.theme.BaziloTheme
import kotlin.math.abs

/** A big, playful round title with its [icon] on a paper pill, for the felt. Pops in when [key] changes. */
@Composable
fun RoundHeader(title: String, key: Any, icon: @Composable () -> Unit) {
    val reduced = reducedMotion()
    val pop = remember(key) { Animatable(if (reduced) 1f else 0.6f) }
    LaunchedEffect(key) { if (!reduced) pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 320f)) }
    Row(
        Modifier.fillMaxWidth().graphicsLayer {
            scaleX = pop.value
            scaleY = pop.value
        }.semantics(mergeDescendants = true) { heading() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
    ) {
        Box(Modifier.clip(RoundedCornerShape(14.dp)).background(CardPaper).padding(horizontal = 8.dp, vertical = 6.dp)) { icon() }
        Text(title, style = BaziloTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = OnFelt)
    }
}

/**
 * A large icon-first choice button. The [label] is what is spoken and tapped by name; with [showLabel] false only
 * the [picture] shows (the label still speaks).
 */
@Composable
fun PictureButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, showLabel: Boolean = true, picture: @Composable () -> Unit) {
    val colors = BaziloTheme.colors
    val audio = LocalAudio.current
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
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = {
                audio.play(Sound.TAP)
                onClick()
            })
            .then(if (!showLabel) Modifier.semantics { contentDescription = label } else Modifier)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
    ) {
        picture()
        if (showLabel) Text(label, style = BaziloTheme.typography.label, color = colors.onPrimaryContainer)
    }
}

/**
 * A hand of face-up [cards], [cardW] wide, fanned: each card turns a little around its bottom and the outer ones
 * sit a bit lower. [badge] decorates card i (e.g. a ✓ on the newest). An empty hand says [emptyText].
 */
@Composable
fun FannedHand(
    cards: List<TableCard>,
    cardW: Dp,
    modifier: Modifier = Modifier,
    emptyText: String = "No cards",
    badge: @Composable BoxScope.(Int) -> Unit = {},
) {
    Row(
        Modifier.height(cardW * CARD_RATIO + 4.dp).padding(start = 4.dp).then(modifier),
        horizontalArrangement = Arrangement.spacedBy(-cardW * 0.12f),
    ) {
        if (cards.isEmpty()) {
            Text(emptyText, Modifier.align(Alignment.CenterVertically), style = BaziloTheme.typography.caption, color = BaziloTheme.colors.textMuted)
        }
        val mid = (cards.size - 1) / 2f
        cards.forEachIndexed { i, card ->
            Box(
                Modifier.graphicsLayer {
                    rotationZ = (i - mid) * 6f
                    translationY = abs(i - mid) * 1.5.dp.toPx()
                    transformOrigin = TransformOrigin(0.5f, 1f)
                },
            ) {
                PlayingCard(card, cardW)
                badge(i)
            }
        }
    }
}

/**
 * One place on a [Podium]: a player or a team, with an optional [caption] (a team's members) and a [badge] on the block.
 * [place] (0 = first) sets the block height, so tied entries stand equally high; null means its position in the list.
 */
class PodiumEntry(val name: String, val colorIndex: Int, val caption: String? = null, val place: Int? = null, val badge: @Composable () -> Unit = {})

/**
 * The best three of [ranked] (best first) on a podium on the felt, the best in the middle and highest, with
 * confetti. No winner text: the [PodiumEntry.badge] says what was counted.
 */
@Composable
fun Podium(ranked: List<PodiumEntry>, modifier: Modifier = Modifier, wrapNames: Boolean = false) {
    val top = ranked.take(3)
    if (top.isEmpty()) return
    // Visual order 2nd, 1st, 3rd; block heights by place.
    val order = listOfNotNull(top.getOrNull(1)?.let { it to 1 }, top[0] to 0, top.getOrNull(2)?.let { it to 2 })
    val heights = listOf(112.dp, 84.dp, 64.dp)
    Box(modifier.fillMaxWidth().felt().padding(16.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.Bottom) {
            order.forEach { (entry, place) ->
                Column(
                    Modifier.weight(1f).semantics(mergeDescendants = true) {},
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SeatAvatar(entry.name, entry.colorIndex, 52.dp)
                    Text(
                        entry.name,
                        style = BaziloTheme.typography.title,
                        color = OnFelt,
                        maxLines = if (wrapNames) Int.MAX_VALUE else 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    entry.caption?.let { Text(it, style = BaziloTheme.typography.caption, color = OnFeltMuted, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                    Box(
                        Modifier.fillMaxWidth().height(heights[(entry.place ?: place).coerceIn(0, 2)]).clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                            .background(seatColors(entry.colorIndex).first),
                        contentAlignment = Alignment.TopCenter,
                    ) { Box(Modifier.padding(top = 10.dp)) { entry.badge() } }
                }
            }
        }
        Confetti("podium", Modifier.matchParentSize())
    }
}

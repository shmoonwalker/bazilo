package app.bazilo.ui.gallery

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import app.bazilo.ui.table.CardBack
import app.bazilo.ui.table.CardFace
import app.bazilo.ui.table.CardSuit
import app.bazilo.ui.table.FannedHand
import app.bazilo.ui.table.GuessBurst
import app.bazilo.ui.table.OnFelt
import app.bazilo.ui.table.PictureButton
import app.bazilo.ui.table.PlayerChip
import app.bazilo.ui.table.PlayingCard
import app.bazilo.ui.table.Podium
import app.bazilo.ui.table.PodiumEntry
import app.bazilo.ui.table.RoundHeader
import app.bazilo.ui.table.SeatAvatar
import app.bazilo.ui.table.TableCard
import app.bazilo.ui.table.VerdictBadge
import app.bazilo.ui.table.breathing
import app.bazilo.ui.table.drawSuit
import app.bazilo.ui.table.felt
import app.bazilo.ui.table.ink
import app.bazilo.ui.table.seat
import app.bazilo.ui.table.verdict
import app.bazilo.ui.theme.BaziloTheme

private val names = listOf("Ada", "Bea", "Cy", "Dan")
private val hand = listOf(TableCard(CardSuit.HEARTS, 14), TableCard(CardSuit.SPADES, 13), TableCard(CardSuit.DIAMONDS, 7), TableCard(CardSuit.CLUBS, 10))

/**
 * Every piece of the party-table kit (app.bazilo.ui.table), the way Bussen uses them: felt, round header, cards,
 * seats, chips, feedback, picture buttons and podiums. Tap the flip card or the ✓/✗ buttons to see the motion.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColumnScope.PartyTableGallery() {
    var flipped by remember { mutableStateOf(false) }
    var burst by remember { mutableIntStateOf(0) }
    var right by remember { mutableStateOf(true) }
    Box(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for (dark in listOf(false, true)) {
                    Column(Modifier.weight(1f).height(120.dp).felt(dark = dark).padding(12.dp), verticalArrangement = Arrangement.Center) {
                        Text(if (dark) "Dark felt" else "Felt", style = BaziloTheme.typography.title, color = OnFelt)
                    }
                }
            }
            Column(Modifier.fillMaxWidth().felt().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                RoundHeader("Red or black?", 1) { SuitPair() }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    CardFace(hand[0], 64.dp)
                    CardBack(64.dp)
                    Box(Modifier.verdict(true, "right", 9.dp)) { CardFace(hand[1], 64.dp) }
                    Box(Modifier.verdict(false, "wrong", 9.dp)) { CardFace(hand[2], 64.dp) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    PlayingCard(if (flipped) hand[3] else null, 64.dp)
                    PictureButton("Flip", { flipped = !flipped }, Modifier.weight(1f)) { SuitPair() }
                }
            }
            val pulse = breathing()
            names.take(2).forEachIndexed { i, name ->
                Row(
                    Modifier.fillMaxWidth().seat(i, turn = i == 0, pulse = if (i == 0) pulse else 0f).padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SeatAvatar(name, i, 40.dp)
                    Column(Modifier.weight(1f)) {
                        Text(name, style = BaziloTheme.typography.label, color = BaziloTheme.colors.text)
                        FannedHand(if (i == 0) hand else emptyList(), 34.dp) { k ->
                            if (k == hand.lastIndex) VerdictBadge(true, Modifier.align(Alignment.TopEnd).offset(5.dp, (-5).dp), 16.dp)
                        }
                    }
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                names.forEachIndexed { i, name -> PlayerChip(name, i) {} }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PictureButton("Right", {
                    right = true
                    burst++
                }, Modifier.weight(1f)) { VerdictBadge(true, Modifier, 40.dp) }
                PictureButton("Wrong", {
                    right = false
                    burst++
                }, Modifier.weight(1f)) { VerdictBadge(false, Modifier, 40.dp) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CardSuit.entries.forEach { suit ->
                    PictureButton(suit.name.lowercase().replaceFirstChar { it.uppercase() }, {}, Modifier.weight(1f), showLabel = false) {
                        Canvas(Modifier.size(48.dp)) { drawSuit(suit, Offset.Zero, size.minDimension, suit.ink) }
                    }
                }
            }
            Podium(names.take(3).mapIndexed { i, name -> PodiumEntry(name, i) { Badge("${i + 1}") } })
            Podium(
                listOf(
                    PodiumEntry("Plums", 0, caption = "Ada, Bea") { Badge("12") },
                    PodiumEntry("Limes", 1, caption = "Cy, Dan") { Badge("9") },
                ),
            )
        }
        if (burst > 0) GuessBurst(right, burst, Modifier.matchParentSize())
    }
}

@Composable
private fun SuitPair() = Canvas(Modifier.size(width = 52.dp, height = 30.dp)) {
    val s = size.height
    drawSuit(CardSuit.HEARTS, Offset(size.width / 2 - s, 0f), s, CardSuit.HEARTS.ink)
    drawSuit(CardSuit.DIAMONDS, Offset(size.width / 2, 0f), s, CardSuit.DIAMONDS.ink)
}

@Composable
private fun Badge(text: String) = Text(text, style = BaziloTheme.typography.titleLarge, color = BaziloTheme.colors.text)

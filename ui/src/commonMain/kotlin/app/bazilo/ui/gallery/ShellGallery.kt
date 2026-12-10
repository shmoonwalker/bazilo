package app.bazilo.ui.gallery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import app.bazilo.ui.component.BaziloPrimaryButton
import app.bazilo.ui.table.AddSeat
import app.bazilo.ui.table.GameArt
import app.bazilo.ui.table.GameArtwork
import app.bazilo.ui.table.GameTile
import app.bazilo.ui.table.OnFelt
import app.bazilo.ui.table.PictureSteps
import app.bazilo.ui.table.PictureToggle
import app.bazilo.ui.table.SeatGroup
import app.bazilo.ui.table.SeatTag
import app.bazilo.ui.table.StatChip
import app.bazilo.ui.table.TableGlyph
import app.bazilo.ui.table.TableIcon
import app.bazilo.ui.table.TableSheet
import app.bazilo.ui.table.felt
import app.bazilo.ui.theme.BaziloTheme

/** The app-shell pieces of the kit (#117): game art and tiles, stats, picture steps and toggles, seats, teams and the sheet. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColumnScope.ShellGallery() {
    var level by remember { mutableIntStateOf(0) }
    var timer by remember { mutableStateOf(true) }
    var seats by remember { mutableIntStateOf(3) }
    val colors = BaziloTheme.colors
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GameArt.entries.forEach { GameArtwork(it, Modifier.weight(1f).height(72.dp).clip(RoundedCornerShape(16.dp))) }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        listOf("Bussen" to GameArt.CARDS, "Time Bomb" to GameArt.FUSE).forEach { (name, art) ->
            GameTile(name, art, onClick = {}, modifier = Modifier.weight(1f)) {
                StatChip(TableIcon.PLAYERS, "3–8", "3 to 8 players")
                StatChip(TableIcon.TIME, "5–10 min", "5 to 10 minutes")
            }
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TableIcon.entries.forEach { TableGlyph(it, colors.text, size = 28.dp) }
    }
    PictureSteps(listOf(TableIcon.PLAYERS to "Gather round", TableIcon.PHONE to "Pass the phone", TableIcon.STAR to "Take a bow"))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        listOf("Easy", "Hard").forEachIndexed { i, label ->
            PictureToggle(label, level == i, onClick = { level = i }, modifier = Modifier.weight(1f)) {
                Row { repeat(i + 1) { TableGlyph(TableIcon.STAR, if (level == i) colors.onPrimary else colors.primary, size = 20.dp) } }
            }
        }
        PictureToggle("Timer", timer, onClick = { timer = !timer }, modifier = Modifier.weight(1f), radio = false) {
            TableGlyph(TableIcon.TIME, if (timer) colors.onPrimary else colors.primary)
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Ada", "Bea", "Cy", "Dan", "Eve", "Fay").take(seats).forEachIndexed { i, name -> SeatTag(name, i) }
        AddSeat({ seats++ }, enabled = seats < 6)
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        SeatGroup("Plums", 0, Modifier.weight(1f)) {
            SeatTag("Ada", 0, size = 40.dp)
            SeatTag("Cy", 2, size = 40.dp)
        }
        SeatGroup("Limes", 1, Modifier.weight(1f)) {
            SeatTag("Bea", 1, size = 40.dp)
            SeatTag("Dan", 3, size = 40.dp)
        }
    }
    Box(Modifier.fillMaxWidth().height(260.dp).felt()) {
        Text("Paused", Modifier.padding(20.dp), style = BaziloTheme.typography.titleLarge, color = OnFelt)
        TableSheet(Modifier.align(Alignment.BottomCenter)) {
            BaziloPrimaryButton("Resume", onClick = {}, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(TableIcon.BOOK, TableIcon.RESTART, TableIcon.SAVE).forEach { TableGlyph(it, colors.text, Modifier.weight(1f).size(28.dp)) }
            }
        }
    }
}

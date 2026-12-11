package app.bazilo.games.pantomime

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF2A1E33)

@Composable
internal fun CategoryIcon(category: WordCategory?, modifier: Modifier) {
    val icon = when (category) {
        WordCategory.MOVIES -> "🎬"
        WordCategory.CELEBRITIES -> "🌟"
        WordCategory.FOOD -> "🍎"
        WordCategory.ANIMALS -> "🐾"
        WordCategory.SPORTS -> "⚽"
        WordCategory.TECHNOLOGY -> "💻"
        WordCategory.JOBS -> "🛠"
        WordCategory.PLACES -> "🗺"
        WordCategory.OBJECTS -> "🎒"
        WordCategory.ACTIONS -> "🏃"
        WordCategory.CARTOONS -> "✏"
        WordCategory.MUSIC -> "🎵"
        WordCategory.BOOKS -> "📚"
        WordCategory.TV_SHOWS -> "📺"
        null -> "🃏"
    }
    BoxWithConstraints(modifier.clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
        Text(icon, fontSize = (maxWidth.value * 0.72f).sp)
    }
}

@Composable
internal fun MimeMask(modifier: Modifier, face: Color = Color(0xFFFFF9F0), ink: Color = Ink) = Canvas(modifier) {
    val r = size.minDimension / 2
    drawCircle(face, r)
    drawCircle(ink, r, style = Stroke(r * 0.06f))
    // Closed eyes, a finger-on-lips "shh", the mime's tear-drop cheeks.
    val eye = Stroke(r * 0.07f, cap = StrokeCap.Round)
    drawArc(ink, 200f, 140f, false, Offset(center.x - r * 0.55f, center.y - r * 0.35f), Size(r * 0.4f, r * 0.3f), style = eye)
    drawArc(ink, 200f, 140f, false, Offset(center.x + r * 0.15f, center.y - r * 0.35f), Size(r * 0.4f, r * 0.3f), style = eye)
    drawOval(Color(0xFFE8536B), Offset(center.x - r * 0.25f, center.y + r * 0.3f), Size(r * 0.5f, r * 0.18f))
    drawRoundRect(ink, Offset(center.x - r * 0.06f, center.y + r * 0.05f), Size(r * 0.12f, r * 0.55f), CornerRadius(r * 0.06f))
    drawCircle(Color(0xFFF7A1B5), r * 0.1f, Offset(center.x - r * 0.55f, center.y + r * 0.2f))
    drawCircle(Color(0xFFF7A1B5), r * 0.1f, Offset(center.x + r * 0.55f, center.y + r * 0.2f))
}

package app.bazilo.games.bussen.cards

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import app.bazilo.games.bussen.Card
import app.bazilo.games.bussen.Suit
import app.bazilo.ui.table.CardSuit
import app.bazilo.ui.table.TableCard
import app.bazilo.ui.table.drawSuit as drawTableSuit
import app.bazilo.ui.table.spoken as tableSpoken

// The engine's cards drawn with the shared party-table kit (app.bazilo.ui.table). Suits are declared in the same order.

internal val Suit.table: CardSuit get() = CardSuit.entries[ordinal]
internal val Card.table: TableCard get() = TableCard(suit.table, rank)

/** "Queen of hearts". */
internal fun Card.spoken() = table.tableSpoken()

@Composable
internal fun PlayingCard(
    card: Card?,
    width: Dp,
    modifier: Modifier = Modifier,
    description: String = card?.spoken() ?: "Face-down card",
    dealFrom: DpOffset? = null,
    dealDelayMs: Long = 0,
) = app.bazilo.ui.table.PlayingCard(card?.table, width, modifier, description, dealFrom, dealDelayMs)

@Composable
internal fun CardFace(card: Card, width: Dp) = app.bazilo.ui.table.CardFace(card.table, width)

internal fun DrawScope.drawSuit(suit: Suit, topLeft: Offset, size: Float, color: Color) = drawTableSuit(suit.table, topLeft, size, color)

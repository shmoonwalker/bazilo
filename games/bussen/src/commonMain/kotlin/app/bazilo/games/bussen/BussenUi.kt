package app.bazilo.games.bussen

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.bazilo.core.GameSession
import app.bazilo.ui.game.GameEffects
import app.bazilo.ui.game.GameUi

object BussenUi : GameUi {
    override val gameId = BussenGame.metadata.id

    @Composable
    override fun Cover(modifier: Modifier) = Unit

    @Composable
    override fun Play(session: GameSession, onChange: (GameSession) -> Unit, effects: GameEffects) = Unit
}

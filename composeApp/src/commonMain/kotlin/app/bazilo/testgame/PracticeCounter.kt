package app.bazilo.testgame

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.bazilo.core.Category
import app.bazilo.core.ContentRating
import app.bazilo.core.Difficulty
import app.bazilo.core.GameDefinition
import app.bazilo.core.GameFormat
import app.bazilo.core.GameId
import app.bazilo.core.GameMetadata
import app.bazilo.core.GameResult
import app.bazilo.core.GameSession
import app.bazilo.core.GameSetup
import app.bazilo.core.GameStatus
import app.bazilo.core.Instructions
import app.bazilo.core.InteractionMode
import app.bazilo.core.PlayerRules
import app.bazilo.core.SettingSpec
import app.bazilo.core.SettingValue
import app.bazilo.ui.component.BaziloPrimaryButton
import app.bazilo.ui.game.GameEffects
import app.bazilo.ui.game.GameUi
import app.bazilo.ui.theme.BaziloIllustration
import app.bazilo.ui.theme.BaziloScreen
import app.bazilo.ui.theme.BaziloSpacing
import app.bazilo.ui.theme.BaziloTheme
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.random.Random

/**
 * TEST GAME, not a product game: lets the whole details → setup → play → pause → results → resume
 * flow run before real games are integrated. Bundled only while no real game exists (AppContainer).
 * Players take turns scoring; the first to the target wins. With "Secret bonus" on, each turn first
 * shows the player a private bonus, which makes the host cover the screen when backgrounded.
 */
object PracticeCounter : GameDefinition {
    override val metadata = GameMetadata(
        id = GameId("practice-counter"),
        name = "Practice Counter (test game)",
        shortDescription = "Take turns scoring points; first to the target wins.",
        fullDescription = "A tiny test game for checking setup, pause, resume and results. It is not part of the catalogue.",
        categories = setOf(Category.SPEED_REACTION),
        tags = setOf("test"),
        players = PlayerRules(min = 2, max = 6, recommended = 2..4),
        durationMinutes = 1..5,
        difficulty = Difficulty.EASY,
        format = GameFormat.INDIVIDUAL,
        interactionMode = InteractionMode.PASS_THE_PHONE,
        instructions = Instructions(
            objective = "Be the first to reach the target score.",
            steps = listOf("Pass the phone to the player whose turn it is.", "They tap Score to add points.", "Hand the phone to the next player."),
            examples = listOf("With 2 points per tap and a target of 6, three taps win."),
            winning = "The first player to reach the target wins.",
        ),
        contentRating = ContentRating.EVERYONE,
        stateVersion = 1,
    )

    override val settings = listOf(
        SettingSpec.IntSetting("target", "Points to win", 3..10, 5),
        SettingSpec.ChoiceSetting("step", "Points per tap", listOf(SettingSpec.ChoiceSetting.Option("1", "1 point"), SettingSpec.ChoiceSetting.Option("2", "2 points")), "1"),
        SettingSpec.ToggleSetting("secret", "Secret bonus", false),
    )

    override fun start(setup: GameSetup, seed: Long): GameSession {
        fun setting(key: String) = setup.settings.getValue(key)
        return Session(
            State(
                playerIds = setup.players.map { it.id },
                names = setup.players.map { it.name },
                target = (setting("target") as SettingValue.IntValue).value,
                step = (setting("step") as SettingValue.Choice).value.toInt(),
                secretBonus = (setting("secret") as SettingValue.Toggle).value,
                seed = seed,
                scores = List(setup.players.size) { 0 },
            ),
        )
    }

    override fun restore(checkpoint: String): GameSession {
        val state = json.decodeFromString(State.serializer(), checkpoint)
        require(state.version == 1) { "Unknown checkpoint version" }
        return Session(state.copy(revealed = false))
    }

    @Serializable
    data class State(
        val version: Int = 1,
        val playerIds: List<String>,
        val names: List<String>,
        val target: Int,
        val step: Int,
        val secretBonus: Boolean,
        val seed: Long,
        val scores: List<Int>,
        val turn: Int = 0,
        /** The current player has passed the gate and sees their turn (and their secret bonus). */
        val revealed: Boolean = false,
    )

    data class Session(val state: State) : GameSession {
        val current get() = state.turn % state.playerIds.size

        /** Same seed and turn, same bonus: deterministic. */
        val bonus get() = if (state.secretBonus) Random(state.seed + state.turn).nextInt(0, 3) else 0

        fun reveal() = copy(state = state.copy(revealed = true))

        fun score() = copy(
            state = state.copy(
                scores = state.scores.mapIndexed { i, s -> if (i == current) s + state.step + bonus else s },
                turn = state.turn + 1,
                revealed = false,
            ),
        )

        override fun status(): GameStatus {
            val winner = state.scores.indexOfFirst { it >= state.target }
            return if (winner < 0) GameStatus.InProgress else GameStatus.Completed(GameResult.Winners(listOf(state.playerIds[winner])))
        }

        override fun secretOnScreen() = state.secretBonus && state.revealed && !isDone
        override fun pause(nowMs: Long) = copy(state = state.copy(revealed = false))
        override fun checkpoint(nowMs: Long) = json.encodeToString(State.serializer(), state.copy(revealed = false))

        private val isDone get() = status() is GameStatus.Completed
    }

    private val json = Json { ignoreUnknownKeys = true }
}

object PracticeCounterUi : GameUi {
    override val gameId = PracticeCounter.metadata.id

    @Composable
    override fun Cover(modifier: Modifier) {
        Box(modifier.background(BaziloIllustration.lavender), contentAlignment = Alignment.Center) {
            Text("+1", style = BaziloTheme.typography.display, color = BaziloIllustration.eyeInk)
        }
    }

    @Composable
    override fun Play(session: GameSession, onChange: (GameSession) -> Unit, effects: GameEffects) {
        val s = session as PracticeCounter.Session
        val name = s.state.names[s.current]
        Column(
            Modifier.fillMaxSize().padding(horizontal = BaziloScreen.paddingInline, vertical = BaziloSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(BaziloSpacing.md),
        ) {
            Text("First to ${s.state.target}", Modifier.semantics { heading() }, style = BaziloTheme.typography.headline, color = BaziloTheme.colors.text)
            s.state.names.forEachIndexed { i, n ->
                Text("$n: ${s.state.scores[i]}", style = BaziloTheme.typography.body, color = BaziloTheme.colors.text)
            }
            if (!s.state.revealed) {
                Text("Pass the phone to $name.", style = BaziloTheme.typography.title, color = BaziloTheme.colors.text)
                BaziloPrimaryButton("I'm $name", onClick = { onChange(s.reveal()) }, modifier = Modifier.fillMaxWidth())
            } else {
                if (s.state.secretBonus) {
                    Text("Secret bonus for $name: +${s.bonus}", style = BaziloTheme.typography.title, color = BaziloTheme.colors.text)
                }
                BaziloPrimaryButton(
                    "Score +${s.state.step + s.bonus}",
                    onClick = {
                        effects.vibrate()
                        onChange(s.score())
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

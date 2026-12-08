package app.bazilo.games.timebomb

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.bazilo.core.GameSession
import app.bazilo.ui.component.BaziloPrimaryButton
import app.bazilo.ui.game.GameEffects
import app.bazilo.ui.game.GameUi
import app.bazilo.ui.theme.BaziloIllustration
import app.bazilo.ui.theme.BaziloScreen
import app.bazilo.ui.theme.BaziloSpacing
import app.bazilo.ui.theme.BaziloTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/** Every phase of docs/games/time-bomb/state-machine.md. The only place the engine's moves are called. */
object TimeBombUi : GameUi {
    override val gameId = TimeBombGame.metadata.id

    @Composable
    override fun Cover(modifier: Modifier) {
        Box(modifier.background(BaziloIllustration.lime), contentAlignment = Alignment.Center) {
            Text("!", style = BaziloTheme.typography.display, color = BaziloIllustration.eyeInk)
        }
    }

    @Composable
    override fun Play(session: GameSession, onChange: (GameSession) -> Unit, effects: GameEffects) {
        val s = session as TimeBombSession
        val v = s.game.view()
        val holder = v.holder
        val current by rememberUpdatedState(s)

        fun move(block: TimeBomb.() -> TimeBomb) {
            onChange(TimeBombSession(current.game.block()))
        }

        // Sample the host clock while live so expiry settles without a tap. Never show remaining time.
        LaunchedEffect(v.phase, v.turn.round) {
            if (v.phase != Phase.LIVE) return@LaunchedEffect
            while (isActive) {
                delay(200)
                val latest = current
                if (latest.game.view().phase != Phase.LIVE) break
                val round = latest.game.view().turn.round
                val next = latest.game.tick(round, effects.nowMs())
                if (next !== latest.game) onChange(TimeBombSession(next))
            }
        }

        Screen {
            when (v.phase) {
                Phase.READY -> {
                    RoundHeading(v)
                    Heading("Pass the phone to ${holder.name}")
                    Body("${holder.name} starts this round. Ready time does not count on the fuse.")
                    BaziloPrimaryButton(
                        "I'm ${holder.name}: start round",
                        onClick = {
                            effects.vibrate()
                            move { arm(v.turn.round, effects.nowMs()) }
                        },
                        modifier = Modifier.fillMaxWidth().semantics {
                            contentDescription = "Start round for ${holder.name}"
                        },
                    )
                }

                Phase.PAUSED -> {
                    RoundHeading(v)
                    Heading("Round paused")
                    Body(
                        "The prompt stays hidden until you continue. ${holder.name} still has the turn. " +
                            "The fuse does not run while paused.",
                    )
                    BaziloPrimaryButton(
                        "Continue",
                        onClick = {
                            effects.vibrate()
                            move { resume(v.turn.round, effects.nowMs()) }
                        },
                        modifier = Modifier.fillMaxWidth().semantics {
                            contentDescription = "Continue round for ${holder.name}"
                        },
                    )
                }

                Phase.LIVE -> {
                    RoundHeading(v)
                    Heading("${holder.name}'s turn")
                    Body("Give a fitting answer nobody has used this round, then pass.")
                    val prompt = v.prompt
                    if (prompt != null) {
                        Text(
                            prompt.text,
                            Modifier.semantics { contentDescription = "Prompt: ${prompt.text}" },
                            style = BaziloTheme.typography.headline,
                            color = BaziloTheme.colors.text,
                        )
                        Body("Words: ${prompt.difficulty.label} · Theme: ${prompt.theme.label}")
                    }
                    BaziloPrimaryButton(
                        "Pass to next player",
                        onClick = {
                            effects.sound(GameEffects.Cue.TAP)
                            move { pass(v.turn, effects.nowMs()) }
                        },
                        modifier = Modifier.fillMaxWidth().semantics {
                            contentDescription = "Pass from ${holder.name} to the next player"
                        },
                    )
                }

                Phase.RECAP, Phase.FINISHED -> {
                    RoundStopped(v)
                    if (v.phase == Phase.RECAP) {
                        BaziloPrimaryButton(
                            "Next round",
                            onClick = { move { next(v.turn.round) } },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }

    /** Final standings under the shared winners headline (lowest marks win). */
    @Composable
    override fun Results(session: GameSession) {
        val v = (session as TimeBombSession).game.view()
        Column(verticalArrangement = Arrangement.spacedBy(BaziloSpacing.md)) {
            Heading("Standings")
            Standings(v)
        }
    }
}

@Composable
private fun RoundStopped(v: View) {
    val marked = v.holder
    RoundHeading(v)
    Heading("Round stopped — ${marked.name} received a mark")
    Body("The fuse ran out while ${marked.name} held the turn. No one is eliminated.")
    Heading("Standings")
    Standings(v)
}

@Composable
private fun Standings(v: View) {
    v.standings.forEach { standing ->
        val markWord = if (standing.marks == 1) "mark" else "marks"
        Body("${standing.label}: ${standing.marks} $markWord")
    }
}

@Composable
private fun RoundHeading(v: View) = Text(
    "Round ${v.turn.round}",
    style = BaziloTheme.typography.eyebrow,
    color = BaziloTheme.colors.textMuted,
)

@Composable
private fun Screen(content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = BaziloScreen.paddingInline, vertical = BaziloSpacing.lg),
    verticalArrangement = Arrangement.spacedBy(BaziloSpacing.md),
    content = content,
)

@Composable
private fun Heading(text: String) = Text(text, Modifier.semantics { heading() }, style = BaziloTheme.typography.title, color = BaziloTheme.colors.text)

@Composable
private fun Body(text: String) = Text(text, style = BaziloTheme.typography.body, color = BaziloTheme.colors.text)

package app.bazilo.games.pantomime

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
import app.bazilo.ui.component.BaziloSecondaryButton
import app.bazilo.ui.game.GameEffects
import app.bazilo.ui.game.GameUi
import app.bazilo.ui.theme.BaziloIllustration
import app.bazilo.ui.theme.BaziloScreen
import app.bazilo.ui.theme.BaziloSpacing
import app.bazilo.ui.theme.BaziloTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/** Every phase of docs/games/pantomime/state-machine.md. The only place the engine's moves are called. */
object PantomimeUi : GameUi {
    override val gameId = PantomimeGame.metadata.id

    @Composable
    override fun Cover(modifier: Modifier) {
        Box(modifier.background(BaziloIllustration.pink), contentAlignment = Alignment.Center) {
            Text("!", style = BaziloTheme.typography.display, color = BaziloIllustration.eyeInk)
        }
    }

    @Composable
    override fun Play(session: GameSession, onChange: (GameSession) -> Unit, effects: GameEffects) {
        val s = session as PantomimeSession
        val v = s.game.view()
        val names = s.game.settings().players.associate { it.id to it.name } +
            s.game.settings().teams.associate { it.id to it.name }
        val seat = v.seat
        val actorName = seat?.let { names.getValue(it.actor) }.orEmpty()
        val guesserName = seat?.let { names.getValue(it.guesser) }.orEmpty()
        val current by rememberUpdatedState(s)

        fun publish(next: PantomimeSession) = onChange(next)

        fun live(block: Pantomime.() -> Pantomime): Pantomime {
            val base = if (current.game.view().paused) current.game.resume() else current.game
            return base.block()
        }

        // Sample the host clock while acting so expiry settles without a tap. Show remaining time.
        LaunchedEffect(v.phase, v.turn, v.paused) {
            if (v.phase != Phase.ACTING || v.paused) return@LaunchedEffect
            while (isActive) {
                delay(200)
                val latest = current
                val view = latest.game.view()
                if (view.phase != Phase.ACTING || view.paused) break
                val now = effects.nowMs()
                val next = latest.flush(now)
                if (next.game !== latest.game) publish(next)
            }
        }

        Screen {
            when (v.phase) {
                Phase.HANDOFF -> {
                    TurnHeading(v)
                    Heading("Pass the phone to $actorName")
                    Body(
                        "$actorName acts. Only $guesserName may guess. Everyone else watches without giving clues.",
                    )
                    BaziloPrimaryButton(
                        "I'm $actorName: reveal the scene",
                        onClick = {
                            effects.vibrate()
                            publish(PantomimeSession(live { reveal(v.turn, seat!!.actor) }))
                        },
                        modifier = Modifier.fillMaxWidth().semantics {
                            contentDescription = "Reveal the scene for $actorName"
                        },
                    )
                }

                Phase.PRIVATE -> {
                    TurnHeading(v)
                    Heading("$actorName, your scene")
                    Body("Read privately. The clock does not run yet. $guesserName will guess.")
                    val prompt = v.prompt
                    if (prompt != null) {
                        Text(
                            prompt.text,
                            Modifier.semantics { contentDescription = "Scene: ${prompt.text}" },
                            style = BaziloTheme.typography.headline,
                            color = BaziloTheme.colors.text,
                        )
                        Body("Theme: ${prompt.theme.label} · Difficulty: ${prompt.difficulty.label}")
                    }
                    BaziloPrimaryButton(
                        "Start acting",
                        onClick = {
                            effects.vibrate()
                            val now = effects.nowMs()
                            publish(PantomimeSession(live { startActing(v.turn) }, actingAnchorMs = now))
                        },
                        modifier = Modifier.fillMaxWidth().semantics {
                            contentDescription = "Hide the scene and start the clock for $actorName"
                        },
                    )
                    BaziloSecondaryButton(
                        "Pass this scene",
                        onClick = {
                            effects.sound(GameEffects.Cue.TAP)
                            publish(PantomimeSession(live { pass(v.turn) }))
                        },
                        modifier = Modifier.fillMaxWidth().semantics {
                            contentDescription = "Pass without acting"
                        },
                    )
                }

                Phase.ACTING -> {
                    TurnHeading(v)
                    Heading("$actorName is acting")
                    Body("$guesserName may guess freely. Mime only — no speech or sounds from the actor.")
                    val secondsLeft = (v.remainingMs + 999) / 1000
                    Text(
                        "$secondsLeft s left",
                        Modifier.semantics { contentDescription = "$secondsLeft seconds remaining" },
                        style = BaziloTheme.typography.display,
                        color = BaziloTheme.colors.text,
                    )
                    BaziloPrimaryButton(
                        "Correct",
                        onClick = {
                            effects.sound(GameEffects.Cue.SUCCESS)
                            val flushed = current.flush(effects.nowMs())
                            if (flushed.game.view().phase != Phase.ACTING) {
                                publish(flushed)
                            } else {
                                publish(PantomimeSession(flushed.game.correct(v.turn)))
                            }
                        },
                        modifier = Modifier.fillMaxWidth().semantics {
                            contentDescription = "Mark the guess correct for $actorName"
                        },
                    )
                    BaziloSecondaryButton(
                        "Pass",
                        onClick = {
                            effects.sound(GameEffects.Cue.TAP)
                            val flushed = current.flush(effects.nowMs())
                            if (flushed.game.view().phase != Phase.ACTING) {
                                publish(flushed)
                            } else {
                                publish(PantomimeSession(flushed.game.pass(v.turn)))
                            }
                        },
                        modifier = Modifier.fillMaxWidth().semantics {
                            contentDescription = "Pass this scene during acting"
                        },
                    )
                }

                Phase.RECAP, Phase.FINISHED -> {
                    Recap(v, names)
                    if (v.phase == Phase.RECAP) {
                        BaziloPrimaryButton(
                            if (v.turn < v.turns) "Next turn" else "See results",
                            onClick = { publish(PantomimeSession(live { advance(v.turn) })) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }

    /** Final standings under the shared winners headline. */
    @Composable
    override fun Results(session: GameSession) {
        val v = (session as PantomimeSession).game.view()
        val names = session.game.settings().players.associate { it.id to it.name } +
            session.game.settings().teams.associate { it.id to it.name }
        Column(verticalArrangement = Arrangement.spacedBy(BaziloSpacing.md)) {
            Heading("Standings")
            Scores(v, names)
        }
    }
}

@Composable
private fun Recap(v: View, names: Map<String, String>) {
    val seat = v.seat
    val actorName = seat?.let { names.getValue(it.actor) }.orEmpty()
    TurnHeading(v)
    val outcome = v.outcome
    Heading(
        when (outcome) {
            Outcome.CORRECT -> "Correct — ${seat?.let { names.getValue(it.scoringId) } ?: actorName} scores"
            Outcome.PASS -> "Passed — no point this turn"
            Outcome.TIMEOUT -> "Time's up — no point this turn"
            null -> "Turn over"
        },
    )
    if (seat != null) {
        Body("$actorName acted; ${names.getValue(seat.guesser)} guessed.")
    }
    Heading("Scores")
    Scores(v, names)
}

@Composable
private fun Scores(v: View, names: Map<String, String>) {
    v.scores.forEach { (id, score) ->
        val pointWord = if (score == 1) "point" else "points"
        Body("${names.getValue(id)}: $score $pointWord")
    }
}

@Composable
private fun TurnHeading(v: View) = Text(
    "Turn ${v.turn} of ${v.turns}",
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

package app.bazilo.games.bussen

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

/** Every stage/step of docs/games/bussen/state-machine.md. The only place the engine's moves are called. */
object BussenUi : GameUi {
    override val gameId = BussenGame.metadata.id

    @Composable
    override fun Cover(modifier: Modifier) {
        Box(modifier.background(BaziloIllustration.plum), contentAlignment = Alignment.Center) {
            Text("?", style = BaziloTheme.typography.display, color = BaziloIllustration.eyeInk)
        }
    }

    @Composable
    override fun Play(session: GameSession, onChange: (GameSession) -> Unit, effects: GameEffects) {
        val s = session as BussenSession
        val v = s.game.view()
        val names = s.game.roster.associate { it.id to it.name }
        val actorId = v.actor
        val actorName = actorId?.let(names::getValue).orEmpty()

        fun publish(next: Bussen) = onChange(BussenSession(next))

        fun act(move: Move) {
            val live = s.game
            publish(live.act(v.revision, v.actor, move))
        }

        Screen {
            when (v.step) {
                Step.COVERED -> CoveredGate(v, actorName) {
                    effects.vibrate()
                    publish(s.game.resume(actorId))
                }

                Step.HANDOFF -> {
                    StageHeading(v)
                    Heading("Pass to $actorName")
                    Body(
                        if (v.stage == Stage.BUS) {
                            "Only $actorName should look at the next screen. The bus reference stays private until they are ready."
                        } else {
                            "Only $actorName should look at the next screen."
                        },
                    )
                    BaziloPrimaryButton(
                        "I'm $actorName: ready",
                        onClick = {
                            effects.vibrate()
                            act(Move.OPEN)
                        },
                        modifier = Modifier.fillMaxWidth().semantics {
                            contentDescription = "Confirm identity for $actorName and open the private screen"
                        },
                    )
                }

                Step.CHOICE -> when (v.stage) {
                    Stage.DEAL -> DealChoice(v, actorName, ::act, effects)
                    Stage.PYRAMID -> PyramidChoice(v, ::act, effects)
                    Stage.BUS -> BusChoice(v, actorName, ::act, effects)
                    Stage.RESULTS -> Unit
                }

                Step.FEEDBACK -> when (v.stage) {
                    Stage.DEAL -> DealFeedback(v, actorName, ::act, effects)
                    Stage.PYRAMID -> PyramidFeedback(v, names, ::act, effects)
                    Stage.BUS -> BusFeedback(v, actorName, ::act, effects)
                    Stage.RESULTS -> Unit
                }

                Step.FINISHED -> ResultsBody(v, names, s.game.rules.stops)
            }
        }
    }

    /** Per-seat subtotals, remaining cards, and bus record under the shared ranking headline. */
    @Composable
    override fun Results(session: GameSession) {
        val s = session as BussenSession
        val v = s.game.view()
        val names = s.game.roster.associate { it.id to it.name }
        Column(verticalArrangement = Arrangement.spacedBy(BaziloSpacing.md)) {
            ResultsBody(v, names, s.game.rules.stops)
        }
    }
}

@Composable
private fun CoveredGate(v: View, actorName: String, onReady: () -> Unit) {
    StageHeading(v)
    if (v.actor != null) {
        Heading("Pass to $actorName")
        Body("Confirm you are $actorName before the private screen opens.")
        BaziloPrimaryButton(
            "I'm $actorName",
            onClick = onReady,
            modifier = Modifier.fillMaxWidth().semantics {
                contentDescription = "Confirm identity for $actorName"
            },
        )
    } else {
        Heading("Table ready?")
        Body("Everyone can see the next pyramid tile. Confirm when the table is ready.")
        BaziloPrimaryButton(
            "Table ready",
            onClick = onReady,
            modifier = Modifier.fillMaxWidth().semantics {
                contentDescription = "Confirm the table is ready for the pyramid"
            },
        )
    }
}

@Composable
private fun DealChoice(v: View, actorName: String, act: (Move) -> Unit, effects: GameEffects) {
    StageHeading(v)
    Heading("$actorName, question ${v.question}")
    Body(dealPrompt(v.question, v.references))
    ReferenceCards(v.references)
    ChoiceButtons(v.choices, act, effects)
}

@Composable
private fun DealFeedback(v: View, actorName: String, act: (Move) -> Unit, effects: GameEffects) {
    StageHeading(v)
    Heading(if (v.correct == true) "Correct" else "Miss")
    Body("$actorName drew ${v.reveal?.spoken() ?: "a card"}.")
    v.reveal?.let { CardLine(it) }
    ReferenceCards(v.references)
    if (v.correct == true) Body("+1 prediction point")
    ContinueButton(act, effects)
}

@Composable
private fun PyramidChoice(v: View, act: (Move) -> Unit, effects: GameEffects) {
    StageHeading(v)
    Heading("Pyramid row ${v.pyramidRow}")
    Body("Flip the next tile. Matching ranks leave every hand and score this row's value.")
    BaziloPrimaryButton(
        Move.FLIP.label,
        onClick = {
            effects.sound(GameEffects.Cue.TAP)
            act(Move.FLIP)
        },
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Flip the next pyramid card" },
    )
}

@Composable
private fun PyramidFeedback(v: View, names: Map<String, String>, act: (Move) -> Unit, effects: GameEffects) {
    StageHeading(v)
    Heading("Row ${v.pyramidRow} — ${v.reveal?.spoken() ?: "card"}")
    v.reveal?.let { CardLine(it) }
    if (v.awards.isEmpty()) {
        Body("No matches this tile.")
    } else {
        Heading("Awards")
        v.awards.forEach { (id, points) ->
            val pointWord = if (points == 1) "point" else "points"
            Body("${names.getValue(id)}: +$points $pointWord")
        }
    }
    ContinueButton(act, effects)
}

@Composable
private fun BusChoice(v: View, actorName: String, act: (Move) -> Unit, effects: GameEffects) {
    StageHeading(v)
    Heading("$actorName, stop ${v.stop}")
    Body("Higher or lower than your reference? Equal misses.")
    ReferenceCards(v.references)
    ChoiceButtons(v.choices, act, effects)
}

@Composable
private fun BusFeedback(v: View, actorName: String, act: (Move) -> Unit, effects: GameEffects) {
    StageHeading(v)
    Heading(if (v.correct == true) "Hit" else "Miss")
    Body("$actorName drew ${v.reveal?.spoken() ?: "a card"}.")
    v.reveal?.let { CardLine(it) }
    ContinueButton(act, effects)
}

@Composable
private fun ResultsBody(v: View, names: Map<String, String>, busStops: Int) {
    Heading("Standings")
    val riders = v.riders.toSet()
    v.standings.forEach { standing ->
        val name = names.getValue(standing.player.id)
        val bus = if (standing.player.id in riders) {
            "Bus ${standing.busHits}/$busStops hits."
        } else {
            "Did not ride."
        }
        Body(
            "$name: ${standing.predictions} prediction + ${standing.pyramid} pyramid = ${standing.points}. " +
                "${standing.remaining} cards left. $bus",
        )
    }
}

@Composable
private fun ChoiceButtons(choices: List<Move>, act: (Move) -> Unit, effects: GameEffects) {
    choices.forEach { move ->
        BaziloPrimaryButton(
            move.label,
            onClick = {
                effects.sound(GameEffects.Cue.TAP)
                act(move)
            },
            modifier = Modifier.fillMaxWidth().semantics {
                contentDescription = "Predict ${move.label}"
            },
        )
    }
}

@Composable
private fun ContinueButton(act: (Move) -> Unit, effects: GameEffects) {
    BaziloPrimaryButton(
        Move.NEXT.label,
        onClick = {
            effects.sound(GameEffects.Cue.TAP)
            act(Move.NEXT)
        },
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Continue" },
    )
}

@Composable
private fun ReferenceCards(cards: List<Card>) {
    if (cards.isEmpty()) return
    Heading("Your cards")
    cards.forEach { CardLine(it) }
}

@Composable
private fun CardLine(card: Card) {
    val spoken = card.spoken()
    Text(
        spoken,
        Modifier.semantics { contentDescription = spoken },
        style = BaziloTheme.typography.headline,
        color = BaziloTheme.colors.text,
    )
}

@Composable
private fun StageHeading(v: View) {
    val label = when (v.stage) {
        Stage.DEAL -> "Deal · question ${v.question}"
        Stage.PYRAMID -> "Pyramid · row ${v.pyramidRow}"
        Stage.BUS -> "Bus · stop ${v.stop}"
        Stage.RESULTS -> "Results"
    }
    Text(label, style = BaziloTheme.typography.eyebrow, color = BaziloTheme.colors.textMuted)
}

private fun dealPrompt(question: Int, references: List<Card>): String = when (question) {
    1 -> "Red (hearts or diamonds) or black (clubs or spades)?"

    2 -> {
        val ref = references.firstOrNull()?.spoken() ?: "your first card"
        "Higher or lower than $ref? Equal misses."
    }

    3 -> {
        if (references.size >= 2) {
            val low = references.minBy { it.rank }.spoken()
            val high = references.maxBy { it.rank }.spoken()
            "Strictly inside $low and $high, or strictly outside? Equal to either end misses."
        } else {
            "Strictly inside or outside your first two ranks? Equal to either end misses."
        }
    }

    else -> "Does the fourth card share a suit with any of your first three, or is it new? In exact-suit mode, name one suit."
}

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

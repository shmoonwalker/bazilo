package app.bazilo.games.outsider

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.bazilo.core.GameSession
import app.bazilo.ui.component.BaziloFilterChip
import app.bazilo.ui.component.BaziloPrimaryButton
import app.bazilo.ui.component.BaziloSecondaryButton
import app.bazilo.ui.game.GameEffects
import app.bazilo.ui.game.GameUi
import app.bazilo.ui.theme.BaziloIllustration
import app.bazilo.ui.theme.BaziloScreen
import app.bazilo.ui.theme.BaziloSpacing
import app.bazilo.ui.theme.BaziloTheme

/** Every phase of docs/games/outsider/state-machine.md. The only place the engine's moves are called. */
object OutsiderUi : GameUi {
    override val gameId = OutsiderGame.metadata.id

    @Composable
    override fun Cover(modifier: Modifier) {
        Box(modifier.background(BaziloIllustration.lavender), contentAlignment = Alignment.Center) {
            Text("?", style = BaziloTheme.typography.display, color = BaziloIllustration.eyeInk)
        }
    }

    @Composable
    override fun Play(session: GameSession, onChange: (GameSession) -> Unit, effects: GameEffects) {
        val s = session as OutsiderSession
        val v = s.game.publicView()
        val names = v.players.associate { it.id to it.name }
        val actor = v.actor
        val name = actor?.let(names::getValue).orEmpty()

        // A paused (or restored-while-paused) engine refuses moves; the host has already resumed play.
        fun move(next: Outsider.() -> OutsiderSession) = onChange((if (s.game.publicView().paused) s.game.resume() else s.game).next())
        fun reveal() = move {
            val opened = openPrivate(actor!!)
            effects.vibrate()
            OutsiderSession(opened.session, opened.view)
        }

        Screen {
            when (val card = s.card) {
                is PrivateView.Role -> {
                    Heading("$name, your card")
                    if (card.word != null) {
                        Body("The secret word is")
                        Text(card.word, style = BaziloTheme.typography.display, color = BaziloTheme.colors.text)
                    } else {
                        Text("You are the outsider", style = BaziloTheme.typography.headline, color = BaziloTheme.colors.text)
                        Body("You don't know the word. Listen to the clues and blend in.")
                    }
                    Body("Theme: ${v.theme.label}")
                    BaziloPrimaryButton("Hide and pass", onClick = { move { OutsiderSession(hideAndPass(actor!!)) } }, modifier = Modifier.fillMaxWidth())
                }

                is PrivateView.Ballot -> Ballot(name, card.candidates, names, s.game) { target ->
                    move { OutsiderSession(if (target == null) cover() else castVote(actor!!, target)) }
                }

                null -> when (v.phase) {
                    Phase.ROLE_PASS -> {
                        RoundHeading(v)
                        Heading("Pass the phone to $name")
                        Body("Only $name should look at the next screen.")
                        BaziloPrimaryButton("I'm $name: show my card", onClick = { reveal() }, modifier = Modifier.fillMaxWidth())
                    }

                    Phase.CLUES -> {
                        RoundHeading(v)
                        Heading("Clues: lap ${v.lap} of ${v.clueLaps}")
                        Body("$name, give a short clue about the word, or say \"pass\". Theme: ${v.theme.label}.")
                        BaziloPrimaryButton("Clue done / pass", onClick = { move { OutsiderSession(finishClue(actor!!)) } }, modifier = Modifier.fillMaxWidth())
                    }

                    Phase.DISCUSS -> {
                        RoundHeading(v)
                        Heading("Discuss")
                        Body("Which clue didn't fit? Talk it over, then vote in secret.")
                        BaziloPrimaryButton("Start the vote", onClick = { move { OutsiderSession(startVote()) } }, modifier = Modifier.fillMaxWidth())
                    }

                    Phase.VOTE_PASS -> {
                        RoundHeading(v)
                        Heading("Pass the phone to $name to vote")
                        Body("Only $name should look at the next screen.")
                        BaziloPrimaryButton("I'm $name: open my ballot", onClick = { reveal() }, modifier = Modifier.fillMaxWidth())
                    }

                    Phase.ROUND_RESULT, Phase.FINISHED -> {
                        RoundResult(v, names)
                        if (v.phase == Phase.ROUND_RESULT) {
                            BaziloPrimaryButton("Next round", onClick = { move { OutsiderSession(nextRound()) } }, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }

    /** The final round's reveal; the host finishes the game right after the last vote. */
    @Composable
    override fun Results(session: GameSession) {
        val v = (session as OutsiderSession).game.publicView()
        Column(verticalArrangement = Arrangement.spacedBy(BaziloSpacing.md)) { RoundResult(v, v.players.associate { it.id to it.name }) }
    }
}

/** The pending choice lives only here, keyed to the engine state, so pause or a new voter drops it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Ballot(name: String, candidates: List<String>, names: Map<String, String>, game: Outsider, onDone: (target: String?) -> Unit) {
    var choice by remember(game) { mutableStateOf<String?>(null) }
    Heading("$name, vote in secret")
    Body("Who is the outsider? Pick one player.")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(BaziloSpacing.xs), verticalArrangement = Arrangement.spacedBy(BaziloSpacing.xs)) {
        candidates.forEach { id -> BaziloFilterChip(names.getValue(id), selected = choice == id, onClick = { choice = id }) }
    }
    BaziloPrimaryButton(
        choice?.let { "Confirm vote for ${names.getValue(it)}" } ?: "Pick a player to vote",
        onClick = { onDone(choice) },
        modifier = Modifier.fillMaxWidth(),
        enabled = choice != null,
    )
    BaziloSecondaryButton("Hide without voting", onClick = { onDone(null) }, modifier = Modifier.fillMaxWidth())
}

/** Word, outsider, totals per suspect and points; never who voted for whom. */
@Composable
private fun RoundResult(v: PublicView, names: Map<String, String>) {
    val r = v.result ?: return
    val outsider = names.getValue(r.outsider)
    RoundHeading(v)
    Heading(
        when (r.verdict) {
            Verdict.CAUGHT -> "Caught! $outsider was the outsider."
            Verdict.WRONG_SUSPECT -> "$outsider escaped: the group picked someone else."
            Verdict.SPLIT -> "$outsider escaped: a tie for most votes."
        },
    )
    Body("The word was ${r.word}.")
    Heading("Votes")
    v.players.forEach { Body("${it.name}: ${r.tally.getValue(it.id)} ${if (r.tally.getValue(it.id) == 1) "vote" else "votes"}") }
    Heading("Scores")
    v.players.forEach { Body("${it.name}: ${v.scores.getValue(it.id)} (+${r.points.getValue(it.id)} this round)") }
}

@Composable
private fun RoundHeading(v: PublicView) = Text("Round ${v.round} of ${v.rounds}", style = BaziloTheme.typography.eyebrow, color = BaziloTheme.colors.textMuted)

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

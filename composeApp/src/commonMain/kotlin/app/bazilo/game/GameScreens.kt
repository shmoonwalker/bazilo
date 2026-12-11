package app.bazilo.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.bazilo.AppContainer
import app.bazilo.core.ActiveGame
import app.bazilo.core.GameDefinition
import app.bazilo.core.GameMetadata
import app.bazilo.core.GameStatus
import app.bazilo.core.Preferences
import app.bazilo.core.SessionLoad
import app.bazilo.core.SettingSpec
import app.bazilo.core.SettingValue
import app.bazilo.core.Settings
import app.bazilo.core.SetupError
import app.bazilo.core.StartResult
import app.bazilo.core.Store
import app.bazilo.core.Team
import app.bazilo.core.TeamMode
import app.bazilo.core.validateSetup
import app.bazilo.navigation.InterceptBack
import app.bazilo.navigation.NavActions
import app.bazilo.navigation.Placeholder
import app.bazilo.navigation.Route
import app.bazilo.party.funTeams
import app.bazilo.party.renameTeam
import app.bazilo.party.rerollTeamName
import app.bazilo.ui.component.BaziloDestination
import app.bazilo.ui.component.BaziloDialog
import app.bazilo.ui.component.BaziloFilterChip
import app.bazilo.ui.component.BaziloPrimaryButton
import app.bazilo.ui.component.BaziloSecondaryButton
import app.bazilo.ui.game.GameEffects
import app.bazilo.ui.table.SeatAvatar
import app.bazilo.ui.theme.BaziloComponents
import app.bazilo.ui.theme.BaziloShapes
import app.bazilo.ui.theme.BaziloSpacing
import app.bazilo.ui.theme.BaziloTheme
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import kotlin.random.Random

/** One saved game at a time, so session and result routes all use this ID. */
const val CURRENT = "current"

/** S06. */
@Composable
internal fun GameDetailsScreen(definition: GameDefinition, app: AppContainer, nav: NavActions) {
    val m = definition.metadata
    val favorites by remember { app.favorites.favorites }.collectAsState(emptyList())
    val favorite = m.id in favorites
    val scope = rememberCoroutineScope()
    Placeholder(m.name, m.shortDescription, onBack = nav::back) {
        app.ui(m.id)?.Cover(Modifier.fillMaxWidth().height(BaziloComponents.avatarLargeSize * 3).clip(BaziloShapes.card))
        Body(m.facts().joinToString(" · "))
        Body(m.fullDescription)
        BaziloFilterChip(
            label = if (favorite) "Favorite" else "Add to favorites",
            selected = favorite,
            onClick = { scope.launch { app.favorites.toggle(m.id) } },
        )
        BaziloSecondaryButton("Rules", onClick = { nav.push(Route.Instructions(m.id.value)) }, modifier = Modifier.fillMaxWidth())
        BaziloPrimaryButton("Set up", onClick = { nav.push(Route.Setup(m.id.value)) }, modifier = Modifier.fillMaxWidth())
    }
}

/** S07. From pause it offers no setup, and back returns to pause. */
@Composable
internal fun InstructionsScreen(definition: GameDefinition, fromPause: Boolean, nav: NavActions) {
    val m = definition.metadata
    val i = m.instructions
    Placeholder("How to play", m.name, onBack = nav::back) {
        Section("Goal")
        Body(i.objective)
        Section("Steps")
        i.steps.forEachIndexed { n, step -> Body("${n + 1}. $step") }
        if (i.examples.isNotEmpty()) {
            Section("Examples")
            i.examples.forEach { Body("• $it") }
        }
        Section("Winning")
        Body(i.winning)
        if (!fromPause) BaziloPrimaryButton("Set up", onClick = { nav.push(Route.Setup(m.id.value)) }, modifier = Modifier.fillMaxWidth())
    }
}

private val settingsSaver = MapSerializer(String.serializer(), SettingValue.serializer()).let { serializer ->
    Saver<Settings, String>(save = { Json.encodeToString(serializer, it) }, restore = { Json.decodeFromString(serializer, it) })
}

/** S08. Start goes through SessionService, which refuses an invalid setup; errors are shown inline. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SetupScreen(definition: GameDefinition, replay: Boolean, app: AppContainer, nav: NavActions) {
    val m = definition.metadata
    val party by remember { app.party.party }.collectAsState(null)
    var settings by rememberSaveable(stateSaver = settingsSaver) {
        mutableStateOf(definition.initialSettings(app.flow.lastPlayed?.takeIf { replay && it.first == m.id }?.second?.settings))
    }
    var teams by rememberSaveable(stateSaver = teamsSaver) { mutableStateOf(definition.initialTeams(app.flow.lastPlayed) { Random.nextLong().toULong().toString(36) }) }
    var askReplace by remember { mutableStateOf(false) }
    val sections = remember { SetupError.Section.entries.associateWith { BringIntoViewRequester() } }
    val scope = rememberCoroutineScope()
    val current = party ?: return
    val setup = definition.setupFrom(current, settings, teams)
    val errors = definition.validateSetup(setup)

    fun start(replace: Boolean) = scope.launch {
        when (val result = app.flow.start(definition, setup, replace)) {
            is StartResult.Started -> nav.replaceTop(Route.Gameplay(CURRENT))
            StartResult.ReplaceRequired -> askReplace = true
            is StartResult.Invalid -> sections.getValue(result.errors.first().section).bringIntoView()
        }
    }

    @Composable
    fun Errors(section: SetupError.Section) = errors.filter { it.section == section }.forEach { ErrorText(it.message) }

    Placeholder("Set up", m.name, onBack = nav::back) {
        if (m.players.teamsOnly) {
            Column(Modifier.bringIntoViewRequester(sections.getValue(SetupError.Section.TEAMS)), verticalArrangement = Arrangement.spacedBy(BaziloSpacing.sm)) {
                NamedTeams(teams, m.players.teams.teamCount) { teams = it }
                Errors(SetupError.Section.TEAMS)
            }
        }
        if (!m.players.teamsOnly) {
            Column(Modifier.bringIntoViewRequester(sections.getValue(SetupError.Section.PLAYERS)), verticalArrangement = Arrangement.spacedBy(BaziloSpacing.sm)) {
                Section("Players (${m.players.min}–${m.players.max})")
                if (current.players.isEmpty()) Body("Who's playing?")
                current.players.forEach { Body(it.name.ifBlank { "Unnamed player" }) }
                Errors(SetupError.Section.PLAYERS)
                BaziloSecondaryButton("Edit players", onClick = { nav.push(Route.Players(m.id.value)) }, modifier = Modifier.fillMaxWidth())
            }
        }
        val teamRules = m.players.teams
        if (teamRules.mode != TeamMode.NONE && !m.players.teamsOnly) {
            Column(Modifier.bringIntoViewRequester(sections.getValue(SetupError.Section.TEAMS)), verticalArrangement = Arrangement.spacedBy(BaziloSpacing.sm)) {
                Section(if (teamRules.mode == TeamMode.REQUIRED) "Teams" else "Teams (optional)")
                current.teams.forEach { Body("${it.name}: ${it.memberIds.size} players") }
                Errors(SetupError.Section.TEAMS)
                BaziloSecondaryButton("Edit teams", onClick = { nav.push(Route.Teams(m.id.value)) }, modifier = Modifier.fillMaxWidth())
            }
        }
        if (definition.settings.isNotEmpty()) {
            Column(Modifier.bringIntoViewRequester(sections.getValue(SetupError.Section.SETTINGS)), verticalArrangement = Arrangement.spacedBy(BaziloSpacing.sm)) {
                Section("Settings")
                definition.settings.forEach { spec ->
                    SettingControl(spec, settings[spec.key] ?: spec.default) { settings = settings + (spec.key to it) }
                }
                Errors(SetupError.Section.SETTINGS)
                BaziloSecondaryButton("Reset to defaults", onClick = { settings = definition.initialSettings() }, modifier = Modifier.fillMaxWidth())
            }
        }
        if (errors.isNotEmpty()) ErrorText("Fix the items above to start.")
        BaziloPrimaryButton("Start", onClick = { start(replace = false) }, modifier = Modifier.fillMaxWidth())
    }
    if (askReplace) {
        BaziloDialog(
            title = "Start a new game?",
            message = "This replaces your saved game.",
            confirmLabel = "Replace and start",
            dismissLabel = "Cancel",
            onConfirm = {
                askReplace = false
                start(replace = true)
            },
            onDismiss = { askReplace = false },
        )
    }
}

private val teamsSaver = ListSerializer(Team.serializer()).let { serializer ->
    Saver<List<Team>, String>(save = { Json.encodeToString(serializer, it) }, restore = { Json.decodeFromString(serializer, it) })
}

/** Teams-only games (PlayerRules.teamsOnly): how many teams, and their editable fun names. No players. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NamedTeams(teams: List<Team>, range: IntRange, onChange: (List<Team>) -> Unit) {
    Section("Teams")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(BaziloSpacing.xs), verticalArrangement = Arrangement.spacedBy(BaziloSpacing.xs)) {
        range.forEach { n ->
            BaziloFilterChip("$n teams", selected = teams.size == n, onClick = { onChange(funTeams(teams, n) { Random.nextLong().toULong().toString(36) }) })
        }
    }
    teams.forEach { team ->
        key(team.id) {
            var text by remember(team.name) { mutableStateOf(team.name) }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BaziloSpacing.xs)) {
                SeatAvatar(team.name.ifBlank { "?" }, team.colorIndex, 40.dp)
                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        text = it
                        onChange(renameTeam(teams, team.id, it))
                    },
                    modifier = Modifier.weight(1f),
                    label = { Text("Team name") },
                    singleLine = true,
                )
                BaziloSecondaryButton("New name", onClick = { onChange(rerollTeamName(teams, team.id, Random)) })
            }
        }
    }
}

/** Shared controls rendered from the game's [SettingSpec]s (FR-06). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingControl(spec: SettingSpec, value: SettingValue, onChange: (SettingValue) -> Unit) {
    when (spec) {
        is SettingSpec.IntSetting -> {
            val n = (value as? SettingValue.IntValue)?.value ?: spec.defaultValue
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BaziloSpacing.sm)) {
                Text("${spec.label}: $n", Modifier.weight(1f), style = BaziloTheme.typography.body, color = BaziloTheme.colors.text)
                BaziloSecondaryButton(
                    "−",
                    onClick = { onChange(SettingValue.IntValue(n - 1)) },
                    modifier = Modifier.semantics { contentDescription = "Decrease ${spec.label}" },
                    enabled = n > spec.range.first,
                )
                BaziloSecondaryButton(
                    "+",
                    onClick = { onChange(SettingValue.IntValue(n + 1)) },
                    modifier = Modifier.semantics { contentDescription = "Increase ${spec.label}" },
                    enabled = n < spec.range.last,
                )
            }
        }

        is SettingSpec.ChoiceSetting -> {
            Body(spec.label)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(BaziloSpacing.xs), verticalArrangement = Arrangement.spacedBy(BaziloSpacing.xs)) {
                spec.options.forEach { option ->
                    BaziloFilterChip(option.label, selected = value == SettingValue.Choice(option.value), onClick = { onChange(SettingValue.Choice(option.value)) })
                }
            }
        }

        is SettingSpec.ToggleSetting -> {
            val on = (value as? SettingValue.Toggle)?.value ?: spec.defaultValue
            BaziloFilterChip(spec.label, selected = on, onClick = { onChange(SettingValue.Toggle(!on)) })
        }
    }
}

/** S11: full screen, no tabs. Back and the Pause button both pause (and save) first. */
@Composable
internal fun GameplayScreen(app: AppContainer, nav: NavActions) {
    val game by app.flow.active.collectAsState()
    val active = game ?: return RestoreScreen(app, nav)
    val scope = rememberCoroutineScope()
    val pause: () -> Unit = {
        scope.launch {
            app.flow.pause()
            nav.push(Route.Pause(CURRENT))
        }
    }
    InterceptBack(pause)
    val effects = rememberGameEffects(app.preferences, app.nowMs)
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(BaziloSpacing.xs), horizontalArrangement = Arrangement.End) {
            BaziloSecondaryButton("Pause", onClick = pause)
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            app.ui(active.definition.metadata.id)?.Play(
                session = active.session,
                onChange = { session ->
                    // Undispatched: the move is applied before the next tap can read a stale session.
                    scope.launch(start = CoroutineStart.UNDISPATCHED) {
                        if (app.flow.play(session)) nav.replaceTop(Route.Results(CURRENT))
                    }
                },
                effects = effects,
            )
        }
    }
}

/** S12. */
@Composable
internal fun PauseScreen(app: AppContainer, nav: NavActions) {
    val game by app.flow.active.collectAsState()
    val active = game ?: return RestoreScreen(app, nav)
    val m = active.definition.metadata
    val scope = rememberCoroutineScope()
    var confirmRestart by remember { mutableStateOf(false) }
    var confirmExit by remember { mutableStateOf(false) }
    val exit: () -> Unit = {
        scope.launch {
            app.flow.exit()
            nav.leaveGame(BaziloDestination.Home)
        }
    }
    Placeholder("Paused", m.name) {
        BaziloPrimaryButton("Resume", onClick = nav::back, modifier = Modifier.fillMaxWidth())
        BaziloSecondaryButton("Rules", onClick = { nav.push(Route.Instructions(m.id.value, fromPause = true)) }, modifier = Modifier.fillMaxWidth())
        BaziloSecondaryButton("Restart", onClick = { confirmRestart = true }, modifier = Modifier.fillMaxWidth())
        if (m.resumable) {
            BaziloSecondaryButton("Save and exit", onClick = exit, modifier = Modifier.fillMaxWidth())
            BaziloSecondaryButton("Exit without saving", onClick = { confirmExit = true }, modifier = Modifier.fillMaxWidth())
        } else {
            Body("This game can't be saved. Exiting ends it.")
            BaziloSecondaryButton("Exit game", onClick = { confirmExit = true }, modifier = Modifier.fillMaxWidth())
        }
    }
    if (confirmRestart) {
        BaziloDialog(
            title = "Restart the game?",
            message = "You'll start again with the same players and settings. Progress in this game will be lost.",
            confirmLabel = "Restart",
            dismissLabel = "Cancel",
            onConfirm = {
                confirmRestart = false
                scope.launch { if (app.flow.restart() is StartResult.Started) nav.back() }
            },
            onDismiss = { confirmRestart = false },
        )
    }
    if (confirmExit) {
        BaziloDialog(
            title = "Exit without saving?",
            message = if (m.resumable) "This game won't be saved, so your progress will be lost." else "This game can't be resumed later, so your progress will be lost.",
            confirmLabel = "Exit game",
            dismissLabel = "Keep playing",
            onConfirm = {
                confirmExit = false
                scope.launch {
                    app.flow.quit()
                    nav.leaveGame(BaziloDestination.Home)
                }
            },
            onDismiss = { confirmExit = false },
        )
    }
}

/** S13. Leaving by any action, back included, clears the saved outcome. */
@Composable
internal fun ResultsScreen(app: AppContainer, nav: NavActions) {
    val game by app.flow.active.collectAsState()
    val active = game ?: return RestoreScreen(app, nav)
    val result = (active.session.status() as? GameStatus.Completed)?.result ?: return
    val summary = result.summary(active.setup)
    val m = active.definition.metadata
    val scope = rememberCoroutineScope()
    var leaving by remember { mutableStateOf(false) }
    fun leave(then: () -> Unit) {
        if (leaving) return // a second tap or back press while an ad is up must not navigate twice
        leaving = true
        scope.launch { app.leaveResults(then) }
    }
    InterceptBack { leave(nav::back) }
    Placeholder("Results", m.name) {
        Text(summary.headline, style = BaziloTheme.typography.titleLarge, color = BaziloTheme.colors.text)
        summary.lines.forEach { Body(it) }
        app.ui(m.id)?.Results(active.session)
        BaziloPrimaryButton("Play again", onClick = { leave { nav.replaceTop(Route.Setup(m.id.value, replayResultId = CURRENT)) } }, modifier = Modifier.fillMaxWidth())
        BaziloSecondaryButton("Another game", onClick = { leave { nav.leaveGame(BaziloDestination.Explore) } }, modifier = Modifier.fillMaxWidth())
        BaziloSecondaryButton("Home", onClick = { leave { nav.leaveGame(BaziloDestination.Home) } }, modifier = Modifier.fillMaxWidth())
    }
}

/** Resume entry (Home "Continue"): opens the saved game at its safe gate, or its results if it had finished. */
@Composable
internal fun ResumeScreen(app: AppContainer, nav: NavActions) {
    RestoreScreen(app, nav, onBack = nav::back) { game ->
        nav.replaceTop(if (game.session.isCompleted) Route.Results(CURRENT) else Route.Gameplay(CURRENT))
    }
}

/**
 * Loads the saved game. Also shown by gameplay, pause and results when the process was restarted
 * (navigation state survives, the in-memory game does not); those screens then redraw themselves.
 */
@Composable
private fun RestoreScreen(
    app: AppContainer,
    nav: NavActions,
    onBack: () -> Unit = { nav.leaveGame(BaziloDestination.Home) },
    onReady: (ActiveGame) -> Unit = {},
) {
    var load by remember { mutableStateOf<SessionLoad?>(null) }
    LaunchedEffect(Unit) { load = app.flow.load().also { if (it is SessionLoad.Ready) onReady(it.game) } }
    val problem = load?.problem { app.registry.find(it)?.metadata?.name } ?: return
    val scope = rememberCoroutineScope()
    Placeholder(problem.title, problem.message, onBack = onBack) {
        if (problem.canDiscard) {
            BaziloPrimaryButton(
                "Discard saved game",
                onClick = {
                    scope.launch {
                        app.flow.discard()
                        nav.leaveGame(BaziloDestination.Home)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Haptics honour the vibration preference. Sound is silent until assets ship. [nowMs] is the host clock. */
@Composable
private fun rememberGameEffects(preferences: Store<Preferences>, nowMs: () -> Long): GameEffects {
    val prefs by remember { preferences.data }.collectAsState(Preferences())
    val haptics = LocalHapticFeedback.current
    return remember(prefs, haptics, nowMs) {
        object : GameEffects {
            override fun sound(cue: GameEffects.Cue) = Unit
            override fun vibrate() {
                if (prefs.vibration) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }

            override fun nowMs() = nowMs()
        }
    }
}

/** "2–6 players · 1–5 min · Easy · Individual · Speed & reaction". */
internal fun GameMetadata.facts(): List<String> = listOf(
    "${players.min}–${players.max} players",
    "${durationMinutes.first}–${durationMinutes.last} min",
    difficulty.label(),
    format.label(),
) + categories.map { it.label() }

private fun Enum<*>.label() = name.split('_').joinToString(" & ") { it.lowercase() }.replaceFirstChar { it.uppercase() }

@Composable
private fun Section(text: String) = Text(text, Modifier.semantics { heading() }, style = BaziloTheme.typography.title, color = BaziloTheme.colors.text)

@Composable
private fun Body(text: String) = Text(text, style = BaziloTheme.typography.body, color = BaziloTheme.colors.text)

@Composable
private fun ErrorText(text: String) = Text(text, style = BaziloTheme.typography.body, color = BaziloTheme.colors.error.foreground)

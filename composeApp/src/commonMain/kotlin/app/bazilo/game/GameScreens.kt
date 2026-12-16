package app.bazilo.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.bazilo.AppContainer
import app.bazilo.core.ActiveGame
import app.bazilo.core.GameDefinition
import app.bazilo.core.GameMetadata
import app.bazilo.core.GameResult
import app.bazilo.core.GameSetup
import app.bazilo.core.GameStatus
import app.bazilo.core.Preferences
import app.bazilo.core.SessionLoad
import app.bazilo.core.SettingSpec
import app.bazilo.core.SettingValue
import app.bazilo.core.Settings
import app.bazilo.core.SetupError
import app.bazilo.core.StartResult
import app.bazilo.core.Team
import app.bazilo.core.TeamMode
import app.bazilo.core.toggleMute
import app.bazilo.core.validateSetup
import app.bazilo.countLabel
import app.bazilo.games.pantomime.Kind
import app.bazilo.games.pantomime.PantomimeGame
import app.bazilo.games.pantomime.pantomimeShuffleTeamLimit
import app.bazilo.games.pantomime.shufflePantomimePlayers
import app.bazilo.navigation.InterceptBack
import app.bazilo.navigation.NavActions
import app.bazilo.navigation.Placeholder
import app.bazilo.navigation.Route
import app.bazilo.party.defaultPlayerName
import app.bazilo.party.displayName
import app.bazilo.party.funTeams
import app.bazilo.party.renameTeam
import app.bazilo.party.rerollTeamName
import app.bazilo.party.teamName
import app.bazilo.ui.GameStats
import app.bazilo.ui.art
import app.bazilo.ui.audio.LocalAudio
import app.bazilo.ui.audio.Sound
import app.bazilo.ui.component.BaziloDestination
import app.bazilo.ui.component.BaziloDialog
import app.bazilo.ui.component.BaziloFilterChip
import app.bazilo.ui.component.BaziloIcon
import app.bazilo.ui.component.BaziloIconButton
import app.bazilo.ui.component.BaziloPrimaryButton
import app.bazilo.ui.component.BaziloSecondaryButton
import app.bazilo.ui.game.GameEffects
import app.bazilo.ui.sharedArt
import app.bazilo.ui.table.AddSeat
import app.bazilo.ui.table.CardInk
import app.bazilo.ui.table.Confetti
import app.bazilo.ui.table.GameArtwork
import app.bazilo.ui.table.OnFelt
import app.bazilo.ui.table.OnFeltMuted
import app.bazilo.ui.table.PictureButton
import app.bazilo.ui.table.PictureSteps
import app.bazilo.ui.table.PictureToggle
import app.bazilo.ui.table.Podium
import app.bazilo.ui.table.PodiumEntry
import app.bazilo.ui.table.RoundHeader
import app.bazilo.ui.table.SeatAvatar
import app.bazilo.ui.table.SeatGroup
import app.bazilo.ui.table.SeatTag
import app.bazilo.ui.table.StatChip
import app.bazilo.ui.table.TableGlyph
import app.bazilo.ui.table.TableIcon
import app.bazilo.ui.table.TableSheet
import app.bazilo.ui.table.felt
import app.bazilo.ui.table.seatColors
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

/** S06: hero art, player count and time as icons, how to play in three pictures, and a big Play. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GameDetailsScreen(definition: GameDefinition, app: AppContainer, nav: NavActions) {
    val m = definition.metadata
    val favorites by remember { app.favorites.favorites }.collectAsState(emptyList())
    val favorite = m.id in favorites
    val scope = rememberCoroutineScope()
    Placeholder(
        m.name,
        m.shortDescription,
        onBack = nav::back,
        topBar = {
            GameArtwork(m.id.art, Modifier.sharedArt(m.id).fillMaxWidth().height(220.dp).clip(RoundedCornerShape(32.dp)))
            Title(m.name)
        },
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(BaziloSpacing.xs), verticalArrangement = Arrangement.spacedBy(BaziloSpacing.xs)) {
            GameStats(m)
            StatChip(TableIcon.LEVEL, m.difficulty.label(), "${m.difficulty.label()} to learn")
        }
        PictureSteps(listOf(TableIcon.PLAYERS to "Gather round", TableIcon.PHONE to "Pass the phone", TableIcon.STAR to "Take a bow"))
        BaziloFilterChip(
            label = if (favorite) "Favorite" else "Add to favorites",
            selected = favorite,
            onClick = { scope.launch { app.favorites.toggle(m.id) } },
        )
        BaziloSecondaryButton("Rules", onClick = { nav.push(Route.Instructions(m.id.value)) }, modifier = Modifier.fillMaxWidth())
        BaziloPrimaryButton("Play", onClick = { nav.push(Route.Setup(m.id.value)) }, modifier = Modifier.fillMaxWidth().heightIn(min = BigButton))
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
    val isPantomime = definition == PantomimeGame
    val party by remember { app.party.party }.collectAsState(null)
    var settings by rememberSaveable(stateSaver = settingsSaver) {
        val previous = app.flow.lastPlayed?.takeIf { replay && it.first == m.id }?.second?.settings
        mutableStateOf(definition.initialSettings(if (isPantomime) previous?.minus("rounds") else previous))
    }
    var teams by rememberSaveable(stateSaver = teamsSaver) { mutableStateOf(definition.initialTeams(app.flow.lastPlayed) { Random.nextLong().toULong().toString(36) }) }
    var shuffleTeams by rememberSaveable { mutableStateOf(false) }
    var rosterText by rememberSaveable { mutableStateOf("") }
    var shuffleCount by rememberSaveable { mutableStateOf(2) }
    var shuffleSeed by rememberSaveable { mutableStateOf(Random.nextLong()) }
    var shuffledTeamNames by rememberSaveable(stateSaver = teamsSaver) { mutableStateOf(emptyList()) }
    val roster = remember(rosterText) { rosterText.lineSequence().map(String::trim).filter(String::isNotEmpty).toList() }
    val teamLimit = pantomimeShuffleTeamLimit(roster.size)
    val canShuffle = shuffleCount <= teamLimit
    val groups = remember(roster, shuffleCount, shuffleSeed) {
        if (canShuffle) shufflePantomimePlayers(roster, shuffleCount, Random(shuffleSeed)) else emptyList()
    }
    var askReplace by remember { mutableStateOf(false) }
    val sections = remember { SetupError.Section.entries.associateWith { BringIntoViewRequester() } }
    val scope = rememberCoroutineScope()
    val current = party ?: return
    val shuffledTeams = List(groups.size) { i ->
        shuffledTeamNames.getOrNull(i) ?: Team("shuffle-$i", if (i < 26) "Team ${'A' + i}" else "Team ${i + 1}", i, emptyList())
    }
    val setupTeams = if (shuffleTeams) shuffledTeams else teams
    val setup = definition.setupFrom(current, settings, setupTeams)
    // Too few names to shuffle into two teams: ask for names, not for a team count.
    val errors = definition.validateSetup(setup).let { all ->
        if (!shuffleTeams || groups.isNotEmpty()) all
        else listOf(SetupError(SetupError.Section.TEAMS, "Add at least four names, one per line.")) + all.filter { it.section != SetupError.Section.TEAMS }
    }

    fun start(replace: Boolean) = scope.launch {
        when (val result = app.flow.start(definition, setup, replace)) {
            is StartResult.Started -> nav.replaceTop(Route.Gameplay(CURRENT))
            StartResult.ReplaceRequired -> askReplace = true
            is StartResult.Invalid -> sections.getValue(result.errors.first().section).bringIntoView()
        }
    }

    @Composable
    fun Errors(section: SetupError.Section) = errors.filter { it.section == section }.forEach { ErrorText(it.message) }

    val add: () -> Unit = { scope.launch { app.party.addPlayer(defaultPlayerName(current.players)) } }
    Placeholder(
        "Set up",
        onBack = nav::back,
        // Always on screen, and visibly off (with the first reason) until the setup is valid.
        bottomBar = {
            errors.firstOrNull()?.let { ErrorText(it.message) }
            BaziloPrimaryButton(
                "Start",
                onClick = { start(replace = false) },
                modifier = Modifier.fillMaxWidth().heightIn(min = BigButton),
                enabled = errors.isEmpty(),
            )
        },
        topBar = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BaziloSpacing.md)) {
                GameArtwork(m.id.art, Modifier.size(64.dp).clip(RoundedCornerShape(18.dp)))
                Column {
                    Title("Set up")
                    Text(m.name, style = BaziloTheme.typography.body, color = BaziloTheme.colors.textMuted)
                }
            }
        },
    ) {
        if (m.players.teamsOnly) {
            Column(Modifier.bringIntoViewRequester(sections.getValue(SetupError.Section.TEAMS)), verticalArrangement = Arrangement.spacedBy(BaziloSpacing.sm)) {
                if (isPantomime) {
                    Section("How to make teams")
                    Row(horizontalArrangement = Arrangement.spacedBy(BaziloSpacing.sm)) {
                        BaziloFilterChip("Make teams", selected = !shuffleTeams, onClick = { shuffleTeams = false })
                        BaziloFilterChip("Shuffle us", selected = shuffleTeams, onClick = { shuffleTeams = true })
                    }
                }
                if (shuffleTeams) {
                    OutlinedTextField(
                        value = rosterText,
                        onValueChange = { value ->
                            rosterText = value
                            val players = value.lineSequence().count { it.isNotBlank() }
                            shuffleCount = minOf(shuffleCount, maxOf(2, pantomimeShuffleTeamLimit(players)))
                            shuffleSeed = Random.nextLong()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Player names") },
                        supportingText = { Text("One name per line · ${roster.size} players") },
                        minLines = 4,
                        maxLines = 8,
                    )
                    TeamCountStepper(shuffleCount, canIncrease = shuffleCount < teamLimit) {
                        shuffleCount = it
                        shuffleSeed = Random.nextLong()
                    }
                    if (groups.isNotEmpty()) {
                        shuffledTeams.forEachIndexed { index, team ->
                            EditableTeam(
                                team,
                                onRename = {
                                    val existing = shuffledTeamNames
                                    val all = shuffledTeams + existing.drop(shuffledTeams.size)
                                    shuffledTeamNames = renameTeam(all, team.id, it)
                                },
                            )
                            Body(groups[index].joinToString(", "))
                        }
                        BaziloSecondaryButton("Shuffle again", onClick = { shuffleSeed = Random.nextLong() })
                    }
                } else {
                    NamedTeams(teams, m.players.teams.teamCount, useStepper = isPantomime) { teams = it }
                }
                Errors(SetupError.Section.TEAMS)
            }
        } else {
            Column(Modifier.bringIntoViewRequester(sections.getValue(SetupError.Section.PLAYERS)), verticalArrangement = Arrangement.spacedBy(BaziloSpacing.sm)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Section("Players", Modifier.weight(1f))
                    StatChip(
                        TableIcon.PLAYERS,
                        "${current.players.size} · ${m.players.min}–${m.players.max}",
                        "${current.players.size} players, ${m.players.min} to ${m.players.max} can play",
                    )
                }
                if (current.players.isEmpty()) Body("Who's playing?")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(BaziloSpacing.xs), verticalArrangement = Arrangement.spacedBy(BaziloSpacing.sm)) {
                    current.players.forEach { SeatTag(displayName(it), it.colorIndex) }
                    AddSeat(add, enabled = current.players.size < m.players.max)
                }
                Errors(SetupError.Section.PLAYERS)
                BaziloSecondaryButton("Edit players", onClick = { nav.push(Route.Players(m.id.value)) }, modifier = Modifier.fillMaxWidth())
            }
        }
        val teamRules = m.players.teams
        if (teamRules.mode != TeamMode.NONE && !m.players.teamsOnly) {
            Column(Modifier.bringIntoViewRequester(sections.getValue(SetupError.Section.TEAMS)), verticalArrangement = Arrangement.spacedBy(BaziloSpacing.sm)) {
                Section(if (teamRules.mode == TeamMode.REQUIRED) "Teams" else "Teams (optional)")
                current.teams.forEach { team ->
                    SeatGroup(teamName(team, current.teams), team.colorIndex) {
                        current.players.filter { it.id in team.memberIds }.forEach { SeatTag(displayName(it), it.colorIndex, size = 40.dp) }
                    }
                }
                Errors(SetupError.Section.TEAMS)
                BaziloSecondaryButton("Edit teams", onClick = { nav.push(Route.Teams(m.id.value)) }, modifier = Modifier.fillMaxWidth())
            }
        }
        if (definition.settings.isNotEmpty()) {
            Column(Modifier.bringIntoViewRequester(sections.getValue(SetupError.Section.SETTINGS)), verticalArrangement = Arrangement.spacedBy(BaziloSpacing.sm)) {
                Section("Settings")
                definition.settings.filter { spec ->
                    !isPantomime || spec.key != "speedMinutes" || settings["kind"] == SettingValue.Choice(Kind.SPEED.name)
                }.forEach { spec ->
                    SettingControl(
                        spec,
                        settings[spec.key] ?: spec.default,
                        zeroMeansUnselected = isPantomime && spec.key == "rounds",
                    ) { settings = settings + (spec.key to it) }
                }
                Errors(SetupError.Section.SETTINGS)
                BaziloSecondaryButton("Reset to defaults", onClick = { settings = definition.initialSettings() }, modifier = Modifier.fillMaxWidth())
            }
        }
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
private fun NamedTeams(teams: List<Team>, range: IntRange, useStepper: Boolean, onChange: (List<Team>) -> Unit) {
    fun resize(n: Int) = onChange(funTeams(teams, n) { Random.nextLong().toULong().toString(36) })
    if (useStepper) {
        TeamCountStepper(teams.size, canIncrease = true, onChange = ::resize)
    } else {
        Section("Teams")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(BaziloSpacing.xs), verticalArrangement = Arrangement.spacedBy(BaziloSpacing.xs)) {
            range.forEach { n ->
                BaziloFilterChip("$n teams", selected = teams.size == n, onClick = { resize(n) })
            }
        }
    }
    teams.forEach { team ->
        EditableTeam(
            team,
            onRename = { onChange(renameTeam(teams, team.id, it)) },
            onReroll = { onChange(rerollTeamName(teams, team.id, Random)) },
        )
    }
}

@Composable
private fun TeamCountStepper(count: Int, canIncrease: Boolean, onChange: (Int) -> Unit) {
    Section("Teams")
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BaziloSpacing.sm)) {
        BaziloSecondaryButton(
            "−",
            onClick = { onChange(count - 1) },
            modifier = Modifier.semantics { contentDescription = "Decrease team count" },
            enabled = count > 2,
        )
        Text("$count teams", Modifier.weight(1f), textAlign = TextAlign.Center)
        BaziloSecondaryButton(
            "+",
            onClick = { onChange(count + 1) },
            modifier = Modifier.semantics { contentDescription = "Increase team count" },
            enabled = canIncrease,
        )
    }
}

@Composable
private fun EditableTeam(team: Team, onRename: (String) -> Unit, onReroll: (() -> Unit)? = null) {
    key(team.id) {
        var text by remember(team.name) { mutableStateOf(team.name) }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BaziloSpacing.xs)) {
            SeatAvatar(team.name.ifBlank { "?" }, team.colorIndex, 40.dp)
            OutlinedTextField(
                value = text,
                onValueChange = {
                    text = it
                    onRename(it)
                },
                modifier = Modifier.weight(1f),
                label = { Text("Team name") },
                singleLine = true,
            )
            if (onReroll != null) BaziloSecondaryButton("New name", onClick = onReroll)
        }
    }
}

/** Shared controls rendered from the game's [SettingSpec]s (FR-06): a big counter, or pictures to pick. */
@Composable
private fun SettingControl(spec: SettingSpec, value: SettingValue, zeroMeansUnselected: Boolean, onChange: (SettingValue) -> Unit) {
    val colors = BaziloTheme.colors
    when (spec) {
        is SettingSpec.IntSetting -> {
            val n = (value as? SettingValue.IntValue)?.value ?: spec.defaultValue
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(colors.surface).padding(BaziloSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BaziloSpacing.sm),
            ) {
                Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                    Text(spec.label, style = BaziloTheme.typography.label, color = colors.textMuted)
                    Text(if (zeroMeansUnselected && n == 0) "Choose" else "$n", style = BaziloTheme.typography.headline.copy(fontWeight = FontWeight.ExtraBold), color = colors.text)
                }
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
            Text(spec.label, style = BaziloTheme.typography.label, color = colors.textMuted)
            spec.options.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BaziloSpacing.sm)) {
                    row.forEach { option ->
                        val selected = value == SettingValue.Choice(option.value)
                        // A radio dot, not stars: options are not always easy-to-hard.
                        val tone = if (selected) colors.onPrimary else colors.primary
                        PictureToggle(option.label, selected, onClick = { onChange(SettingValue.Choice(option.value)) }, modifier = Modifier.weight(1f)) {
                            Box(Modifier.size(22.dp).border(2.5.dp, tone, CircleShape).padding(5.dp).clip(CircleShape).background(if (selected) tone else Color.Transparent))
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        is SettingSpec.ToggleSetting -> {
            val on = (value as? SettingValue.Toggle)?.value ?: spec.defaultValue
            PictureToggle(spec.label, on, onClick = { onChange(SettingValue.Toggle(!on)) }, modifier = Modifier.fillMaxWidth(), radio = false) {
                TableGlyph(TableIcon.STAR, if (on) colors.onPrimary else colors.primary, size = 24.dp)
            }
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
    val effects = rememberGameEffects(app.nowMs)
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

/** S12: a sheet over the paused table, everyone still seated. Resume is the big one. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PauseScreen(app: AppContainer, nav: NavActions) {
    val game by app.flow.active.collectAsState()
    val active = game ?: return RestoreScreen(app, nav)
    val m = active.definition.metadata
    val preferences by app.preferences.data.collectAsState(initial = Preferences())
    val muted = !preferences.sound && !preferences.music
    val scope = rememberCoroutineScope()
    var confirmRestart by remember { mutableStateOf(false) }
    var confirmExit by remember { mutableStateOf(false) }
    val exit: () -> Unit = {
        scope.launch {
            app.flow.exit()
            nav.leaveGame(BaziloDestination.Home)
        }
    }
    val ink = BaziloTheme.colors.onPrimaryContainer
    Box(Modifier.fillMaxSize().background(BaziloTheme.colors.background)) {
        Column(
            Modifier.fillMaxSize().padding(12.dp).felt().padding(top = 24.dp, bottom = SheetRoom),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(BaziloSpacing.md, Alignment.CenterVertically),
        ) {
            RoundHeader("Paused", "paused") { TableGlyph(TableIcon.PAUSE, CardInk, size = 28.dp) }
            GameArtwork(m.id.art, Modifier.size(128.dp).clip(RoundedCornerShape(28.dp)))
            Text(m.name, style = BaziloTheme.typography.title, color = OnFeltMuted)
            // Everyone still at the table, waiting.
            FlowRow(
                Modifier.padding(horizontal = BaziloSpacing.md),
                horizontalArrangement = Arrangement.spacedBy(BaziloSpacing.xs, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(BaziloSpacing.sm),
            ) {
                active.setup.players.forEach { SeatTag(displayName(it), it.colorIndex, size = 44.dp, ink = OnFelt) }
            }
        }
        TableSheet(Modifier.align(Alignment.BottomCenter)) {
            BaziloPrimaryButton("Resume", onClick = {
                app.flow.resume()
                nav.back()
            }, modifier = Modifier.fillMaxWidth().heightIn(min = BigButton))
            Row(horizontalArrangement = Arrangement.spacedBy(BaziloSpacing.sm)) {
                PictureButton("Rules", onClick = { nav.push(Route.Instructions(m.id.value, fromPause = true)) }, modifier = Modifier.weight(1f)) {
                    TableGlyph(TableIcon.BOOK, ink, size = 32.dp)
                }
                PictureButton("Restart", onClick = { confirmRestart = true }, modifier = Modifier.weight(1f)) { TableGlyph(TableIcon.RESTART, ink, size = 32.dp) }
                if (m.resumable) PictureButton("Save and exit", onClick = exit, modifier = Modifier.weight(1f)) { TableGlyph(TableIcon.SAVE, ink, size = 32.dp) }
            }
            if (m.resumable) {
                BaziloSecondaryButton("Exit without saving", onClick = { confirmExit = true }, modifier = Modifier.fillMaxWidth())
            } else {
                Body("This game can't be saved. Exiting ends it.")
                BaziloSecondaryButton("Exit game", onClick = { confirmExit = true }, modifier = Modifier.fillMaxWidth())
            }
        }
        BaziloIconButton(
            icon = if (muted) BaziloIcon.SpeakerOff else BaziloIcon.Speaker,
            contentDescription = if (muted) "Unmute" else "Mute",
            onClick = { scope.launch { app.preferences.update { it.toggleMute() } } },
            sound = Sound.TAP_SOFT,
            modifier = Modifier.align(Alignment.TopEnd).padding(BaziloSpacing.sm),
        )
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
    val podium = podiumOf(result, active.setup)
    val audio = LocalAudio.current
    LaunchedEffect(podium.isNotEmpty()) {
        if (podium.isNotEmpty()) {
            audio.play(Sound.CHEER)
            audio.play(Sound.POP)
        }
    }
    val celebrate = podium.isEmpty() && (result as? GameResult.Cooperative)?.success != false && result != GameResult.NoScore
    Box(Modifier.fillMaxSize()) {
        Placeholder(
            "Results",
            topBar = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BaziloSpacing.md)) {
                    GameArtwork(m.id.art, Modifier.size(64.dp).clip(RoundedCornerShape(18.dp)))
                    Column(Modifier.semantics(mergeDescendants = true) { heading() }) {
                        Text(m.name, style = BaziloTheme.typography.label, color = BaziloTheme.colors.textMuted)
                        Text(summary.headline, style = BaziloTheme.typography.headline.copy(fontWeight = FontWeight.ExtraBold), color = BaziloTheme.colors.text)
                    }
                }
            },
        ) {
            if (podium.isNotEmpty()) Podium(podium, wrapNames = active.definition == PantomimeGame)
            // The podium shows the best three; the rest stay as lines.
            summary.lines.drop(if (podium.isEmpty()) 0 else 3).forEach { Body(it) }
            BaziloPrimaryButton(
                "Play again",
                onClick = { leave { nav.replaceTop(Route.Setup(m.id.value, replayResultId = CURRENT)) } },
                modifier = Modifier.fillMaxWidth().heightIn(min = BigButton),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(BaziloSpacing.sm)) {
                val ink = BaziloTheme.colors.onPrimaryContainer
                PictureButton("Another game", onClick = { leave { nav.leaveGame(BaziloDestination.Explore) } }, modifier = Modifier.weight(1f)) {
                    TableGlyph(TableIcon.SHUFFLE, ink, size = 32.dp)
                }
                PictureButton("Home", onClick = { leave { nav.leaveGame(BaziloDestination.Home) } }, modifier = Modifier.weight(1f)) {
                    BaziloIcon(BaziloIcon.Home, contentDescription = null, tint = ink, size = 32.dp)
                }
            }
            app.ui(m.id)?.Results(active.session)
        }
        if (celebrate) Confetti("results", Modifier.matchParentSize())
    }
}

/** Winners or the best scores as podium places, best first; empty for results without places. */
private fun podiumOf(result: GameResult, setup: GameSetup): List<PodiumEntry> {
    // The badge is drawn in the ink of its block's colour.
    fun entry(id: String, place: Int, badge: @Composable (Color) -> Unit): PodiumEntry? {
        setup.players.firstOrNull { it.id == id }?.let { p -> return PodiumEntry(displayName(p), p.colorIndex, place = place) { badge(seatColors(p.colorIndex).second) } }
        val team = setup.teams.firstOrNull { it.id == id } ?: return null
        val members = setup.players.filter { it.id in team.memberIds }.joinToString { displayName(it) }
        return PodiumEntry(teamName(team, setup.teams), team.colorIndex, caption = members, place = place) { badge(seatColors(team.colorIndex).second) }
    }
    return when (result) {
        // Several winners are a tie: all on the top block.
        is GameResult.Winners -> result.playerOrTeamIds.mapNotNull { id ->
            entry(id, 0) { ink -> TableGlyph(TableIcon.STAR, ink, size = 30.dp) }
        }

        is GameResult.Ranking -> {
            val sorted = result.scores.sortedByDescending { it.second }
            val ranks = competitionRanks(sorted.map { it.second })
            sorted.mapIndexedNotNull { i, (id, score) ->
                entry(id, ranks[i] - 1) { ink -> Text("$score", style = BaziloTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = ink) }
            }
        }

        else -> emptyList()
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

/** Sounds and vibration follow the saved switches. [nowMs] is the host clock. */
@Composable
private fun rememberGameEffects(nowMs: () -> Long): GameEffects {
    val audio = LocalAudio.current
    return remember(audio, nowMs) {
        object : GameEffects {
            override fun sound(cue: GameEffects.Cue) = audio.play(cue.asSound())
            override fun play(sound: Sound) = audio.play(sound)
            override fun vibrate() = audio.big()
            override fun nowMs() = nowMs()
        }
    }
}

/** Stand-in for games that still send the old three cues. Pantomime keeps these until its own pass. */
private fun GameEffects.Cue.asSound(): Sound = when (this) {
    GameEffects.Cue.TAP -> Sound.TAP
    GameEffects.Cue.SUCCESS -> Sound.DING
    GameEffects.Cue.ALERT -> Sound.BUZZER
}

/** "2–6 players · 1–5 min · Easy · Individual · Speed & reaction". */
internal fun GameMetadata.facts(): List<String> = listOf(
    "${players.countLabel()} players",
    "${durationMinutes.first}–${durationMinutes.last} min",
    difficulty.label(),
    format.label(),
) + categories.map { it.label() }

private fun Enum<*>.label() = name.split('_').joinToString(" & ") { it.lowercase() }.replaceFirstChar { it.uppercase() }

@Composable
private fun Section(text: String, modifier: Modifier = Modifier) = Text(text, modifier.semantics { heading() }, style = BaziloTheme.typography.title, color = BaziloTheme.colors.text)

@Composable
private fun Title(text: String) = Text(text, Modifier.semantics { heading() }, style = BaziloTheme.typography.headline, color = BaziloTheme.colors.text)

/** Room the pause sheet takes at the bottom of the table. */
private val SheetRoom = 300.dp

/** The one big action on a screen. */
private val BigButton = 64.dp

@Composable
private fun Body(text: String) = Text(text, style = BaziloTheme.typography.body, color = BaziloTheme.colors.text)

@Composable
private fun ErrorText(text: String) = Text(text, style = BaziloTheme.typography.body, color = BaziloTheme.colors.error.foreground)

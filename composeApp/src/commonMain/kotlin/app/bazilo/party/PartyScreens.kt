package app.bazilo.party

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.bazilo.AppContainer
import app.bazilo.core.GameDefinition
import app.bazilo.core.Party
import app.bazilo.core.Player
import app.bazilo.core.SetupError
import app.bazilo.core.Team
import app.bazilo.core.TeamMode
import app.bazilo.core.validateSetup
import app.bazilo.game.CURRENT
import app.bazilo.game.initialSettings
import app.bazilo.game.setupFrom
import app.bazilo.navigation.NavActions
import app.bazilo.navigation.Placeholder
import app.bazilo.navigation.Route
import app.bazilo.ui.component.BaziloDialog
import app.bazilo.ui.component.BaziloEmptyState
import app.bazilo.ui.component.BaziloFilterChip
import app.bazilo.ui.component.BaziloIcon
import app.bazilo.ui.component.BaziloIconButton
import app.bazilo.ui.component.BaziloPlayerAvatar
import app.bazilo.ui.component.BaziloPrimaryButton
import app.bazilo.ui.component.BaziloSecondaryButton
import app.bazilo.ui.theme.BaziloSpacing
import app.bazilo.ui.theme.BaziloTheme
import kotlinx.coroutines.launch
import kotlin.random.Random
import kotlin.time.Clock

/** S14. Party edits are written straight to [app.party], so every caller (setup included) sees them on return. */
@Composable
internal fun PartyScreen(app: AppContainer, nav: NavActions) {
    val party by remember { app.party.party }.collectAsState(null)
    val hasSavedGame by produceState(false) { value = app.sessions.hasSavedGame() }
    var confirmReset by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val current = party ?: return
    Placeholder("Party") {
        if (hasSavedGame) {
            BaziloPrimaryButton("Continue saved game", onClick = { nav.push(Route.Resume(CURRENT)) }, modifier = Modifier.fillMaxWidth())
        }
        if (current.players.isEmpty()) {
            BaziloEmptyState(
                title = "Who's playing?",
                message = "Add the people at the table once and reuse the group for every game.",
                actionLabel = "Add player",
                onAction = { nav.push(Route.Players()) },
            )
        } else {
            GroupSummary(current, nav) { confirmReset = true }
        }
    }
    if (confirmReset) {
        BaziloDialog(
            title = "Reset the group?",
            message = "This removes every player and team. A saved game keeps its own players. You can't undo this.",
            confirmLabel = "Reset group",
            dismissLabel = "Cancel",
            onConfirm = {
                confirmReset = false
                scope.launch { app.party.reset() }
            },
            onDismiss = { confirmReset = false },
        )
    }
}

@Composable
private fun GroupSummary(current: Party, nav: NavActions, onReset: () -> Unit) {
    Section("Players (${current.players.size})")
    current.players.forEach { PlayerLine(it) }
    BaziloSecondaryButton("Edit players", onClick = { nav.push(Route.Players()) }, modifier = Modifier.fillMaxWidth())
    Section("Teams")
    if (current.teams.isEmpty()) Body("No teams. Games that need teams will ask you to make them.")
    current.teams.forEach { team ->
        val names = current.players.filter { it.id in team.memberIds }.joinToString { displayName(it) }
        Body("${teamName(team, current.teams)}: ${names.ifEmpty { "no players" }}")
    }
    teamIssues(current.players, current.teams).forEach { Muted(it) }
    BaziloSecondaryButton("Edit teams", onClick = { nav.push(Route.Teams()) }, modifier = Modifier.fillMaxWidth())
    BaziloSecondaryButton("Reset group", onClick = onReset, modifier = Modifier.fillMaxWidth())
}

/** S09. [game] is set when opened from setup: names and count follow that game's rules. */
@Composable
internal fun PlayersScreen(app: AppContainer, game: GameDefinition?, onBack: () -> Unit) {
    val party by remember { app.party.party }.collectAsState(null)
    var removing by remember { mutableStateOf<Player?>(null) }
    val scope = rememberCoroutineScope()
    val current = party ?: return
    val rules = game?.metadata?.players
    val namesRequired = rules?.namesRequired ?: false
    val canAdd = rules == null || current.players.size < rules.max
    val add: () -> Unit = { scope.launch { app.party.addPlayer(defaultPlayerName(current.players)) } }
    val subtitle = rules?.let { "${game.metadata.name}: ${it.min}–${it.max} players" + if (it.namesRequired) ", names needed" else "" }
    Placeholder("Players", subtitle, onBack = onBack) {
        if (current.players.isEmpty()) {
            BaziloEmptyState(
                title = "Who's playing?",
                message = if (namesRequired) "Add everyone at the table." else "Add everyone at the table. Names are optional.",
                actionLabel = "Add player",
                onAction = add,
            )
        }
        current.players.forEach { player ->
            key(player.id) {
                PlayerField(
                    player = player,
                    message = nameMessage(player, current.players, namesRequired),
                    onRename = { scope.launch { app.party.renamePlayer(player.id, it) } },
                    onRemove = {
                        if (current.teams.any { player.id in it.memberIds }) removing = player else scope.launch { app.party.removePlayer(player.id) }
                    },
                )
            }
        }
        rules?.let { countMessage(current.players.size, it) }?.let { ErrorText(it) }
        if (current.players.isNotEmpty()) {
            BaziloSecondaryButton("Add player", onClick = add, modifier = Modifier.fillMaxWidth(), enabled = canAdd)
        }
        if (!canAdd) Muted("This game allows up to ${rules.max} players.")
        BaziloPrimaryButton("Done", onClick = onBack, modifier = Modifier.fillMaxWidth())
    }
    removing?.let { player ->
        BaziloDialog(
            title = "Remove player?",
            message = removeMessage(player, current.teams),
            confirmLabel = "Remove",
            dismissLabel = "Cancel",
            onConfirm = {
                removing = null
                scope.launch { app.party.removePlayer(player.id) }
            },
            onDismiss = { removing = null },
        )
    }
}

/** The field keeps its own text so trimming on save never fights the cursor. */
@Composable
private fun PlayerField(player: Player, message: String?, onRename: (String) -> Unit, onRemove: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(player.name) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BaziloSpacing.xs)) {
        Avatar(player.name, player.colorIndex)
        OutlinedTextField(
            value = text,
            onValueChange = {
                text = it
                onRename(it)
            },
            modifier = Modifier.weight(1f),
            label = { Text("Name") },
            singleLine = true,
            isError = message != null,
            supportingText = message?.let { { Text(it) } },
        )
        BaziloIconButton(BaziloIcon.Close, contentDescription = "Remove ${displayName(player)}", onClick = onRemove)
    }
}

/** S10. Every change goes through [movePlayer]/[withTeamCount] and PartyService.setTeams, which rejects double membership. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TeamsScreen(app: AppContainer, game: GameDefinition?, onBack: () -> Unit) {
    val party by remember { app.party.party }.collectAsState(null)
    val scope = rememberCoroutineScope()
    val current = party ?: return
    val players = current.players
    val teams = current.teams
    val rules = game?.metadata?.players?.teams
    val options = teamCountOptions(players.size, rules?.teamCount)
    val balanceCount = teams.size.takeIf { it >= 2 } ?: options.first
    val gameErrors = game?.let { g -> g.validateSetup(g.setupFrom(current, g.initialSettings())).filter { it.section == SetupError.Section.TEAMS } }
    fun save(newTeams: List<Team>) = scope.launch { app.party.setTeams(newTeams) }
    val subtitle = game?.let {
        val r = it.metadata.players.teams
        "${it.metadata.name}: ${r.teamCount.first}–${r.teamCount.last} teams" + if (r.mode == TeamMode.REQUIRED) ", required" else ", optional"
    }
    Placeholder("Teams", subtitle, onBack = onBack) {
        if (players.size < 2) Muted("Add at least 2 players to make teams.")
        Section("Number of teams")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(BaziloSpacing.xs), verticalArrangement = Arrangement.spacedBy(BaziloSpacing.xs)) {
            if (rules?.mode != TeamMode.REQUIRED) BaziloFilterChip("No teams", selected = teams.isEmpty(), onClick = { save(emptyList()) })
            options.forEach { n -> BaziloFilterChip("$n teams", selected = teams.size == n, onClick = { save(withTeamCount(teams, n, ::newTeamId)) }) }
        }
        BaziloPrimaryButton(
            "Balance teams",
            onClick = { scope.launch { app.party.balanceTeams(balanceCount, Random(Clock.System.now().toEpochMilliseconds())) } },
            modifier = Modifier.fillMaxWidth(),
            enabled = players.size >= balanceCount,
        )
        gameErrors.orEmpty().forEach { ErrorText(it.message) }
        teamIssues(players, teams).forEach { if (game == null) Muted(it) else ErrorText(it) }
        teams.forEach { team ->
            key(team.id) {
                TeamField(team, teams) { save(renameTeam(teams, team.id, it)) }
            }
        }
        if (teams.isNotEmpty()) {
            Section("Who's in which team")
            players.forEach { player ->
                Column(verticalArrangement = Arrangement.spacedBy(BaziloSpacing.xs)) {
                    PlayerLine(player)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(BaziloSpacing.xs), verticalArrangement = Arrangement.spacedBy(BaziloSpacing.xs)) {
                        teams.forEach { team ->
                            BaziloFilterChip(
                                teamName(team, teams),
                                selected = player.id in team.memberIds,
                                onClick = { save(movePlayer(teams, player.id, team.id)) },
                            )
                        }
                    }
                }
            }
        }
        BaziloPrimaryButton("Done", onClick = onBack, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun TeamField(team: Team, teams: List<Team>, onRename: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf(team.name) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BaziloSpacing.xs)) {
        Avatar(teamName(team, teams), team.colorIndex)
        OutlinedTextField(
            value = text,
            onValueChange = {
                text = it
                onRename(it)
            },
            modifier = Modifier.weight(1f),
            label = { Text("Team name") },
            singleLine = true,
            supportingText = { Text("${team.memberIds.size} players") },
        )
    }
}

private fun newTeamId() = Random.nextLong().toULong().toString(36)

/** Colour plus initial, and the name beside it: identity never relies on colour alone. */
@Composable
private fun Avatar(name: String, colorIndex: Int) {
    val (background, content) = identityColors(colorIndex)
    BaziloPlayerAvatar(name, background, content, contentDescription = null)
}

@Composable
private fun identityColors(colorIndex: Int): Pair<Color, Color> {
    val c = BaziloTheme.colors
    val pairs = listOf(
        c.primary to c.onPrimary,
        c.accent to c.onAccent,
        c.secondary to c.onSecondary,
        c.primaryContainer to c.onPrimaryContainer,
    )
    return pairs[colorIndex.mod(pairs.size)]
}

@Composable
private fun PlayerLine(player: Player) {
    Row(
        Modifier.semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BaziloSpacing.sm),
    ) {
        Avatar(player.name, player.colorIndex)
        Body(displayName(player))
    }
}

@Composable
private fun Section(text: String) = Text(text, Modifier.semantics { heading() }, style = BaziloTheme.typography.title, color = BaziloTheme.colors.text)

@Composable
private fun Body(text: String) = Text(text, style = BaziloTheme.typography.body, color = BaziloTheme.colors.text)

@Composable
private fun Muted(text: String) = Text(text, style = BaziloTheme.typography.body, color = BaziloTheme.colors.textMuted)

@Composable
private fun ErrorText(text: String) = Text(text, style = BaziloTheme.typography.body, color = BaziloTheme.colors.error.foreground)

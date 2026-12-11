# Bazilo V1 — Application architecture

Issue #16. Approved baseline (2026-12-08) for the shell and game issues; see [decisions](../product/decisions.md). No backend, no accounts; the network is used only for ads.

Inputs: [requirements](../product/requirements.md) (FR-01..15), [information architecture](../design/information-architecture.md), [screen inventory](../design/screen-inventory.md), [user flows](../design/user-flows.md), [game catalogue](../research/game-catalogue.md).

## Principles
- One shared phone, fully offline (FR-11). Everything is bundled; nothing is fetched.
- Game rules are pure common Kotlin: testable on the JVM/host with no device, UI or storage.
- The shell knows games only through one contract and one static registry. Games never know the shell.
- Smallest thing that works: few modules, no DI framework, no database, no reflection.

## 1. Gradle modules
Base package `app.bazilo`; Android `applicationId` `app.bazilo`. Targets: Android and iOS (arm64 + simulator).

| Module | Contents | Depends on | Created |
|---|---|---|---|
| `:androidApp` | Android application module: `MainActivity`, manifest, versioning. AGP 9 does not allow the KMP plugin in an application module | `:composeApp` | #13 |
| `:composeApp` | Shared app (KMP library): iOS entry point, navigation (route contract), screens S01–S18, screen state holders, `AppContainer` wiring, bundled game list | all modules below | #13 |
| `iosApp/` | Xcode project hosting the `composeApp` framework (not a Gradle module) | `:composeApp` | #13 |
| `:core` | Pure Kotlin: domain models, game contract, registry, catalogue/search/recommendation logic, services, repository interfaces | kotlinx-coroutines, kotlinx-serialization only | #13 (skeleton + one `commonTest` so CI has real test tasks) |
| `:ui` | Compose theme from [design tokens](../design/design-tokens.json), shared components (#8), `GameUi` host contract | `:core` | #8 |
| `:data` | Local persistence implementations of `:core` repository interfaces | `:core`, DataStore | first persisted feature (#10) |
| `:games:<id>` | One per game: metadata, settings, engine (pure) + game screens. `:games:outsider` is the first | `:core`, `:ui` | M06, per game (#51) |

Why not fewer: `:core` without Compose/storage is what makes logic testable and keeps game engines from touching UI or files. `:ui` must be separate so game modules can use the design system without depending on `:composeApp`. `:data` isolates the storage library so `:core` tests use in-memory fakes. Why not more: no per-feature shell modules (Home/Explore/...) — the shell is small and one team; split later only if build times demand it.

```mermaid
flowchart TD
  composeApp --> ui
  composeApp --> data
  composeApp --> games["games:*"]
  games --> ui
  games --> core
  ui --> core
  data --> core
  composeApp --> core
```

Rules: `:core` depends on no other project module. Games never depend on each other, `:data` or `:composeApp`. Only `:composeApp` sees every module; `:androidApp` only hosts it.

### Navigation (#38)
**Decision:** JetBrains Navigation 3 for Compose Multiplatform, `org.jetbrains.androidx.navigation3:navigation3-ui` **1.2.0** (stable), in `:composeApp` (`app.bazilo.navigation`).
- Routes are one `@Serializable sealed interface Route` matching the [route contract](../design/information-architecture.md#route-contract-logical-identifiers-not-library-choice). Parameters are stable IDs stored as `String`s, so an unknown or malformed game ID reaches the screen and shows "This game isn't available" with a back action.
- The app owns the state: an immutable `NavState` with one back stack per tab. Tab switching, reselect-to-root, back (gameplay opens pause; another tab's root goes to Home) and tab visibility are pure functions with host tests. `NavDisplay` shows Home's stack plus the selected tab's stack, which is the library's multiple-back-stacks pattern. Every tab's entries stay decorated, so each tab keeps its saved UI state. The state is saved as JSON through `rememberSaveable`.
- Gameplay registers its own `NavigationBackHandler`, so Android back and iOS swipe-back open pause instead of previewing a pop.

Evidence (2026-12-08): Maven Central lists `navigation3-ui` 1.2.0 as the latest stable. Its metadata depends on `androidx.navigation3:navigation3-runtime` 1.2.0 and `navigationevent-compose` 1.1.0, the same `navigationevent-compose` version that Compose Multiplatform `ui` 1.13.0 uses. The 1.2.0 sources have an `iosMain` `NavDisplay` with iOS-style transitions and an edge-swipe predictive pop. They also have `NavDisplay(entries, onBack)` plus `rememberDecoratedNavEntries` for multiple back stacks; the Android Navigation 3 docs (via Context7) show the same per-tab pattern.

Rejected: `org.jetbrains.androidx.navigation:navigation-compose` 2.10.0 (stable, type-safe `@Serializable` routes). It works, but its per-tab stacks rely on `saveState`/`restoreState` inside the `NavController`, which is hard to unit test, and special back cases need controller callbacks. With Navigation 3, the back stack is plain state that the app already controls.

## 2. Layering
| Layer | Lives in | Responsibility | Platform-free? |
|---|---|---|---|
| UI (Compose) | `:composeApp`, `:ui`, game UI | Render state, send intents, accessibility, cover secrets | No |
| State holders | `:composeApp` (screens), game module (gameplay) | Hold screen state as `StateFlow`, call services, map errors to UI states | Yes (no Compose types) |
| Domain services & engines | `:core`, game engines | Rules, validation, session lifecycle, catalogue queries | Yes |
| Repositories | interfaces in `:core`, impls in `:data` | Load/save typed local data | Interfaces yes; impls platform-file-backed |

Direction is strictly downward. State holders take services via constructor; services take repository interfaces and a `Clock`. Game sessions take only their own moves, a seed and the host's `nowMs`. Everything except Compose code and `:data` impls compiles in `commonMain` and is tested in `commonTest`.

## 3. Game module contract
Each game exposes one `GameDefinition` (pure, `:core` types) and one `GameUi` (Compose, `:ui` contract). Sketches below are signatures only; names may change in #13.

### Metadata
Covers every field in requirements "Game metadata":

```kotlin
data class GameMetadata(
    val id: GameId,                    // stable, never reused, e.g. "outsider"
    val name: String,
    val shortDescription: String,
    val fullDescription: String,
    val categories: Set<CategoryId>,   // FR-03, ≥1
    val tags: Set<String>,             // FR-04 search
    val players: PlayerRules,          // min/max/recommended + teams
    val durationMinutes: IntRange,
    val difficulty: Difficulty,        // EASY, MEDIUM, HARD
    val format: GameFormat,            // INDIVIDUAL, TEAMS, COOPERATIVE, MIXED
    val interactionMode: InteractionMode, // PASS_THE_PHONE, SHARED_SCREEN, NARRATOR, ...
    val instructions: Instructions,    // objective, steps, examples, winning condition (FR-05)
    val contentClassification: ContentRating,
    val culturalOrigin: String?,
    val stateVersion: Int,             // bump when saved state shape changes (FR-13)
    val resumable: Boolean,            // false => warn before exit (IA navigation rules)
)
// Artwork is a Compose resource, so it is supplied by GameUi.cover, keyed by the same GameId.
```

### Players, teams, settings
```kotlin
data class PlayerRules(val min: Int, val max: Int, val recommended: IntRange,
                       val namesRequired: Boolean, val teams: TeamRules)
data class TeamRules(val mode: TeamMode /* NONE, OPTIONAL, REQUIRED */,
                     val teamCount: IntRange, val minPerTeam: Int, val allowUneven: Boolean)

sealed interface SettingSpec { val key: String; val label: String }
data class IntSetting(..., val range: IntRange, val default: Int) : SettingSpec
data class ChoiceSetting(..., val options: List<Option>, val default: String) : SettingSpec
data class ToggleSetting(..., val default: Boolean) : SettingSpec
typealias Settings = Map<String, SettingValue>   // @Serializable values
```
Setup renders shared controls from `SettingSpec` (FR-06); "reset" = `defaults()`. Per-field validation (range/option) is generic in `:core`; cross-field and roster rules are the game's `validate`.

### Definition and session (the "game plug")
Decided 2026-12-08: the plug follows the style of the tested prototypes in [`game-lab/`](../../game-lab/README.md). Every game keeps its own move functions and views; the shell uses only six standard handles, so adding a game never changes the shell.

```kotlin
interface GameDefinition {                                  // one per game
    val metadata: GameMetadata
    val settings: List<SettingSpec>
    fun validate(setup: GameSetup): List<SetupError>        // empty = can start (FR-06/07/08)
    fun start(setup: GameSetup, seed: Long): GameSession    // 1. start
    fun restore(checkpoint: String): GameSession            // 2. load; throws on corrupt or unknown version
}

interface GameSession {                  // immutable: every move returns a new session
    fun status(): GameStatus             // 3. InProgress | Completed(GameResult)
    fun secretOnScreen(): Boolean        // 4. host covers the screen when backgrounded
    fun pause(nowMs: Long): GameSession  // 5. freeze timers, hide secrets
    fun checkpoint(nowMs: Long): String  // 6. save: versioned private JSON
}

data class GameSetup(val players: List<Player>, val teams: List<Team>, val settings: Settings)  // immutable copy taken at start
sealed interface GameResult  // Winners | Ranking | Cooperative(success) | NoScore — covers S13 tie/coop/no-score
```
- **Game-specific moves stay in the game.** Moves such as `TimeBomb.pass` or `Outsider.castVote`, and the public/private views, are called only by that game's own `GameUi`. Each game module wraps its prototype class in a small adapter implementing `GameSession`.
- **Deterministic**: no I/O; randomness comes only from the seed; time enters as `nowMs` from the host's monotonic foreground clock. Tests replay fixed seeds.
- **Resume (FR-13)**: the checkpoint is game-owned JSON with its own version (the prototypes store the seed plus moves, or a compact state). The host stores it in the session envelope with `metadata.stateVersion`. A mismatch after an app update is *incompatible*: discard with an explanation, no migrations (decided 2026-12-08).
- **Secrets**: restore always lands on a pass/reveal gate, never on a secret. The host shows a cover whenever the app backgrounds while `secretOnScreen()` is true, and on Android marks the window secure (`FLAG_SECURE`) during those phases. Never log or show a checkpoint or seed.
- **Pause**: the host calls `pause` before showing S12 and before backgrounding. Restart = `start` with the session's original `GameSetup` and a new seed.
- **Results**: `Completed(result)` is the single completion signal; the host records it once (J06).

```kotlin
interface GameUi {                       // in :ui (app.bazilo.ui.game), built in #41
    val gameId: GameId
    @Composable fun Cover(modifier: Modifier)   // artwork for details/cards; a composable, so a game may draw it or show a resource
    @Composable fun Play(session: GameSession, onChange: (GameSession) -> Unit, effects: GameEffects)
    @Composable fun Results(session: GameSession) {}   // optional detail under the shared results (#51)
}
interface GameEffects { fun sound(cue: Cue); fun vibrate() }  // host skips what the player turned off (FR-12)
```
Games own their gameplay screens and intermediate states; the shell owns setup, pause, results, resume, ads and persistence.

Host behaviour (#41, `:composeApp` `app.bazilo.game`): `AppContainer` pairs each `GameDefinition` with its `GameUi` (`BundledGame`) and builds stores and services once per process. `GameFlow` holds the game in play for gameplay, pause and results; routes use the fixed ID `current` because there is one saved session. The game calls `onChange` after every move; the host keeps the new session, and the first `Completed` status saves the outcome and opens results. Checkpoints are written at start, on pause, on app background (lifecycle `ON_PAUSE`, which is iOS will-resign-active) and on completion. While `secretOnScreen()` is true, Android sets `FLAG_SECURE`; on background the host also draws a full-screen cover until the app is active again. The test game ("Practice Counter", `app.bazilo.testgame`) is bundled only while no real game is; host tests construct it explicitly. A game may add detail under the shared results summary with the optional `GameUi.Results(session)` (Outsider shows the final round's reveal there, because the host opens results right after the last vote).

### How to integrate a game
Checklist used for Outsider (#51); copy `games/outsider` for #52–#54:
1. `settings.gradle.kts`: `include(":games:<id>")`; copy `games/outsider/build.gradle.kts`, changing only the namespace (`app.bazilo.games.<id>`).
2. `git mv game-lab/<id>/src/*` to `games/<id>/src/commonMain/kotlin/app/bazilo/games/<id>/` and `test/Tests.kt` to `commonTest` as `<Game>RulesTest.kt`; replace `main()` with a test class whose `@Test`s call the existing check functions. Run `./gradlew ktlintFormat`. Remove the game from `game-lab/test.sh`, `game-lab/README.md` and any `:core` test srcDir/plug test.
3. `<Game>Game.kt`: an `object : GameDefinition` with metadata, instructions and `SettingSpec`s copied from the rulebook (defaults = the engine's defaults), `validate` only for rules the generic checks miss, `start` mapping `GameSetup` to the engine config (`seed.toInt()` if the engine takes an `Int`), `restore` = engine restore. A `GameSession` adapter holds the engine plus the private view on screen (never saved): `secretOnScreen()` = a private view is open; `pause` = engine pause, dropping it; `checkpoint` = engine checkpoint.
4. `<Game>Ui.kt`: an `object : GameUi` with a decorative `Cover` and `Play` drawing every phase with `:ui` components and theme tokens only; the only place engine moves are called. Explicit pass gates before and hide buttons on private screens; headings, 48dp controls, scrolling for large text, text rather than colour.
5. `<Game>GameTest.kt`: a full game through the adapter to `Completed`; pause, checkpoint and restore land on a covered gate; same seed, same game; invalid setups rejected by `validateSetup`; `GameRegistry` accepts the metadata.
6. Register `BundledGame(<Game>Game, <Game>Ui)` in `realGames` (`AppContainer.kt`) and add `implementation(projects.games.<id>)` to `composeApp/build.gradle.kts`.
7. CI: add one line to each gradle step in `.github/workflows/ci.yml`: `:games:<id>:testAndroidHostTest` and `:games:<id>:iosSimulatorArm64Test`. Catalogue status in `docs/research/game-catalogue.md`: "Integrated (#n)".

## 4. Game registry
Static, compile-time list assembled in `:composeApp`:

```kotlin
val bundledGames: List<BundledGame> = listOf(
    BundledGame(OutsiderGame, OutsiderUi),
    // one line per game module
)
class GameRegistry(definitions: List<GameDefinition>) {  // :core
    val games: List<GameMetadata>
    fun find(id: GameId): GameDefinition?   // null => "unknown game" state (IA route contract)
}
```
- Registration = being in this list = published (FR-02). No reflection, service loading or downloads.
- Construction validates: unique IDs, `min ≤ recommended ≤ max`, ≥1 known category, every setting default valid. Checked by a `commonTest` so a broken entry fails CI.
- Pure functions over `registry.games` in `:core` (`Catalogue.kt`):
  - `Catalogue`: all games, non-empty categories (FR-02/03), featured list (static ordered list of IDs in `:composeApp`, editorial).
  - `GameSearch`: case-insensitive name/tags/description + count/duration/difficulty/category/format filters (FR-04).
  - `Recommender`: hard filter on player count, score soft preferences, reasons list, surprise = random pick among hard-compatible only (FR-14).
- Catalogue size (≤ ~10 games) means in-memory filtering; no index needed for the 300 ms search target.

## 5. Shared services (`:core`)
| Service | Responsibility | Key rules | FR |
|---|---|---|---|
| `PartyService` | Current roster and teams (one current group; no saved groups) | Unique local IDs + color per player; optional names; no player in two teams; `balance(players, teamCount)` evenly with seeded shuffle; `setupFor(settings)` copies the current `Player`/`Team` list into an immutable `GameSetup` | 07, 08 |
| `validateSetup()` | Generic count/team/name/setting checks + game `validate` | Errors identify the first invalid section | 06–08 |
| `SessionService` | The single active saved session | See below | 13 |
| `FavoritesService` | Toggle/observe favorite game IDs | Flow-based so every screen updates; unknown IDs ignored on read | 09 |
| `HistoryService` | Recent games | Record only on actual start (new game, Play again, restart); unique by `gameId`, newest first, cap 20; `clear()` | 10 |
| `Store<Preferences>` | Theme (system/light/dark), sound, vibration; read and update the store directly | Applied immediately; theme change never touches session state | 12, 15 |
| `resetAllLocalData()` | Reset all local data (clear history is `HistoryService.clear`) | Includes the saved session; UI confirms first | J07 |

### Session lifecycle
```mermaid
stateDiagram-v2
  [*] --> None
  None --> Active: start (validate, snapshot setup, record history)
  Active --> Active: checkpoint (safe action, pause, background)
  Active --> Completed: status = Completed
  Completed --> None: results dismissed / Play again
  Active --> None: exit without save / confirmed replace / discard
  Active --> Unreadable: load fails (corrupt or stateVersion mismatch)
  Unreadable --> None: explicit discard
```
- Envelope (`:core`, `@Serializable` `SessionEnvelope`): `gameId, stateVersion, setup: GameSetup, checkpoint: String (game JSON), completed, updatedAtMs`. One saved game at a time, so no session ID is needed. The setup snapshot makes the session independent of later Party edits.
- Persistence goes through `Store<T>` (same shape as DataStore: `data: Flow<T>`, atomic `update`); the session store holds the raw envelope JSON so corruption is detected in `:core`. `InMemoryStore` serves tests and non-resumable games.
- `start()` when a session exists returns `ReplaceRequired`; the UI confirms ("Start a new game? This replaces your saved game.") and calls `start(replace = true)`. Browsing never prompts.
- Checkpoints are written on game-declared safe points, on pause and on app background, not every tick.
- `load()` returns `Ready | None | Corrupt | Incompatible | UnknownGame`. Never auto-discards; discard is an explicit call (S08/S12 copy, J05).
- Completion keeps `Completed` + result persisted until results are left, so process death on S13 restores the outcome without double recording.
- Non-resumable games keep their session in memory only; exit warns first.

## 6. Local persistence (decided 2026-12-08)
Data is small: 3 preferences, a favorites set, ≤20 history rows, one current group, one session blob. No queries, relations or migrations of significance.

**Decision:** kotlinx-serialization JSON models + typed **androidx DataStore** (`datastore-core` with an Okio-based JSON serializer) in `:data`, one file per concern:

| File | Model | On corruption |
|---|---|---|
| `preferences.json` | `Preferences` | Replace with defaults |
| `library.json` | favorites + history | Replace with empty (minor loss, logged) |
| `party.json` | current roster/teams | Replace with empty group |
| `session.json` | `SessionEnvelope?` | Surface `Corrupt`; never silently replaced |

Separate files limit blast radius: a corrupt session cannot erase favorites. DataStore gives atomic writes, a `Flow` per file and a corruption hook. Serializers use `Json { ignoreUnknownKeys = true }` so additive model changes stay readable. Game state is stored as an opaque JSON string inside the envelope and decoded only by the game's own serializer.

Implemented in `:data` (#37) as `BaziloStores`: `DataStoreFactory.create` + `OkioStorage` + an `OkioSerializer` per file; typed files throw `CorruptionException` and use `ReplaceFileCorruptionHandler`; `session.json` holds the raw envelope text (missing or empty = no save, writing null empties it) and never throws, so `:core` reports `Corrupt`. Pinned from Maven on 2026-12-08: `androidx.datastore:datastore-core-okio` **1.3.0** (latest stable, publishes iosArm64/iosSimulatorArm64) and `com.squareup.okio:okio` **3.18.2** (DataStore requires ≥3.17.0). Directory: Android `Context.filesDir`; iOS the user-domain `NSApplicationSupportDirectory`, created if missing. One `BaziloStores` per process: DataStore rejects two live instances on one file.

Alternatives considered:
| Option | Verdict |
|---|---|
| SQLDelight 2.4.0 (Android + native drivers confirmed) | Works on both platforms; schema/codegen overhead unjustified for ~5 small records |
| Room 3.0.3 (KMP, KSP, `BundledSQLiteDriver`) | Same objection, plus KSP; reconsider only if statistics/history grow (out of scope) |
| Preferences DataStore (key–value) | Fine for prefs, awkward for lists/session; typed JSON covers all four files uniformly |
| Hand-written expect/actual file store | Smaller dependency surface but re-implements atomic write and change notification |

## 7. Validation against representative games
| Game | Needs | How the plug covers it | Notes |
|---|---|---|---|
| Outsider (`:games:outsider`) | Secret word per player, private role and ballot handoffs, voting | `openPrivate`/`cover` inside the game UI; `secretOnScreen` while a role or ballot is open; checkpoint restores to the pass gate | English word content bundled in the module |
| Time Bomb (prototype) | Hidden random fuse, passing under pressure, backgrounding | Fuse derived from the seed; `nowMs` passed in; `pause` freezes the fuse; checkpoint pauses first | Must not leak remaining time in the UI |
| Pantomime (prototype) | Teams, rounds, private scene, turn timer, scores | Team rules in metadata, `PartyService.balance`; `secretOnScreen` during the private phase; `Ranking` result | |
| Bussen (v2, #101) | Open card table dealt from a seed, multi-deck pyramid, bus that restarts | Decks shuffled from the seed; nothing secret, no cover; `NoScore` result | No penalties, wagering or points; the group decides what a played card asks |
| Broken Picture (future) | Alternating draw/guess, only previous item visible | Strokes as serializable vectors in the checkpoint; `NoScore` result | Largest checkpoint (tens of KB), fine for DataStore |

Notes:
- Mood was removed from FR-14 (2026-12-08), so metadata has no mood field.
- **Featured** placement is editorial, kept outside game metadata (static list in `:composeApp`).
- No game needs network, sensors beyond touch, or cross-session statistics; none needs a new shell capability beyond `GameEffects` (sound/haptics).

## 8. Dependency injection and testing
**DI: manual constructor injection.** One `AppContainer` in `:composeApp` builds repositories (`:data`), services (`:core`) and the registry once per process; Android and iOS entry points pass platform specifics (file directory, Android `Context`). State holders receive dependencies via constructors or small factories. No Koin/Hilt/kotlin-inject: the graph is ~10 objects and a framework would add startup and learning cost without benefit. Revisit if wiring exceeds one readable file.

| Layer | Tests | Where | Device? |
|---|---|---|---|
| Game engines | Scripted move sequences with fixed seeds; every checkpoint round-trips through `restore`; a restored game never shows a secret; `validate` boundaries (min/max, teams, settings) | `commonTest` per game module | No |
| Registry & catalogue | Unique IDs, metadata consistency, categories hide empty, search/filter cases, recommender never violates player count | `:core` `commonTest` | No |
| Services | Session lifecycle (replace, corrupt, incompatible, completion once), history uniqueness/cap/order, balance fairness, favorites | `:core` `commonTest` with in-memory fake repositories and fake `Clock` | No |
| Persistence | Read/write round-trip, corrupt file handling per table above | `:data` host tests on temp files; iOS simulator test in CI | Simulator only |
| UI / state holders | State holder unit tests with fakes; a few Compose UI tests for setup errors and replace dialog | `:composeApp` | Optional |
| Interruption, accessibility, playtests | Background/kill/restore, airplane mode, TalkBack/VoiceOver | Physical devices (M07) | Yes |

CI ([ci-cd plan](../deployment/ci-cd.md)) runs all `commonTest` tasks on Linux and iOS simulator tests on macOS.

## 9. Ads (decided 2026-12-08; not shipped in v1)

v1 (2026-12-11) uses `NoOpAdService` on Android and iOS. `AdService` and `AdGate` stay so ads can return later (#43, #45). The notes below are that later plan, not what this release includes.

- Formats: a full-screen ad after a game's results: at most every 2nd finished game, at least 4 minutes apart, never in the first session or on cold start. Never during gameplay, setup, pause or secret phases; no banners. Rewarded ads come after V1. Details and sources: [ads research](../research/ads.md).
- Offline: no ad loads, no error is shown, nothing is blocked.
- SDK, if ads return: Google Mobile Ads with the Google UMP SDK for consent; no mediation. The v1 app does not depend on those libraries.
- Boundary (#43): `AdService` (`showInterstitial(onDone)`, privacy-options entry) in `:composeApp` `app.bazilo.ads`, not `:core`, because only the host uses it. Both platforms pass `NoOpAdService`. Game modules never see ads.
- Pacing (#43): `AdPolicy` is pure and unit tested; `AdGate` counts finished games and app launches. `AppContainer.leaveResults` is the only call site, and navigation always continues in `onDone`. A "session" is one app launch (count persisted in `preferences.json`). The 2-game count restarts each launch and the cold start counts as the last ad, so no ad shows within 4 minutes of launch; nothing about the last ad time needs persisting.
- If ads return: a consent form where required (EEA/UK/Switzerland), no iOS tracking prompt, audience 13+, a privacy policy and `app-ads.txt` on our own domain, and store privacy labels. v1 has none of the ad SDK and no consent screen.

## 10. Not built in V1
Backend, accounts or cloud sync, analytics SDKs, network use other than ads, dynamic/downloadable game plugins or reflection-based discovery, local/online multiplayer rooms, permanent saved groups, detailed statistics, save-state migrations, DI framework, database engine, languages other than English. Consistent with requirements "Out of scope".

## 11. Decisions and open questions
Decided 2026-12-08 (see [decisions](../product/decisions.md)): DataStore + JSON files; manual DI; the module plan above; mood removed; incompatible saves discarded with an explanation; Android 8.0 / iOS 16; the six-handle game plug; English only. V1 ships without ads (2026-12-11).

Still open:
1. Does restarting from pause count as a new history start (proposed: yes, updates the timestamp, never duplicates)?

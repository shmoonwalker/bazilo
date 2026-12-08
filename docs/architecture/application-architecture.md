# Bazilo V1 — Application architecture

Issue #16. Proposed baseline for issue #13 (project init) and the shell/game issues that follow. Pending user review; persistence, DI and module choices are **proposed** (see [decisions](../product/decisions.md)). No backend, no network, no accounts.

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
| `:games:<id>` | One per game: metadata, settings, engine (pure) + game screens | `:core`, `:ui` | M06, per game |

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

## 2. Layering
| Layer | Lives in | Responsibility | Platform-free? |
|---|---|---|---|
| UI (Compose) | `:composeApp`, `:ui`, game UI | Render state, send intents, accessibility, cover secrets | No |
| State holders | `:composeApp` (screens), game module (gameplay) | Hold screen state as `StateFlow`, call services, map errors to UI states | Yes (no Compose types) |
| Domain services & engines | `:core`, game engines | Rules, validation, session lifecycle, catalogue queries | Yes |
| Repositories | interfaces in `:core`, impls in `:data` | Load/save typed local data | Interfaces yes; impls platform-file-backed |

Direction is strictly downward. State holders take services via constructor; services take repository interfaces and a `Clock`. Engines take only their state, action and an injected `Random`. Everything except Compose code and `:data` impls compiles in `commonMain` and is tested in `commonTest`.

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

### Definition and engine
```kotlin
interface GameDefinition<S : Any, A : Any> {
    val metadata: GameMetadata
    val settings: List<SettingSpec>
    val stateSerializer: KSerializer<S>
    fun validate(setup: GameSetup): List<SetupError>      // empty = can start (FR-06/07/08)
    fun newGame(setup: GameSetup, random: Random): S
    fun reduce(state: S, action: A, random: Random): S    // pure state machine
    fun status(state: S): GameStatus                      // InProgress | Completed(GameResult)
    fun secretVisible(state: S): Boolean                  // host covers screen when true + backgrounded
    fun toCheckpoint(state: S): S                         // safe-to-persist/resume form, secrets concealed
    fun onPause(state: S): S = state                      // e.g. freeze timer, hide reveal
}

data class GameSetup(val players: List<PlayerSnapshot>, val teams: List<TeamSnapshot>, val settings: Settings)
sealed interface GameResult  // Winners | Ranking | Cooperative(success) | NoScore — covers S13 tie/coop/no-score
```
- **Pure**: `reduce` has no I/O, clock or global random. Time enters as actions (e.g. `Elapsed(ms)`) emitted by the game's state holder from the injected `Clock`; randomness via the passed `Random` (seeded in tests).
- **Resume (FR-13)**: the host persists `toCheckpoint(state)` encoded with `stateSerializer`, tagged with `stateVersion`. A saved version different from the current `metadata.stateVersion` is *incompatible* (no migrations in V1; see open questions).
- **Secrets**: `toCheckpoint` must leave no secret on screen after restore (returns to a pass/reveal gate). The host shows a cover whenever the app backgrounds while `secretVisible` is true, and on Android marks the window secure during those phases so recents snapshots hide it (to confirm in #11).
- **Pause**: host always calls `onPause` before showing S12 and before backgrounding; the game decides what freezes. Restart = `newGame` with the session's original `GameSetup`.
- **Results**: `Completed(result)` is the single completion signal; the host records it once (J06).

```kotlin
interface GameUi<S, A> {                 // in :ui
    val gameId: GameId
    val cover: DrawableResource
    @Composable fun Play(state: S, dispatch: (A) -> Unit, effects: GameEffects)  // sound/haptics respect prefs (FR-12)
}
```
Games own their gameplay screens and intermediate states; the shell owns setup, pause, results, resume and persistence.

## 4. Game registry
Static, compile-time list assembled in `:composeApp`:

```kotlin
val bundledGames: List<BundledGame> = listOf(
    BundledGame(OutsiderDefinition, OutsiderUi),
    // one line per game module
)
class GameRegistry(definitions: List<GameDefinition<*, *>>) {  // :core
    fun all(): List<GameMetadata>
    fun find(id: GameId): GameDefinition<*, *>?   // null => "unknown game" state (IA route contract)
}
```
- Registration = being in this list = published (FR-02). No reflection, service loading or downloads.
- Construction validates: unique IDs, `min ≤ recommended ≤ max`, ≥1 known category, every setting default valid. Checked by a `commonTest` so a broken entry fails CI.
- Pure functions over `registry.all()` in `:core`:
  - `Catalogue`: all games, non-empty categories (FR-02/03), featured list (static ordered list of IDs in `:composeApp`, editorial).
  - `GameSearch`: case-insensitive name/tags/description + count/duration/difficulty/category/format filters (FR-04).
  - `Recommender`: hard filter on player count, score soft preferences, reasons list, surprise = random pick among hard-compatible only (FR-14).
- Catalogue size (≤ ~10 games) means in-memory filtering; no index needed for the 300 ms search target.

## 5. Shared services (`:core`)
| Service | Responsibility | Key rules | FR |
|---|---|---|---|
| `PartyService` | Current roster and teams (one current group; no saved groups) | Unique local IDs + color per player; optional names; no player in two teams; `balance(players, teamCount)` evenly with seeded shuffle; `snapshot()` produces immutable `PlayerSnapshot`/`TeamSnapshot` | 07, 08 |
| `SetupValidator` | Generic count/team/setting checks + game `validate` | Errors identify the first invalid section | 06–08 |
| `SessionService` | The single active saved session | See below | 13 |
| `FavoritesService` | Toggle/observe favorite game IDs | Flow-based so every screen updates; unknown IDs ignored on read | 09 |
| `HistoryService` | Recent games | Record only on actual start (new game, Play again, restart); unique by `gameId`, newest first, cap 20; `clear()` | 10 |
| `PreferencesService` | Theme (system/light/dark), sound, vibration | Applied immediately; theme change never touches session state | 12, 15 |
| `LocalDataReset` | Clear history / reset all local data | Includes the saved session; UI confirms first | J07 |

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
- Envelope (`:core`, `@Serializable`): `sessionId, gameId, stateVersion, setup: GameSetup, state: String (game JSON), status, updatedAt`. The setup snapshot makes the session independent of later Party edits.
- `start()` when a session exists returns `ReplaceRequired`; the UI confirms ("Start a new game? This replaces your saved game.") and calls `start(replace = true)`. Browsing never prompts.
- Checkpoints are written on game-declared safe points, on pause and on app background, not every tick.
- `load()` returns `Ready | None | Corrupt | Incompatible | UnknownGame`. Never auto-discards; discard is an explicit call (S08/S12 copy, J05).
- Completion keeps `Completed` + result persisted until results are left, so process death on S13 restores the outcome without double recording.
- Non-resumable games keep their session in memory only; exit warns first.

## 6. Local persistence (proposed)
Data is small: 3 preferences, a favorites set, ≤20 history rows, one current group, one session blob. No queries, relations or migrations of significance.

**Recommendation:** kotlinx-serialization JSON models + typed **androidx DataStore** (`datastore-core` with an Okio-based JSON serializer) in `:data`, one file per concern:

| File | Model | On corruption |
|---|---|---|
| `preferences.json` | `Preferences` | Replace with defaults |
| `library.json` | favorites + history | Replace with empty (minor loss, logged) |
| `party.json` | current roster/teams | Replace with empty group |
| `session.json` | `SessionEnvelope?` | Surface `Corrupt`; never silently replaced |

Separate files limit blast radius: a corrupt session cannot erase favorites. DataStore gives atomic writes, a `Flow` per file and a corruption hook. Serializers use `Json { ignoreUnknownKeys = true }` so additive model changes stay readable. Game state is stored as an opaque JSON string inside the envelope and decoded only by the game's own serializer.

Evidence (Context7, 2026-12-07): DataStore docs list **1.3.0** with typed `datastore` and Android-free `datastore-core` artifacts, a kotlinx-serialization JSON `Serializer` pattern throwing `CorruptionException`, and `ReplaceFileCorruptionHandler`. kotlinx.serialization docs show plugin setup with Kotlin **2.4.10**, `ignoreUnknownKeys` and sealed-class polymorphism. Versions are indicative only; exact versions are pinned from Maven in the version catalog when each dependency is added. The iOS file-path/Okio setup for DataStore KMP was not in the returned snippets; verify when `:data` is created.

Alternatives considered:
| Option | Verdict |
|---|---|
| SQLDelight 2.4.0 (Android + native drivers confirmed) | Works on both platforms; schema/codegen overhead unjustified for ~5 small records |
| Room 3.0.3 (KMP, KSP, `BundledSQLiteDriver`) | Same objection, plus KSP; reconsider only if statistics/history grow (out of scope) |
| Preferences DataStore (key–value) | Fine for prefs, awkward for lists/session; typed JSON covers all four files uniformly |
| Hand-written expect/actual file store | Smaller dependency surface but re-implements atomic write and change notification |

## 7. Validation against representative games
| Game | Needs | How the contract covers it | Gaps / notes |
|---|---|---|---|
| Outsider (bluff/deduction) | Secret word per player, pass-the-phone reveals, discussion timer, voting | `PASS_THE_PHONE`; reveal phases set `secretVisible`; `toCheckpoint` returns to "pass to next player" gate; votes are actions; `Winners` result | Word list is bundled content inside the module (English only); content rating per list |
| Time Bomb (speed) | Hidden random fuse, pass under pressure, backgrounding | Fuse length drawn via injected `Random` at `newGame`; `Elapsed` actions; `onPause` freezes fuse | Must not leak remaining time in UI; checkpoint may restart the round (game decides) |
| Pantomime (acting, teams) | Teams, rounds, prompt cards, turn timer, scores | `TeamRules(REQUIRED, 2..4)`, `PartyService.balance`, settings for rounds/timer; `Ranking` result | Prompt shown only to actor → `secretVisible` during acting |
| Mäxchen (dice/bluff) | Private dice roll, claim, challenge, lives | Roll via `Random` in `reduce`; roll hidden between players (`secretVisible`); lives instead of drinking | Physical-phone "cover" gesture must have a button alternative (accessibility) |
| Broken Picture (drawing chain) | Alternating draw/guess per player, only previous item visible | Strokes stored as serializable vectors in state; chain is engine state; `NoScore` result | Largest state blob (drawings): keep vector, bounded points per drawing; session JSON grows to tens of KB, acceptable for DataStore |

Contract gaps found:
- **Mood** (FR-14 recommendations) is not a metadata field. Proposed: add `moods: Set<Mood>` to metadata rather than inferring from tags. Needs confirmation.
- **Featured** placement is editorial, kept outside game metadata (static list in `:composeApp`).
- No game needs network, sensors beyond touch, or cross-session statistics; none needs a new shell capability beyond `GameEffects` (sound/haptics). Guess Me's tilt control would add a motion input; not required for the representative set — accessible button alternative is mandatory anyway.

## 8. Dependency injection and testing
**DI (proposed): manual constructor injection.** One `AppContainer` in `:composeApp` builds repositories (`:data`), services (`:core`) and the registry once per process; Android and iOS entry points pass platform specifics (file directory, Android `Context`). State holders receive dependencies via constructors or small factories. No Koin/Hilt/kotlin-inject: the graph is ~10 objects and a framework would add startup and learning cost without benefit. Revisit if wiring exceeds one readable file.

| Layer | Tests | Where | Device? |
|---|---|---|---|
| Game engines | Scripted action sequences with seeded `Random`; every state round-trips through `stateSerializer`; `toCheckpoint` never leaves a secret visible; `validate` boundaries (min/max, teams, settings) | `commonTest` per game module | No |
| Registry & catalogue | Unique IDs, metadata consistency, categories hide empty, search/filter cases, recommender never violates player count | `:core` `commonTest` | No |
| Services | Session lifecycle (replace, corrupt, incompatible, completion once), history uniqueness/cap/order, balance fairness, favorites | `:core` `commonTest` with in-memory fake repositories and fake `Clock` | No |
| Persistence | Read/write round-trip, corrupt file handling per table above | `:data` host tests on temp files; iOS simulator test in CI | Simulator only |
| UI / state holders | State holder unit tests with fakes; a few Compose UI tests for setup errors and replace dialog | `:composeApp` | Optional |
| Interruption, accessibility, playtests | Background/kill/restore, airplane mode, TalkBack/VoiceOver | Physical devices (M07) | Yes |

CI ([ci-cd plan](../deployment/ci-cd.md)) runs all `commonTest` tasks on Linux and iOS simulator tests on macOS.

## 9. Not built in V1
Backend, network calls, analytics SDKs, accounts or cloud sync, dynamic/downloadable game plugins or reflection-based discovery, local/online multiplayer rooms, permanent saved groups, detailed statistics, save-state migrations, DI framework, database engine. Consistent with requirements "Out of scope".

## 10. Open questions
1. Approve DataStore + kotlinx-serialization JSON (one file per concern) as the persistence library?
2. Approve manual constructor injection (no DI framework)?
3. Approve modules `:composeApp`, `:core`, `:ui`, `:data`, `:games:<id>` — with only `:androidApp`, `:composeApp` and `:core` at #13?
4. Add `moods` to game metadata for FR-14, or derive mood from tags/categories?
5. Incompatible save after an app update (`stateVersion` changed): discard with explanation (proposed for V1) or require per-game migrations?
6. Does restarting from pause count as a new history start (proposed: yes, updates the timestamp, never duplicates)?
7. Android/iOS OS minimums (still TBD in decisions) — needed by #13 to set `minSdk` and the iOS deployment target.

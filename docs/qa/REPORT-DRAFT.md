# Bazilo QA draft

Status: logic pass is done for all four games. UI keyframes are still being recorded. This file is the hand-off if the run is interrupted. Do not treat it as the final `docs/qa/REPORT.md`.

Host: macOS x86_64, JDK 21 (`/usr/local/Cellar/openjdk@21/21.0.11`), Android SDK `~/Library/Android/sdk` in `local.properties` (gitignored). `timeout` is not on this Mac; every Gradle command used `perl -e 'alarm shift; exec @ARGV' SECONDS`. Kotlin/Native cannot compile `iosArm64` or `iosSimulatorArm64` on this host, so there is no iOS binary.

Rules contract: the text on each game's Instructions screen (`*Game.kt`) and `docs/games/*/game-design.md`. Those match the code. They do not match the longer Pantomime checklist in the QA brief (14 categories, Expert, a time bonus, unlimited teams, rounds 1–12, Shuffle us, a Speed ramp). That mismatch is recorded in the table. It is not filed as a defect against the rules a player can read in this build.

## Part 1 — build and existing tests

Command (1500s cap, `--no-build-cache`):

`ktlintCheck testAndroidHostTest :composeApp:jvmTest :androidApp:assembleDebug`

- `ktlintCheck` finished. No ktlint failure was printed.
- `testAndroidHostTest`: 197 tests, 0 failures, 0 errors, 0 skipped. XML under `*/build/test-results/testAndroidHostTest/` for composeApp, core, data, ui, and all four games.
- `:androidApp:assembleDebug` finished.
- `:composeApp:jvmTest` was still running when the 1500s alarm killed the process (exit 142). Last stack: `PlaythroughTest.bussenTwelveHard` → `playBussen` (`PlaythroughTest.kt:295` and `:365`). The suite had already moved through Pantomime, Speed, and Outsider. This is the desktop playthrough pumping a virtual clock through sand timers and card-by-card taps, plus infinite animations. The Bussen engine itself finishes a 30-player game (seed test below). Not filed as an endless game.
- Compiler warnings only: unused expression `AdsHostTest.kt:41`, experimental coroutines opt-in `GameFlowTest.kt:150`, unused `runCatching` `Playthrough.kt:190`.

## Part 2 — session seeds

Throwaway tests (not part of the app, not committed): `games/*/src/commonTest/.../QaSeedTest.kt`. All passed.

| Game | Test | Time | Result |
| --- | --- | --- | --- |
| Bussen | `QaSeedTest` 2 tests | 2.915s | pass |
| Time Bomb | `QaSeedTest` 4 tests | 0.383s | pass |
| Outsider | `QaSeedTest` 1 test | 0.809s | pass |
| Pantomime | `QaSeedTest` 4 tests | 0.644s | pass |

What those runs checked:

- Bussen: 200 seeds, 2 or 8 players, rotating rows/order/bus. Every game reached `RESULTS`. Mid-game checkpoint restored the same view. Equal higher/lower misses, inside/outside misses, and tied riders all occurred. One 30-player classic game (3 rows, bus 3) finished and used at least 3 decks. `{`, `not json`, and a version-3 save rewritten as version 1 were rejected.
- Time Bomb: 200 Standard and 200 Relaxed fuses, each inside that pace's range, more than 20 distinct values each. For 40 seeds the fuse number is not in `view().toString()`, a pause at 4s leaves `remainingMs == fuse - 4000`, a resume at a new clock does not burn the pause, and expiry at the exact millisecond booms on the starter. A pass at the exact fuse does not move the bomb. A two-round game and a two-team game score the fewest marks, ties included. 1 player, 13 players, `{`, and `nope` are rejected.
- Outsider: 200 seeds, 3 or 10 players, 1 or 5 rounds, 1 or 2 clue laps, timer 0/60/120/180, last chance on and off, every theme and difficulty. Exactly one outsider, one shared word, word not in the public view before clues, no repeated word in a game, self-vote throws. Caught / guessed / wrong suspect / split scores match the instructions. Checkpoint restores scores and phase. `{` and `nope` are rejected. The outsider seat changed across seeds.
- Pantomime: Got it at the start and with 1 ms left scores the flat card (3/5/10), not a time bonus. Time up scores 0 and still has an open word. One New word then Foul is 0. A second New word then Foul is −1. Speed: a guessed word kept, Foul ends the turn. Changing through the 48 hard cards wraps and repeats the same level. 20 games, 2 or 4 teams, 1 or 5 rounds: pause mid-turn, restore, same card and remaining time. 1 team, 5 teams, 12 rounds, and `{` are rejected.

## Findings so far

### BUG

#### A-01 Android rotation pauses the game and sends Pantomime back to the hand-off

- Where: every game, Android activity
- Steps: start a game, rotate the phone
- What happens: `MainActivity` has no `android:configChanges` (`androidApp/src/main/AndroidManifest.xml:9-16`). Rotation recreates the activity and delivers `ON_PAUSE`. The shell then pauses the session and, if the route is Gameplay, opens the pause screen (`AppShell.kt:96-100`, `Navigation.kt:101`). Pantomime's pause also moves PEEK/ACTING back to HANDOFF (`Pantomime.kt:274-279`). The word and the clock are kept; the acting screen is not.
- What should happen: rotation does not pause the game and does not change the phase.
- Evidence: manifest and the two call sites above. Not yet played on the emulator.

#### A-02 The Sound setting does nothing

- Where: Settings, and every game moment that should make a noise
- Steps: turn Sound off or on, play Time Bomb through a tick and a boom, or Pantomime through a guess
- What happens: `rememberGameEffects` implements `sound()` as `Unit` and never reads `Preferences.sound` (`GameScreens.kt:606-613`). Time Bomb still asks for a tap on every tick (`TimeBombUi.kt:178-183`) and an alert on the boom (`TimeBombUi.kt:114-116`). Nothing is played. Vibration does honour its switch (`GameScreens.kt:614-616`). There is no Music switch.
- What should happen: Sound on plays the cue for that moment (Time Bomb's tick speeds up with elapsed heat, and there is a boom). Sound off, and the pause screen, stay quiet.
- Evidence: `GameScreens.kt:613`, `TimeBombUi.kt:84-85` and `:182`.

#### A-03 A tie is announced, then drawn as 1st, 2nd and 3rd

- Where: results, every scored game
- Steps: finish a game where two players or teams share the top score
- What happens: the headline is "It's a tie!" (`GameFlow.kt:159`). The lines are still "1. …", "2. …" from the list index (`GameFlow.kt:160`). The podium takes the first three and gives them different block heights (`TableParts.kt:137-142`).
- What should happen: tied places share a rank and a podium height.
- Evidence: those lines. Engine winner sets were correct in the seed tests.

#### A-04 iOS does not blank the app-switcher snapshot

- Where: any secret screen (Outsider word, Pantomime word, Time Bomb while it is live)
- Steps: on iPhone, open the app switcher while a secret is showing
- What happens: Android sets `FLAG_SECURE` while `secretOnScreen()` is true (`SecureWindow.android.kt:9-16`). The iOS actual is empty (`SecureWindow.ios.kt:5-6`). The shell paints a cover on `ON_PAUSE` (`AppShell.kt:96-97`), which is a race with the snapshot, and `covered` is forgotten if the composition is recreated.
- What should happen: the switcher thumbnail does not contain the word or the live bomb.
- Evidence: the two SecureWindow files. Not confirmed on a device. Android flag is present in code only.

#### O-01 The Outsider discussion clock is not part of the save

- Where: Outsider, "Who's bluffing?"
- Steps: start a 3-minute discussion, tap +30s, pause, save and exit, resume from Home
- What happens: the countdown and the extra 30 seconds live in `remember`, keyed only by the round (`OutsiderUi.kt:354-376`). A new composition starts the full timer again. The code comment says this is a shortcut (`OutsiderUi.kt:349`). Scores, the word, and whose turn it is do restore (seed test).
- What should happen: remaining time, including +30s, is the same after resume.
- Evidence: `OutsiderUi.kt:347-376`.

#### P-01 A level's cards repeat once that pile is used up

- Where: Pantomime, New word (and Speed, which draws the same way)
- Steps: on a hard card, tap New word until the hard pile (48 cards) is exhausted. The turn allows 50 changes (`Pantomime.kt:16`, `:235`).
- What happens: the next card is `pool[cursor % pool.size]` (`Pantomime.kt:136-139`). The level does not change. A card already shown comes back. A normal 4-team, 5-round game deals about 20 cards per level and does not hit this. The on-screen rules do not mention a fallback.
- What should happen: if the release rule is "no repeats", the next card should be the nearest other level, then a mix, then the least recently shown.
- Evidence: `Pantomime.kt:136-139`. `QaSeedTest.wordsRepeatOnceALevelIsExhausted` passed by observing the wrap. Bank: 181 cards, unique ids and texts. Easy 72, medium 61, hard 48, six categories, three levels.

### UX

#### U-01 Start looks tappable when the setup is invalid

- Where: Set up, every game
- Steps: open a game with too few players, tap Start
- What happens: Start is always a primary button (`GameScreens.kt:266`). The tap does not start; it scrolls to the error (`GameScreens.kt:193-198`).
- What should happen: Start is visibly disabled, or the error is already on the button.
- Evidence: `GameScreens.kt:265-266`.

#### U-02 Time Bomb needs a second tap after Resume

- Where: Time Bomb, pause screen, then the table
- Steps: pause a live round, tap Resume
- What happens: Resume only pops the pause route (`GameScreens.kt:444`). The engine stays paused until LIGHT IT / Continue (`TimeBombUi.kt:145-161`). The fuse is not reset (seed test).
- What should happen: one Resume returns to the live round with the same fuse.
- Evidence: those two sites.

#### U-03 Bussen's ending looks like somebody won

- Where: Bussen results
- Steps: finish a game where someone rode the bus
- What happens: the shell headline is "Game over" with no lines (`GameFlow.kt:166`), which matches "nobody wins". Under that, the game draws a podium of riders by fewest tries, with confetti (`BussenUi.kt:174-186`, `TableParts.kt:162`).
- What should happen: the bus recap does not look like a winner's podium.
- Evidence: those lines.

### POLISH

#### L-01 No music, and no music control

Settings is "Sound and vibration" only (`SettingsScreens.kt:87-105`). Nothing plays music. The Sound switch is A-02, not a separate mixer.

#### L-02 "Teapot" is in the Outsider everyday pack

`Content.kt` everyday/easy includes "Teapot". It is not an alcohol word. The age-rating note lists it as benign. No beer, wine, shot, or drinking prompt turned up in game UI or the four word lists. Card art was not reviewed frame by frame yet.

## Not finished

- Open every keyframe under `composeApp/build/recordings/<flow>/keyframes/`. Recording task is `:composeApp:recordPlaythroughs` (plain `jvmTest` does not set `bazilo.recordings`).
- Playthrough names: `outsider`, `timeBomb`, `timeBombTeams`, `pantomime`, `pantomimeRush`, `bussen`, `bussenTwelveHard`, `shellTour`, `shellTourDark`.
- Emulator `bazilo_preview` and the debug APK were not used yet. Rotation (A-01) needs that.
- Phone in the harness is 412×915 dp at 2x (`Playthrough.kt:35-37`), light plus one dark flow (`timeBombTeams`, `bussenTwelveHard`, `shellTourDark`). 360×640 and a large font were not run.
- Real iPhone, real speaker, real vibration motor.

# Bazilo store QA

Checked on this Mac (x86_64) with JDK 21 and the Android SDK in `local.properties`. No phone was in the loop. Rules were checked against the Instructions screen each game shows, and against `docs/games/*/game-design.md`. Those two agree with the code. They do not agree with every line of the longer Pantomime checklist in the QA brief. That difference is in the table at the end, not in the bug list.

## BLOCKER

None confirmed. No crash, no game that cannot finish, no wrong winner, no secret left on a hand-off or pause screen, and no save that came back empty. The items below are still worth fixing before a store build.

## BUG

### A-01 Android rotation pauses the game

- Status: outdated: tested old code. Re-checked on `e141f47f` (#147). See "Re-test on latest main".
- Where: every game, Android
- Steps: start a game and rotate the phone
- What happens: `MainActivity` does not set `android:configChanges` (`androidApp/src/main/AndroidManifest.xml:9-16`). Rotation recreates the activity, which sends `ON_PAUSE`. The shell pauses the session and, if you were on the table, opens the pause screen (`AppShell.kt:96-100`, `Navigation.kt:101`). Pantomime's pause also sends a peek or an acting turn back to the hand-off (`Pantomime.kt:274-279`). The word and the clock are kept. The screen is not.
- What should happen: rotation does not pause the game and does not change the phase.
- Evidence: the manifest and those call sites. Not played on an emulator.

### A-02 The Sound switch does nothing

- Status: outdated: tested old code. Re-checked on `e141f47f` (#147). See "Re-test on latest main".
- Where: Settings, and every moment that should make a noise
- Steps: leave Sound on, play Time Bomb through a tick and a boom
- What happens: `sound()` is `Unit` and never reads the Sound preference (`GameScreens.kt:606-613`). Time Bomb still asks for a tap on every tick (`TimeBombUi.kt:178-183`) and an alert on the boom (`TimeBombUi.kt:114-116`). Nothing is played. The on-screen rules say the ticking gets faster (`composeApp/build/recordings/time-bomb/keyframes/03-rules.png`). Vibration does follow its switch (`GameScreens.kt:614-616`).
- What should happen: Sound on plays that moment's cue. Sound off, and the pause screen, stay quiet.
- Evidence: `GameScreens.kt:613`, `TimeBombUi.kt:84-85`.

### A-03 A tie is announced, then drawn as 1st and 2nd

- Where: results, every scored game
- Steps: finish with two players or teams on the same top score
- What happens: the headline is "It's a tie!" (`GameFlow.kt:159`). The lines are still numbered from the list index (`GameFlow.kt:160`). The podium gives the first three different heights (`TableParts.kt:137-142`). Time Bomb's tie of Ada and Bea (both 0 marks) puts Ada in the tall centre spot and Bea on the shorter side (`composeApp/build/recordings/time-bomb/keyframes/16-results.png`). Outsider's Ada and Bea, both on 0, get different block heights under "Cy wins!" (`composeApp/build/recordings/shell-tour/keyframes/13-results.png`).
- What should happen: tied places share a rank and a height. The winner set itself was right in the seed runs and in these frames.
- Evidence: `GameFlow.kt:154-161`, `TableParts.kt:137-142`, the two keyframes.

### A-04 iOS does not blank the app-switcher snapshot

- Where: a secret screen (Outsider word, Pantomime word, Time Bomb while it is live)
- Steps: on iPhone, open the app switcher while a secret is up
- What happens: Android sets `FLAG_SECURE` while `secretOnScreen()` is true (`SecureWindow.android.kt:9-16`). The iOS function is empty (`SecureWindow.ios.kt:5-6`). The shell paints a cover on `ON_PAUSE` (`AppShell.kt:96-97`). That cover can lose the race with the snapshot, and it is forgotten if the screen is recreated.
- What should happen: the switcher thumbnail does not contain the word or the live round.
- Evidence: the two SecureWindow files. Not confirmed on a device. Desktop frames of pause and hand-off did not show the secret (Outsider `10-paused.png`, `11-resumed.png`; Time Bomb `10-paused.png`).

### O-01 The Outsider discussion clock is not saved

- Where: Outsider, "Who's bluffing?"
- Steps: start a timed discussion, tap +30s, pause, save and exit, resume from Home
- What happens: the countdown and the extra seconds live only in `remember`, keyed by the round (`OutsiderUi.kt:354-376`). A new visit starts the full timer again. The comment in the file calls this a shortcut (`OutsiderUi.kt:349`). Scores, the word, and whose turn it is do restore (seed test, and `shell-tour/keyframes/12-continued.png` returns to "Give to Ada" with the card face down).
- What should happen: the time left, including +30s, is the same after resume.
- Evidence: `OutsiderUi.kt:347-376`. The live clock itself is clear: `outsider/keyframes/15-discuss-timer.png` shows 1:56, +30s, and Vote now.

### P-01 A Pantomime level repeats once that pile is used up

- Status: outdated: tested old code. Re-checked on `e141f47f` (#147). See "Re-test on latest main".
- Where: Pantomime, New word, and Speed (same draw)
- Steps: on a hard card, tap New word until the 48 hard cards are gone. A turn allows 50 changes (`Pantomime.kt:16`, `:235`).
- What happens: the next card is `pool[cursor % pool.size]` (`Pantomime.kt:136-139`). The level stays hard. A card already shown comes back. A normal 4-team, 5-round game deals about 20 cards a level and does not hit this. The Instructions screen does not mention a fallback.
- What should happen: if a word must not repeat, the next card should be the nearest other level, then a mix, then the least recently shown.
- Evidence: `Pantomime.kt:136-139`. `QaSeedTest.wordsRepeatOnceALevelIsExhausted` watched the wrap. Bank: 181 cards, all ids and texts unique. Easy 72, medium 61, hard 48. Six categories, three levels (3/5/10 points, 60/70/90 s). No drink words in the list.

## UX

### U-01 Start is easy to miss, and it looks ready when it will not start

- Where: Set up
- Steps: open Time Bomb or Outsider. With too few players, tap Start.
- What happens: Start stays a primary button (`GameScreens.kt:266`). A bad setup only scrolls to the error (`GameScreens.kt:193-198`). On the recorded phone (412×915 dp) the button is below the fold: Time Bomb setup ends on the prompt row (`time-bomb/keyframes/06-setup.png`), Outsider setup ends on a clipped purple bar (`outsider/keyframes/06-setup.png`).
- What should happen: the error is obvious, and Start is on screen or clearly disabled.
- Evidence: `GameScreens.kt:265-266`, those keyframes.

### U-02 Time Bomb needs a second tap after Resume

- Where: Time Bomb, after pause
- Steps: pause a live round, tap Resume
- What happens: Resume only closes the pause sheet (`GameScreens.kt:444`). The table still says "Paused" and the bomb is asleep until Continue (`time-bomb/keyframes/11-resumed.png`, `TimeBombUi.kt:145-161`). Continue then shows the same prompt and the same holder (`12-continued.png`). The fuse is not reset (seed test).
- What should happen: one Resume is back in the live round.
- Evidence: `11-resumed.png`, `12-continued.png`.

### U-03 Time Bomb draws two podiums, and the bomb covers the holder

- Where: Time Bomb, the live table and the results
- Steps: pass the bomb until it sits on a player; finish the game
- What happens: the bomb is large enough to cover the holder's face. Bea's name sits on the bomb (`time-bomb/keyframes/09-pass-slide.png`), and Dan's does too (`13-bomb-mid-round.png`). Results then draw the shell podium and, under it, a second podium of soot marks (`16-results.png`, `TimeBombUi.kt:215-226`).
- What should happen: you can read who holds the phone. One board shows the marks.
- Evidence: those three keyframes and `TimeBombUi.kt:213-226`.

### U-04 Bussen's ending looks like somebody won, and the pyramid covers the first hand

- Where: Bussen, pyramid and results
- Steps: play to a pyramid match; finish a game where someone rode the bus
- What happens: the rules say nobody wins (`BussenGame.kt:56`). The shell headline is "Game over" (`GameFlow.kt:166`, `bussen/keyframes/24-results.png`). Under that, Bea’s one try is a taller block than Ada’s two (`24-results.png`, `BussenUi.kt:174-186`, `TableParts.kt:162`). On the pyramid, Ada's name and the top of her cards are cut off by the table (`bussen/keyframes/12-pyramid-play-or-keep.png`). Empty deal slots are dashed, not faces (`07-deal-question.png`), so a card does not look dealt early.
- What should happen: the bus recap does not look like a winner's podium, and every hand is fully visible.
- Evidence: `BussenGame.kt:56`, `12-pyramid-play-or-keep.png`, `07-deal-question.png`.

### U-05 The Outsider's mask sits on the vote count

- Where: Outsider, the catch and the escape
- Steps: finish a vote
- What happens: the outsider's seat gets a mask picture on the top-left and the vote count on the top-right (`OutsiderUi.kt:571-572`). On the ring they collide with each other and with the centre card (`outsider/keyframes/22-reveal-caught.png`, `25-reveal-escaped.png`). The numbers themselves were right: Dan had 3 when the other three voted for him; round 2 showed Ada 3 and Bea 1, and Cy (the outsider) escaped for +2.
- What should happen: the vote count and the mask are both readable.
- Evidence: `OutsiderUi.kt:571-572`, those keyframes. Last chance stays face down until Show word (`23-last-chance-word.png`). A peek shows the word only while held (`09-peek-word.png`) and the outsider only sees the mask (`12-peek-outsider.png`).

### U-06 Pantomime's card says 4–20 players

- Status: outdated: tested old code. Re-checked on `e141f47f` (#147). See "Re-test on latest main".
- Where: Home and Explore
- Steps: read the Pantomime card
- What happens: the chip says 4–20 (`shell-tour/keyframes/02-explore.png`, `PantomimeGame.kt:34-40`). The game is 2–4 named teams and does not use the player list (`teamsOnly = true`). The instructions say "Make 2–4 teams".
- What should happen: the card says 2–4 teams.
- Evidence: `PantomimeGame.kt:34-40`, `02-explore.png`.

## POLISH

### L-01 No music, and no music control

- Status: outdated: tested old code. Re-checked on `e141f47f` (#147). See "Re-test on latest main".

Settings is Sound and vibration only (`shell-tour/keyframes/15-settings.png`, `SettingsScreens.kt:87`). Nothing plays music. The Sound switch is A-02.

### L-02 "Teapot" is in the everyday pack

Outsider's first word in the recorded game was Teapot (`outsider/keyframes/09-peek-word.png`, `Content.kt` everyday/easy). It is not an alcohol word. The age-rating note already lists it. No beer, wine, shot, or drinking prompt showed up in the four word lists or the screens that were opened.

### L-03 The boom throws confetti

Time Bomb celebrates the explosion (`time-bomb/keyframes/14-boom.png`). The person who just lost the round is under the burst. A boom can be loud without looking like a win.

## What was run

Part 1 command, 1500s cap, `--no-build-cache`:

`ktlintCheck testAndroidHostTest :composeApp:jvmTest :androidApp:assembleDebug`

- ktlint finished with no failure printed.
- `testAndroidHostTest`: 197 tests, 0 failures, 0 errors. That includes the existing game rule tests.
- `:androidApp:assembleDebug` finished.
- `:composeApp:jvmTest` was still inside `PlaythroughTest.bussenTwelveHard` (`PlaythroughTest.kt:295`, `playBussen` at `:365`) when the alarm killed the process (exit 142, about 25 minutes). The engine finishes a 30-player game (seed test). The desktop recorder is slow because it steps a virtual clock through full timers and infinite animations. Not an endless game.
- Warnings only: unused expression `AdsHostTest.kt:41`, coroutines opt-in `GameFlowTest.kt:150`, unused `runCatching` `Playthrough.kt:190`.
- This host cannot compile the iOS targets.

Seed runs (throwaway `QaSeedTest` in each game, not shipped):

| Game | Seeds and edges | Result |
| --- | --- | --- |
| Bussen | 200 games, 2 or 8 players, rotating rows, order and bus; one 30-player game; mid-game restore; equal higher/lower; inside/outside misses; tied riders; `{`, plain text, and a version-1 save rejected | pass, 2.9s |
| Time Bomb | 200 Standard and 200 Relaxed fuses, all in range, more than 20 distinct values each; 40 pauses that keep the fuse and hide it; pass on the exact boom stays with the holder; two-round and team scoring; 1 and 13 players rejected; corrupt saves rejected | pass, 0.4s |
| Outsider | 200 games, 3 or 10 players, 1 or 5 rounds, both clue laps, timers 0/60/120/180, last chance on and off; one outsider; word hidden; no self-vote; caught, guessed, wrong suspect and split scores; restore; corrupt saves rejected | pass, 0.8s |
| Pantomime | flat 3/5/10 at the start and at 1 ms left; time up is 0 and still shows the word; one New word then Foul is 0; a second New word then Foul is −1; Speed foul keeps guessed words and ends the turn; hard pile wraps; 20 games of 2 or 4 teams and 1 or 5 rounds with a mid-turn restore; 1 team, 5 teams, 12 rounds, and `{` rejected | pass, 0.6s |

Frames opened, light theme, 412×915 dp: every keyframe of `outsider` (26), `time-bomb` (16), `shell-tour` (15), and every Bussen keyframe (`01`–`24`). The bus shows Ada riding, a wrong guess, "Start over", try 2 with a new face-down row (`22-bus-reshuffled.png`), then "Next rider" (`23-bus-arrived-confetti.png`). Results say "Game over" and then rank the riders by tries (`24-results.png`). Home, Explore, Party, player edit, Settings, pause, save and exit, resume from Home, and Home after results all go where their labels say (`shell-tour/keyframes/11-home-continue.png`, `12-continued.png`, `14-home-after-game.png`).

## Rules against the Instructions screen

| Game | Rules match the screen | Seeds | Bugs |
| --- | --- | --- | --- |
| Bussen | Yes. Four questions, equal rank is wrong, pyramid Play/Keep, bus restarts on a miss, most cards ride, nobody wins in the engine. | 200, plus one 30-player game | U-04 |
| Time Bomb | Yes. Secret fuse, tick speeds up from elapsed time (not a countdown), fewest marks win, ties share, pause does not reset the fuse. | 200 per pace, plus 40 pause seeds | A-02, A-03, U-02, U-03 |
| Outsider | Yes. One outsider, word hidden until the peek, no self-vote, unique highest is caught, a tie escapes, last chance +2 or holders +1, 1–5 rounds. | 200 | O-01, A-03, U-05 |
| Pantomime | Yes, against this build's instructions (2–4 teams, rounds 1–5, flat 3/5/10, helpers, foul ends the turn, Speed is 120 s). Not the other checklist (14 categories, Expert, a time bonus, unlimited teams, rounds 1–12, Shuffle us, a Speed ramp, foul that continues). | 20 full games, plus the clock and bank cases | P-01, U-06, A-01 |

A-01, A-02 and A-04 apply to every game.

## Not tested

- A real iPhone. This Mac cannot compile the iOS targets, so A-04 is from the source only.
- A real speaker and a real vibration motor. The sound path plays nothing. The vibration path checks the preference and then asks for a haptic.
- An Android emulator, so rotation (A-01) was not watched on a device. The debug APK did build.
- 360×640 and a large system font. The recorder is fixed at 412×915 dp, density 2 (`Playthrough.kt:35-37`).
- Dark theme frames (`timeBombTeams`, `bussenTwelveHard`, `shellTourDark`).
- Pantomime and Speed frames, and the 12-player Bussen play-through. The first full desktop suite was still in that 12-player game at 25 minutes.
- The Library tab. The screen has an empty state and a continue button (`LibraryScreen.kt:54-79`); it was not opened.
- TalkBack on a device. Several cards set a content description (the Outsider peek describes the word only while the card is face up, `OutsiderUi.kt:241`). That was not run with a reader.

## Top 10 before the store release

1. Play sound, and honour the Sound switch and pause. Time Bomb's tick and boom are the game (`A-02`).
2. Do not pause, and do not send Pantomime back to the hand-off, when the phone rotates (`A-01`).
3. Blank the iOS app-switcher snapshot the way Android already blanks it (`A-04`).
4. Save the Outsider discussion clock, including +30s (`O-01`).
5. Draw a tie as a tie: same place, same podium height (`A-03`).
6. Time Bomb: one Resume relights the same fuse, the bomb does not cover the holder's name, and results are one board (`U-02`, `U-03`).
7. Keep the first Bussen hand out from under the pyramid, and don't dress the bus recap up as a win (`U-04`).
8. Don't deal a Pantomime word that was already shown once that level's pile is empty (`P-01`).
9. Keep Start on screen, and make a bad setup look like it cannot start (`U-01`).
10. Say "2–4 teams" on the Pantomime card, and move the Outsider mask off the vote count (`U-06`, `U-05`).

## Re-test on latest main

Re-checked only Pantomime v3, sound, rotation, and the Home/Explore card. The tree was `e141f47f` (`fix(app): leaving results goes Home instead of reopening them (#146) (#147)`), which is #147. `WordBank.kt` has 1,680 prompts, 1,680 unique texts, 14 categories × 4 levels × 30. `AndroidManifest.xml` sets `android:configChanges`. Line numbers below are from that commit. The desktop engine does not play audio (`Playback.jvm.kt:13`), and this Mac has no emulator, so sound and rotation were read and unit-tested, not heard or rotated on a device.

### A-01 Android rotation pauses the game

- Status: outdated: tested old code.
- Where: `androidApp/src/main/AndroidManifest.xml`
- Steps: read the activity entry on `e141f47f`
- What happens: the activity sets `android:configChanges="orientation|screenSize|screenLayout|smallestScreenSize|keyboardHidden|density"` (`AndroidManifest.xml:11-15`). The comment says recreation would fire `ON_PAUSE` and pause the game. `ON_PAUSE` still pauses and leaves the table (`AppShell.kt:102-107`), which is the path for leaving the app, not for a configuration change the activity declares it will handle.
- What should happen: rotation does not recreate the activity, so it does not pause.
- Evidence: the manifest. Not watched on a device.

### A-02 The Sound switch does nothing

- Status: outdated: tested old code.
- Where: Settings, and every game moment
- Steps: read `AudioGate`, each game's moment map, and the call sites; run `AudioGateTest`, `PantomimeAudioTest`, and `TimeBombAudioTest`
- What happens: `rememberGameEffects` plays through `LocalAudio` (`GameScreens.kt:741-742`). `AudioGate.play` returns immediately when Sounds is off, plays a track only when Music is on and otherwise stops it, and vibrates only when Vibration is on (`Audio.kt:120-158`). A fresh `Preferences` is sound on, music off, vibration on (`Library.kt:42-47`). Settings has three switches under "Sound, music and vibration" (`SettingsScreens.kt:88-115`). The pause sheet's speaker is Mute / Unmute (`GameScreens.kt:576-577`) and `toggleMute` turns sound and music off or on together and leaves vibration (`Library.kt:54-56`). `AudioGateTest` (2 tests, 0 failures) checks that mute drops effects, stops music, and still vibrates, and that music off stops instead of starting.
- What should happen: each moment below plays its sound, and the three switches and the pause mute are obeyed.
- Evidence: those files, plus the moment map.

Moments, from the audio files and the UI that calls them:

- Pantomime (`PantomimeAudio.kt:23-47`, `PantomimeUi.kt:119-153`, `:437`): show word `FLIP`, ordinary taps `TAP`, Start `DING`, Classic Got it `CHEER` and a vibration, Speed Got it `DING` with no vibration, Skip `WHOOSH`, Change word `SWOOSH`, Foul `BUZZER` and a vibration. The visible clock ticks only for the last 10 seconds, then `TIME_UP` and a vibration at 0. A tap after the deadline plays the bell, not a score. `PantomimeAudioTest` (3 tests, 0 failures) checks those sounds and that Sounds off plays none of them.
- Time Bomb (`TimeBombAudio.kt:18-22`, `TimeBombUi.kt:115-183`): arm `FUSE`, pass `WHOOSH`, boom `BOOM`. The secret beat is `null`. `TimeBombAudioTest` (1 test, 0 failures) plays every moment and the list is fuse, whoosh, boom, with no `TICK`.
- Outsider (`OutsiderAudio.kt:19-44`): flip `FLIP`, pass `WHOOSH`, drum roll `DRUM_ROLL`, vote `POP`, caught or guessed `CAUGHT`, wrong suspect or split `ESCAPED`, last chance `JINGLE`. The discussion clock ticks only in the last 10 seconds, then `TIME_UP`.
- Bussen (`BussenAudio.kt:11-35`): a deal is `FLIP` and `SLIDE`, plus `DING` or `THUD` for the guess. The pyramid plays `PYRAMID` only on a flip. The bus is `DING` or `THUD`, and `HORN` plus a vibration when the rider arrives. Results are silent.
- Menus use `THEME`. Gameplay and the in-app pause screen use that game's loop (`Navigation.kt:62-74`). Results are silent. Leaving the app pauses the player (`AppShell.kt:104`, `Playback.android.kt:120`). The pause sheet itself keeps the loop until Mute or Music off.

### L-01 No music, and no music control

- Status: outdated: tested old code.
- Where: Settings, and `ui/src/commonMain/composeResources/files/music`
- Steps: list the music files and read the Music switch
- What happens: five tracks are in the app: `theme.m4a`, `bussen.m4a`, `time_bomb.m4a`, `outsider.m4a`, `pantomime.m4a`. Settings has a Music switch. A fresh install leaves Music off, so the first launch is quiet until it is turned on.
- What should happen: music exists and the switch controls it.
- Evidence: those files, `SettingsScreens.kt:98-105`, `Audio.kt:129-134`. Not heard on a speaker.

### P-01 A Pantomime level repeats once that pile is used up

- Status: outdated: tested old code.
- Where: Pantomime draw
- Steps: read `nextPrompt` and run the bank, fallback, rules, and seed tests
- What happens: an unused card in the chosen category comes first, then the nearest level (a tie goes to the easier one), then another category, and only after all 1,680 cards the least recently shown (`PromptFallback.kt:9-22`). The modulo wrap is gone.
- What should happen: no repeat until the bank is used, then the least recently shown.
- Evidence: `PromptFallbackTest` (3), `WordBankTest` (3), `PantomimeRulesTest.classicDrawFallsBackToNextLevelInTheSameCategory`, `speedDrawFallsBackToNearestLevelThenMixWithoutRepeating`, `speedReusesLeastRecentlyShownOnlyAfterTheWholeBank`. The throwaway `QaSeedTest` saw no repeat inside 20 short Speed turns. All 33 Pantomime JVM tests passed (0 failures).

### U-06 Pantomime's card says 4–20 players

- Status: outdated: tested old code.
- Where: Home and Explore
- Steps: open Home, then Explore into Pantomime details
- What happens: the chip is `4+` and `10–30 min` (`pantomime/keyframes/01-home.png`, `02-game-details.png`). Explore uses the same `GameStats` as Home (`ExploreScreens.kt` → `GameArt.kt:35-38`). `countLabel` prints `4+` when there is no maximum (`CatalogueLabels.kt:73-76`). The game is 4 or more players, teams required, 2 or more teams, no team cap (`PantomimeGame.kt:34-41`), and 10–30 minutes (`PantomimeGame.kt:42`).
- What should happen: the card matches that range.
- Evidence: those keyframes and `GameArt.kt:35-38`.

### Pantomime v3

The Instructions screen on this build is the v3 rules (`pantomime/keyframes/03-rules.png`, `PantomimeGame.kt:46-57`).

- Make teams / Shuffle us: both chips are on setup (`04-setup-no-rounds.png`). Shuffle us of Ada, Bea, Cy, and Dee made two teams of two, Bea and Cy against Dee and Ada, with Shuffle again (`pantomime-rush/keyframes/04-shuffled-teams.png`). `TeamShuffleTest` (3 tests) and a shuffle of 21 names into 10 teams (each team at least 2, sizes differ by at most 1) passed in `QaSeedTest`.
- Rounds 1–12 required: with rounds still on Choose, the screen says "Choose the number of rounds" and "Fix the items above to start" (`04-setup-no-rounds.png`). The play-through asserts Start is not clickable until Increase Rounds. The setting is 0–12 and 0 is rejected (`Pantomime.kt:26`, `QaSeedTest`). One round and 12 rounds both finish in the 40-seed run.
- 14 categories, 4 levels: Easy 3/60, Medium 5/70, Hard 8/80, Expert 12/90 (`07-level-cards.png`, `WordBank.kt:3-25`). The category grid shows Movies through Actions, with Cartoons and Music cut off at the bottom, so Books and TV shows are the next scroll (`06-category-cards.png`). The picker is `WordCategory.entries` (`PantomimeUi.kt:273`).
- Time bonus: a Hard word at 47 seconds of 80 scores +8 +5 and the team goes to 13 (`10-timer-mid-turn.png`, `11-fast-guess.png`). That is the written example (50 of 80 is also 8+5; `PantomimeRulesTest.classicHasFourTimersAndRoundsUpTheTimeBonus`). A Medium word guessed on a full clock is +5 +5 (`pantomime-ten-teams/keyframes/06-ten-teams-race.png`). Across 40 seeds, an immediate Got it scores twice the dealt card, the last millisecond adds the small bonus, and time up is 0.
- One Change word, −2: the button is offered once (`09-private-word.png`). After one change it reads "Word changed" and cannot be tapped (`12-word-changed.png`). A second change throws. Change then Foul is −1, because the −2 applies on Got it (`16-foul.png`, `PantomimeRulesTest.classicChangeCostsTwoAndIsAvailableOnlyOnce`).
- Foul: Classic foul ends the turn, shows the word, and costs 1 (`16-foul.png`). Speed foul stays in the turn: Foul −1, the clock still running, Skip and Got it still there, and a new word (`pantomime-rush/keyframes/09-speed-foul.png`). At time up that turn is +4, which is the Medium guess (5) minus the foul (`10-speed-time-up.png`).
- Speed ramp and one Easy after three Hard or Expert: a 1-minute Mix turn starts Easy (`06-speed-easy.png`), Skip lands on Medium (`07-speed-medium.png`), Got it lands on Hard (`08-speed-hard.png`), and the foul draws Expert. `PantomimeRulesTest.speedRampsAndShowsEasyAfterThreeHardOrExpertPrompts` covers the easy card after three hard or expert cards. Speed has no time bonus (`speedFoulCostsOneAndKeepsPlayingWithNoTimeBonus`). Team B's later Got it scores 3, an Easy card with no bonus (`11-results.png`).
- No repeats, then the fallback: covered under P-01. The 40-seed games also restore a paused Speed card with the same id and the same time left.
- 2 teams and 10 teams: two teams finish with the higher score winning (`19-results.png`, `pantomime-rush/keyframes/11-results.png`). The setup keyframe is scrolled to the later names (through Flying Pancakes) and the score strip runs off the right and the bottom; a full-clock Medium guess scores 10 (`pantomime-ten-teams/keyframes/04-setup-ten-teams.png`, `06-ten-teams-race.png`). The script adds eight teams to the starting two, which is 10. `tenTeamsEachPlayOncePerRoundAndAllAppearInFinalScores` plays 10 teams for 2 rounds and every team scores 12. One team is rejected.

Pause covers the word and keeps the clock: acting at 59 seconds comes back as a hand-off with 58 seconds left (`13-paused.png`, `14-resumed.png`, `15-resume-gate.png`). Time up shows the word and scores 0 (`18-time-up.png`).

| Check | Result | Seeds / frames | Old IDs |
| --- | --- | --- | --- |
| Pantomime v3 rules above | Yes, against the Instructions screen on `e141f47f` | 40 full games (2 or 10 teams, 1 or 12 rounds), 20 Speed turns, 33 JVM tests, 0 failures. Keyframes: `pantomime` 19 (279s), `pantomime-rush` 11 (exit 0), `pantomime-ten-teams` 6 (54s) | P-01 outdated |
| Sound, Music, Vibration, pause mute | Yes in `AudioGate` and the moment maps. Not heard | `AudioGateTest` 2, `PantomimeAudioTest` 3, `TimeBombAudioTest` 1, all 0 failures | A-02 and L-01 outdated |
| Rotation | The manifest handles the configuration change. Not watched on a device | `AndroidManifest.xml:11-15` | A-01 outdated |
| Home / Explore card | `4+` and `10–30 min`, same as the game | `01-home.png`, `02-game-details.png` | U-06 outdated |

Not re-tested on this pass: Bussen, Outsider, and Time Bomb rules, A-03, A-04, O-01, U-01 through U-05, L-02, L-03. A speaker, a vibration motor, an Android emulator, and an iPhone were not used.

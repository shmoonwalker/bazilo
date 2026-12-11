# Sound handoff

Draft PR: https://github.com/shmoonwalker/bazilo/pull/135
Issue: https://github.com/shmoonwalker/bazilo/issues/133
Branch: `feat/sound` at `f0818978`

## Done

- Settings switches: Sounds (default on), Music (default off), Vibration (default on). Saved on `Preferences` (`sound`, `music`, `vibration`) and round-tripped through the DataStore.
- Pause screen speaker button calls `Preferences.toggleMute()`.
- Shared API in `ui/src/commonMain/kotlin/app/bazilo/ui/audio/`:
  - `Audio.kt` — `Sound`, `Track`, `Sfx`, `Music`, `Haptics`, `AudioGate`.
  - `Playback.kt` — `PlatformEngine`, `rememberBaziloAudio()`, `LocalAudio` (silent by default).
  - `Playback.android.kt` — SoundPool (media stream), two MediaPlayers, 0.5 s crossfade, duck to 35% for 400 ms, waveform vibrator.
  - `Playback.ios.kt` — `AVAudioPlayer`, session category ambient, heavy impact twice.
  - `Playback.jvm.kt` — no-op.
- `App` provides `LocalAudio`. `AppShell` calls `setForeground` on pause and resume, which pauses and resumes music.
- `rememberGameEffects` maps `Cue.TAP` → `Sound.TAP`, `Cue.SUCCESS` → `Sound.DING`, `Cue.ALERT` → `Sound.BUZZER`, and `vibrate()` → `Haptics.big()`. `GameEffects.play(Sound)` is there for later call sites. `games/pantomime` is untouched.
- Time Bomb's secret fuse no longer calls `effects.sound` on each visual beat (`TimeBombUi.kt`). LIGHT IT, PASS and BOOM still use the old cues.
- `VIBRATE` is in `androidApp/src/main/AndroidManifest.xml`.
- Tests: `AudioPreferencesTest`, `BaziloStoresTest.audioSwitchesDefaultAndSurviveRestart`, `AudioGateTest`, `AudioFilesTest`, `SettingsModelsTest`.
- Local check passed on `f0818978`: `ktlintCheck`, host tests for core, data, ui, composeApp and the four games, `:composeApp:jvmTest`, `:androidApp:assembleDebug`.

## Next

Audio files, then wire the moments. Do not edit `games/pantomime`.

1. Put AAC `.m4a` files in `ui/src/commonMain/composeResources/files/sounds/` and `files/music/`. Names are the enum name in lower case: `tap.m4a`, `swoosh.m4a`, `cheer.m4a`, `pop.m4a`, `tick.m4a`, `time_up.m4a`, `fuse.m4a`, `whoosh.m4a`, `boom.m4a`, `flip.m4a`, `slide.m4a`, `ding.m4a`, `thud.m4a`, `pyramid.m4a`, `horn.m4a`, `drum_roll.m4a`, `caught.m4a`, `escaped.m4a`, `jingle.m4a`, `buzzer.m4a`, and music `theme.m4a`, `bussen.m4a`, `time_bomb.m4a`, `outsider.m4a`, `pantomime.m4a`. Effects short. Music loops 60–90 s, 96–128 kbps. Total under 6 MB. Not `.ogg`.
2. Write `docs/legal/audio-sources.md` with name, source URL, author and CC0 for every file. Kenney packs already downloaded on this machine under `/tmp/bazilo-audio/kenney/` (interface-sounds, impact-sounds, music-jingles, ui-audio, digital-audio). There is no Kenney pack named Casual Game Sounds. Jingles are short, so the five loops have to come from freesound.org or OpenGameArt, both CC0. No glass clinks, no bottle pops, no drink words. Bus horn is a vehicle horn.
3. App-wide: soft tap on Bazilo buttons, icon buttons, filter chips and picture buttons; a very subtle swoosh when the route changes (not on the first composition); cheer plus pop once when the podium is non-empty. Theme music on Home, Setup and Library only. Game track on Gameplay and Pause. Stop everywhere else, including Results.
4. Time Bomb: `Sound.FUSE` on LIGHT IT, `Sound.WHOOSH` on PASS, `Sound.BOOM` plus `Haptics.big()` on the explosion. No tick. Add a unit test through a fake `Sfx` that the secret beat never requests `Sound.TICK`. Keep the visual beat.
5. Outsider, then Bussen, from their UI moments. Visible timers tick only in the last 10 seconds, then time-up plus vibration. Time Bomb never ticks.
6. Pantomime last, only after PR #132 is merged. Merge `main` into `feat/sound` first.

## Decisions

- The stored name stays `sound`. `music` defaults to false, so old `preferences.json` files still load.
- Mute writes the same saved settings. If either Sounds or Music is on, both turn off. If both are off, both turn on. Vibration is left alone.
- `AudioGate` is the only reader of the switches. `Sound.ducksMusic` is BOOM, CHEER, CAUGHT, ESCAPED.
- Track gain: theme `1f`, games `0.4f`. Crossfade 500 ms. Duck holds 400 ms at 35% of the track gain.
- Compose `LocalHapticFeedback` is only a light click, so `Haptics.big()` uses the platform vibrator. No new library.
- Same track while one is already current does not restart. A track requested in the background starts when the app returns.

## Known problems

- No audio files yet, so every clip is logged and skipped. Nothing is audible.
- This machine is macOS x86_64, so `Playback.ios.kt` has not been compiled. The `ios` check has to run on GitHub. `numberOfLoops` is set as `-1L` because `NSInteger` is a `Long`. If the iOS job says the type is `Int`, change that one assignment.
- The GitHub token cannot read Projects (`read:project` is missing), so the PR was not added to a project board.

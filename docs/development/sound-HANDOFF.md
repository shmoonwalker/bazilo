# Sound handoff

Draft PR: https://github.com/shmoonwalker/bazilo/pull/135
Issue: https://github.com/shmoonwalker/bazilo/issues/133
Branch: `feat/sound` at `09951ce7`

## Done

- Settings switches: Sounds (default on), Music (default off), Vibration (default on). Saved on `Preferences` (`sound`, `music`, `vibration`) and round-tripped through the DataStore.
- Pause screen speaker button calls `Preferences.toggleMute()`.
- Shared API in `ui/src/commonMain/kotlin/app/bazilo/ui/audio/`:
  - `Audio.kt` — `Sound`, `Track`, `Sfx`, `Music`, `Haptics`, `AudioGate`.
  - `Playback.kt` — `PlatformEngine`, `rememberBaziloAudio()`, `LocalAudio` (silent by default).
  - `Playback.android.kt` — SoundPool (media stream), two MediaPlayers, 0.5 s crossfade, duck to 35% for 400 ms, waveform vibrator.
  - `Playback.ios.kt` — `AVAudioPlayer`, session category ambient, heavy impact twice. `import kotlinx.coroutines.IO` so `Dispatchers.IO` resolves on native.
  - `Playback.jvm.kt` — no-op.
- `App` provides `LocalAudio`. `AppShell` calls `setForeground` on pause and resume, which pauses and resumes music.
- `rememberGameEffects` maps `Cue.TAP` → `Sound.TAP`, `Cue.SUCCESS` → `Sound.DING`, `Cue.ALERT` → `Sound.BUZZER`, and `vibrate()` → `Haptics.big()`. `GameEffects.play(Sound)` is there for later call sites. `games/pantomime` is untouched.
- Time Bomb: `Sound.FUSE` on LIGHT IT, `Sound.WHOOSH` on PASS, `Sound.BOOM` plus vibration when the fuse ends. The visual beat calls `BombMoment.BEAT`, which plays nothing. `TimeBombAudioTest` records a fake `Sfx` and asserts `Sound.TICK` is never requested. Resume does not light the fuse again.
- Outsider: `Sound.FLIP` when a card is held open, `Sound.WHOOSH` on Pass on, `Sound.DRUM_ROLL` before the votes, `Sound.POP` as each vote lands, `Sound.CAUGHT` or `Sound.ESCAPED` plus vibration at the unmask, `Sound.JINGLE` when the last guess appears. `discussTick` plays `Sound.TICK` only for seconds 10 down to 1, then `Sound.TIME_UP` plus vibration. `OutsiderAudioTest` covers the clock and the two stings. `main` is merged (ads removed in #134).
- `VIBRATE` is in `androidApp/src/main/AndroidManifest.xml`.
- Tests: `AudioPreferencesTest`, `BaziloStoresTest.audioSwitchesDefaultAndSurviveRestart`, `AudioGateTest`, `AudioFilesTest`, `SettingsModelsTest`.
- CC0 `.m4a` files are in `ui/src/commonMain/composeResources/files/sounds/` (20) and `files/music/` (5). Total 4,827,883 bytes. Inventory is `docs/legal/audio-sources.md`.
- `:ui` sets `androidResources.enable = true`, so Compose files (audio and the existing fonts) are packed into the Android library assets. A debug APK contains them at `assets/composeResources/app.bazilo.ui.generated.resources/files/...`.
- GitHub checks on `a252c037` (the iOS import fix): android pass, ios pass.
- App-wide: Bazilo buttons, icon buttons, filter chips, picture buttons and the tab bar play `Sound.TAP`. A route change plays `Sound.SWOOSH` after the first screen. A non-empty podium plays `Sound.CHEER` and `Sound.POP` once. `soundtrack()` picks `Track.THEME` for Home, Setup and Library, the game loop for Gameplay and Pause, and silence everywhere else (including Results). Covered by `SoundtrackTest`.

## Next

Wire the remaining games. Do not edit `games/pantomime`.

1. Bussen, from its UI moments: flip and slide on a deal, ding or thud for the guess, pyramid on a pyramid flip, bus horn when a rider arrives.
2. Pantomime last, only after PR #132 is merged. It is still an open draft, so leave `games/pantomime` alone.

## Decisions

- The stored name stays `sound`. `music` defaults to false, so old `preferences.json` files still load.
- Mute writes the same saved settings. If either Sounds or Music is on, both turn off. If both are off, both turn on. Vibration is left alone.
- `AudioGate` is the only reader of the switches. `Sound.ducksMusic` is BOOM, CHEER, CAUGHT, ESCAPED.
- Track gain: theme `1f`, games `0.4f`. Crossfade 500 ms. Duck holds 400 ms at 35% of the track gain.
- Compose `LocalHapticFeedback` is only a light click, so `Haptics.big()` uses the platform vibrator. No new library.
- Same track while one is already current does not restart. A track requested in the background starts when the app returns.
- Android library resources stay off in every module except `:ui`. That one flag is what makes `AssetManager` see Compose files. Do not copy files with a custom Sync task.

## Known problems

- This machine is macOS x86_64, so `Playback.ios.kt` is compiled only by the GitHub `ios` job. `numberOfLoops` is `-1L` because `NSInteger` is a `Long`. The job passed on `a252c037`.
- The GitHub token cannot read Projects (`read:project` is missing), so the PR was not added to a project board.
- Bussen still uses the old three cues.
- PR #132 (Pantomime v3) is still an open draft, so Pantomime sounds are not started.

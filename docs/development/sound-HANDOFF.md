# Sound handoff

Draft PR: https://github.com/shmoonwalker/bazilo/pull/135
Issue: https://github.com/shmoonwalker/bazilo/issues/133

## Done

- Settings switches: Sounds (default on), Music (default off), Vibration (default on).
- Saved on `Preferences` in `:core` (`sound`, new `music`, `vibration`) and round-tripped through the DataStore.
- Pause screen speaker button calls `Preferences.toggleMute()`.
- `AudioGate` in `ui/src/commonMain/kotlin/app/bazilo/ui/audio/Audio.kt` drops effects and music when those switches are off, and stops music when Music is off.
- Tests: `core/.../AudioPreferencesTest.kt`, `data/.../BaziloStoresTest.kt` (`audioSwitchesDefaultAndSurviveRestart`), `ui/.../AudioGateTest.kt`, `composeApp/.../SettingsModelsTest.kt`.
- Local check passed: ktlint, host tests for core, data, ui, composeApp and the four games, `:composeApp:jvmTest`, `:androidApp:assembleDebug`.

## Next

Platform playback. Nothing makes a sound yet.

1. `ui/src/androidMain/kotlin/app/bazilo/ui/audio/PlatformAudio.android.kt` — SoundPool for effects, two MediaPlayers for music crossfade (~0.5 s). Stream is media volume. Pause music when the app is backgrounded (`AppShell` already sees `ON_PAUSE`).
2. `ui/src/iosMain/kotlin/app/bazilo/ui/audio/PlatformAudio.ios.kt` — `AVAudioPlayer`, session category `.ambient` so the silent switch wins.
3. `ui/src/jvmMain/kotlin/app/bazilo/ui/audio/PlatformAudio.jvm.kt` — no-op.
4. `expect fun platformAudio(): PlatformAudio` next to `AudioGate`. Load bytes from Compose resources `files/sounds` and `files/music` off the UI thread. Missing file: log and skip, never throw to the caller.
5. Haptics in the same actuals. Compose `LocalHapticFeedback` is only a light click (`HapticFeedbackType.LongPress`), so `Haptics.big()` should use the platform vibrator. Android needs `VIBRATE` in `androidApp/src/main/AndroidManifest.xml`. No new library.
6. Wire `AudioGate` from `rememberGameEffects` in `composeApp/src/commonMain/kotlin/app/bazilo/game/GameScreens.kt` and from `App` / `AppShell` for button taps and menu music. Keep `GameEffects.sound(Cue)` so `games/pantomime` still compiles untouched.

## Decisions

- The stored name stays `sound` (the Sounds switch). A new `music` field defaults to false, so old `preferences.json` files still load.
- Mute writes the same saved settings, not a session-only flag. If either Sounds or Music is on, both turn off. If both are off, both turn on. Vibration is left alone.
- `Sound` and `Track` live in `:ui` so the games can request them. `AudioGate` is the only place that reads the switches.
- Big effects that should duck music later: `BOOM`, `CHEER`, `CAUGHT`, `ESCAPED` (`Sound.ducksMusic`).
- Do not edit `games/pantomime` until PR #132 is merged. Then merge `main` into `feat/sound` and add Pantomime sounds last.

## Known problems

- No audio files yet, and no Android or iOS player. Taps, games and music are silent.
- This machine is macOS x86_64, so the iOS targets cannot be compiled here. The `ios` check has to run on GitHub.
- The GitHub token cannot read Projects (`read:project` is missing), so the PR was not added to a project board.

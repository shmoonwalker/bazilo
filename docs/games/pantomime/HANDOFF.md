# Pantomime v3 handoff

Issue [#131](https://github.com/shmoonwalker/bazilo/issues/131) · draft [PR #132](https://github.com/shmoonwalker/bazilo/pull/132) · branch `feat/pantomime-v3`

## Done

- Opened the issue with the progress checklist and branched from current `origin/main` at `0ff05b7`.
- Baseline `ktlintCheck` and `:games:pantomime:testAndroidHostTest` passed on JDK 21.
- Make teams now supports 2–6 teams in the existing editable team screen. The metadata and engine use the same range.
- `shufflePantomimePlayers` deals shuffled names evenly and has host tests for every supported roster size and team count where all teams can act.
- Setup offers Classic and Speed, requires choosing 1–12 rounds, and shows the 1–3 minute turn length only for Speed. Timer length reaches the engine.
- The checkpoint passed ktlint, 26 Pantomime host tests and 69 app host tests on JDK 21. The app host build needed `-Pkotlin.incremental=false` after a local Kotlin incremental compiler error.

## Next

1. Read the issue and draft PR, then run `./gradlew ktlintCheck :games:pantomime:testAndroidHostTest` with JDK 21 and Android SDK configured.
2. Add the team mode controls to `SetupScreen` in `composeApp/src/commonMain/kotlin/app/bazilo/game/GameScreens.kt`. Reuse `NamedTeams` for Make teams. Use `shufflePantomimePlayers` in Shuffle us and keep its roster and team assignments local to setup.
3. Start the word bank in `games/pantomime`. Lay out 14 categories and four levels with at least 30 reviewed prompts per pair. Add the count, uniqueness and vocabulary checks alongside the current content tests.

## Decisions

- Save this file in the same commit as the checkpoint so every push carries current restart instructions.
- Shuffle us only needs to pass team names and IDs to the existing session. The roster is for allocating groups before play.

## Known problems

- Waiting for the owner's answers on teams outnumbering players and exhausted Speed word pools.
- The draft still plays the v2 turn rules. The internal Random enum remains temporarily for v2 checkpoints and will be removed with the checkpoint version bump. The two keyframe review passes and both CI checks are required before merging.

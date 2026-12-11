# Pantomime v3 handoff

Issue [#131](https://github.com/shmoonwalker/bazilo/issues/131) · branch `feat/pantomime-v3`

## Done

- Opened the issue with the progress checklist and branched from current `origin/main`.
- Read the v2 design and identified the teams-only setup path. No behavior changes yet.
- Baseline `ktlintCheck` and `:games:pantomime:testAndroidHostTest` passed on JDK 21.

## Next

1. Read the issue and the draft PR from this branch. Run `./gradlew ktlintCheck :games:pantomime:testAndroidHostTest` with JDK 21 and the Android SDK configured.
2. Add the Pantomime team mode controls in `composeApp/src/commonMain/kotlin/app/bazilo/game/GameScreens.kt` in `SetupScreen`. Reuse `NamedTeams` for Make teams and keep Shuffle us inputs local to that setup.
3. Add a pure shuffle helper and equal split tests in `games/pantomime`. Extend the team limits in `PantomimeGame.metadata` and the engine's config validation together.
4. Save the next checkpoint with the implementation, then tick the issue checklist after pushing.

## Decisions

- Save the handoff in the same commit as the checkpoint so every push carries current restart instructions.

## Known problems

- Waiting for the owner's answers on teams outnumbering players and exhausted Speed word pools.

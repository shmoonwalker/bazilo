# Pantomime v3 handoff

Issue [#131](https://github.com/shmoonwalker/bazilo/issues/131) · draft [PR #132](https://github.com/shmoonwalker/bazilo/pull/132) · branch `feat/pantomime-v3`

## Done

- Opened the issue with the progress checklist and branched from current `origin/main` at `0ff05b7`.
- Baseline `ktlintCheck` and `:games:pantomime:testAndroidHostTest` passed on JDK 21.
- Make teams uses a stepper with a minimum of two teams and no fixed maximum.
- Shuffle us is wired into setup. Type names one per line, choose an enabled team count, edit team names, and tap Shuffle again to redeal. There is no roster cap. The team limit is half the roster rounded down, and team sizes differ by at most one.
- The ten-team host test covers a two-round game, final scores, and checkpoint restore. The large-team checkpoint passed ktlint, 31 Pantomime host tests and 69 app host tests.
- The gameplay scoreboard scrolls horizontally. The race lanes and full final ranking scroll vertically, and team names wrap on the scoreboard, race and top-three podium.
- Setup offers Classic and Speed, requires choosing 1–12 rounds, and shows the 1–3 minute turn length only for Speed. Timer length reaches the engine.
- The Shuffle us checkpoint passed ktlint, 27 Pantomime host tests and 69 app host tests on JDK 21. The app host build used `-Pkotlin.incremental=false`.
- `nextPrompt` in `PromptFallback.kt` implements and tests the owner’s three fallback cases. It is ready to call from the v3 turn engine. ktlint and all 30 Pantomime host tests passed.

- `WordBank.kt` contains 1,680 English prompts with 30 in each category and level. ktlint and 34 Pantomime host tests passed, including content count, uniqueness and vocabulary.

- The v3 engine and screens now use the word bank and shared fallback for both modes. Checkpoint version 3 covers the word on pause or restore. ktlint and 27 Pantomime host tests passed after replacing the v2 rule tests with v3 scenarios.

## Next

1. Read the issue and draft PR, then run `./gradlew ktlintCheck :games:pantomime:testAndroidHostTest` with JDK 21 and Android SDK configured.
2. Run `./gradlew :composeApp:jvmTest --tests '*PlaythroughTest.pantomime*'`. Diagnose and fix any play-through failures.
3. Run `./gradlew :composeApp:recordPlaythroughs --tests '*PlaythroughTest.pantomime*'` and inspect all keyframes. Fix layout or copy problems, then record and inspect again.
4. Run the required full local checks, update the PR body with verified counts and key screenshots, remove this file, wait for Android and iOS, then squash-merge.

## Decisions

- Save this file in the same commit as the checkpoint so every push carries current restart instructions.
- Shuffle us only needs to pass team names and IDs to the existing session. The roster is for allocating groups before play. The owner confirmed two people minimum per team and removed the fixed limits on team and player counts.
- The owner confirmed the same fallback in both modes: nearest unused level in the same category, easier when tied, then Mix. After every prompt has appeared, reuse the least recently shown across the entire bank.

## Known problems

- The updated play-through scripts have not yet been executed. Both visual passes and the final GitHub checks remain pending.

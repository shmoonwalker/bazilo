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

## Next

1. Read the issue and draft PR, then run `./gradlew ktlintCheck :games:pantomime:testAndroidHostTest` with JDK 21 and Android SDK configured.
2. Start the word bank in `games/pantomime`. Lay out 14 categories and four levels with at least 30 reviewed prompts per pair. Add the count, uniqueness and vocabulary checks alongside the current content tests.
3. Wire `nextPrompt` into the v3 Classic and Speed draws in `Pantomime.kt`. Store the latest draw number per prompt ID in the checkpoint and update it after each draw, including after reuse. Pass a null category for Mix.

## Decisions

- Save this file in the same commit as the checkpoint so every push carries current restart instructions.
- Shuffle us only needs to pass team names and IDs to the existing session. The roster is for allocating groups before play. The owner confirmed two people minimum per team and removed the fixed limits on team and player counts.
- The owner confirmed the same fallback in both modes: nearest unused level in the same category, easier when tied, then Mix. After every prompt has appeared, reuse the least recently shown across the entire bank.

## Known problems

- The draft still plays the v2 turn rules. The internal Random enum remains temporarily for v2 checkpoints and will be removed with the checkpoint version bump. The two keyframe review passes and both CI checks are required before merging.

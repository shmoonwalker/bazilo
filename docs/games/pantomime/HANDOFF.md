# Pantomime v3 handoff

Issue [#131](https://github.com/shmoonwalker/bazilo/issues/131) · draft [PR #132](https://github.com/shmoonwalker/bazilo/pull/132) · branch `feat/pantomime-v3`

## Done

- Opened the issue with the progress checklist and branched from current `origin/main` at `0ff05b7`.
- Baseline `ktlintCheck` and `:games:pantomime:testAndroidHostTest` passed on JDK 21.
- Make teams now supports 2–6 teams in the existing editable team screen. The metadata and engine use the same range.
- Shuffle us is wired into setup. Type names one per line, choose an enabled team count, edit team names, and tap Shuffle again to redeal. Each team has at least two people, and team sizes differ by at most one.
- Setup offers Classic and Speed, requires choosing 1–12 rounds, and shows the 1–3 minute turn length only for Speed. Timer length reaches the engine.
- The checkpoint passed ktlint, 27 Pantomime host tests and 69 app host tests on JDK 21. The app host build needed `-Pkotlin.incremental=false` after a local Kotlin incremental compiler error.

## Next

1. Read the issue and draft PR, then run `./gradlew ktlintCheck :games:pantomime:testAndroidHostTest` with JDK 21 and Android SDK configured.
2. Implement the shared unused-prompt selector for Classic and Speed. Test the nearer-level fallback, its easier tie-break, and Mix fallback after the chosen category is exhausted.
3. Start the word bank in `games/pantomime`. Lay out 14 categories and four levels with at least 30 reviewed prompts per pair. Add the count, uniqueness and vocabulary checks alongside the current content tests.

## Decisions

- Save this file in the same commit as the checkpoint so every push carries current restart instructions.
- Shuffle us only needs to pass team names and IDs to the existing session. The roster is for allocating groups before play.

## Known problems

- The owner confirmed two people minimum per shuffled team and the same category, nearest level, easier tie-break, then Mix fallback in both modes. Asked the owner what to do if the entire finite word bank is exhausted.
- The draft still plays the v2 turn rules. The internal Random enum remains temporarily for v2 checkpoints and will be removed with the checkpoint version bump. The two keyframe review passes and both CI checks are required before merging.

# Guess Me acceptance scenarios

The portable check-based entry point is `app.bazilo.games.guessme.TestsKt.main`. The parent runner supplies Kotlin and the kotlinx.serialization JSON runtime/compiler plugin. No device, network, SDK, UI or Gradle project is needed for these logic checks.

## Executable checks in `Tests.kt`

- **Setup:** accept 2 and 10 players, turn seconds 30–90, cycles 1–3. Reject empty/duplicate IDs, blank/ambiguous names, out-of-range turn/cycles. Mutating the caller’s roster after start must not change the live roster.
- **Documented example:** seed `1`, Ada & Bea, 30-second turns, one cycle reproduces the Open/Correct/Pass sequence, scores Ada 3 / Bea 1, then RESULTS with Ada alone on top. Twin engines stay byte-identical through the path when given the same `nowMs` samples.
- **Interruption:** reject out-of-turn/stale moves; pause and restore cover the live prompt and freeze remaining time; wrong resume actor rejected; mid-play checkpoints resume to the same public step with the same remainder; corrupt/oversize/wrong game/version journals rejected.
- **Timer:** advancing `nowMs` past the remainder expires the turn without awarding a pending Correct; End turn (`EXPIRE`) early is allowed; pause freezes remainder across resume.
- **Replay matrix:** every player count 2–10 × seeds `{Int.MIN_VALUE, -1, 0, 5, 42, Int.MAX_VALUE}` completes one cycle with identical twin checkpoints; reject post-final moves.
- **Compatibility:** restore a mid-play v1 checkpoint; covered until resume; continue through ranking.

## Integration and playtest checks (not executed by the lab)

1. Airplane mode: open details, configure defaults, start from Party names. Invalid roster keeps the setup draft.
2. Background during a live word: switcher thumbnail and accessibility tree show no prompt. Kill/relaunch → Resume lands covered on “pass to [name],” same seat, same remaining time after a later save.
3. Forehead play with 3–8 people: confirm Correct/Pass buttons work without tilt; try tilt mapping once if the device supports it. Confirm clue rules (no saying the exact word) are understood.
4. Pause → Rules → Pause; change Party names while paused; resume uses the snapshotted roster. Confirm restart yields a fresh seed.
5. Load incompatible/corrupt save; offer discard without auto-starting. Teach first-time players the complete example and ask whether 60-second turns feel fair.
6. Device playtest targets from requirements: rules understood unaided; group wants another round. Duration estimates in the rulebook are hypotheses until measured.

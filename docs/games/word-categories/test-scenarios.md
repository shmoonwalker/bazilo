# Word Categories acceptance scenarios

The portable check-based entry point is `app.bazilo.games.wordcategories.TestsKt.main`. The parent runner supplies Kotlin and the kotlinx.serialization JSON runtime/compiler plugin. No device, network, SDK, UI or Gradle project is needed for these logic checks.

## Executable checks in `Tests.kt`

- **Setup:** accept 2 and 12 players; rounds 1–5; categories 4–8; timer 30–180 s; stop-early and easy-letters flags. Reject empty/duplicate IDs, blank/ambiguous names, out-of-range settings. Mutating the caller’s roster after start must not change the live roster.
- **Documented example:** seed `1`, three seats, one round, four categories: open reveals the locked letter/categories; Stop ends writing; scripted answers and judges match the design doc totals; twin engines stay byte-identical through the path.
- **Timer:** `tick` with explicit `nowMs` expires writing into collect; pause freezes remaining ms; Stop early rejected when the setting is off.
- **Interruption:** reject out-of-turn/stale/illegal moves; pause and restore cover private answers; wrong resume actor rejected; mid-private and mid-judge checkpoints resume to the same public step; corrupt/oversize/wrong game/version journals rejected.
- **Replay matrix:** every player count 2–12 × seeds `{Int.MIN_VALUE, -1, 0, 5, 42, Int.MAX_VALUE}` completes to RESULTS with identical twin checkpoints (scripted answers + accept-all judging); reject post-final moves.
- **Compatibility:** restore a mid-private v1 checkpoint; covered until resume; answers reappear only after the correct seat resumes.

## Integration and playtest checks (not executed by the lab)

1. Airplane mode: open details, configure defaults, start from Party names. Invalid roster keeps the setup draft.
2. Background during private answer entry: switcher thumbnail and accessibility tree show no answers. Kill/relaunch → Resume lands covered on “pass to [name],” same seat, no lost committed answers after a later save.
3. Table of 4–8: confirm letter readability across the room, Stop vs timer pacing, and that reject/confirm judging stays calm. Try one hard letter with easy-letters off.
4. Pause → Rules → Pause; change Party names while paused; resume uses the snapshotted roster. Confirm restart yields a fresh seed.
5. Load incompatible/corrupt save; offer discard without auto-starting. Teach first-time players the complete example and ask whether 60 s / 6 categories feel fair.
6. Device playtest targets from requirements: rules understood unaided; group wants another round. Duration estimates in the rulebook are hypotheses until measured.

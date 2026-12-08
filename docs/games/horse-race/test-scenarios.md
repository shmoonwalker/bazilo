# Horse Race acceptance scenarios

The portable check-based entry point is `app.bazilo.games.horserace.TestsKt.main`. The parent runner supplies Kotlin and the kotlinx.serialization JSON runtime/compiler plugin. No device, network, SDK, UI or Gradle project is needed for these logic checks.

## Executable checks in `Tests.kt`

- **Setup:** accept 2 and 12 players, track lengths 5–9, rounds 1–5, falter on/off. Reject empty/duplicate IDs, blank/ambiguous names, out-of-range track/rounds. Mutating the caller’s roster after start must not change the live roster.
- **Documented example:** seed `1`, three seats, track 5, falter on, picks hearts/diamonds/clubs reproduces the twelve flips, hearts win, Ada +3 / Cy +1 / Bea 0, then RESULTS with Ada alone on top. Twin engines stay byte-identical through the path.
- **Interruption:** reject out-of-turn/stale moves; pause and restore cover picks and race positions; wrong resume actor rejected; mid-pick and mid-race checkpoints resume to the same public step; corrupt/oversize/wrong game/version journals rejected.
- **Odds mode:** face-up track visible during pick; two rounds with the same seed share the opening track; a different seed differs; play reaches RESULTS.
- **Replay matrix:** every player count 2–12 × seeds `{Int.MIN_VALUE, -1, 0, 5, 42, Int.MAX_VALUE}` × falter on/off completes one round with identical twin checkpoints; reject post-final moves.
- **Compatibility:** restore a mid-pick v1 checkpoint; covered until resume; continue through race scoring.

## Integration and playtest checks (not executed by the lab)

1. Airplane mode: open details, configure defaults, start from Party names. Invalid roster keeps the setup draft.
2. Background during a private pick: switcher thumbnail and accessibility tree show no suit choice. Kill/relaunch → Resume lands covered on “pass to [name],” same seat, no lost committed picks after a later save.
3. Shared race with 4–8 people: confirm Flip pacing, falter setbacks are understood, and suit names (not only colours) are readable across the room. Try face-up odds once.
4. Pause → Rules → Pause; change Party names while paused; resume uses the snapshotted roster. Confirm restart yields a fresh seed.
5. Load incompatible/corrupt save; offer discard without auto-starting. Teach first-time players the complete example and ask whether 3/1 scoring feels fair.
6. Device playtest targets from requirements: rules understood unaided; group wants another round. Duration estimates in the rulebook are hypotheses until measured.

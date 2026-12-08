# Mäxchen acceptance scenarios

The portable check-based entry point is `app.bazilo.games.maexchen.TestsKt.main`. The parent runner supplies Kotlin and the kotlinx.serialization JSON runtime/compiler plugin. No device, network, SDK, UI or Gradle project is needed for these logic checks.

## Executable checks in `Tests.kt`

- **Setup:** accept 2 and 12 players, lives 2–6, Mia penalty 1–2. Reject empty/duplicate IDs, blank/ambiguous names, out-of-range lives/penalty. Mutating the caller’s roster after start must not change the live roster.
- **Documented example:** seed `1`, three seats, lives 3: Ada rolls 44 and claims 44; Bea believes, rolls 51, claims 55; Cy challenges; Bea loses 1 life; twin engines stay byte-identical through the path.
- **Mia path:** seed `5` opens with true 21; challenging costs the Mia penalty; surrender costs 1 without requiring a false reveal path.
- **Interruption:** reject out-of-turn/stale/illegal claims; pause and restore cover dice; wrong resume actor rejected; mid-private and mid-decide checkpoints resume to the same public step; corrupt/oversize/wrong game/version journals rejected.
- **Replay matrix:** every player count 2–12 × seeds `{Int.MIN_VALUE, -1, 0, 5, 42, Int.MAX_VALUE}` completes to RESULTS with identical twin checkpoints (scripted believe-until-top then challenge / surrender); reject post-final moves.
- **Compatibility:** restore a mid-private v1 checkpoint; covered until resume; dice reappear only after the correct seat resumes.

## Integration and playtest checks (not executed by the lab)

1. Airplane mode: open details, configure defaults, start from Party names. Invalid roster keeps the setup draft.
2. Background during a private roll: switcher thumbnail and accessibility tree show no dice. Kill/relaunch → Resume lands covered on “pass to [name],” same seat, no lost committed claims after a later save.
3. Table of 4–8: confirm ranking teachability, Believe vs Challenge pacing, and that claim names (not only numerals) are readable across the room. Try a true Mäxchen once.
4. Pause → Rules → Pause; change Party names while paused; resume uses the snapshotted roster. Confirm restart yields a fresh seed.
5. Load incompatible/corrupt save; offer discard without auto-starting. Teach first-time players the complete example and ask whether 3 lives / Mia penalty 2 feel fair.
6. Device playtest targets from requirements: rules understood unaided; group wants another round. Duration estimates in the rulebook are hypotheses until measured.

# Hidden Treasure acceptance scenarios

The portable check-based entry point is `app.bazilo.games.hiddentreasure.TestsKt.main`. The parent runner supplies Kotlin and the kotlinx.serialization JSON runtime/compiler plugin. No device, network, SDK, UI or Gradle project is needed for these logic checks.

## Executable checks in `Tests.kt`

- **Setup:** accept 4 and 12 players with two legal teams, rounds 1–5, empty limits 1–5. Reject fewer than four seats, teams ≠ 2, teams under two members, empty/duplicate IDs, blank/ambiguous names, team IDs colliding with players, uncovered players, out-of-range rounds/empty limit. Mutating the caller’s roster after start must not change the live roster.
- **Documented example:** seed `1`, Alpha (Ada, Bea) vs Beta (Cy, Dee), empty limit 3, one round: Beta hides, Cy stashes Dee, Empty on Cy then Treasure on Dee → Alpha +1, RESULTS with Alpha alone on top. Twin engines stay byte-identical through the path.
- **Interruption:** reject out-of-turn/stale moves and invalid targets; pause and restore cover the holder and guess board; wrong resume actor rejected; mid-stash and mid-guess checkpoints resume to the same public step; corrupt/oversize/wrong game/version journals rejected.
- **Scoring paths:** clean Treasure (+2); Empty-then-find (+1); Empty on holder (miss, hiders +1); wrong Treasure (miss); last fist requires explicit Treasure; empty allowance exhausted leaves only Treasure.
- **Roles:** after a find, guessers hide next; after a miss, hiders keep. Seed `1` vs another seed can differ on who starts.
- **Replay matrix:** every player count 4–12 (balanced two teams) × seeds `{Int.MIN_VALUE, -1, 0, 5, 42, Int.MAX_VALUE}` completes one round with identical twin checkpoints; reject post-final moves.
- **Compatibility:** restore a mid-stash v1 checkpoint; covered until resume; continue through scoring.

## Integration and playtest checks (not executed by the lab)

1. Airplane mode: open details, configure defaults, start from Party names and two teams. Invalid roster keeps the setup draft.
2. Background during a private stash: switcher thumbnail and accessibility tree show no holder. Kill/relaunch → Resume lands covered on “pass to [captain],” same seat, no lost committed stash after a later save.
3. Shared guess with 6–10 people: confirm Empty/Treasure wording is clear across the room, and seat names (not only colours) identify fists.
4. Pause → Rules → Pause; change Party names while paused; resume uses the snapshotted roster. Confirm restart yields a fresh seed.
5. Load incompatible/corrupt save; offer discard without auto-starting. Teach first-time players the complete example and ask whether +2/+1 scoring feels fair.
6. Device playtest targets from requirements: rules understood unaided; group wants another round. Duration estimates in the rulebook are hypotheses until measured.

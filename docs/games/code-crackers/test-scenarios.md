# Code Crackers acceptance scenarios

The portable check-based entry point is `app.bazilo.games.codecrackers.TestsKt.main`. The parent runner supplies Kotlin and the kotlinx.serialization JSON runtime/compiler plugin. No device, network, SDK, UI or Gradle project is needed for these logic checks.

## Executable checks in `Tests.kt`

- **Setup:** accept 2 and 12 players, 1–5 rounds, Easy/Hard, Setter/App, zero/one/two teams. Reject empty/duplicate IDs, blank/ambiguous names, bad team partitions, team IDs that collide with player IDs, out-of-range rounds. Mutating the caller’s roster after start must not change the live view.
- **Scoring helpers:** Wikipedia-style example (`4271` vs `1234` → 1 exact, 2 close); full match; all close; none; reject short, repeated or out-of-range digit lists.
- **Full Setter game:** two equal-seed engines stay byte-identical through a failed round (setter scores) and a cracked round (crackers score), ending in `FINISHED` with a Ranking. Reject post-final moves.
- **Two-team App mode:** discover the seeded code; reject out-of-turn guesses; alternate Alpha then Beta; crack awards the correct side; same seed → same initial checkpoint.
- **Determinism:** identical App-mode seeds produce identical clue logs and checkpoints; a different seed yields a different code.
- **Interruption:** open overlay is not durable; restore is covered; pause/resume refuse moves while paused; mid-guess checkpoint restores identical public state and continues to completion. Reject corrupt/oversize/wrong game/version journals.
- **Illegal guesses:** wrong length, repeated digits, unknown side, wrong actor; failed attempts leave the checkpoint unchanged.
- **Compatibility:** restore a literal v1 JSON fixture with a committed code and one logged miss; continue to a crack.

## Integration and playtest checks (not executed by the lab)

1. Airplane mode: open details, configure Easy Setter, start from Party names. Invalid roster keeps the setup draft.
2. Background during private code entry: switcher thumbnail and accessibility tree show no digits. Kill/relaunch → Resume lands covered on “pass to the setter,” same setter, no lost committed guesses after a later save.
3. Two teams at a table: confirm the shared log is readable across the room; try Hard; confirm exact/close wording is understood without colour.
4. App-set co-op with two players: no private phase; play one round to a crack and to a failed limit.
5. Pause → Rules → Pause; change Party names while paused; resume uses the snapshotted roster. Confirm restart yields a fresh seed.
6. Load incompatible/corrupt save; offer discard without auto-starting. Teach first-time players the complete example and ask them to explain exact vs close.

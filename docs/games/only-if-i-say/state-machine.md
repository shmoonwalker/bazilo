# Only If I Say — state and host contract

```mermaid
stateDiagram-v2
    [*] --> READY: validated start
    READY --> LIVE: show card
    LIVE --> LIVE: tick before deadline
    LIVE --> PAUSED: interrupt before deadline
    PAUSED --> LIVE: explicit resume
    LIVE --> MARKING: timer expiry or Next
    MARKING --> READY: confirm marks (more cards)
    MARKING --> FINISHED: confirm marks (last card)
    FINISHED --> [*]: host records results
```

`start(Config, seed)` validates and detaches the roster and settings. The public `view()` gives phase, card index `(1..cards)`, the round’s magic phrase, the live-only action line (phrase prefix included only on real cards), remaining milliseconds when timed, standings and all final winner IDs. Store the mark ledger and card index; reconstruct standings from confirmed mark sets. This avoids separate winner fields that could disagree after recovery.

## Actions

Every transition returns an `OnlyIfISay` value; it never mutates its receiver. Ignoring the return value means the caller stays on the old branch. A no-op can return the same instance. A match builds its card plan and phrase list once at start or restore; successors share them.

```kotlin
var current = OnlyIfISay.start(config, seed)
current = current.show(1, now = 100L)
current = current.tick(1, now = 400L)
current = current.pause(now = 500L)
val interruptedSave = current.checkpoint(now = 500L)
val recovered = OnlyIfISay.restore(interruptedSave) // PAUSED
current = recovered.resume(1, now = 0L)
current = current.advance(1, now = 3_000L)          // → MARKING
current = current.confirmMarks(setOf("b", "c"))     // → READY or FINISHED
```

- `show(card, now)` only in matching READY. Reveal the planned line and start the sampled fuse (or enter tap mode with no fuse). A negative start sample is invalid.
- `resume(card, now)` only in matching PAUSED, continuing the same card and remaining duration with a new baseline.
- `advance(card, now)` only in matching LIVE. Settle elapsed time first; if the fuse already expired, the stop still wins and the result is MARKING. In tap mode there is no fuse: advance moves straight to MARKING.
- `tick(card, now)` reconciles a matching LIVE card and ignores stale earlier timestamps, stale card IDs and inactive phases. At equality the stop wins. `view()` alone does not advance time.
- `pause(now)` settles first; if still live, freeze the remaining fuse. In any other phase pause is an idempotent no-op. Tap-mode LIVE pauses without a fuse (resume returns to LIVE waiting for Next).
- `confirmMarks(playerIds)` only in MARKING. Each ID must be a roster player; duplicates are ignored as a set. Empty set is legal (nobody slipped). Then advance the card index: READY for the next card, or FINISHED after the last.
- Expected invalid commands/configs raise `IllegalArgumentException`. Dispatch once, on one serialized loop per session. Use actual nonnegative monotonic milliseconds sampled at dispatch. Cancel callbacks on interruption, restore or replacement.

## Randomness and checkpoint v1

One injected Int seed drives a fixed wrapping 32-bit LCG, bounded draws and Fisher–Yates deck refill. For each card select one action and whether it is real (phrase prefix) or trick; phrase blocks change every four cards so variety stays high without a separate “rounds” setting. Non-cryptographic by design. Keep generator, deck order, IDs, rule interpretation and ranges stable for v1.

`checkpoint(now)` projects a JSON string from a covered successor, including any stop due at that sample; the receiver stays unchanged even when the save is terminal. The private payload contains game ID, version, config, seed, phase, completed mark sets, current card index and remaining milliseconds. On READY/PAUSED/MARKING/FINISHED no live action line is required for recovery safety; LIVE on disk is rejected. `secretOnScreen` is always false.

`restore(json)` checks size, schema, game/version, settings, mark sets, card index and phase invariants:

- READY has room for another card and no pending fuse.
- PAUSED has an unfinished card; timed pauses keep `1..originalFuse` ms; tap pauses keep `0`.
- MARKING represents a revealed card awaiting marks, with no fuse.
- FINISHED represents exactly all cards completed.
- LIVE on disk, unknown phases/fields, invalid rosters, unsupported versions and malformed JSON are rejected.

## Shell boundary (not implemented here)

Map party IDs/names once at start. Optional text-to-speech is a shell effect from the visible line; it must never affect marks or timers. On terminal confirm save FINISHED before recording completion. Confirmed restart/replay constructs a fresh engine with a new seed. No SDK, UI, storage adapter, clock implementation or networking is required by these common Kotlin files.

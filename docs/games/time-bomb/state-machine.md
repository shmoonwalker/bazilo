# Time Bomb — state and host contract

```mermaid
stateDiagram-v2
    [*] --> READY: validated start
    READY --> LIVE: starter arms
    LIVE --> LIVE: accepted pass before deadline
    LIVE --> PAUSED: interrupt before deadline
    PAUSED --> LIVE: explicit resume
    LIVE --> RECAP: expire (BOOM), every round
    RECAP --> READY: acknowledge before final round
    RECAP --> FINISHED: acknowledge final round
    FINISHED --> [*]: host records results
```

`start(Config, seed)` validates and detaches the roster, memberships and settings. The public `view()` gives phase, `(round, passes)` token, named holder, live-only prompt, standings and all final winner IDs. Seat order is setup order in individual mode, interleaved team-member order otherwise. For zero-based round `r` and `p` accepted handoffs, the holder is seat `(r+p) mod seatCount`. Store the pass count once on expiry; completed counts and immutable seating determine all scores. This avoids separate winner/score/holder fields that could disagree after recovery.

`view()` also gives `heat` (elapsed time in the live round divided by the pace's longest fuse; it drives the tick tempo and wobble and never reveals the remaining time because the fuse is random) and `playerMarks` (marks per player, for the sooty faces, also in team mode). `seats` is the relay order with each player's colour.

## Actions
Every transition returns a `TimeBomb` value; it never mutates its receiver. Ignoring the return value means the caller stays on the old branch. A no-op can return the same instance. A match builds its card/fuse plan and seat indexes once at start or restore, then all successors share them. Only the changing phase, clock sample, pass count and round ledger need successors. Previously rendered views remain snapshots; never render an old LIVE view after covering the game.

For example, the host keeps one **current reference**. Each event handler reads that reference when dispatched:

```kotlin
var current = TimeBomb.start(config, seed)
current = current.arm(1, now = 100L)
val buttonToken = current.view().turn
current = current.pass(buttonToken, now = 350L)
current = current.tick(current.view().turn.round, now = 400L)
val foregroundSave = current.checkpoint(now = 400L) // persist; current remains LIVE
current = current.pause(now = 500L)                 // OS interruption: adopt the covered state
val interruptedSave = current.checkpoint(now = 500L)
val recovered = TimeBomb.restore(interruptedSave)    // PAUSED, prompt hidden
current = recovered.resume(recovered.view().turn.round, now = 0L)
```

- `arm(round, now)` only in matching READY. Reveal prompt, start the sampled fuse. `resume(round, now)` only in matching PAUSED, continuing the same card and remaining duration with a new baseline. A negative start sample is invalid.
- `pass(expectedTurn, now)` only in LIVE for that rendered token. Settle elapsed time **before** transferring. At equality the stop wins; if a timer callback already stopped the round, the pass is rejected. Before expiry advance exactly one seat. Group approval is conveyed by this action. Disable the old control immediately on dispatch.
- `tick(round, now)` reconciles a matching LIVE round and ignores stale earlier timestamps, stale round IDs and inactive phases. It needn't arrive at a particular frequency. There is no public alarm deadline; the host can periodically sample the monotonic clock while live. `view()` alone does not advance time. Sample before presenting an interactive live screen after a scheduling delay.
- `pause(now)` settles first; if still live, cover the prompt and freeze. In any other phase pause is an idempotent no-op; the shell may overlay a pause menu on a ready/recap screen. `next(roundJustEnded)` only in matching RECAP. Final results have no next transition.
- Expected invalid commands/configs raise `IllegalArgumentException`; do not navigate or award a mark on that basis. Re-render the authoritative view (e.g. expiry beat a queued tap). Dispatch once, on one serialized loop per session. Use actual nonnegative monotonic milliseconds sampled at dispatch, **not** wall time, intended callback time or delayed event payloads. Cancel callbacks and invalidate pending UI handlers on interruption, restore or replacement; never apply an old session's command to its successor.

## Randomness and checkpoint v2
One injected Int seed drives a fixed wrapping 32-bit LCG, bounded draws and Fisher–Yates deck refill. Select one card and one inclusive, millisecond-resolution fuse per round. Neither passes, ticks, pauses nor restores consume more draws. Non-cryptographic by design: consistency and a hidden screen value, not security against someone inspecting private storage. Use a fresh host-generated seed for a new session. Keep generator, deck order, IDs, rule interpretation and ranges stable for v2. Version 2 (prompt kinds instead of theme/difficulty, seat colours, a recap after the final round) refuses v1 saves: the host sees a different `stateVersion` and offers discard; the engine also rejects `version != 2`. Incompatible changes require versioning and an explicit migration or recoverable refusal.

`checkpoint(now)` projects a JSON string from a covered successor, including any stop due at that sample; the receiver stays unchanged even when the save is terminal. To advance the foreground and save the same instant, retain `current.tick(round, now)` first, then checkpoint that successor at `now`. On a real interruption retain `current.pause(now)` instead. Never persist an absolute timestamp. The private payload contains game ID, version, config, seed, phase, completed round counts, current pass count and remaining milliseconds. The shell wraps it with its own session ID and checkpoint revision, writes atomically to private local storage, and must not log or export it to screen, accessibility tree, notifications, analytics or crash breadcrumbs. Only use `view()` in those player-facing routes. On READY/PAUSED/RECAP/FINISHED no prompt is revealed.

`restore(json)` checks size, schema, game/version, settings, memberships, pass counts, completed count and phase invariants:
- READY has room for another round and no pending passes/time.
- PAUSED has an unfinished round with `1..originalFuse` ms; it cannot represent an already-due stop.
- RECAP represents at least one and at most all completed rounds (the last BOOM is shown before results). FINISHED represents exactly all rounds. Both have zero pending passes/time.
- LIVE on disk, unknown phases/fields, invalid rosters, unsupported versions and malformed/truncated JSON are rejected. Validation is not a tamper-proof signature.

Persist after accepted commands and regularly while live; a hard process kill can only recover the **last successfully written sample**. No invented offscreen penalty or new draw. Use ordered, atomic writes so an older asynchronous checkpoint cannot replace a newer stop. If a write fails, preserve the previous checkpoint and offer retry before claiming save-and-exit succeeded. On relaunch Home offers Resume; PAUSED requires an explicit reveal/resume with a fresh monotonic baseline, even if the device clock changed. READY, RECAP and FINISHED restore to themselves.

## Shell boundary (not implemented here)
Map party IDs/names and team membership order once at start; shell owns colors/avatars and snapshots them alongside the session if required. The session remains independent of later Party edits. Validate drafts inline; preserve invalid assignments for editing. Record actual start exactly once per session, not per timer arm/resume. Rules and device preferences live outside the reducer. On acknowledging the last BOOM save FINISHED before recording completion idempotently by session ID; clear the active save only after a successful result write. If interrupted, show the recovered result without another mark or duplicate completion. A failed/incompatible restore offers explicit discard or return Home; never silently restart. Confirmed restart/replay constructs a fresh engine. No SDK, UI, storage adapter, clock implementation, OS lifecycle listener or networking is required by these common Kotlin files.

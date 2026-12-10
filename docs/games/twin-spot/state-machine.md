# Twin Spot state machine (v1)

```mermaid
stateDiagram-v2
    [*] --> Ready: validated start
    Ready --> Live: show(nowMs)
    Live --> Live: submit / tick / resolve and next card
    Live --> Paused: pause or checkpoint
    Paused --> Live: resume(nowMs)
    Live --> Finished: resolve last opportunity
    Finished --> [*]
```

Immutable common Kotlin; no platform/UI imports, network, implicit clock or random source. The specified 32-bit LCG uses `1664525*x + 1013904223` modulo 2^32. Seed and configuration determine the finite deck. Enum shape IDs and English names are versioned content. Stream ends exactly at the configured matching opportunity count.

## Commands and time

`show(nowMs)` requires READY and nonnegative time. `submit(card, taps, nowMs)` requires LIVE, Tap input, current 1-based card token, nonempty batch and unexpired window. Each timestamp must be between the last supplied clock sample and nowMs. Reject unknown sides, duplicates (including previously attempted sides), backwards time, stale cards and timestamps at/after expiry. Sort validated batches by timestamp then stable side order. The host drains all touch events through each clock watermark before tick/pause/checkpoint; it must not deliver old batches after advancing that watermark. Exact ties remain deterministic across batches at the same timestamp. Native event timestamp conversion and batching must be tested on devices.

`tick(card, nowMs)` only in timed LIVE mode. If due, resolve the accumulated attempts once and flip one new card at nowMs; otherwise reduce remaining duration. `advance` is Hold/Tap only; it resolves buffered attempts or no call. `judge(card, sideId?, nowMs)` is Call-out only; null means No call, a known side is the referee's claim. Referee attempts have canonical offset zero (no timing claim). All wrong mode/phase/card/ID/time commands throw without mutation.

Pause is idempotent off LIVE. On LIVE it samples elapsed time; if already due it resolves first, then pauses the next card. `checkpoint(nowMs)` serializes that paused projection; the source session stays immutable. Restore is identical to `pause(nowMs)`, not an actively ticking session. Resume preserves offsets and remaining duration but rebases its clock to the supplied nowMs. Shape/history remain public during pause; `secretOnScreen()` is always false.

## Checkpoint validation

Required v1 fields: game, version, frozen config, seed, phase, completed card outcomes, pending attempts, elapsedMs. Every attempt has a side ID and elapsed offset. No score, winner or deck is trusted from storage: recompute from validated outcomes and seed. Bound JSON to 65,536 characters; validate config, discriminator/version, enum values, required/unknown fields, completed count within deck, unique known sides, canonical sorted offsets, offsets within duration, call-out cardinality/zero offsets, elapsed range and phase consistency.

READY has no completed/pending cards or elapsed time. PAUSED has an unfinished deck, pending offsets at most elapsed, elapsed below timed duration; Call-out has no pending attempt. FINISHED requires every card completed, no pending attempts and zero elapsed. LIVE cannot be restored because it has no clock anchor. Every Int seed is valid. Invalid saves throw for explicit discard.

## Plug

The commonTest adapter snapshots players/teams/settings and validates them; start/restore wrap the engine, status maps FINISHED to Completed(Ranking), secret is false, pause/checkpoint pass the host's clock. The host owns atomic saving, result recording, resume UI and native touch batching. Production :core and app code remain unchanged.

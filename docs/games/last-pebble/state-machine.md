# Last Pebble state machine (v1)

```mermaid
stateDiagram-v2
    [*] --> Playing: validated start
    Playing --> Playing: legal take, pebbles remain
    Playing --> RoundResult: final take, no majority yet
    RoundResult --> Playing: nextRound
    Playing --> Finished: final take, majority reached
    Finished --> [*]
```

Pause is an orthogonal input lock in every phase. Resume removes it without changing piles, turns or scoring. No timer or hidden information. All methods return immutable successors; settings and collections returned by the public view are detached.

`start(config, seed)` validates the roster, exact two-side partition, best-of choice and ordered board selection. An explicitly defined 32-bit LCG (`1664525*x + 1013904223`, modulo 2^32) selects totals; the same seed/config/moves give identical state on both platforms. `view()` exposes the rule, piles, legal takes, last count, side/captain, scores, loser, advisor flag, pause flag and final winners. It does not expose the seed.

`take(round, turn, actorId, pile, count)` requires the current round and turn, PLAYING, unpaused state, named captain, and a listed legal take. Stale/duplicate commands, wrong actor, negative/empty/missing pile, zero/oversized count and forbidden repeats throw `IllegalArgumentException` without mutation. `nextRound()` is legal only at ROUND_RESULT while unpaused. No moves after FINISHED.

## Recovery

Checkpoint v1 JSON has required game discriminator, version, frozen config, seed, accepted moves and pause flag. Each move contains kind, round, turn, actor, pile and count. `restore` bounds JSON to 65,536 characters and journal to bestOf × 32 entries, rejects unknown keys/enums, missing required fields, wrong game/version and invalid config. It replays every move through normal legality checks. NEXT also requires null actor and zero pile/count; no unused field is trusted. Derived piles, RNG, score, captains, phase and winners are never accepted from storage. Any Int seed and either Boolean pause value are valid. Invalid saves throw for explicit discard, not silent restart.

## Six-handle adapter

The commonTest adapter maps setup players and teams once and validates the prototype configuration. `start`/`restore` create wrappers; `status` is InProgress until FINISHED then Completed(Winners); `secretOnScreen` is always false; `pause(nowMs)` ignores clock time and locks input; `checkpoint(nowMs)` serializes the journal. Host retains atomic persistence, result recording and resume UI. No :core main or production UI changes.

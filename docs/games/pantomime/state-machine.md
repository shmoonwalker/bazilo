# Pantomime state machine (v2)

```mermaid
stateDiagram-v2
    [*] --> Pick: start (Choose type)
    [*] --> Handoff: start (Random / Speed: card dealt)
    Pick --> Handoff: choose(one of 3 offers)
    Handoff --> Peek: ready (actor has the phone)
    Peek --> Peek: change / topic
    Peek --> Acting: go (sand starts)
    Acting --> Acting: change / topic / extraTime (not Speed)\ngot / miss (Speed: next word)
    Acting --> Result: got (Choose, Random) / foul / time runs out
    Result --> Pick: next (Choose)
    Result --> Handoff: next (Random / Speed)
    Result --> Finished: next after the last turn
    Peek --> Handoff: pause (card covered, time kept)
    Acting --> Handoff: pause (card covered, time kept)
    Finished --> [*]
```

`turns = rounds × teams`. In turn *n* the acting team is *n mod T* and the picker is *(n − 1) mod T*.

### View
`view()` exposes the phase, turn/round, acting and picking team, scores and the scores before the last settled turn (for the race track). `offers` are non-empty only in PICK and `card` only in PEEK/ACTING, both only while not paused; `secretOnScreen()` is true exactly then.

### Moves
Every move carries the visible one-based turn and throws `IllegalArgumentException` when stale or illegal: `choose(turn, id)`, `ready`, `go`, `got`, `miss` (Speed only), `change`, `topic`, `extraTime` (not Speed; `extraTime` at most 3 per turn), `foul`, `elapse(turn, ms)`, `next`. Helpers in Speed are refused.

### Time
The host feeds monotonic foreground milliseconds. `PantomimeSession.move(nowMs)` flushes elapsed time first, so a tap at or after the deadline settles the turn as TIME instead of scoring. The UI samples the clock every 100 ms while acting. Pause flushes, then covers.

### Checkpoint v2
`{game: "pantomime", version: 2, config: {teams, kind, rounds}, seed, state: {turn, phase, live, cursor, draws, log}}`. PEEK and ACTING are saved as HANDOFF with the same card, time and helper use, so restoring never shows a card. PICK is saved as PICK; the cards come back face down. `restore` rejects anything over 65,536 characters, v1 saves, unknown card ids, a log that doesn't match the turn, out-of-range timers or helper counts, and private phases. The shell's `stateVersion` is 2, so a v1 save is reported as out of date and discarded with an explanation.

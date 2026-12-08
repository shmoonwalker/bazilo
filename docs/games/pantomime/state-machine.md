# Pantomime state machine (v1)

```mermaid
stateDiagram-v2
    [*] --> Handoff: validated start
    Handoff --> Private: named actor reveals
    Private --> Acting: hide scene and start clock
    Private --> Recap: pass
    Acting --> Recap: correct / pass / time expires
    Recap --> Handoff: next turn
    Recap --> Finished: advance after last turn
    Handoff --> Covered: pause / restore
    Private --> Covered: pause / restore
    Acting --> Covered: pause / restore
    Recap --> Covered: pause / restore
    Covered --> Handoff: resume unfinished turn
    Covered --> Recap: resume settled turn
    Finished --> [*]
```

`Covered` is `paused=true` on HANDOFF or RECAP, not a second gameplay stack. A finished checkpoint restores directly to results. Outside PRIVATE `view().prompt` is null, including while acting. The seat in a recap is the seat that just acted. Neither recap nor standings expose answers, so the phone can be passed immediately. Roster names and team membership come from `settings()`, not from a live Party editor.

### Input and time
- Call `Pantomime.start(config, seed)` on validated Start. Team and roster order are intentional. The host supplies the seed; the module computes the entire bounded schedule and deal. No clock, entropy, file or platform dependency.
- The session is immutable. Every legal action returns its successor: use `session = session.elapse(turn, delta)` or `session = session.pause()`. Ignoring the return leaves the caller on its old state. A tick shares the private roster, schedule, deck and settled outcomes; only settlement appends a new outcome list. Two actions on the same input create independent branches. In the shell, render only the current session and release obsolete private views/states when covering the screen.
- Each gameplay command carries the visible **one-based turn number**. `reveal` also requires the expected actor ID. `correct` is only legal in ACTING; `pass` also works in PRIVATE. Settling writes one outcome and advances to RECAP, not immediately to another card. `advance` is legal only there. Stale/invalid commands throw `IllegalArgumentException` and leave state unchanged. Do not retry rejected taps against a later turn.
- The shell serializes input on one event loop and feeds nonnegative **monotonic elapsed milliseconds** to `elapse` only while ACTING. Flush elapsed time before processing correct/pass/pause/background events. At an exact deadline or beyond, expiry settles the turn first; no subsequent Correct can score. A positive remainder survives pause, even 1 ms. Stop ticking on pause, exit, background or settlement. Cancel pending callbacks and rebase the clock on each `startActing`; never submit a pre-pause delta after resuming.
- `pause()` is idempotent on unfinished play. Cover first (including task-switcher previews, accessibility announcements and cached UI); persist before opening rules, leaving or backgrounding. Resume never restarts a running clock or reveals a card: the actor confirms, re-reads the **same** scene, then restarts with the remaining time. No penalty for time spent reading or outside the app.

### Checkpoint contract
Serialize `checkpoint()` to local storage, replacing the previous valid blob atomically. Required envelope: game `pantomime`, integer version `1`, validated immutable-in-session configuration (roster/team IDs and names, ordered membership, filters, clock, cycles), seed, safe phase, remaining milliseconds, ordered outcomes. The seed and filters regenerate the exact card sequence with the bundled v1 catalogue; treat deck order, selection algorithm and rules as versioned data. Future changes that alter a v1 deal need an explicit migration or a retained v1 decoder/deck. Save data is private session data, **not encrypted**: no prompt strings or IDs are stored, but a seed can reconstruct them. Do not log, export or render the blob.

`restore(json)` rejects inputs over 65,536 Kotlin string code units before parsing, then checks schema, game/version and config before using the bounded schedule. Active saves must have fewer outcomes than scheduled turns and a positive timer no greater than the configured duration; RECAP has at least one valid outcome and timer zero; FINISHED requires one per scheduled turn and timer zero. PRIVATE/ACTING are invalid wire phases. Scores, actor, guesser, winners and turn number are derived, never trusted duplicate fields. This is structural validation, not tamper-proof authentication.

Persist after accepted transitions and elapsed-time updates at the host's checkpoint cadence. An unannounced process kill recovers the *last persisted* remainder, never wall-clock catch-up. Checkpointing itself does not interrupt foreground play; restoring always covers unfinished play. Reject unknown versions/corrupt blobs without silently starting over; offer Back or explicit discard. Keep a recoverable completed snapshot until results are recorded once under the shell session ID, then clear the active save. Restart requires confirmation and constructs a fresh game. Persistence, redaction of OS snapshots, result bookkeeping and scheduling are host responsibilities.

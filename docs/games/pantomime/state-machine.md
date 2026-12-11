# Pantomime state machine v3

```mermaid
stateDiagram-v2
    [*] --> Pick
    Pick --> Level: Classic category
    Pick --> Handoff: Speed category or Mix
    Level --> Pick: Change category
    Level --> Handoff: Choose level
    Handoff --> Peek: Show word before timer starts
    Handoff --> Acting: Show word after pause
    Peek --> Acting: Start
    Peek --> Peek: Change word in Classic
    Acting --> Acting: Change word in Classic
    Acting --> Acting: Got it, Skip or Foul in Speed
    Acting --> Result: Deadline or settled Classic turn
    Acting --> Handoff: Pause or save
    Peek --> Handoff: Pause or save
    Result --> Pick: Next team
    Result --> Finished: Last team in last round
    Finished --> [*]
```

A visible turn is one-based. A move must carry the current turn, and the engine rejects moves that are invalid for its phase or mode. The acting team is the zero-based turn modulo the team count. The engine does not track the holder or actor.

The host feeds elapsed milliseconds. Before applying a tap, the session flushes the clock so a tap at the deadline settles as time up. An active checkpoint stores the remaining time at the covered handoff. The timer resumes only when the holder shows the word again.

The seeded, shuffled bank breaks ties between equivalent draws. The checkpoint stores the latest draw number per prompt ID and uses those numbers to rotate the bank after exhaustion. The private word is only exposed during Peek or Acting.

Checkpoint version 3 rejects older saves and checks the game ID, team configuration, phase, turn and log lengths, score components, word references, draw numbers and timer bounds.

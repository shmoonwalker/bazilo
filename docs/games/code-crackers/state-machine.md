# Code Crackers state machine (v1)

```mermaid
stateDiagram-v2
    [*] --> SetterPass: validated start (Setter mode)
    [*] --> Guessing: validated start (App mode / deal)
    SetterPass --> CodePrivate: intended setter opens
    CodePrivate --> SetterPass: cover (same setter)
    CodePrivate --> Guessing: setCode commits
    Guessing --> Guessing: accepted guess / room left
    Guessing --> RoundResult: crack or limit / rounds remain
    Guessing --> Finished: crack or limit / final round
    RoundResult --> SetterPass: next round / Setter mode
    RoundResult --> Guessing: next round / App mode
    Finished --> [*]
```

`CodePrivate` is a **transient overlay**. The public phase remains `SETTER_PASS` while it is open. Pause covers the overlay. Resume and restore always leave private content covered. There is no timer to reconstruct.

## Contract

`CodeCrackers.start(config, seed)` validates and detaches players, teams and settings. `publicView()` is safe for the shared play screen: round, phase, named setter (Setter mode), whose turn to guess, guesses left, full clue log (guess + exact + close), cumulative scores, and—at round end—the revealed code and point deltas. It never exposes the live secret code, the seed, or an open private buffer. Winners/`ranking` appear only at `FINISHED`.

The session is immutable. Every legal transition returns a successor. Example:

```kotlin
var current = CodeCrackers.start(config, seed)
val opened = current.openSetter()          // current stays covered
current = opened.session.setCode(opened.setterId, listOf(4, 2, 7))
current = current.guess("crackers", listOf(1, 2, 3))
val save = current.checkpoint()
current = CodeCrackers.restore(save)       // covered; same public projection
```

- Setter handoff: `openSetter()` only in `SETTER_PASS`, not paused, not already open. `setCode(setterId, digits)` requires the open overlay, the named setter, and a valid code (length, digits 0–9, all different).
- Guessing: `guess(sideId, digits)` only in `GUESSING` for the current `actorSideId`, with the same digit rules. Exact/close use mark-exact-first then close-from-remainder (Wikipedia Bulls and Cows example). A full exact match or exhausting the guess limit resolves and scores in the same transition.
- `nextRound()` only from non-final `ROUND_RESULT`. App mode deals a new seeded code; Setter mode returns to `SETTER_PASS` with the next rotating setter.
- `cover()` does not commit a code. `pause()` / `resume()` clear overlays; pause rejects further moves until resume.
- Illegal inputs throw `IllegalArgumentException` without consuming guesses or points.

## Randomness and checkpoint v1

One injected `Int` seed drives a Park–Miller stream. App mode consumes draws only when dealing a code (sampling distinct digits from 0–9). Setter mode does not consume draws for the human-entered code. Guesses, pause and restore consume none. Non-cryptographic: consistency and hidden values, not security against private-storage inspection.

`checkpoint()` returns private JSON: `game: code-crackers`, `version: 1`, frozen config, seed, accepted moves (`SET_CODE` / `GUESS` / `NEXT` with round, actor, digits) and pause flag. **Not a public presentation object.** It can reconstruct every code and guess. Store only in app-private local persistence.

`restore(json)` size-bounds the payload, checks discriminator/version, validates config, replays the journal with phase/actor/digit guards, then applies the pause flag. Restore never lands with `secretOpen`. Corrupt or incompatible saves are rejected for explicit discard—never a silent new game.

## Shell integration (not lab code)

Map Party IDs once at start. Host owns privacy cover while `secretOnScreen` would be true (adapter: secret open during code entry only), monotonic `nowMs` (unused for timing here, still passed through the plug), atomic persistence and results recording. Game-specific keypad and clue log stay in the game UI. No SDK, clock implementation or networking in these common Kotlin files.

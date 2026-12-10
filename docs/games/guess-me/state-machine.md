# Guess Me state machine (v1)

```mermaid
stateDiagram-v2
    [*] --> Handoff: validated start / next guesser
    Handoff --> Play: OPEN
    Play --> Play: CORRECT / PASS
    Play --> TurnBoard: EXPIRE / clock zero
    TurnBoard --> Handoff: NEXT / seats or cycles remain
    TurnBoard --> Results: NEXT / session complete
    Results --> [*]
```

Covered overlays (pause / restore) sit beside every non-terminal step. Resume confirms the current actor (`null` on shared turn boards) and restores the exact prior step with the frozen remaining milliseconds. Results are never covered.

## Contract

Package `app.bazilo.games.guessme`, no application SDK. `GuessMe.start(players, rules, seed)` snapshots inputs. The host chooses an `Int` seed locally. `GuessMe` is an immutable session: `act(view.revision, view.actor, move, nowMs)`, `pause(nowMs)` and `resume(actor, nowMs)` return a successor, not a mutation. Keep the old value until the transition and durable write succeed. `roster` and `view()` provide detached projections; no renderable projection contains the seed, the unrevealed bag order, or a live prompt while covered / on handoff.

Logical state = fixed roster/settings/seed + bounded ordered actor/move events + remaining turn milliseconds + transient cover. A private projector derives the shuffled bag, current prompt, scores and ranking. `revision` counts accepted moves (OPEN / CORRECT / PASS / EXPIRE / NEXT); cover does not consume random draws or revisions. `nowMs` is a host-supplied monotonic foreground sample; the engine never reads a clock itself.

| Step | Authorized actor and actions | Effect |
|---|---|---|
| HANDOFF | Named guesser: OPEN | Start that seat’s clock at full `turnSeconds`; show first/next prompt. |
| CHOICE (play) | Named guesser: CORRECT / PASS / EXPIRE | Correct awards 1 and advances the word; Pass advances without a point; Expire opens the turn board. Elapsed `nowMs` may auto-expire before the move is applied. |
| FEEDBACK (turn) | Table (`actor=null`): NEXT | Next handoff, or results when every seat has finished every cycle. |
| COVERED | None through `act`; `resume(currentActor, nowMs)` only | Identity confirmation restores the exact former view and frozen remainder. |
| FINISHED | None | Public ranking stable on restore. |

Reject wrong actor (including unexpected null), stale revision, closed choices, negative `nowMs` and wrong step before touching gameplay. Errors are `IllegalArgumentException` (including invalid saves); retain the prior valid session.

`view()` never exposes the next prompt on HANDOFF or COVERED, the seed, or the remaining bag. `prompt` is present only during uncovered PLAY. `winners` appear only at `RESULTS`. Turn awards for the seat that just finished appear on the turn board.

## Randomness, time and checkpoint v1

One injected `Int` seed drives a Park–Miller **16807** stream with descending Fisher–Yates, matching Bussen: normalize with `1 + ((seed − Int.MIN_VALUE) mod 2147483646)` in 64-bit arithmetic; for `i` from `n−1` down to 1, `s = s * 16807 mod 2147483647`, swap with `(s − 1) mod (i + 1)`. The everyday word pack is shuffled into a bag; when empty, refill and shuffle again from the same stream. Correct, Pass, pause and restore consume no draws beyond word advances. Non-cryptographic: consistency and hidden order, not security against private-storage inspection.

Turn timing: on OPEN, `remainingMs = turnSeconds * 1000`. Each subsequent `act` / `pause` subtracts elapsed milliseconds since the previous sample while uncovered PLAY is live. Hitting zero records an EXPIRE (if one was not already applied) and opens the turn board. Pause freezes the remainder; resume does not restart the clock until the next sample after resume.

`checkpoint()` returns private JSON: `version: 1`, `game: guess-me`, frozen players and rules, seed, ordered events (`actor` + `move`), and `remainingMs`. **Not a public presentation object.** It can reconstruct every prompt and score. Store only in app-private local persistence.

`restore(json)` size-bounds the payload (≤128,000 characters), rejects wrong discriminator/version, validates config, bounds event count (≤2,000), replays the journal with actor/choice guards, applies the saved remainder, then pauses so every non-terminal restore lands **covered** with the prompt hidden. Corrupt or incompatible saves are rejected for explicit discard—never a silent new game.

## Shell integration (not lab code)

Map Party IDs once at start. Host owns privacy cover while a prompt is open (`secretOnScreen`), monotonic `nowMs`, atomic persistence and results recording. Game-specific Correct/Pass buttons and any tilt → move mapping stay in the game UI; tilt must never be the only path. No SDK, clock implementation or networking in these common Kotlin files. Production `games/` Compose wiring is out of scope for this prototype.

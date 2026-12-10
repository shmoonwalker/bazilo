# Hidden Treasure state machine (v1)

```mermaid
stateDiagram-v2
    [*] --> HideHandoff: validated start / next round
    HideHandoff --> HideChoice: OPEN
    HideChoice --> HideFeedback: STASH(holder)
    HideFeedback --> GuessChoice: NEXT
    GuessChoice --> GuessFeedback: EMPTY / TREASURE
    GuessFeedback --> GuessChoice: NEXT / still guessing
    GuessFeedback --> RoundBoard: NEXT / round settled
    RoundBoard --> HideHandoff: NEXT / rounds remain
    RoundBoard --> Results: NEXT / final round
    Results --> [*]
```

Covered overlays (pause / restore) sit beside every non-terminal step. Resume confirms the current actor (`null` on shared guess and round boards) and restores the exact prior step. Results are never covered.

## Contract

Package `app.bazilo.games.hiddentreasure`, no application SDK. `HiddenTreasure.start(players, teams, rules, seed)` snapshots inputs. The host chooses an `Int` seed locally. `HiddenTreasure` is an immutable session: `act(view.revision, view.actor, move, targetId?)`, `pause()` and `resume(actor)` return a successor, not a mutation. Keep the old value until the transition and durable write succeed. `roster`, `teams` and `view()` provide detached projections; no renderable projection contains the seed or the live holder while guessing.

Logical state = fixed roster/teams/settings/seed + bounded ordered actor/move/target events + transient cover. A private projector derives the hiding team, captain, holder, remaining candidates, empties used and team scores. `revision` counts accepted moves, including OPEN/NEXT/STASH/EMPTY/TREASURE; cover does not consume random draws or revisions.

| Step | Authorized actor and actions | Effect |
|---|---|---|
| HANDOFF (hide) | Captain: OPEN | Show stash choices (hiding teammates) for that seat only. |
| CHOICE (hide) | Captain: STASH(`targetId`) | Record private holder; FEEDBACK with `myHolder` only. |
| FEEDBACK (hide) | Captain: NEXT | Enter shared guess board. |
| CHOICE (guess) | Table (`actor=null`): EMPTY / TREASURE with `targetId` in remaining | Eliminate, find, or miss; settle when found/missed/last fist. |
| FEEDBACK (guess) | Table: NEXT | Clear last call; continue guessing or open the round board once settled. |
| CHOICE (round) | Table: NEXT | Next hide handoff, or results. |
| COVERED | None through `act`; `resume(currentActor)` only | Identity confirmation restores the exact former view. |
| FINISHED | None | Public ranking stable on restore. |

Reject wrong actor (including unexpected null), stale revision, closed choices, missing/invalid `targetId` and wrong step before touching gameplay. Errors are `IllegalArgumentException` (including invalid saves); retain the prior valid session.

`view()` never exposes the holder during HIDE (except `myHolder` for the open captain) or GUESS, the seed, or eliminated seats as active targets. Winners appear only at `RESULTS`. Round awards and holder reveal appear on `ROUND` and `RESULTS`.

## Randomness and checkpoint v1

One injected `Int` seed drives a Park–Miller **16807** stream matching Bussen / Horse Race: normalize with `1 + ((seed − Int.MIN_VALUE) mod 2147483646)` in 64-bit arithmetic; each draw advances `s = s * 16807 mod 2147483647`. The first draw picks the starting hiding-team index `(s − 1) mod 2`. Stash, guesses, pause and restore consume no further draws. Non-cryptographic: consistency of who hides first, not security against private-storage inspection.

`checkpoint()` returns private JSON: `version: 1`, `game: hidden-treasure`, frozen players, teams and rules, seed, and ordered events (`actor` + `move` + optional `targetId`). **Not a public presentation object.** It can reconstruct the holder. Store only in app-private local persistence.

`restore(json)` size-bounds the payload (≤128,000 characters), rejects wrong discriminator/version, validates config, bounds event count (≤800), replays the journal with actor/choice guards, then applies pause so every non-terminal restore lands **covered**. Corrupt or incompatible saves are rejected for explicit discard—never a silent new game.

## Shell integration (not lab code)

Map Party IDs once at start. Host owns privacy cover while the stash is open (`secretOnScreen`), monotonic `nowMs` (unused for timing here, still passed through the six-handle plug), atomic persistence and results recording. Game-specific stash and guess boards stay in the game UI. No SDK, clock implementation or networking in these common Kotlin files. Production `games/` Compose wiring is out of scope for this prototype.

# Mäxchen state machine (v1)

```mermaid
stateDiagram-v2
    [*] --> RollHandoff: validated start / new round
    RollHandoff --> RollPrivate: OPEN
    RollPrivate --> RollPrivate: CLAIM
    RollPrivate --> DecideHandoff: NEXT
    DecideHandoff --> Decide: OPEN
    Decide --> RollPrivate: BELIEVE
    Decide --> Reveal: CHALLENGE
    Decide --> Reveal: SURRENDER (claim is 21)
    Reveal --> RollHandoff: NEXT / lives remain for 2+
    Reveal --> Results: NEXT / one survivor
    Results --> [*]
```

Covered overlays (pause / restore) sit beside every non-terminal step. Resume confirms the current actor and restores the exact prior step. Results are never covered.

## Contract

Package `app.bazilo.games.maexchen`, no application SDK. `Maexchen.start(players, rules, seed)` snapshots inputs. The host chooses an `Int` seed locally. `Maexchen` is an immutable session: `act(view.revision, view.actor, move, claim?)`, `pause()` and `resume(actor)` return a successor, not a mutation. Keep the old value until the transition and durable write succeed. `roster` and `view()` provide detached projections; no renderable projection contains the seed or hidden dice outside a private roll step for the current actor.

Logical state = fixed roster/settings/seed + bounded ordered actor/move/claim events + transient cover. A private projector derives dice, claims, lives and the survivor. `revision` counts accepted moves, including OPEN/NEXT/CLAIM/BELIEVE/CHALLENGE/SURRENDER; cover does not consume random draws or revisions.

| Step | Authorized actor and actions | Effect |
|---|---|---|
| HANDOFF (roll) | Named living seat: OPEN | Roll two dice from the Park–Miller stream; show PRIVATE for that seat only. |
| PRIVATE | Same seat: CLAIM *v* (legal values only); then NEXT | Record claim; pass covered to the next living seat’s decide handoff. |
| HANDOFF (decide) | Named living seat: OPEN | Show BELIEVE / CHALLENGE, or SURRENDER / CHALLENGE when the claim is 21. |
| DECIDE | Same seat: BELIEVE | Immediately roll for this seat and enter PRIVATE (Believe keeps the phone). |
| DECIDE | Same seat: CHALLENGE | Compare hidden dice to claim; apply life loss; enter REVEAL feedback. |
| DECIDE | Same seat: SURRENDER | Only if claim is 21; lose 1 life without revealing dice as “true”; enter REVEAL. |
| FEEDBACK (reveal) | Table (`actor=null`): NEXT | Open next roll handoff for the seat after the loser, or RESULTS when one seat remains with lives. |
| COVERED | None through `act`; `resume(currentActor)` only | Identity confirmation restores the exact former view. |
| FINISHED | None | Public ranking stable on restore. |

Reject wrong actor (including unexpected null), stale revision, closed choices, illegal claims and wrong step before touching gameplay. Errors are `IllegalArgumentException` (including invalid saves); retain the prior valid session.

`view()` never exposes dice during decide handoffs, other seats’ private rolls, or the seed. `myDice` / legal claim lists appear only on PRIVATE for the current actor while uncovered. Reveal dice and life deltas appear on FEEDBACK. `winners` appear only at `RESULTS`.

## Randomness and checkpoint v1

One injected `Int` seed drives a Park–Miller **16807** stream matching Bussen: normalize with `1 + ((seed − Int.MIN_VALUE) mod 2147483646)` in 64-bit arithmetic; each die draw does `s = s * 16807 mod 2147483647`, face = `((s − 1) mod 6) + 1`. Every OPEN that begins a private roll consumes exactly two draws. Pause, restore, claims and decisions consume no draws. Non-cryptographic: consistency and hidden rolls, not security against private-storage inspection.

`checkpoint()` returns private JSON: `version: 1`, `game: maexchen`, frozen players and rules, seed, and ordered events (`actor` + `move` + optional `claim`). **Not a public presentation object.** It can reconstruct every roll and claim. Store only in app-private local persistence.

`restore(json)` size-bounds the payload (≤128,000 characters), rejects wrong discriminator/version, validates config, bounds event count (≤800), replays the journal with actor/choice guards, then applies pause so every non-terminal restore lands **covered**. Corrupt or incompatible saves are rejected for explicit discard—never a silent new game.

## Shell integration (not lab code)

Map Party IDs once at start. Host owns privacy cover while a private roll is open (`secretOnScreen`), monotonic `nowMs` (unused for timing here, still passed through the six-handle plug), atomic persistence and results recording. Game-specific claim pad and reveal board stay in the game UI. No SDK, clock implementation or networking in these common Kotlin files. Production `games/` Compose wiring is out of scope for this prototype.

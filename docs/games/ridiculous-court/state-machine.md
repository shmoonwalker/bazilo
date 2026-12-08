# Ridiculous Court — state and host contract

```mermaid
stateDiagram-v2
    [*] --> Brief: validated start / next case
    Brief --> Prosecution: NEXT
    Prosecution --> Defence: NEXT
    Defence --> VoteHandoff: NEXT
    VoteHandoff --> Ballot: OPEN
    Ballot --> VoteHandoff: GUILTY / NOT_GUILTY (more jurors)
    Ballot --> Verdict: GUILTY / NOT_GUILTY (last juror)
    Verdict --> Brief: NEXT (more cases)
    Verdict --> Results: NEXT (last case)
    Results --> [*]: host records results
```

Covered overlays (pause / restore) sit beside every non-terminal step. Resume confirms the current actor (or `null` for table steps) and restores the exact prior step. Results are never covered.

## Contract

Package `app.bazilo.games.ridiculouscourt`, no application SDK. `RidiculousCourt.start(players, rules, seed)` snapshots inputs. The host chooses an `Int` seed locally. `RidiculousCourt` is an immutable session: `act(view.revision, view.actor, move)`, `pause()` and `resume(actor)` return a successor, not a mutation. Keep the old value until the transition and durable write succeed. `roster` and `view()` provide detached projections; no renderable projection contains the seed or individual ballots outside a private ballot step for the current juror.

Logical state = fixed roster/settings/seed + bounded ordered actor/move events + transient cover. A private projector derives charges, roles, tallies and winners. `revision` counts accepted moves; cover does not consume random draws or revisions. No `nowMs` is required for v1 (host-paced speeches).

```kotlin
var current = RidiculousCourt.start(players, rules, seed)
current = current.act(current.view().revision, null, Move.NEXT)          // brief → prosecution
current = current.act(current.view().revision, prosecutorId, Move.NEXT)  // → defence
current = current.act(current.view().revision, defendantId, Move.NEXT)   // → vote handoff
current = current.act(current.view().revision, jurorId, Move.OPEN)
current = current.act(current.view().revision, jurorId, Move.NOT_GUILTY)
current = current.pause()
val wire = current.checkpoint()
val recovered = RidiculousCourt.restore(wire) // COVERED
current = recovered.resume(jurorId)
```

| Step | Authorized actor and actions | Effect |
|---|---|---|
| BRIEF | Table (`actor=null`): NEXT | Publish charge + roles for the current case. |
| PROSECUTION | Prosecutor: NEXT | Close the prosecution plea. |
| DEFENCE | Defendant: NEXT | Close the defence plea; open the first juror handoff. |
| HANDOFF (vote) | Named juror: OPEN | Show private GUILTY / NOT_GUILTY choices. |
| BALLOT | Same juror: GUILTY or NOT_GUILTY | Record one ballot; hand off to the next juror, or open VERDICT after the last. |
| FEEDBACK (verdict) | Table (`actor=null`): NEXT | Award points from the majority; open the next brief or RESULTS. |
| COVERED | None through `act`; `resume(currentActor)` only | Identity confirmation restores the exact former view. |
| FINISHED | None | Public ranking stable on restore. |

Reject wrong actor (including unexpected null), stale revision, closed choices and wrong step before touching gameplay. Errors are `IllegalArgumentException` (including invalid saves); retain the prior valid session.

`view()` never exposes other jurors’ choices, the seed, or ballot buttons while covered. `myBallotChoices` appear only on BALLOT for the current juror while uncovered. Tally counts and the awarded seat appear on FEEDBACK. `winners` appear only at `RESULTS`.

## Randomness and checkpoint v1

One injected `Int` seed drives a Park–Miller **16807** stream matching Bussen: normalize with `1 + ((seed − Int.MIN_VALUE) mod 2147483646)` in 64-bit arithmetic; Fisher–Yates uses `s = s * 16807 mod 2147483647`, index = `(s − 1) mod (i + 1)`. At start the stream shuffles the charge deck and picks a defendant start offset. Role seats and charges for later cases are pure functions of that plan—pause, restore and ballots consume no further draws. Non-cryptographic by design.

`checkpoint()` returns private JSON: `version: 1`, `game: ridiculous-court`, frozen players and rules, seed, and ordered events (`actor` + `move`). **Not a public presentation object.** It can reconstruct every ballot. Store only in app-private local persistence.

`restore(json)` size-bounds the payload (≤128,000 characters), rejects wrong discriminator/version, validates config, bounds event count (≤800), replays the journal with actor/choice guards, then applies pause so every non-terminal restore lands **covered**. Corrupt or incompatible saves are rejected for explicit discard—never a silent new game.

## Shell integration (not lab code)

Map Party IDs once at start. Host owns privacy cover while a ballot is open (`secretOnScreen`), monotonic `nowMs` (unused for timing here, still passed through the six-handle plug), atomic persistence and results recording. Game-specific brief, plea prompts and ballot board stay in the game UI. No SDK, clock implementation or networking in these common Kotlin files. Production `games/` Compose wiring is out of scope for this prototype.

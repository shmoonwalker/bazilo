# Horse Race state machine (v1)

```mermaid
stateDiagram-v2
    [*] --> PickHandoff: validated start / new round deal
    PickHandoff --> PickChoice: OPEN
    PickChoice --> PickFeedback: suit pick
    PickFeedback --> PickHandoff: NEXT / seats remain
    PickFeedback --> RaceChoice: NEXT / all picked
    RaceChoice --> RaceFeedback: FLIP
    RaceFeedback --> RaceChoice: NEXT / no winner yet
    RaceFeedback --> RoundBoard: NEXT / winner settled
    RoundBoard --> PickHandoff: NEXT / rounds remain
    RoundBoard --> Results: NEXT / final round
    Results --> [*]
```

Covered overlays (pause / restore) sit beside every non-terminal step. Resume confirms the current actor (`null` on shared race and round boards) and restores the exact prior step. Results are never covered.

## Contract

Package `app.bazilo.games.horserace`, no application SDK. `HorseRace.start(players, rules, seed)` snapshots inputs. The host chooses an `Int` seed locally. `HorseRace` is an immutable session: `act(view.revision, view.actor, move)`, `pause()` and `resume(actor)` return a successor, not a mutation. Keep the old value until the transition and durable write succeed. `roster` and `view()` provide detached projections; no renderable projection contains the seed, the unrevealed stock, or other players’ live picks.

Logical state = fixed roster/settings/seed + bounded ordered actor/move events + transient cover. A private projector derives the shuffled track and stock, horse positions, revealed links, picks, scores and finishing order. `revision` counts accepted moves, including OPEN/NEXT/FLIP; cover does not consume random draws or revisions.

| Step | Authorized actor and actions | Effect |
|---|---|---|
| HANDOFF (pick) | Named seat: OPEN | Show four suit choices for that seat only. |
| CHOICE (pick) | Named seat: HEARTS / DIAMONDS / CLUBS / SPADES | Record private pick; FEEDBACK with `myPick` only. |
| FEEDBACK (pick) | Same seat: NEXT | Next seat handoff, or enter shared race. |
| CHOICE (race) | Table (`actor=null`): FLIP | Draw stock card, advance suit, maybe falter setback; settle if a horse crosses (or stock empty). |
| FEEDBACK (race) | Table: NEXT | Clear reveal; continue flipping or open the round board once a winner exists. |
| CHOICE (round) | Table: NEXT | Next deal / pick handoff, or results. |
| COVERED | None through `act`; `resume(currentActor)` only | Identity confirmation restores the exact former view. |
| FINISHED | None | Public ranking stable on restore. |

Reject wrong actor (including unexpected null), stale revision, closed choices and wrong step before touching gameplay. Errors are `IllegalArgumentException` (including invalid saves); retain the prior valid session.

`view()` never exposes other seats’ picks during PICK/RACE, the remaining stock, or the seed. During falter races, hidden links are `null` until revealed. Face-up odds mode shows the full track from the start of the round. Winners/`winners` appear only at `RESULTS`. Round awards and finishing order appear on `ROUND` and `RESULTS`.

## Randomness and checkpoint v1

One injected `Int` seed drives a Park–Miller **16807** stream with descending Fisher–Yates, matching Bussen: normalize with `1 + ((seed − Int.MIN_VALUE) mod 2147483646)` in 64-bit arithmetic; for `i` from 51 down to 1, `s = s * 16807 mod 2147483647`, swap with `(s − 1) mod (i + 1)`. Each deal shuffles a fresh 52-card deck (hearts→spades, ranks 2–A), drops the four aces as horses, takes `trackLength` race cards as the track and the remainder as stock. Face-up mode may consume extra shuffles until every suit still has enough stock cards to reach `trackLength + 1`. Picks, pause and restore consume no draws. Non-cryptographic: consistency and hidden order, not security against private-storage inspection.

`checkpoint()` returns private JSON: `version: 1`, `game: horse-race`, frozen players and rules, seed, and ordered events (`actor` + `move`). **Not a public presentation object.** It can reconstruct every pick and card. Store only in app-private local persistence.

`restore(json)` size-bounds the payload (≤128,000 characters), rejects wrong discriminator/version, validates config, bounds event count (≤800), replays the journal with actor/choice guards, then applies pause so every non-terminal restore lands **covered**. Corrupt or incompatible saves are rejected for explicit discard—never a silent new game.

## Shell integration (not lab code)

Map Party IDs once at start. Host owns privacy cover while a private pick is open (`secretOnScreen`), monotonic `nowMs` (unused for timing here, still passed through the six-handle plug), atomic persistence and results recording. Game-specific suit buttons and race board stay in the game UI. No SDK, clock implementation or networking in these common Kotlin files. Production `games/` Compose wiring is out of scope for this prototype.

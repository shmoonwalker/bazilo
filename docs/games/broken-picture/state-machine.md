# Broken Picture — state and host contract

```mermaid
stateDiagram-v2
    [*] --> Handoff: validated start / new round
    Handoff --> Private: OPEN
    Private --> Private: SUBMIT_DRAWING / SUBMIT_GUESS
    Private --> Handoff: NEXT (more seats)
    Private --> Reveal: NEXT (chain complete)
    Reveal --> Handoff: NEXT (more rounds)
    Reveal --> Results: NEXT (last link, last round)
    Results --> [*]
```

Covered overlays (pause / restore) sit beside every non-terminal step. Resume confirms the current actor (or `null` on public reveal) and restores the exact prior step. Results are never covered.

## Contract

Package `app.bazilo.games.brokenpicture`, no application SDK. `BrokenPicture.start(players, rules, seed)` snapshots inputs. The host chooses an `Int` seed locally. `BrokenPicture` is an immutable session: `act(view.revision, view.actor, move, guess?, drawing?)`, `pause()` and `resume(actor)` return a successor, not a mutation. Keep the old value until the transition and durable write succeed. `roster` and `view()` provide detached projections; no renderable projection contains the seed or hidden chain links outside the current private seat (or progressive reveal).

Logical state = fixed roster/settings/seed + bounded ordered actor/move/payload events + transient cover. A private projector derives the prompt plan, submitted drawings/guesses and the reveal cursor. `revision` counts accepted moves; cover does not consume random draws or revisions. No engine timer—`nowMs` is unused in the lab API (the six-handle host may still pass it through an adapter later).

| Step | Authorized actor and actions | Effect |
|---|---|---|
| HANDOFF | Named seat: OPEN | Uncover the private pad for that seat. |
| PRIVATE (draw) | Same seat: SUBMIT_DRAWING then NEXT | Record strokes (≤16 strokes, ≤24 marks each, coords in 0..1). NEXT covers and advances to the next handoff, or opens REVEAL after the last seat. |
| PRIVATE (guess) | Same seat: SUBMIT_GUESS then NEXT | Record trimmed text (1–80 chars). NEXT as above. |
| REVEAL_LINK | Table (`actor=null`): NEXT | Advance the public reveal cursor through prompt + each contribution; then next round handoff or RESULTS. |
| COVERED | None through `act`; `resume(currentActor)` only | Identity confirmation restores the exact former view. |
| FINISHED | None | Public NoScore results; stable on restore. |

Reject wrong actor (including unexpected null), stale revision, closed choices, illegal drawings/guesses and wrong step before touching gameplay. Errors are `IllegalArgumentException` (including invalid saves); retain the prior valid session.

`view()` never exposes the next prompt, other seats’ unfinished pads, future links, or the seed. While PRIVATE and uncovered, only the **previous** item appears (`promptOrText` for drawers, `drawing` for guessers). After SUBMIT and before NEXT, the seat may see their own just-submitted payload. HANDOFF and COVERED omit secrets. REVEAL exposes links up to the current cursor only. `winners` stays empty (NoScore).

## Randomness and checkpoint v1

One injected `Int` seed drives a Park–Miller **16807** stream matching Bussen: normalize with `1 + ((seed − Int.MIN_VALUE) mod 2147483646)` in 64-bit arithmetic; descending Fisher–Yates shuffles the prompt pack; one bounded draw picks the first-round starter offset. Submits, pause and restore consume no draws. Non-cryptographic: consistency and hidden prompt order, not security against private-storage inspection.

`checkpoint()` returns private JSON: `version: 1`, `game: broken-picture`, frozen players and rules, seed, and ordered events (`actor` + `move` + optional `guess` / `drawing`). **Not a public presentation object.** It can reconstruct every stroke and guess. Store only in app-private local persistence. Payload size is bounded (≤512,000 characters) because stroke lists are larger than card journals.

`restore(json)` size-bounds the payload, rejects wrong discriminator/version, validates config, bounds event count (≤800), replays the journal with actor/choice guards, then applies pause so every non-terminal restore lands **covered**. Corrupt or incompatible saves are rejected for explicit discard—never a silent new game.

## Shell integration (not lab code)

Map Party IDs once at start. Host owns privacy cover while a private pad is open (`secretOnScreen`), atomic persistence and results recording (`Completed(NoScore)`). Game-specific canvas and reveal board stay in the game UI. No SDK, clock implementation or networking in these common Kotlin files. Production `games/` Compose wiring is out of scope for this prototype (six-handle plug §3).

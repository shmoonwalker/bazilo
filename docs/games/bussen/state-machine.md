# Bussen state machine (v1)

```mermaid
flowchart TD
  Setup -->|validated start| Pass[Deal: pass to named seat]
  Pass -->|OPEN| Guess[Predict from own references]
  Guess -->|commit guess and draw| Feedback[Card, correctness, points]
  Feedback -->|NEXT: questions or seats left| Pass
  Feedback -->|NEXT: four laps done| Tile[Public pyramid: ready]
  Tile -->|FLIP and settle matches| Award[Show tile and awards]
  Award -->|NEXT: tiles left| Tile
  Award -->|NEXT: all hands empty| Results
  Award -->|NEXT: largest hands ride| Driver[Pass to rider]
  Driver -->|OPEN| Compare[Higher or lower]
  Compare -->|guess and draw| Stop[Show stop outcome]
  Stop -->|NEXT: more stops or riders| Driver
  Stop -->|NEXT: last rider done| Results
  Active[Any active step] -->|pause, background or restore| Cover[Neutral cover]
  Cover -->|confirm current seat or table| Active
```

## Contract
Package `app.bazilo.games.bussen`, no application SDK. `Bussen.start(players, rules, seed, teams)` snapshots inputs. The host chooses an `Int` seed locally. `Bussen` is an immutable session: `act(view.revision, view.actor, move)`, `pause()` and `resume(actor)` return a successor, not a mutation. Keep the old value until the transition and durable write succeed. `roster` and `view()` provide detached projections; no renderable projection contains a future card, seed or full event log. Opaque checkpoint text **can** reproduce the deck and is not a public projection.

Logical state = fixed roster/settings/seed + bounded ordered actor/move events + transient cover. A private projector derives deck cursor, phase, seat, lap, hands, points, bus queue, current reference and reveal. `revision` counts accepted moves, including OPEN/NEXT; cover does not consume random draws or revisions. Views distinguish table stage (`DEAL`, `PYRAMID`, `BUS`, `RESULTS`) from turn step. `question`, `pyramidRow`, `stop` are 1-based when applicable, otherwise zero. `View.riders` records stable IDs in seat order. Public standings contain counts, never the remaining hand.

| Step | Authorized actor and actions | Effect |
|---|---|---|
| HANDOFF | Designated seat: OPEN | Show only this turn’s reference cards and legal choices. |
| CHOICE, deal | Designated seat: one of `view.choices` | Consume one card, settle prediction, append card to hand; FEEDBACK. |
| CHOICE, pyramid | Table (`actor=null`): FLIP | Consume one card; score and remove all matching cards once; FEEDBACK. |
| CHOICE, bus | Designated rider: HIGHER or LOWER | Consume one bus card; record hit/miss; FEEDBACK. |
| FEEDBACK | Same actor: NEXT | Clear details and progress per diagram. Never redraw the acknowledged card. |
| COVERED | None through `act`; `resume(currentActor)` only | Explicit identity confirmation restores the exact former view; table-wide steps confirm with null. |
| FINISHED | None | Public results stable on restore. No cards exposed; `winners` may have several IDs. |

Reject wrong actor (including unexpected null), stale revision, closed choices and wrong step before touching gameplay. Errors are `IllegalArgumentException` (including serialization errors on invalid save); retain the prior valid session. Serialize host input delivery and publish the successor before accepting another tap. Bind actions to the active session identity as well as its revision; revision alone cannot distinguish two separate deals. Drop pending input and old render/accessibility trees on pause.

## Checkpoint and deterministic replay
`checkpoint()` is locally persisted kotlinx.serialization JSON: required version `1`, game `"bussen"`, ordered players (IDs/names/color), rules, seed, and ordered events. A fresh deck is hearts, diamonds, clubs, spades, ascending 2–A within suit. Normalize seed to `1 + ((seed − Int.MIN_VALUE) mod 2147483646)` using 64-bit arithmetic. Shuffle from index 51 to 1, applying `s = s * 16807 mod 2147483647`, swapping with index `(s − 1) mod (i + 1)`. Continue the same generator stream for fresh rider decks. No platform randomness, wall clock or reseeding during restore.

Restore strictly decodes JSON, rejects wrong module/version, oversized payload (>128,000 characters or >300 events), unsupported enums, invalid initial config and impossible event/actor sequences. It replays accepted moves from initial state: no trusted serialized scores, cards, indices or winners. The maximum legal game needs only 246 moves (8 players, four guesses each, five pyramid rows, eight five-stop rides); every game terminates. The bound also makes replay-on-transition practical for this isolated prototype. A valid alternate seed or legal alternate history is not detectable tampering; checkpoints are local continuity data, not a security protocol. Keep v1 transition/default/shuffle semantics for v1 saves or migrate explicitly before any incompatible change.

## Future shell wiring
- **Setup/Party:** bind controls to `Rules()`, snapshot stable IDs and display metadata, hide team controls; do not mutate a running game on Party edits. Validate drafts inline. No game-specific word pack or asset download. Discovery/finder should enforce the 2–8 hard limit.
- **Start:** only a successful confirmed start replaces the one active save and records recent history. Keep a shell session ID for idempotent writes and completion. No persistent group or account specific to this game.
- **Play:** render `view()`, never checkpoint JSON. Persist each accepted transition atomically with the session ID before showing its reveal/handoff/results, then publish. If the device dies before commit, the last committed option is still unplayed; after commit, a restored feedback screen shows the *same* card with the score already settled. On save failure keep prior committed state, surface retry and do not announce the new card.
- **Back / rules / interruption:** immediately install a neutral cover and block touches on both platforms before task previews, screenshots or screen-reader announcements. System back opens pause; rules return to pause. Save and exit returns Home with a Resume banner; app launch must not silently reveal a hand. Restore returns **covered** for every nonterminal phase even when the last write was not a pause. Resolve actor’s display name via `roster`; confirm “I’m Ada” or “Table ready” then `resume`. No timer or retroactive turns. Unsupported/corrupt save: explain and offer explicit discard; never silently start over.
- **Destructive actions:** confirm abandon, restart, replacing an active game and clearing local data. Cancel retains the exact checkpoint. Confirmed restart creates new state with copied config and a new seed; testing or explicit repeat-deal can reuse a seed. If a player leaves, pause until they return or restart with changed roster; no mid-round transfers.
- **Results:** record results idempotently by session ID before clearing the active slot; retry interrupted delivery using the terminal checkpoint. Do not duplicate history or replay events on results navigation. Play again opens setup (editable prior roster/rules); Another game opens Explore; Home/back returns to discovery. Global preferences (theme, mute, vibration, reduced motion) are owned by shell and never invalidate a game checkpoint.

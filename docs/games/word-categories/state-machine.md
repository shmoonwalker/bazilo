# Word Categories state machine (v1)

```mermaid
stateDiagram-v2
    [*] --> RoundReady: validated start / next round
    RoundReady --> Writing: OPEN (letter + categories + timer)
    Writing --> Writing: STOP (optional) / timer settle
    Writing --> CollectHandoff: writing ends
    CollectHandoff --> CollectPrivate: OPEN
    CollectPrivate --> CollectPrivate: SET_ANSWER
    CollectPrivate --> CollectHandoff: NEXT / seats remain
    CollectPrivate --> Judge: NEXT / all seats entered
    Judge --> Judge: REJECT / CONFIRM → next category
    Judge --> RoundReady: CONFIRM last category / rounds remain
    Judge --> Results: CONFIRM last category / final round
    Results --> [*]
```

Covered overlays (pause / restore) sit beside every non-terminal step. Resume confirms the current actor (or `null` on shared boards) and restores the exact prior step. Results are never covered.

## Contract

Package `app.bazilo.games.wordcategories`, no application SDK. `WordCategories.start(players, rules, seed)` snapshots inputs. The host chooses an `Int` seed locally. `WordCategories` is an immutable session: `act(view.revision, view.actor, move, nowMs, …)`, `tick(nowMs)`, `pause(nowMs)` and `resume(actor)` return a successor, not a mutation. Keep the old value until the transition and durable write succeed. `roster` and `view()` provide detached projections; no renderable projection contains the seed or other seats’ answers outside an uncovered private collect step for the current actor.

Logical state = fixed roster/settings/seed + bounded ordered actor/move events (with optional text / target) + remaining writing milliseconds + transient cover. A private projector derives letters, categories, answers, rejects, scores and winners. `revision` counts accepted moves (including OPEN / STOP / SET_ANSWER / NEXT / REJECT / CONFIRM); cover and pure `tick` settlements that only shrink `remainingMs` do not append events; a tick that ends writing appends a synthetic timer event through the same journal path used by STOP.

| Step | Authorized actor and actions | Effect |
|---|---|---|
| HANDOFF (round ready) | Table (`actor=null`): OPEN | Draw letter + categories; start writing timer at `rules.timerSec * 1000` ms. |
| WRITING | Table: STOP (if stop-early on); host may `tick(nowMs)` | Settle timer; on expiry or STOP enter collect handoff for seat 0. |
| HANDOFF (collect) | Named seat: OPEN | Show private answer fields for that seat. |
| PRIVATE (collect) | Same seat: SET_ANSWER *categoryIndex* *text*; then NEXT | Record/replace answer; pass covered to the next seat, or enter JUDGE on category 0 after the last seat. |
| JUDGE | Table: REJECT *playerId* (toggle); CONFIRM | Toggle reject on an answer for the current category; CONFIRM scores that category and advances (or finishes the round). |
| COVERED | None through `act`; `resume(currentActor)` only | Identity confirmation restores the exact former view. |
| FINISHED | None | Public ranking stable on restore. |

Reject wrong actor (including unexpected null), stale revision, closed choices, illegal category indexes, answers over length, and wrong step before touching gameplay. Errors are `IllegalArgumentException` (including invalid saves); retain the prior valid session.

`view()` never exposes other seats’ answers during private collect, the seed, or live answers while covered. Letter and categories appear on WRITING and later public steps. Judge boards show every seat’s answer for the active category only. `winners` appear only at `RESULTS`.

## Randomness, time and checkpoint v1

One injected `Int` seed drives a Park–Miller **16807** stream matching Bussen: normalize with `1 + ((seed − Int.MIN_VALUE) mod 2147483646)` in 64-bit arithmetic; each draw does `s = s * 16807 mod 2147483647`, then index = `(s − 1) mod bound`. Each round consumes draws to pick a letter from the active pool (skipping letters already used this session until the pool cycles) and to shuffle/select `categoryCount` entries from the classic English pack. Pause, restore, answer entry and judging consume no draws. Non-cryptographic: consistency and hidden picks, not security against private-storage inspection.

Timers use **explicit host `nowMs` only**—never wall clock inside the lab. `tick` / `STOP` / `pause` / `checkpoint` settle elapsed writing time against the last sample. `checkpoint(nowMs)` pauses first so a restore never resumes mid-tick with a live private pad.

`checkpoint(nowMs)` returns private JSON: `version: 1`, `game: word-categories`, frozen players and rules, seed, remaining writing ms, last clock sample flag, and ordered events. **Not a public presentation object.** It can reconstruct every answer. Store only in app-private local persistence.

`restore(json)` size-bounds the payload (≤128,000 characters), rejects wrong discriminator/version, validates config, bounds event count (≤2,000), replays the journal with actor/choice guards, then applies pause so every non-terminal restore lands **covered**. Corrupt or incompatible saves are rejected for explicit discard—never a silent new game.

## Shell integration (not lab code)

Map Party IDs once at start. Host owns privacy cover while a private answer pad is open (`secretOnScreen`), monotonic `nowMs`, atomic persistence and results recording. Game-specific category list, timer chrome and judge board stay in the game UI. No SDK, clock implementation or networking in these common Kotlin files. Production `games/` Compose wiring is out of scope for this prototype.

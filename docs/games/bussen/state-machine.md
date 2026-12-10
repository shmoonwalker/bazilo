# Bussen state machine (v2)

```mermaid
flowchart TD
  Setup -->|validated start| Deal[Deal: seat asks question 1..4]
  Deal -->|guess draws a card into the hand| Deal
  Deal -->|last seat, round 4| Pyramid[Pyramid: FLIP next card]
  Pyramid -->|FLIP, no holder of the rank| Pyramid
  Pyramid -->|FLIP, holders| Choose[Holder in seat order: PLAY or KEEP]
  Choose -->|KEEP, more holders| Choose
  Choose -->|PLAY| Pick[PICK a target player]
  Pick -->|more holders| Choose
  Pick -->|last holder| Pyramid
  Choose -->|KEEP, last holder| Pyramid
  Pyramid -->|all turned: NEXT, every hand empty| Results
  Pyramid -->|all turned: NEXT, most cards ride| Bus[Bus: rider guesses]
  Bus -->|right, cards left| Bus
  Bus -->|wrong| Crashed[Crashed: NEXT reshuffles, try + 1]
  Crashed --> Bus
  Bus -->|right, last card| Arrived[Arrived: ride recorded]
  Arrived -->|NEXT: next rider| Bus
  Arrived -->|NEXT: last rider| Results
```

## Contract
Package `app.bazilo.games.bussen`, no application SDK. `Bussen.start(players, rules, seed)` snapshots inputs (names trimmed). `Bussen` is immutable: `act(view.revision, move, target)` returns a successor (`target` is a player ID, for PICK only) and leaves the old value untouched. There is no actor argument, cover, pause or identity gate: the table is open and anyone may tap for the player whose turn it is.

Logical state = fixed roster/rules/seed + the ordered list of accepted moves. A private machine replays the moves to derive the deck, hands, pyramid, bus and rides. `View` is a detached projection: every hand face-up, the pyramid with `null` for face-down slots, the bus with `null` for face-down cards, and never the deck order or the seed.

| Stage | Choices | Effect |
|---|---|---|
| DEAL | `choicesFor(question)`: RED/BLACK, HIGHER/LOWER, INSIDE/OUTSIDE, HEARTS/DIAMONDS/CLUBS/SPADES | Draw the top deck card into the turn’s hand, judge it against the hand’s first `question − 1` cards, record `lastGuess`. Seats in order; after the last seat the next round; after round 4 the pyramid. |
| PYRAMID | FLIP while cards are face-down, then NEXT | FLIP turns the next slot in `rules.flipOrder()` with the top deck card; every seat holding that rank waits to choose, in seat order (`turn`, then `waiting`). NEXT selects riders: seats holding the most cards, if that is more than zero, in seat order; none → RESULTS. |
| PYRAMID choosing | PLAY/KEEP for `turn` | KEEP: the hand is unchanged, the next holder chooses. PLAY: every card of that rank leaves the hand into `playing`. |
| PYRAMID picking | PICK with a target player ID | Appends `Match(player, cards, target, value × cards)` to `lastFlip.matches`; the next holder chooses, or FLIP/NEXT. |
| BUS riding | Classic: HIGHER/LOWER. Hard: `choicesFor(bus cards so far mod 4 + 1)` | Draw from the rider’s own deck; judge against the card before (Classic, the start card first) or the earlier cards of this group of four (Hard). Wrong → crashed; right on the last card → arrived and `Ride(rider, attempt)` recorded. |
| BUS crashed / arrived | NEXT | Crashed: attempt + 1, a fresh shuffled deck, new start card (Classic), empty row. Arrived: next rider at attempt 1 with a fresh deck, or RESULTS. |
| RESULTS | none | `riders` and `rides` stay; moves are rejected. |

- Pyramid slots are numbered top row first, left to right; `rules.value(slot)` = row counted from the bottom (bottom = 1). EASY flips slots in number order; HARD flips the bottom row left to right, then each row above.
- `decksFor(players, rules)` = ceil((4 × players + pyramid cards) / 52) decks, shuffled as one; equal cards from different decks are equal values.
- Equal rank is wrong for HIGHER, LOWER, INSIDE and OUTSIDE. HEARTS/DIAMONDS/CLUBS/SPADES are right when the new card has that suit.
- `lastGuess.at` / `lastFlip.at` carry the revision they happened at, so the UI can key one animation per event.

Reject a stale revision or a move not in `choices` with `IllegalArgumentException` before touching state; the caller keeps the prior session.

## Checkpoint and deterministic replay
`checkpoint()` is kotlinx.serialization JSON: `version` 3, `game` `"bussen"`, players (id, name, colour index), rules (defaults omitted), seed and `moves`, one character per move: `'a'` + `Move.ordinal`, or for PICK the character U+0100 + the target’s seat. A pending Play/Keep or target choice is part of the replayed state, so it survives a save. Fresh decks are hearts, diamonds, clubs, spades, ascending 2–A within suit, repeated per deck. Normalize the seed to `1 + ((seed − Int.MIN_VALUE) mod 2147483646)` in 64-bit arithmetic. Shuffle from the last index down to 1: `s = s * 16807 mod 2147483647`, swap with `(s − 1) mod (i + 1)`. The main deck (all decks together) is shuffled first; every bus attempt continues the same stream with a fresh single deck. No platform randomness, clock or reseeding on restore.

Restore strictly decodes (unknown keys fail), rejects another game or version (every v1 and v2 save), invalid rules or roster, unknown move letters and impossible move sequences, and replays from the initial state: no scores, cards or positions are trusted from the file. The host compares `metadata.stateVersion` (3) first and offers to discard older saves. A Hard bus has no try limit, so the move bound is generous (200,000 moves); replay is linear per tap.

## Shell wiring
- **Setup:** pyramid rows 3–5 (4), order Easy/Hard (Easy), bus length 3–5 (4), bus Classic/Hard (Classic). Players 2–30 on the plug; the engine itself only needs 2. No teams.
- **Play:** the game calls `onChange` after every move; the host saves on pause, background and completion.
- **Secrets:** `secretOnScreen()` is always false and `pause()` returns the same session: nothing is hidden that the table can see, and the deck, pyramid and bus are face-down inside the view itself. Restore shows exactly the saved table.
- **Results:** `GameStatus.Completed(GameResult.NoScore)`: the shared results say “Game over” without a winner, and `BussenUi.Results` lists the riders and their tries (or that nobody rode). Play again opens setup with the same players and a new seed.

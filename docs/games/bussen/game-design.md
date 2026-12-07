# Bussen — predict, match, ride

Read the gap between your first two cards. Is the next card more likely to land between them or outside? First you earn points by reading the deck; then the table watches as a pyramid of cards turns the standings upside down. The bus is a short personal encore, not a punishment.

## Catalogue and setup
- Candidate ID `bussen`; Cards; tags: predictions, probability, luck, turn-based, pass-and-play. Individual competition on one shared phone, offline, family-friendly. No money, alcohol, external prompts, generated content, accounts, equipment or timer.
- 2–8 players; recommended 3–6. Allow about 5–15 minutes (estimate, not measured). A single standard deck covers eight four-card hands plus the largest pyramid (47 of 52 cards). Teams are unsupported: each player must have their own reference cards and all get the same four predictions.
- Difficulty: easy to learn; familiar/new suit is the beginner rule. Exact suit is the harder alternative, not a separate deck or points multiplier. A new deal, the accumulating evidence in each hand and the progressively more valuable pyramid rows vary each session.
- Snapshot roster order, local IDs, distinct display names and optional color identifiers at start. Offer localized “Player 1” etc. if people prefer no personal names; identify turns by name and seat, never color alone. Validate before starting; do not silently drop extra seats.

| Setup control | Default | Other legal values and effect |
|---|---|---|
| Pyramid height | 3 rows (6 flips) | 2–5 rows. Base width equals height, each subsequent row one shorter. A taller pyramid creates more opportunities and bigger late awards. |
| Bus length per rider | 3 stops | 1–5. This changes encore length, not standings. |
| Fourth question | Familiar or new suit | Exact suit: pick hearts, diamonds, clubs or spades. |

Reset rules to these defaults without replacing the roster. Show selections and player count before Start. No mid-session rule, seat or score editing.

## Where the rules come from
Two published accounts describe related, not identical, games:

- [Online Bussen’s Dutch rules and variants](https://onlinebussen.nl/spelregels) describe the four-question deal, familiar/new suit, equal ranks missing, a five-row pyramid, and higher/lower bus. Its digital game offers extra equal-rank and missing-suit guesses and uses separate phones.
- [Laura Reilly, *Thrillist*, updated September 3, 2024](https://www.thrillist.com/culture/ride-the-bus-drinking-game) describes an English-language Ride the Bus variant: equal boundary cards are redrawn, the fourth question names an exact suit, pyramid matches may be held back, and the final bus reveals penalty cards rather than taking higher/lower guesses.

These are evidence of play conventions, not proof of an inventor, date of origin or a governing ruleset. We describe the game as Dutch-inspired. Bazilo’s **own** design gives positive prediction and match points, automatically settles all matches without targeting another person, sends all tied riders on bounded individual routes and separates the bus record from competitive points. There is no eliminate-and-wait or restart-until-success loop. No source text, graphics, interface, code or content pack is required at runtime; draw standard ranks and localized suit labels with original assets.

## How to play
1. **Predict.** Shuffle 52 distinct cards, no jokers. Seats take turns in setup order once per question, then return to seat one for the next question. Pass to the named player before opening their prompt. A choice immediately locks and reveals one card, even on a miss. Correct earns 1 point, wrong earns 0; keep all four cards.
   - Red (hearts/diamonds) or black (clubs/spades)?
   - Higher or lower in rank than your first card? Rank order is 2 through 10, jack, queen, king, ace. Equal misses both.
   - Strictly inside the interval between your first two ranks, or strictly outside? Equal to either endpoint misses both. With adjacent ranks there is no winning inside card; with equal references, outside wins on any different rank.
   - Does the fourth card share a suit with **any** of your first three, or is it new to you? In Exact Suit mode choose one of the four suits instead.
2. **Turn the pyramid.** Put the phone where everyone can see it. Use successive cards from the same deck. Flip each tile left to right, bottom row first. Automatically remove **every** matching rank from **every** hand, ignoring suit. Award row number per card (base = 1). Two held nines matched in row two earn 4; they cannot score again. Show who scored and how many, even if nobody matched. No holding back, bluffing, stealing or choosing a target.
3. **Ride.** Those with the largest nonzero number of cards left each take a ride in seat order. If all hands cleared, skip straight to results. Each rider gets a separately reshuffled standard deck and an initial reference card. Predict higher/lower for exactly the selected number of stops. Equal misses. The newly revealed card becomes the reference even after a miss. Never reset, eliminate or extend the route. Record correct stops out of the selected number as a personal challenge; only riders had this opportunity, so it cannot change the competitive result.
4. **Results.** Most prediction + pyramid points wins; show every shared winner, including a zero-point tie. There is no tie-breaking draw or “loser” penalty. Give each seat its two point subtotals, total and remaining card count; show bus hits/stops only for riders, otherwise “did not ride.” Play again opens setup with the same roster/settings and a new seed on confirmed start; Another game goes to Explore; Home ends the flow.

## Complete two-seat example
Ada then Bea; two rows, one stop, familiar/new suit (seed `1` in the lab).

| Question | Ada | Bea |
|---|---|---|
| Color | Red → 9♦, +1 | Black → K♠, +1 |
| Relative rank | Lower → 2♠, +1 | Lower → 7♦, +1 |
| Interval | Inside 2–9 → 4♠, +1 | Outside 7–K → 5♣, +1 |
| Suit | Seen → 9♠, +1 | New → 10♥, +1 |

Both have 4 points. Base tile **7♥** removes Bea’s 7♦ (+1); **8♣** finds no match. Apex **9♥** removes Ada’s 9♦ and 9♠ (+2 each). Ada has two cards left and Bea has three, so Bea rides. Her reference is 8♥; “higher” reveals 9♠. Results: Ada 4+4 = **8**, Bea 4+1 = **5**, with a separate **1/1** bus record. The bus uses a fresh deck, so seeing a previously dealt card there is legal.

## One-device presentation and accessibility
Use a named pass screen, explicit “I’m ready,” one labeled button per prediction, static feedback and a separate Continue. Show a player only their own previously dealt reference cards; never display the next card or another hand. The pyramid reveals only the current tile and per-seat awards, not remaining cards. The bus reference is shown only after its handoff. No timed input; give everyone time to read, discuss or ask someone to tap on their behalf. Do not speak private cards automatically while handing over the phone.

Pair symbols with spoken/text names (“Queen of diamonds, red”), write out both bounds for Inside/Outside, and announce correctness, awards and next actor as text. Use semantic buttons, predictable focus order, large touch targets, dynamic text reflow, strong contrast and optional static transitions. Do not require color recognition, dragging, rapid tapping, audio or vibration. Theme, reduced motion and muted effects do not change game logic. Localize UI strings and labels (including face ranks), not suit/choice storage keys.

See [state and shell integration](state-machine.md) for interruption, resume, results delivery and restart; see [test scenarios](test-scenarios.md) for boundary fixtures and device checks.

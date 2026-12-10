# Bussen — an open card table (v2)

The phone lies in the middle of the table like a real deck. Everyone sees every hand. Guess four cards, watch the pyramid turn and take your matching cards away, and whoever is left holding the most cards rides the bus until they get it right. What a matching player asks of someone else is up to the group, out loud: the app never says drink, sip or points, and nobody wins or loses.

v2 replaced the v1 points game (#54) in #101. v1 checkpoints cannot be resumed; the host offers to discard them.

## Catalogue and setup
- ID `bussen`; Cards; tags: cards, open table, pyramid, bus, shared screen. One shared phone, offline, family-friendly. No accounts, timer, money or alcohol in the app.
- **Players: no rule limit.** The engine needs at least 2 players and adds decks automatically (below). The game plug offers 2–30 because the layout is designed and recorded up to about 30 (smaller hands, scrolling table). Recommended 3–8. Allow about 10–25 minutes (estimate, not measured). Individual seats only, no teams.
- Distinct display names (trimmed, case-insensitive), at most 64 characters each. Avatars use the Party colour plus the initial, always next to the name.

| Setup control | Default | Other values and effect |
|---|---|---|
| Pyramid rows | 4 (10 cards) | 3 (6 cards) or 5 (15 cards). |
| Pyramid order | Easy: top first | Hard: bottom row first. |
| Bus length | 4 cards | 3 or 5. |
| Bus | Classic: higher or lower | Hard: the four deal questions in turn. |

Setup resets to these defaults without touching the roster. No rule, seat or hand editing during a game.

## Where the rules come from
Two published accounts describe related, not identical, games:

- [Online Bussen’s Dutch rules and variants](https://onlinebussen.nl/spelregels) describe the four-question deal, familiar/new suit, equal ranks missing, a five-row pyramid, and higher/lower bus. Its digital game offers extra equal-rank and missing-suit guesses and uses separate phones.
- [Laura Reilly, *Thrillist*, updated September 3, 2024](https://www.thrillist.com/culture/ride-the-bus-drinking-game) describes an English-language Ride the Bus variant: equal boundary cards are redrawn, the fourth question names an exact suit, pyramid matches may be held back, and the final bus reveals penalty cards rather than taking higher/lower guesses.

These are evidence of play conventions, not proof of an inventor, date of origin or a governing ruleset. We describe the game as Dutch-inspired. v2 follows the table game more closely than v1: open hands, a bus that starts over until the rider gets through, and the group deciding out loud what a match means. Bazilo’s own choices: the app never names a drink or a penalty, matches are settled automatically for every hand, and there is no winner. No source text, graphics, interface, code or content pack is used; card faces are drawn in code.

## Cards and decks
- Standard 52-card decks, no jokers. Rank order 2 through 10, jack, queen, king, ace (ace high). Hearts and diamonds are red, clubs and spades black.
- **Decks = ceil((4 × players + pyramid cards) / 52).** Examples with the default 4 rows (10 pyramid cards): 2–10 players 1 deck, 11–23 players 2 decks, 24–36 players 3 decks. All decks are shuffled together; duplicate cards (two queens of hearts) are normal.
- The bus uses its own freshly shuffled single deck, reshuffled for every attempt.

## How to play
1. **Deal (4 rounds around the table).** In seat order every player answers one question per round; the answer turns the next card from the deck face-up into their hand. Right shows a green glow, wrong a red shake. Nothing else happens either way; everyone keeps all four cards face-up.
   1. **Red or black?**
   2. **Higher or lower** than your first card?
   3. **Inside or outside** your first two cards?
   4. **Rainbow or not rainbow?** Rainbow = the new card’s suit is not in your hand yet.
   - **Equal rank is wrong** on questions 2 and 3 (v1 rule, kept): a card equal to card 1 is neither higher nor lower; a card equal to either bound is neither inside nor outside. With two equal first cards, inside cannot win and outside wins on any other rank.
2. **Pyramid.** The next cards from the deck lie face-down in a pyramid: the bottom row has as many cards as the pyramid has rows, each row above one fewer, one card on top.
   - **Row value = the row number counted from the bottom; the bottom row is 1.** In a 4-row pyramid the bottom row (4 cards) is worth 1 and the single top card 4. Each row shows its value as dots.
   - **Order:** Easy turns the top card first, then each row below it, left to right. Hard turns the bottom row first, left to right, then upwards.
   - Tap flips the next card. Every card of the same rank (any suit, any deck) in **any** hand jumps to it and leaves that hand. A banner shows each matching player with dots: **row value × matched cards** = how many “asks” they hand out. What an ask is, is up to the group. No match: the card simply stays open.
3. **Bus.** When the pyramid is done, the player(s) with the most cards left ride, one after another, ties in seat order. If every hand is empty, nobody rides.
   - **Classic:** a face-up start card and a row of bus-length face-down cards. For each card guess higher or lower than the card before it (equal is wrong). Wrong: the card shakes, the bus is reshuffled and the rider starts over; the try counter goes up. All cards right: the ride is done (short celebration).
   - **Hard:** a row of bus-length face-down cards and no start card. The cards ask the four deal questions in turn: card 1 red/black, card 2 higher/lower than card 1, card 3 inside/outside cards 1–2, card 4 rainbow (suit not among cards 1–3), card 5 starts again with red/black. Any wrong answer starts the bus over.
   - There is no easier mode and no limit on tries.
4. **End.** Who rode the bus and how many tries each needed, or “nobody rode the bus”. No scores and no winner. Play again opens setup with the same players and a new deal; Another game and Home leave.

## Complete example
Seed `1`, Ada and Bea, 3 rows, Easy order, Classic bus of 3, pinned by `BussenRulesTest.documentedExample`:

| Round | Ada | Bea |
|---|---|---|
| Red/black | Red → 9♦ ✓ | Black → K♠ ✓ |
| Higher/lower | Higher → 2♠ ✗ | Lower → 7♦ ✓ |
| Inside/outside | Inside 2–9 → 4♠ ✓ | Outside 7–K → 5♣ ✓ |
| Rainbow | Rainbow → 9♠ ✗ (spades already in hand) | Not rainbow → 10♥ ✗ |

The pyramid turns top first. **7♥** (top, value 3) takes Bea’s 7♦: Bea hands out 3. **8♣** (value 2) stays open. **9♥** (value 2) takes both of Ada’s nines: 2 cards × 2 = 4. In the bottom row (value 1) **5♠** takes Bea’s 5♣ (1); **6♥** and **Q♥** stay open. Ada (2♠ 4♠) and Bea (K♠ 10♥) both hold 2 cards, so both ride, Ada first. Ada: start 8♥, higher 9♠, lower 6♣, higher K♥: through on try 1. Bea: start K♣, lower 7♠, higher A♦, lower 4♠: through on try 1. The end screen lists both riders with 1 try each.

## Shared-screen presentation and accessibility
- Minimal text: cards, icons, colours and names. Questions are picture buttons with a short text label (red/black suit pairs, ↑/↓ arrows, in/out brackets, a drawn rainbow).
- Every card has a spoken description (“Queen of hearts”); face-down cards say so. The suit is a drawn shape and colour is never the only signal (suit shape, rank and label always present). Buttons are at least 48 dp. Both themes; card faces stay white in dark mode like real cards.
- Motion: cards slide from the deck and flip (3D), right answers glow green, wrong answers shake, matched cards fly to the pyramid card, and a short confetti burst ends a ride. With reduced motion every change is instant and the result is still shown (✓/✗ badge, banner, try counter).
- No timer, no hidden information besides the deck, the face-down pyramid and the face-down bus, so there are no pass-the-phone or “I’m ready” gates and nothing to cover when the app is backgrounded.

See [state machine](state-machine.md) and [test scenarios](test-scenarios.md).

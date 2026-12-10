# Bussen — an open card table (v2)

The phone lies in the middle of the table like a real deck. Everyone sees every hand. Guess four cards, watch the pyramid turn and play your matching cards or keep them, and whoever is left holding the most cards rides the bus until they get it right. When you play a card you pick someone, and what you ask of them is up to the group, out loud: the app shows neutral dots only, never points, and nobody wins or loses.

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

These are evidence of play conventions, not proof of an inventor, date of origin or a governing ruleset. We describe the game as Dutch-inspired. v2 follows the table game more closely than v1: open hands, a bus that starts over until the rider gets through, and the group deciding out loud what a match means. Bazilo’s own choices: the app never names a penalty (asks are neutral dots), every holder of a matching rank chooses to play or keep, and there is no winner. The fourth question is called “rainbow” at the table but is a suit guess, as in the English-language variant. No source text, graphics, interface, code or content pack is used; card faces are drawn in code.

## Cards and decks
- Standard 52-card decks, no jokers. Rank order 2 through 10, jack, queen, king, ace (ace high). Hearts and diamonds are red, clubs and spades black.
- **Decks = ceil((4 × players + pyramid cards) / 52).** Examples with the default 4 rows (10 pyramid cards): 2–10 players 1 deck, 11–23 players 2 decks, 24–36 players 3 decks. All decks are shuffled together; duplicate cards (two queens of hearts) are normal.
- The bus uses its own freshly shuffled single deck, reshuffled for every attempt.

## How to play
1. **Deal (4 rounds around the table).** In seat order every player answers one question per round; the answer turns the next card from the deck face-up into their hand. Right shows a green glow, wrong a red shake. Nothing else happens either way; everyone keeps all four cards face-up.
   1. **Red or black?**
   2. **Higher or lower** than your first card?
   3. **Inside or outside** your first two cards?
   4. **Rainbow: which suit?** Four big suit buttons (hearts, diamonds, clubs, spades). Right when the new card has the suit you named; the cards already in your hand do not matter.
   - **Equal rank is wrong** on questions 2 and 3 (v1 rule, kept): a card equal to card 1 is neither higher nor lower; a card equal to either bound is neither inside nor outside. With two equal first cards, inside cannot win and outside wins on any other rank.
2. **Pyramid.** The next cards from the deck lie face-down in a pyramid: the bottom row has as many cards as the pyramid has rows, each row above one fewer, one card on top.
   - **Row value = the row number counted from the bottom; the bottom row is 1.** In a 4-row pyramid the bottom row (4 cards) is worth 1 and the single top card 4. Each row shows its value as dots.
   - **Order:** Easy turns the top card first, then each row below it, left to right. Hard turns the bottom row first, left to right, then upwards.
   - Tap flips the next card. No match: the card simply stays open. Otherwise every player holding that rank (any suit, any deck) chooses in seat order, one at a time:
     - **Keep:** the cards stay in the hand. They can match a later pyramid card, and they count toward the bus.
     - **Play:** every card of that rank in the hand jumps onto the pyramid card. The player then picks a **target**: any player, themselves included, from a row of player chips. A banner shows who picked whom with dots: **row value × played cards** = how many “asks” the target gets. What an ask is, is up to the group.
   - The next card cannot turn until every holder has chosen (and every player who played has picked).
3. **Bus.** When the pyramid is done, the player(s) with the most cards left ride, one after another, ties in seat order. If every hand is empty, nobody rides.
   - **Classic:** a face-up start card and a row of bus-length face-down cards. For each card guess higher or lower than the card before it (equal is wrong). Wrong: the card shakes, the bus is reshuffled and the rider starts over; the try counter goes up. All cards right: the ride is done (short celebration).
   - **Hard:** a row of bus-length face-down cards and no start card. The cards ask the four deal questions in turn: card 1 red/black, card 2 higher/lower than card 1, card 3 inside/outside cards 1–2, card 4 names the suit, card 5 starts again with red/black. Any wrong answer starts the bus over.
   - There is no easier mode and no limit on tries.
4. **End.** Who rode the bus and how many tries each needed, or “nobody rode the bus”. No scores and no winner. Play again opens setup with the same players and a new deal; Another game and Home leave.

## Complete example
Seed `1`, Ada and Bea, 3 rows, Easy order, Classic bus of 3, pinned by `BussenRulesTest.documentedExample`:

| Round | Ada | Bea |
|---|---|---|
| Red/black | Red → 9♦ ✓ | Black → K♠ ✓ |
| Higher/lower | Higher → 2♠ ✗ | Lower → 7♦ ✓ |
| Inside/outside | Inside 2–9 → 4♠ ✓ | Outside 7–K → 5♣ ✓ |
| Rainbow (suit) | Clubs → 9♠ ✗ | Spades → 10♥ ✗ |

The pyramid turns top first. **7♥** (top, value 3) matches Bea’s 7♦: Bea keeps it. **8♣** (value 2) stays open. **9♥** (value 2) matches both of Ada’s nines: Ada plays them and picks Bea, so Bea gets 2 cards × 2 = 4 asks. In the bottom row (value 1) **5♠** matches Bea’s 5♣: Bea keeps it; **6♥** and **Q♥** stay open. Ada holds 2 cards (2♠ 4♠), Bea 4 (K♠ 7♦ 5♣ 10♥), so Bea rides alone: start 8♥, higher 9♠, lower 6♣, higher K♥: through on try 1. The end screen lists Bea with 1 try.

## Shared-screen presentation and accessibility
- Minimal text: cards, icons, colours and names. Questions are picture buttons with a short text label (red/black suit pairs, ↑/↓ arrows, in/out brackets); the suit guess is four big drawn suits without text (each still has a spoken label). Play/Keep are picture buttons; targets are player chips (avatar and name).
- Every card has a spoken description (“Queen of hearts”); face-down cards say so. The suit is a drawn shape and colour is never the only signal (suit shape, rank and label always present). Buttons are at least 48 dp. Both themes; card faces stay white in dark mode like real cards.
- Motion: cards slide from the deck and flip (3D), right answers glow green, wrong answers shake, played cards fly to the pyramid card, and a short confetti burst ends a ride. With reduced motion every change is instant and the result is still shown (✓/✗ badge, banner, try counter).
- No timer, no hidden information besides the deck, the face-down pyramid and the face-down bus, so there are no pass-the-phone or “I’m ready” gates and nothing to cover when the app is backgrounded.

See [state machine](state-machine.md) and [test scenarios](test-scenarios.md).

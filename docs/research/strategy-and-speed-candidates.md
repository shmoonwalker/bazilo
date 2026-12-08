# Strategy & Logic and Speed & Reaction candidates

Issue #62. Strategy & Logic had no candidates and Speed & Reaction had only Time Bomb. This page proposes three of each and ranks them for prototyping. **Owner decision:** accepted the recommendation. Prototype issues: Code Crackers #67, Only If I Say #68 (first), Last Pebble #69, Twin Spot #70 (second). Fence Off and Buzz Count are held back. Scores use the [selection criteria](game-catalogue.md#selection-criteria) (1 shared-device fit, 2 category balance, 3 group size and length, 4 replayability, 5 accessibility, 6 effort and risk, 7 playtest). Criterion 7 is always "not yet tested" until a prototype exists.

**Sources:** each game is a traditional or public-domain game, linked to its Wikipedia article. Those pages could not be opened from the research session (network blocked). The tradition notes below are general knowledge and must be checked before a design doc cites them. Bazilo borrows only the broad mechanic, never names, rules text or content from commercial versions (for example Mastermind for code-breaking).

Working names are placeholders and still need clearance.

---

## Strategy & Logic

### 1. Code Crackers
- **Categories:** Strategy & Logic (primary); Bluff & Deduction (secondary).
- **Concept:** A *setter* secretly enters a 4-digit code with no repeated digits, or 3 digits on Easy. The other players are *crackers*, split into one or two teams. Each team talks and agrees on a guess, and the phone scores it as **exact** (right digit, right place) and **close** (right digit, wrong place). The first team to crack the code wins the round, or the setter scores if nobody cracks it within the guess limit. The setter role rotates. The fun is in the table talk: "It can't be a 7, look at guess two!"
- **On one phone:** a "pass to the setter" gate, then a private code entry and cover. After that the phone stays face-up in the middle. Teams take turns entering guesses on a large keypad, and a shared clue log shows every guess with its score. The code is never shown again until the reveal. Optionally the app can pick the code itself, so everyone cracks together (2 players or co-op).
- **Players:** 2–12 (best 3–8; two teams of 2–5 plus the setter). **Length:** 5–15 min. **Difficulty:** Medium, with Easy (3 digits) and Hard (4 digits, fewer guesses).
- **Inspiration:** [Bulls and Cows](https://en.wikipedia.org/wiki/Bulls_and_cows) is a traditional pencil-and-paper code-breaking game that is older than the commercial Mastermind. *Tradition:* a secret code and bulls/cows feedback. *Bazilo rules:* team guessing, rotating setter, a guess limit, points per round and an optional app-set code.
- **Game plug:** `start` deals the setter order. The code and the guesses go in the checkpoint. `secret` is true only while the setter enters the code. `pause` is simple because there is no timer. `status` is Completed after N rounds with a Ranking.

| # | Score | Note |
|---|---|---|
| 1 | Good | One private moment, then a shared board |
| 2 | Good | Fills an empty category |
| 3 | Good | 2–12 with teams; 5–15 min |
| 4 | Good | Codes are random, so no content is needed |
| 5 | Good | No timer, no colour (digits plus words), large keypad, readable log |
| 6 | Good | Pure logic, no content to write; uses existing team setup |
| 7 | OK | Not yet tested; scoring words need clear wording |

### 2. Last Pebble
- **Categories:** Strategy & Logic (primary).
- **Concept:** A pile of pebbles (15–31, random) sits on the screen. Each turn the current player or team takes 1, 2 or 3 pebbles, and whoever takes the **last** pebble loses the round (misère). There is a winning pattern, and part of the social fun is the group slowly working it out, debating and accusing ("you *knew* that!"). Variant boards change the rules each round so the trick stays fresh: take 1–4, two piles, or "you may not repeat the last take".
- **On one phone:** public pass-and-play. The phone names the next player or team, who taps 1/2/3 on large buttons and passes the phone on. There is no private information. An optional "advisor" round lets the rest of the table shout tips.
- **Players:** 2–12 (best 2–6, or two teams for bigger groups). **Length:** 5–10 min (best of 5). **Difficulty:** Easy to learn, harder to master.
- **Inspiration:** [Nim](https://en.wikipedia.org/wiki/Nim) and [subtraction games](https://en.wikipedia.org/wiki/Subtraction_game) are take-away games played with stones or matches in many countries; the name "Nim" dates from about 1901. *Tradition:* take objects from a pile; the last take decides. *Bazilo rules:* the misère default, rotating variant boards, team turns, a best-of-N score and the "advisor" round.
- **Game plug:** a tiny state (pile sizes, turn, variant). `secret` is always false. `pause` is a no-op. `status` is Completed after the best-of rounds with Winners.

| # | Score | Note |
|---|---|---|
| 1 | Good | Simple handoff, nothing to hide |
| 2 | Good | Fills an empty category |
| 3 | OK | Works up to 12 only as two teams; feels thin as free-for-all with many players |
| 4 | Risk | Once solved, the base board goes stale; variants reduce this |
| 5 | Good | Turn-based, large numbered buttons, no timer |
| 6 | Good | Smallest engine of all the candidates |
| 7 | OK | Not yet tested; risk that groups find it too "mathsy" |

### 3. Fence Off
- **Categories:** Strategy & Logic (primary).
- **Concept:** A dot grid fills the screen. On your turn you draw one line between two neighbouring dots. If your line closes a box, you claim it and must draw again. The most boxes wins. Chain sacrifices bring out groans and laughs at the end of the game.
- **On one phone:** shared screen on the table or passed along, with turn-based taps on segments. Players or teams are shown with a colour **and** an initial or pattern inside each box.
- **Players:** 2–4 individuals or 2–4 teams (up to 12). **Length:** 5–15 min (grid 3×3 to 5×5). **Difficulty:** Easy to learn, Medium to master.
- **Inspiration:** [Dots and Boxes](https://en.wikipedia.org/wiki/Dots_and_boxes) is a pencil-and-paper game first described by Édouard Lucas in the 1880s. *Tradition:* grid, lines, claimed boxes, an extra turn after a claim. *Bazilo rules:* team turns, grid sizes and an optional handicap.
- **Game plug:** state is the drawn lines and owners. `secret` is false. `pause` is a no-op. `status` is Completed when the grid is full, with a Ranking.

| # | Score | Note |
|---|---|---|
| 1 | OK | Works, but small tap targets on a phone; needs zoom or a small grid |
| 2 | Good | Fills an empty category |
| 3 | OK | Really 2–4 sides; large groups mostly watch |
| 4 | Good | Grid sizes and opponents vary |
| 5 | Risk | Precise taps on thin lines; needs a select-then-confirm option and non-colour owner marks |
| 6 | OK | Needs grid hit-testing UI work, but the logic is small |
| 7 | OK | Not yet tested; less talking than the others |

---

## Speed & Reaction

Every speed game here has a **Relaxed** mode: a longer or no time limit, large targets, and no input that depends only on reflexes, sound or colour.

### 4. Only If I Say
- **Categories:** Speed & Reaction (primary); Social & Creative (secondary).
- **Concept:** The phone is the caller. It shows, and can optionally speak, a stream of simple actions such as "Touch your nose", "Stand up" or "Wave". Players do the action **only if** the card starts with the magic phrase, which is picked at random each round (for example "Bazilo says" or "The captain asks"). Anyone who moves on a trick card, or is too slow on a real one, gets a mark. The group calls it, so there is plenty of laughter and dispute.
- **On one phone:** the phone stands in the middle with the screen facing everyone, or a host holds it up. After each card, a short "Who slipped?" screen lets anyone tap the names of the players who were caught. There are no secrets and no handoffs during a round.
- **Players:** 3–12 (best 4–10). **Length:** 5–10 min. **Difficulty:** Easy.
- **Inspiration:** [Simon Says](https://en.wikipedia.org/wiki/Simon_says) is a traditional children's game with local versions in many languages, such as French "Jacques a dit". *Tradition:* a leader's commands count only with the magic phrase. *Bazilo rules:* the app is the leader, a magic phrase per round, marks instead of elimination, and an original action deck.
- **Game plug:** the seed picks the deck order and the phrase. The card index and marks go in the checkpoint. `secret` is false. `pause` freezes the card timer. `status` is Completed after N cards, with fewest marks winning.
- **Accessible alternative:** pace from Standard to Relaxed to tap-to-advance. Every action has a seated or low-effort version ("raise a hand or say 'here'"). Text is always shown and the voice is optional. No colour cues.

| # | Score | Note |
|---|---|---|
| 1 | Good | The phone is the caller and judging is shared; no private phase |
| 2 | Good | A second Speed & Reaction game, different from Time Bomb |
| 3 | Good | Up to 12, all playing at once; 5–10 min |
| 4 | OK | Needs a large original action deck plus phrase variety |
| 5 | OK | Seated actions and a tap-to-advance pace; physical actions need care |
| 6 | Good | Simple engine; content is short and easy to write |
| 7 | OK | Not yet tested; honour-system judging may cause arguments (by design) |

### 5. Twin Spot
- **Categories:** Speed & Reaction (primary); Cards (secondary).
- **Concept:** The phone lies flat on the table and flips a stream of picture cards, each a simple shape **with its name**. When a card matches the one before it, the first to slap their own corner zone wins a point. Slap on a non-match and you lose one. Harder rounds add a "matches two back" rule or decoy near-matches.
- **On one phone:** a shared screen split into 2–4 large corner zones, one per player or team, each labelled with a name. With more than four players, teams share a zone. In **Call-out mode**, players shout "Twin!" and a referee taps the winner's name. This avoids crowded fingers and lets anyone play without fast taps.
- **Players:** 2–12 (2–4 zones; teams above 4). **Length:** 3–8 min. **Difficulty:** Easy.
- **Inspiration:** [Snap](https://en.wikipedia.org/wiki/Snap_(card_game)) is a traditional British children's card game: matching cards are slapped and the first to call wins the pile. *Tradition:* face-up flips and a race to spot a match. *Bazilo rules:* tap zones, penalties for false slaps, "two back" rounds, and Call-out mode.
- **Game plug:** the seed fixes the card stream. Scores and the card index go in the checkpoint. `secret` is false. `pause` freezes the flip timer. `status` is Completed after N matches with a Ranking.
- **Accessible alternative:** Relaxed flip speed, a "hold card until someone calls" option, Call-out mode, and shape plus word on every card (never colour-only). There is no sound cue.

| # | Score | Note |
|---|---|---|
| 1 | OK | Simultaneous taps on one screen; needs a tested tie rule (first registered touch wins) |
| 2 | Good | Pure reaction game; complements Time Bomb |
| 3 | OK | Best at 2–4; teams for bigger groups |
| 4 | Good | Random stream; difficulty rules vary |
| 5 | OK | Fair only with Relaxed and Call-out modes; flashing must respect reduced motion |
| 6 | Risk | Multi-touch timing needs testing on real devices |
| 7 | OK | Not yet tested |

### 6. Buzz Count
- **Categories:** Speed & Reaction (primary); Trivia & Words (secondary).
- **Concept:** The group counts up around the circle, one number per turn. Some numbers must be replaced by a word: by default, say "Buzz" for multiples of 3 or numbers containing a 3. Other rule cards add "Fizz" for 5, reverse the direction on 7, and so on. A slip or a pause past the timer earns a mark, and the count restarts from 1. The phone also adds a new rule every few rounds, so the counting gets sillier as the game goes on.
- **On one phone:** the phone shows only the **active rules** and whose turn it is; it never shows the number. Players speak their answer and tap **Done** (or the group taps **Slip!**), then pass the phone. The group keeps the count and judges, as with Time Bomb answers.
- **Players:** 3–12 (best 4–8). **Length:** 5–10 min. **Difficulty:** Easy to Tricky, depending on the rules in play.
- **Inspiration:** [Fizz buzz](https://en.wikipedia.org/wiki/Fizz_buzz) is a traditional group counting game used to teach division. *Tradition:* count in turn and replace multiples with a word. *Bazilo rules:* the rule deck, rule escalation, marks instead of elimination, and the phone as rule-keeper and timer.
- **Game plug:** the seed picks the rule order. Rules, turn and marks go in the checkpoint. `secret` is false. `pause` freezes the turn timer. `status` is Completed after N rounds with fewest marks winning.
- **Accessible alternative:** turn timer Off, Relaxed or Standard. Answers can be spoken, signed or pointed to. No sound or colour cues.

| # | Score | Note |
|---|---|---|
| 1 | OK | Works, but the phone's role is small (rules plus timer) |
| 2 | OK | Same pass-the-phone rhythm as Time Bomb |
| 3 | Good | 3–12; 5–10 min |
| 4 | OK | Rule deck adds variety; the base game is familiar |
| 5 | Good | No-timer mode; any answer method |
| 6 | Good | Small engine; short original rule cards |
| 7 | OK | Not yet tested; maths anxiety for some players |

---

## Recommendation

**Strategy & Logic: prototype Code Crackers first, then Last Pebble.**
1. **Code Crackers.** It is the most social logic game here, because teams argue over a shared clue log. It needs no content, has no timer, and covers 2–12 players. It also gives the category a medium-length game.
2. **Last Pebble.** It is the cheapest engine in the catalogue, with a fast 2-player game and a team mode. The variant boards must stop it going stale, and a playtest should confirm that groups enjoy cracking the trick rather than feeling quizzed.
3. *Fence Off is held back.* It suits 2–4 sides only, and drawing on thin lines is a real accessibility and tap-target risk on a phone.

**Speed & Reaction: prototype Only If I Say first, then Twin Spot.**
1. **Only If I Say.** The whole group plays at once (3–12), it needs no fast taps, and it differs clearly from Time Bomb's pass-the-phone rhythm. It also feeds Social & Creative.
2. **Twin Spot.** It is the only true phone-native reflex game here. It is prototyped second because multi-touch fairness needs device tests, and Call-out mode must make it playable for everyone.
3. *Buzz Count is held back.* It repeats Time Bomb's pass-and-speak loop and gives the phone little to do.

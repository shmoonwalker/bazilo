# Outsider

Everyone but one person knows the word. Give a clue that convinces the group you know it without handing the outsider the answer. Then use a private vote to find the bluffer.

## Catalogue and setup

- ID `outsider`; categories Bluff & Deduction, Trivia & Words; tags: bluff, clues, hidden role, voting. Social, individual scores, no permanent teams. One phone, private handoffs and public conversation. No moderator, props, timers or connectivity required.
- 3–10 players (recommended 4–7). Estimate 3–6 minutes per round for the recommended group, about 9–18 minutes on defaults; not a time limit. Three works but one unconvincing clue carries more weight; ten needs patient handoffs. Not suitable for two.
- Simple rules. English, family content; Easy words are concrete and familiar, Tricky includes less obvious vocabulary. No mature packs or forfeits. Proposed artwork: several abstract companions holding matching folded notes and one holding a question mark; avoid depicting the outsider as a particular identity.
- Required: distinct stable player IDs and distinct display names (case-insensitive). Keep roster order as seating order. Current Party group can prefill setup; edit incompatible groups explicitly. Team assignments from Party do not participate. Module rejects nonempty teams.
- Default: 3 rounds, 1 clue lap, Everyday, Easy. Select 1–5 rounds; 1 or 2 clue laps; Everyday, Outdoors or Making; Easy or Tricky. Reset uses defaults and retains the roster. Settings and roster freeze on start. New sessions use a fresh host-supplied seed.

## How to play

1. **Look alone.** In roster order, each player takes the covered phone, checks the name, then reveals. Word-holders see the same secret word. The outsider sees only their role. Everyone knows the selected theme. Hide the card before handing over the phone. There is exactly one outsider, independently drawn each round; no promise that everyone will be outsider, and repeats are legal.
2. **Leave a clue.** Starting at the indicated seat, go once around in roster order per configured lap. The outsider also contributes. Offer a short association; avoid saying, spelling, translating or simply inflecting the word. On a second lap, offer another clue. A player can say “pass” instead; acknowledge their turn normally. The group judges clues socially; the phone neither records nor grades them.
3. **Discuss.** Talk about which clues fit. No countdown and no player elimination. Discuss clues, not personal traits; anyone may ask to move to voting. The group starts the ballot when ready.
4. **Vote alone.** In roster order each person, including the outsider, confirms exactly one other player. No abstention, self-vote, visible running totals, undo after confirmation, or second ballot. A unique highest count is sufficient; it need not be an absolute majority.
5. **Score.** If the outsider alone has the highest count, every word-holder earns 1 point, even if they voted incorrectly. Otherwise only the outsider earns 2. A tie for first is a split decision: the outsider escapes, even when tied for first. No word guess or tie-break, and nobody sits out. Reveal the word, outsider, totals per suspect and points, never an individual voter's choice.
6. **Finish.** Draw a new word without replacement from the selected pool. Keep points and repeat through the configured round count. Highest cumulative score wins; all joint leaders share the win. Finish immediately after the final ballot, with no extra reveal needed to commit the result.

## Complete example: a one-round game

Ari, Bo, Cy and Dee choose Everyday/Easy, one lap, one round. The phone privately shows **Umbrella** to Ari, Bo and Dee; Cy sees **Outsider**. Bo starts: “folds.” Cy tries “travel,” Dee says “handle,” and Ari adds “drizzle.” Everyone has spoken. They discuss whether Cy's clue could fit almost anything.

For illustration only, Ari votes Cy, Bo votes Cy, Cy votes Dee, and Dee votes Bo. On the shared results screen the only ballot information is Ari 0, Bo 1, Cy 2, Dee 1. Cy has a unique plurality, though not a majority. The word and Cy's role are revealed. Final scores: Ari 1, Bo 1, Cy 0, Dee 1. Ari, Bo and Dee share first place.

Had Dee voted for Dee, the phone would have rejected it without consuming the ballot. Had Bo voted for Dee instead of Cy, Dee alone would have led 2–1–1: Cy would win 2 points. If Ari and Bo both vote Cy while Cy and Dee both vote Ari, it is 2–2: Cy still wins 2.

## Research and originality

These are comparisons of mechanics, not claims that Outsider has a single traditional origin:

- In the established moderator-led party-game tradition, [Andrew Plotkin’s Werewolf rules](https://www.eblong.com/zarf/werewolf.html) alternate hidden night actions with daytime discussion and elimination. Outsider shares the asymmetric knowledge and discussion, but has no night, moderator, death, faction parity or elimination.
- [Big Potato’s The Chameleon](https://bigpotato.co.uk/products/the-chameleon) is a modern published game using a secret topic, one-word associations and suspicion; its components include topic cards, code cards and dice. Its publisher also describes a caught player's guess variant. Outsider uses no grid, code, dice, commercial decks or guessing rescue.
- [Cryptozoic’s Spyfall](https://cryptozoic.com/products/spyfall-game) uses secret locations, questions and answers, timed rounds and an opportunity for the spy to guess. Our untimed clue laps and single private plurality vote are different.

Bazilo's chosen implementation is the combination specified above, including the tie escape, individual point schedule, one-device confirmation flow, and finite themed pools. These are design choices, not claims of invention of the general mechanics. `Content.kt` is a separately authored English pack: six theme/difficulty pools of five selections, all tagged Family. No borrowed card lists, examples, rule text, art or publisher branding. Catalogue title/art and release licensing still need ordinary product review.

## Accessibility and playtesting

Use explicit “Pass to Bo,” “Show my card,” “Hide and pass,” “Confirm vote,” and “Clue done / pass” actions. Use names and text, not color, sound, vibration, a countdown, or press-and-hold. Support large text, switch/keyboard focus, reduced motion and high contrast. Let players sign or write a clue for the table; do not retain it. Keep private text outside the public accessibility tree, notifications, and app switcher. Never automatically speak secrets; a player can use headphones or a private screen reader on deliberate reveal. If someone cannot privately receive a card, offer another game rather than compromising their role.

Playtest both count limits, first-seat bluffing, handoff privacy and whether the two-point escape feels fair. Check whether families understand “highest count” versus “majority” using the example. Estimates and accessibility behavior are design targets, not verified device results. See [state and shell integration](state-machine.md) and [test scenarios](test-scenarios.md).

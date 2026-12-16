# Outsider

Everyone but one person knows the word. Give a clue that convinces the group you know it without handing the outsider the answer. Then use a private vote to find the bluffer, and watch them get unmasked. Caught? The outsider still has one last guess at the word to steal the round.

v2 (issue #119) rebuilds the game as a tense party-table game on the shared kit: secret peek cards, a ring of seats for the clues, a big discussion timer, stamped ballots and a dramatic unmasking. The [play brief](https://github.com/shmoonwalker/bazilo/blob/docs/outsider-play-brief/docs/games/outsider/play-brief.md) informed it; [why it changed](#v2-design-decisions) is at the end.

## Catalogue and setup

- ID `outsider`; categories Bluff & Deduction, Trivia & Words; tags: bluff, clues, hidden role, voting. Social, individual scores, no permanent teams. One phone, private handoffs and public conversation. No moderator, props or connectivity required; the phone keeps the optional discussion timer.
- 3–10 players (recommended 4–7). Estimate 4–7 minutes per round for the recommended group, about 12–20 minutes on defaults; not a time limit. Three works but one unconvincing clue carries more weight; ten needs patient handoffs. Not suitable for two.
- Simple rules. English, family content (PEGI 3); Easy words are concrete and familiar, Tricky includes less obvious vocabulary. No mature packs or forfeits. Artwork is drawn in code: a playful party mask with a "?" for the outsider, a paper word card with a theme picture (house, tree, paintbrush) for everyone else; never a particular identity.
- Required: distinct stable player IDs and distinct display names (case-insensitive). Keep roster order as seating order; seat colours follow it. Current Party group can prefill setup; edit incompatible groups explicitly. Team assignments from Party do not participate. Module rejects nonempty teams.
- Default: 3 rounds, 1 clue lap, 2-minute timer, Last chance on, Everyday, Easy. Select 1–5 rounds; 1 or 2 clue laps; timer Off, 1, 2 or 3 minutes; Last chance on or off; Everyday, Outdoors or Making; Easy or Tricky. Reset uses defaults and retains the roster. Settings and roster freeze on start. New sessions use a fresh host-supplied seed.

## How to play

Each step names its screen; every screen leads with pictures and keeps to about eight words.

1. **Peek alone.** A gate shows the next player's face, big: "Give to Cy". Cy taps "I'm Cy", then **presses and holds** the face-down card: it flips to the secret word (a paper card with the theme picture) or to a plum **mask card** reading OUTSIDER, "Blend in". Letting go flips it shut. "Pass on" appears once the card has been seen. Word-holders see the same word; the outsider sees only the mask. Everyone sees the theme picture. Exactly one outsider, drawn independently each round; repeats are legal.
2. **Leave a clue (open table).** The phone goes flat in the middle. A ring of seats shows the table; the speaker's seat glows and an arrow from the theme picture in the middle points at them. Offer a short association; avoid saying, spelling, translating or simply inflecting the word. "Next" swings the arrow on to the next seat, once (or twice, with two laps) round the table from a seeded starting seat. A player can say "pass". The phone neither records nor grades clues.
3. **Discuss.** The middle of the ring becomes a big countdown (default 2 minutes; "+30s" buys more). At 0:00 it chimes once and "Vote now" breathes, but it never ends the talk: the group taps "Vote now" when ready, also before time is up. Timer off shows the mask instead. Discuss clues, not personal traits.
4. **Vote alone.** "Give to Bea" again, then a grid of faces: tap one, then "Stamp vote". The next voter's gate opens with a rubber-stamp ✓ slamming down, so the voter knows the ballot is in and nobody sees whom it named. Everyone votes, including the outsider; no abstention, self-vote, running totals, undo after stamping or second ballot. A unique highest count is enough; it need not be a majority.
5. **Unmask.** Drum roll ("Who is it?"), then the votes fly from the middle onto the seats one by one, the leaders filling last. The mask card flips in the middle with the outsider's name, their seat gets the mask, and the verdict lands: **Caught!** (a green glow on the outsider) or **Escaped!** (a red shake on whoever was wrongly picked). A tie for first also lets the outsider escape, even when they are one of the tied players.
6. **Last chance (if caught and on).** The outsider says **one** guess at the word out loud. Someone taps "Show word": the word card flips for everyone, and the table taps ✓ "Got it" or ✗ "Missed". Plurals and tiny slips are the table's call.
7. **Score.** Caught (and the guess missed, or Last chance off): every word-holder +1, even those who voted wrongly. Escaped, tie, or a right guess: only the outsider +2. Confetti for the winning side; the word card turns up and a score track shows every seat's points as pips with the new ones popping in pink. The reveal shows the word, outsider, totals per suspect and points, never an individual voter's choice.
8. **Finish.** "Next round" deals a new word without replacement and a new outsider; scores carry over. After the last round's reveal, "Podium" ends the game and the shell's results show the podium by points. Highest total wins; joint leaders share the win.

## Complete example: a one-round game

Ari, Bo, Cy and Dee choose Everyday/Easy, one lap, one round, Last chance on. The phone privately shows **Umbrella** to Ari, Bo and Dee; Cy sees the **Outsider** mask. Bo starts: “folds.” Cy tries “travel,” Dee says “handle,” and Ari adds “drizzle.” Everyone has spoken. They discuss whether Cy's clue could fit almost anything.

For illustration only, Ari votes Cy, Bo votes Cy, Cy votes Dee, and Dee votes Bo. On the shared reveal the only ballot information is Ari 0, Bo 1, Cy 2, Dee 1. Cy has a unique plurality, though not a majority: caught. On the last chance Cy guesses “suitcase”; the word card flips to Umbrella and the table taps Missed. Final scores: Ari 1, Bo 1, Cy 0, Dee 1. Ari, Bo and Dee share first place. Had Cy said “umbrella”, Cy would have stolen the round: Cy 2, everyone else 0.

Had Dee voted for Dee, the phone would not have offered it. Had Bo voted for Dee instead of Cy, Dee alone would have led 2–1–1: Cy escapes with 2 points. If Ari and Bo both vote Cy while Cy and Dee both vote Ari, it is 2–2: Cy still escapes with 2.

## Research and originality

These are comparisons of mechanics, not claims that Outsider has a single traditional origin. What we took from how people actually play them:

- **[The Chameleon](https://bigpotato.co.uk/products/the-chameleon)** (Big Potato): one-word clues round the table, then everyone points. Its best moment is that a caught Chameleon can still win by naming the secret word. That rule is why word-holders' clues are tense: too obvious and you hand the bluffer the answer, too vague and you look like the bluffer. Outsider v2 adopts that last chance (on by default), spoken and judged by the table, with no grid, code card or dice.
- **[Spyfall](https://cryptozoic.com/products/spyfall-game)** (Cryptozoic): a visible countdown keeps the questioning punchy, and the spy can guess the location. Outsider takes the countdown, but as a nudge that never cuts anyone off (families hate being stopped mid-sentence), and keeps the guess for after the unmasking.
- **Insider** (Oink Games): the fun is the double reveal, first the word, then the hidden role. Outsider stages its reveal in beats: drum roll, votes, mask flip, then the word.
- **[Werewolf](https://www.eblong.com/zarf/werewolf.html)**-style games: the table loves the moment the accused's card is turned over. Outsider has no night, moderator, death or elimination: everyone plays every round. Open pointing breeds "you voted for me!" grudges; a private, stamped ballot keeps the vote honest on one phone, and totals are all anyone sees.

Bazilo's chosen implementation is the combination specified above, including the tie escape, the point schedule, the one-device peek and stamp flow and finite themed pools. These are design choices, not claims of invention of the general mechanics. `Content.kt` is a separately authored English pack: six theme/difficulty pools of five selections, all tagged Family. No borrowed card lists, examples, rule text, art or publisher branding. Catalogue title/art and release licensing still need ordinary product review.

## Accessibility and playtesting

The peek is press-and-hold so a secret closes the moment the finger lifts, but holding is never the only way: screen readers and switch access get a plain "Peek"/"Hide" tap action on the card. Every picture sits next to a name or a short word; seats always show initial and name, verdicts use ✓/✗ shapes as well as green/red, the timer shows numbers as well as colour. Targets are at least 48 dp (ballot faces 104 dp). Reduced motion makes every flip, flight, stamp and drum roll instant and drops confetti; the reveal shows its final state at once. Private text (the word, the ballot grid) appears only while the card or ballot is open; the shell's privacy shield covers it on pause or background, and pending ballot picks are dropped. Never automatically speak secrets; a player can use headphones or a private screen reader on deliberate reveal. If someone cannot privately receive a card, offer another game rather than compromising their role.

Playtest both count limits, first-seat bluffing, handoff privacy, whether the two-point escape and the last-chance steal feel fair, and whether 2 minutes is the right default. Estimates and accessibility behaviour are design targets, not verified device results. See [state and shell integration](state-machine.md) and [test scenarios](test-scenarios.md).

## v2 design decisions

- **Last chance (rule change, default on).** A caught outsider who names the word scores 2 instead of the table. It is the one change that makes clues risky for word-holders, which is where the laughter is. It is a setting, so first games or young players can switch it off.
- **Finish after the last reveal (rule change).** v1 ended the game on the final ballot, so the host jumped straight to results and the best moment never played. Now the last round reveals like any other and "Podium" finishes.
- **Timer (new, optional, default 2 min).** Tension without pressure: it chimes and the button breathes, but only a tap starts the vote. It restarts if the game is paused mid-discussion.
- **Clue ring with "Next" kept.** The play brief proposed no per-speaker taps; the owner's issue asked for a glowing speaker and a moving arrow. We kept the arrow: it settles "whose turn is it?" and makes the phone the table's centrepiece, for one big tap per clue.
- **Hold to peek** (the issue) with a tap fallback for assistive tech (the brief's accessibility point).
- **Votes revealed one by one, leaders last**, so the count builds to the unmasking; individual ballots are never shown.
- **Kept:** one outsider, plurality with tie escape, no runoff, 1–5 rounds, 1–2 clue laps, the word packs and the deal order.
- **Not done (play brief ideas):** a Mix theme, bigger word packs, Redo round and Remove player from Pause. Each needs content or shell work outside this change.
- **Saves.** The checkpoint is version 3 and the game's `stateVersion` is 3 (v3 also saves the discussion clock, so pause and save-and-exit continue the countdown). v1 and v2 saves are rejected cleanly: the host reports them as incompatible and offers to discard.

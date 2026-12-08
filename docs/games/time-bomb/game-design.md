# Time Bomb

“What could hide under a sofa cushion?” Give a new answer, then hand the turn to your neighbor before the surprise stop. Fewest marks wins; nobody sits out.

**Catalogue proposal:** `time-bomb` · Speed & Reaction / Trivia & Words · word association, hot potato, quick thinking · 2–12 people (recommend 4–8), one shared phone, individual or team competition · easy to learn; Easy/Tricky prompts · roughly 3–6 minutes at defaults, including handoffs (estimate, not measured) · English, family content · offline and resumable, state version 1. Artwork direction: a surprised abstract companion with a popping bubble; no realistic device, flashing explosion or licensed character. The title is a working label, not a claim of affiliation or clearance.

## What informed these rules?
- [Scouts, *Play Hot Potato*](https://www.scouts.org.uk/activities/play-hot-potato/) describes a physical circle game with a beanbag, music or a rhyme, elimination at the stop and a last remaining winner. This is one documented tradition, not a claim about a single inventor or definitive national origin.
- [Playworks, *Hot Potato*](https://www.playworks.org/game-library/hot-potato/) treats dropping the ball as the stop in its main activity; ending a song with the ball is a variation. A music player and elimination are not universal rules.
- [Publisher listing for *Kabomba – Word Party Game*](https://apps.apple.com/us/app/kabomba-word-party-game/id6833220001) describes a digital category, hidden timer, swipe and phone handoff, with optional elimination and starting-letter constraints. This is a publisher description, not independent playtesting.

Bazilo borrows the broad uncertainty and verbal relay, not anyone's text, decks, artwork, branding, sounds or published software. Our specific design is a fixed number of rounds, rotating starters, accepted handoffs, one mark per stop, no elimination, equal-sized team relay, pace separate from vocabulary and joint winners. These are design choices for this implementation, not claims that Bazilo invented scoring or category games.

## Set up the circle
1. Select the current roster or edit it. Use distinct names and stable IDs (2–12 players). Arrange seats in the displayed order or leave the phone on the table with one facilitator.
2. Default to individuals, five rounds, Standard pace, Easy difficulty, all themes. Choose 1–12 rounds, Standard (20–45 seconds) or Relaxed (45–75 seconds), Easy or Tricky, and all themes or one of Everyday, Outdoors and Make-believe. Reset restores those defaults without deleting the roster. A longer fuse gives extra response time; tricky prompts change the thinking task, not the clock.
3. Optional teams: 2–4 teams of equal size, at least two members each; every player on exactly one team. Incompatible group sizes can play individually. The shell can assign manually or deal players evenly when divisible. Show the resulting order before play: first member of each team, then second member of each, etc. The engine does not reshuffle people behind their backs.
4. Start snapshots the choices. Round one starts at the first seat; round two at the second, wrapping as needed. The named starter takes the phone and presses **Start round** when ready. Ready time never counts.

## Play one round
Read the category to everyone. The named holder gives one fitting answer nobody has used **this round**. Spoken, signed, pointed-to or communicated answers count. The group judges meaning, not spelling. If someone objects, the group can accept a reasonable answer or ask for another; the same holder keeps the running clock until accepted. No speech recording, typing, dictionary, skip or answer history. A facilitator can pause for an accessibility need or dispute.

Bring the phone within the next player's reach. When both are ready, tap **Pass** once; the next name on screen owns the turn immediately, even if the device hasn't moved. Never throw the phone. The prompt stays the same and passes do not extend the fuse. A double tap on the same turn is not a second handoff. At or after the hidden deadline, the *previously registered* holder receives one mark instead. The visible stop message names that player and, in team mode, their team. No player is removed. A forgotten tap, dropped phone or simultaneous answers do not change the recorded holder. No manual score corrections; use the recap to settle who had the turn.

After each stop show standings; start the next round only on request. After the configured final round, lowest total wins. Show **all** tied lowest scorers, including a tie among everyone; no sudden death. Team totals replace individual totals in team mode. Replay returns to setup with the same options and a fresh seed on confirmed start.

## Full example: three rounds, four players
Ada and Bo are Comets; Cy and Dee are Moons. Set three Everyday/Easy rounds and Standard pace. The relay order is **Ada → Cy → Bo → Dee**. These times are an analyst's reproducible example (seed 42), never shown during play:

1. Ada starts “What might you carry in a picnic basket?” She answers “a pear” and passes to Cy, who answers “napkins” and passes to Bo. At 25.564 s Bo still owns the turn: Comets 1, Moons 0.
2. Cy starts “What could hide under a sofa cushion?” Cy suggests an answer, but nobody confirms a handoff before 29.391 s: Comets 1, Moons 1.
3. Bo starts “What could you fold before putting it away?” Bo passes to Dee, Dee to Ada, Ada to Cy. At 20.641 s Cy holds: Comets 1, Moons 2. Comets win because **one is fewer than two**. With only two rounds, both teams would share first place.

## Content, accessibility and lifecycle
`Content.kt` holds 24 original family prompts, four per theme/difficulty pair. Easy invites familiar examples, Tricky invites inventive constraints. Show the exact text rather than hiding a qualifier behind an icon. Shuffle eligible cards without replacement; refill after exhaustion without an immediate repeat. All prompts are bundled, with stable IDs for recovery. No adult mode, forfeits or drinking challenges.

Give Start, Pass, Pause, Resume and Next large labeled buttons, scalable text, consistent focus order, and named holder/score announcements suitable for a screen reader. A visible “Round stopped — Bo received a mark” replaces reliance on a bang or vibration. Never indicate remaining time through color, screen-reader labels, assistant hints, tick speed or a progress bar. No mandatory gesture, flashing, motion, audio or haptics. Respect global effects/reduced-motion settings immediately. The stationary-phone relay and Relaxed pace work together; moving the device is never a rule.

Start from details or instructions via validated setup; hide tabs during play. Pause for Back, incoming interruption, lock or background. Cover the prompt, stop effects, save locally and offer deliberate Resume; do not burn time offscreen. Rules from pause return to pause. Confirm restart, abandon and active-session replacement. Browsing never replaces a save. Results offer Play again / Another game / Home, never silent replay. See [state and integration contract](state-machine.md) and [test scenarios](test-scenarios.md).

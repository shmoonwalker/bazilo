# Guess Me

Hold the phone to your forehead. Everyone else sees the word and shouts clues. Guess it, mark **Correct**, or **Pass** to skip—then the next word appears until the turn clock runs out. Rotate the guesser; highest score wins. Points only—no drinks, bets or money.

**Working name:** “Guess Me” is a placeholder. It still needs ordinary trademark and catalogue clearance before release; do not treat it as cleared branding. Do not confuse it with commercial forehead apps or show brands.

## Catalogue and setup

- ID `guess-me`; category Acting & Guessing (primary); tags: forehead, clues, timed, pass-and-play, points. Offline, one phone, points only (no drinking, betting, wagering or money). English, Everyone/Teen-safe family content. State version 1; resumable.
- **Players:** 2–10 (best 3–8). **Length:** about 5–15 minutes on defaults (estimate, not measured). **Difficulty:** easy to learn; lively when the room is loud with clues.
- One phone. Covered pass gate before each guesser’s turn so they never read the next word while taking the device. During play the screen faces the room (forehead hold); the guesser must not look.
- Required: distinct stable player IDs and distinct display names (case-insensitive). Settings and roster freeze on start. Fresh host-supplied seed per session.

### Settings

| Setting | Default | Range | Notes |
|---|---|---|---|
| Turn seconds | 60 | 30–90 | Per-guesser clock. Starts only after they confirm **Open** on the handoff. |
| Cycles | 1 | 1–3 | Each cycle gives every seat one turn as guesser, in roster order. |

Reset rules to these defaults without replacing the roster. Show selections and player count before Start. No mid-session rule, seat or score editing.

## How to play

1. **Pass to the guesser.** Cover the phone and hand it to the named seat. They hold it to their forehead (or an agreed accessible position where they cannot read the screen) and tap **Open** when ready. Ready time does not count on the clock.
2. **Clue and guess.** The phone shows one everyday word to everyone except the guesser. Others may speak, sign, mime or describe freely, but may not say the exact word, spell it letter-by-letter, or translate it outright. The guesser says answers out loud.
3. **Correct or Pass.** When the room accepts a guess, anyone may trigger **Correct** (tilt-down mapping in the shell, or the large **Correct** button). That scores **1** for the current guesser and draws the next word. **Pass** (tilt-up or the **Pass** button) skips without a point. Tilt is never the only way to play—buttons are always available and equivalent.
4. **Turn ends.** When the clock hits zero, or the table chooses **End turn**, show that seat’s turn tally and cumulative scores. Tap **Next**, cover the phone, and pass to the following seat. After every seat has had a turn in the cycle, start the next cycle or open the Ranking.
5. **Finish.** Highest cumulative score wins; joint leaders share first. Replay returns to setup with a new seed on confirmed start.

Deck: an original family English pack (everyday objects, animals and places—no celebrity or brand trivia). Exhausted bags reshuffle from the same Park–Miller stream before repeating.

## Complete example: two guessers, short clock

Ada and Bea; turn **30** seconds; **1** cycle; seed `1` in the lab. Deck opens `penguin`, `helicopter`, `kangaroo`, `feather`, `globe`, …

| Clock sample | Seat | Move | Word shown after | Ada | Bea |
|---|---|---|---|---|---|
| 1_000 | Ada | Open | penguin | 0 | 0 |
| 2_000 | Ada | Correct | helicopter | 1 | 0 |
| 3_000 | Ada | Correct | kangaroo | 2 | 0 |
| 4_000 | Ada | Pass | feather | 2 | 0 |
| 5_000 | Ada | Correct | globe | 3 | 0 |
| 31_000 | Ada | End turn | — (turn board) | 3 | 0 |
| — | — | Next | handoff → Bea | 3 | 0 |
| 32_000 | Bea | Open | igloo | 3 | 0 |
| 33_000 | Bea | Pass | hammer | 3 | 0 |
| 34_000 | Bea | Correct | lighthouse | 3 | 1 |
| 62_000 | Bea | End turn | — | 3 | 1 |
| — | — | Next | Ranking | **Ada wins** | |

## Research and originality

**Inspiration only:** forehead / “who am I” party games and digital tilt-to-advance guessing. Confirmed against public sources (retrieved **2026-12-08**):

| Claim in research notes | Check | Source |
|---|---|---|
| Sticky-note / card on the forehead; others see the name; guesser asks or is clued until they identify it | Confirmed | [UK Scouts — Play Who Am I?](https://www.scouts.org.uk/activities/play-who-am-i/) (fetched 2026-12-08) |
| Related yes/no questioning tradition (Twenty Questions) much older than forehead sticky-note play | Confirmed as background | [Wikipedia: Twenty questions](https://en.wikipedia.org/wiki/Twenty_questions) (fetched 2026-12-08); Scouts activity page above |
| Acted / spoken clue traditions for party word guessing (charades family) | Confirmed as broader family | [Wikipedia: Charades](https://en.wikipedia.org/wiki/Charades) (fetched 2026-12-08) |
| Digital forehead hold with tilt-down = correct, tilt-up = pass, timed rounds, themed decks | Confirmed as a commercial app pattern (Ellen / Warner Bros. *Heads Up!*) | [NYT Bits, 3 May 2013](https://archive.nytimes.com/bits.blogs.nytimes.com/2013/05/03/ellen-degeneres-iphone-game/); [Forbes, 14 Jul 2016](https://www.forbes.com/sites/natalierobehmed/2016/07/14/heads-up-up-and-away-how-ellen-degeneres-game-became-a-hit/); [Warner Bros. Heads Up!](https://www.warnerbros.com/games-and-apps/heads) (fetched 2026-12-08) |

These are evidence of play conventions, not proof of a single inventor or governing ruleset. Bazilo does **not** copy any site’s or product’s wording, graphics, decks, sounds, recording features, branding or in-app purchases.

**Bazilo’s own rules** (design choices): covered pass-the-phone gates before each guesser; honour-system Correct/Pass with **mandatory accessible buttons** equal to any tilt mapping; configurable turn length and cycles; original family word pack (no celebrity packs); cumulative points Ranking; pause freezes the clock and covers the prompt; no drinking, wagering, money or video recording in the rules.

Pantomime in this catalogue is the inverse social shape (actor reads privately and mimes; one designated guesser). Guess Me keeps the forehead/clue-giver pattern and stays verbally allowed.

## Privacy

- The prompt is intentional for the room during play, but must never flash at the incoming guesser during handoff. Pause, background and restore always land on a covered pass gate—never on a live word.
- Checkpoints can reconstruct the deck order and scores; they are private recovery data, never logs or shareable transcripts.
- Do not auto-speak the prompt while the phone is being handed over. Host should treat `secretOnScreen` as true whenever a live word is showing (task-switcher / secure-window cover).

## Accessibility

- **Tilt is optional chrome.** Large labeled **Correct**, **Pass**, **Open**, **End turn**, **Next**, **Pause** and **Resume** buttons are always sufficient. Someone else may operate controls with the guesser’s consent.
- Show remaining time as text (and an optional non-essential progress cue). Never use colour alone for Correct vs Pass.
- Scalable type, predictable focus, reduced motion and high contrast supported. Theme and muted effects do not change rules.
- Guessers may answer by speech, sign or AAC. Clue-givers may speak or mime. If forehead hold is uncomfortable, hold the phone so only others can read it.
- If someone cannot take a turn as guesser, the group may skip that seat by ending the turn at zero, or pick another game.

## Open rule questions

1. Should Pass cost a point, stay free (current), or be limited per turn?
2. Is default **60** seconds too long for 8–10 players on one cycle?
3. Should the pack split into optional themes later, or stay one Everyday deck for V1?
4. Final trademark / catalogue check for the working title before lock.

See [state machine](state-machine.md) and [test scenarios](test-scenarios.md).

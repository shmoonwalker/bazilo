# Code Crackers

A rotating *setter* hides a short digit code. Everyone else are *crackers*: they debate a shared clue log and enter guesses scored as **exact** (right digit, right place) and **close** (right digit, wrong place). First side to crack the code wins the round; if the guess limit runs out, the setter scores. No timer, no colour-only cues—just talk and deduction.

**Working name:** “Code Crackers” is a placeholder. It still needs ordinary trademark and catalogue clearance before release; do not treat it as cleared branding.

## Catalogue and setup

- ID `code-crackers`; categories Strategy & Logic (primary), Bluff & Deduction (secondary); tags: code, deduction, teams, logic. Offline, one phone, points only (no drinking or wagering). English, family content. State version 1; resumable.
- **Players:** 2–12 (best 3–8). **Length:** about 5–15 minutes on defaults (estimate, not measured). **Difficulty setting:** Easy or Hard (see below)—separate from “how hard the group finds the social game.”
- One phone stays face-up after the private code entry. Large keypad, readable clue log, names and digit words—not colour alone.
- Required: distinct stable player IDs and distinct display names (case-insensitive). Settings and roster freeze on start. Fresh host-supplied seed per session.

### Settings

| Setting | Default | Range | Notes |
|---|---|---|---|
| Rounds | 3 | 1–5 | Cumulative points; final **Ranking**. |
| Difficulty | Easy | Easy / Hard | Easy: **3** distinct digits, **8** guesses. Hard: **4** distinct digits, **5** guesses. |
| Code source | Setter | Setter / App | App = co-op code from the seed; no private entry. |
| Teams | none | 0 or 2 in the shell; lab also accepts 1 | Empty teams = one shared cracker side (`crackers`). Two teams alternate guesses and compete. (A single named team is accepted by the lab engine; shell metadata uses optional exactly-two teams.) Team IDs must differ from player IDs; every player on exactly one team when teams are used. |

## How to play

1. **Pass to the setter** (Setter mode only). The phone names the setter for this round (roster order, rotating each round). Hand the covered phone to that person. `secretOnScreen` is false until they deliberately open entry.
2. **Enter the code privately.** The setter opens the private gate, enters a code of the configured length with **all different digits 0–9**, then hides. The code is never shown again until the round reveal. In **App** mode this step is skipped: the seed generates the code and play starts on the shared board.
3. **Guess together.** The named cracker side enters a guess on the large keypad (same length, distinct digits). The phone appends a row to the **shared clue log**: the guess plus **exact** and **close** counts (worded that way on screen—not “bulls/cows,” and not colour pegs). Two teams alternate; a single side keeps guessing until the limit.
4. **Score the round.** Exact match on every position cracks the code: that side scores `(guessLimit - guessesUsed + 1)` points. If the limit is exhausted with no crack, the **setter** scores `guessLimit` points (Setter mode). App mode awards only a successful cracker side—failure scores nobody. Reveal the code and the point delta; nobody sits out.
5. **Finish.** Repeat through the configured rounds. Highest cumulative score wins; joint leaders share first in the Ranking. Replay returns to setup with a new seed on confirmed start.

## Complete example: one Easy round

Ada, Bo and Cy play Setter mode, Easy, one round, no teams. Ada is the first setter and privately enters **4-2-7**. The crackers’ log might read:

1. `1-2-3` → exact 1, close 0  
2. `4-0-5` → exact 1, close 0  
3. `4-2-7` → exact 3, close 0 — cracked  

Crackers score `8 - 3 + 1 = 6`. Ada scores 0 this round. Had they burned all eight guesses without a crack, Ada would score 8.

## Research and originality

**Inspiration only:** the traditional pencil-and-paper game [Bulls and Cows](https://en.wikipedia.org/wiki/Bulls_and_cows) (also cows and bulls / pigs and bulls). Confirmed against public sources (2026-12-08):

| Claim in research notes | Check | Source |
|---|---|---|
| Secret numeric code; feedback for right digit/right place vs right digit/wrong place | Confirmed | [Wikipedia: Bulls and cows — Gameplay](https://en.wikipedia.org/wiki/Bulls_and_cows) (example secret `4271`, guess `1234` → 1 bull, 2 cows) |
| Usually four distinct digits; other lengths allowed | Confirmed | Same |
| Predates the commercial peg board game Mastermind | Confirmed | Same; Wikipedia cites period commentary that Mastermind is a relative of Bulls and Cows |
| Early computer form MOO (Cambridge Titan / Multics / Unix) | Confirmed | Wikipedia; Grochow, “MOO in Multics,” *Software: Practice and Experience* (1972); early Unix manuals list `moo` |
| Paper tradition often described as roughly a century old; inventor unknown | Plausible, not a hard date | [Pencil and Paper Games — Number Bulls & Cows](http://www.papg.com/show?1TN6=); Stack Exchange / Francis recollection of paper play long before 1968 computers |

Bazilo does **not** copy Mastermind (or any commercial) names, peg colours, box art, rulebooks or software. Scoring words on screen are **exact** and **close**, never branded peg language.

**Bazilo’s own rules** (design choices, not claims of inventing code-breaking): rotating setter on one phone; private “pass to the setter” gate; one or two cracker teams with a shared clue log; Easy/Hard length and guess limits; optional app-set co-op code; round points and a final Ranking; no timer; no elimination; no drinking or wagering.

## Accessibility

- No timer and no reflex requirement. Pause is a no-op freeze of input (covers any private overlay).
- Exact/close are numeric labels plus text—not colour-only pegs.
- Large keypad targets; scalable text; named setter and side announcements for screen readers.
- Private code entry stays out of the public accessibility tree, notifications and app switcher; never auto-spoken. If someone cannot receive a private code, offer App mode or another game.
- Support large text, switch/keyboard focus, reduced motion and high contrast.

## Open rule questions

1. Should two-team Setter mode rotate which team guesses first each round? (Prototype: always team list order, first team first.)
2. Is setter survival scoring (`guessLimit` points) too swingy vs crack awards? Playtest may tune the schedule.
3. App-set failure currently awards no points—should the table get a small participation score?
4. Final trademark search for the working title before catalogue lock.

See [state machine](state-machine.md) and [test scenarios](test-scenarios.md).

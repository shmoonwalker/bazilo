# Hidden Treasure

Two teams face each other. One side privately stashes a “treasure” with one teammate; the other side opens fists by calling **Empty** or **Treasure** until they find it—or miss. Points only. No chips, drinks, stakes or money.

**Working name:** “Hidden Treasure” is a placeholder. It still needs ordinary trademark and catalogue clearance before release; do not treat it as cleared branding. Folder / module id remains ASCII `hidden-treasure`.

## Catalogue and setup

- ID `hidden-treasure`; category Bluff & Deduction (primary); tags: teams, bluff, deduction, pass-and-play, points. Offline, one phone, points only (no drinking, betting, wagering or money). English, Everyone/Teen-safe family content. State version 1; resumable.
- **Players:** 4–12 (best 6–10), **exactly two teams**, each with **at least two** members; every player on exactly one team. **Length:** about 5–15 minutes on defaults (estimate, not measured). **Difficulty:** easy to learn; reading bluffs is the skill, not the UI.
- One phone. Pass-the-phone gate for the private stash; shared guess board afterward. Named seats and labeled Empty/Treasure actions—not colour alone.
- Required: distinct stable player IDs and distinct display names (case-insensitive). Team IDs must differ from player IDs. Settings and roster freeze on start. Fresh host-supplied seed per session.

### Settings

| Setting | Default | Range | Notes |
|---|---|---|---|
| Rounds | 3 | 1–5 | Cumulative team points; final **Ranking**. |
| Empty limit | 3 | 1–5 | Max successful **Empty** calls per round. Effective cap is `min(emptyLimit, hidingTeamSize − 1)` so at least one fist remains. |

Reset rules to these defaults without replacing the roster. Show selections, teams and player count before Start. No mid-session rule, seat, team or score editing.

## How to play

1. **Who hides.** The seed picks which of the two teams hides first. Later rounds: if the guessers **found** the treasure, they become the hiders next; if they **missed**, the same team hides again.
2. **Stash privately.** Cover the phone and hand it to the **captain**—the first roster member of the current hiding team. That seat opens the gate, chooses **exactly one** teammate (including themselves) as the holder, sees only that choice, then hides and returns the phone.
3. **Guess together.** Put the phone where the guessing team can see it. Every remaining hiding-team seat is a closed fist. The table taps a fist and chooses:
   - **Empty** — claim that seat is empty. Correct → eliminate them and continue (counts against the empty limit). Wrong (they hold it) → **miss**; hiders score **1**.
   - **Treasure** — claim that seat holds it. Correct → **found**. Wrong → **miss**; hiders score **1**.
   When only one fist remains, **Empty** closes and the table must call **Treasure** on that seat (or miss on a wrong earlier call).
   When the empty allowance is used up, only **Treasure** remains.
4. **Score the round.**
   - Found with **no** Empty used → guessers **+2**.
   - Found after one or more Empties → guessers **+1**.
   - Miss → hiders **+1**.
   Reveal the holder with the awards. Nobody sits out.
5. **Finish.** Repeat through the configured rounds. Highest cumulative **team** score wins; joint leaders share first in the Ranking. Replay returns to setup with a new seed on confirmed start.

## Complete example: one short round

Ada & Bea (**Alpha**) vs Cy & Dee (**Beta**); empty limit **3**, one round, seed `1` in the lab. Seed `1` makes **Beta** hide first; captain **Cy**.

1. Cy opens and stashes with **Dee**.
2. Alpha calls **Empty** on Cy → correct; Cy eliminated.
3. Alpha calls **Treasure** on Dee → found after one Empty → Alpha **+1**.
4. Results: Alpha 1, Beta 0. Ada/Bea’s team alone on top.

Had Alpha called **Treasure** on Dee with no Empty first, Alpha would score **+2**. Had they called **Empty** on Dee, Beta would score **+1** (miss).

## Research and originality

**Inspiration only:** the traditional Iranian team game [Gol ya Pooch](https://en.wikipedia.org/wiki/Gol_ya_pooch) (“flower or empty”), also spelled Gol Ya Poch / Gol Ya Puch—one side hides a small object among clenched fists; the other eliminates empty hands and tries to find the holder. Confirmed against public sources (retrieved **2026-12-08**):

| Claim in research notes | Check | Source |
|---|---|---|
| Two teams; a small object (“gol”) hidden in one clenched fist; other fists are “pooch” (empty) | Confirmed | [Wikipedia: Gol ya pooch](https://en.wikipedia.org/wiki/Gol_ya_pooch) (page revision timestamp `2025-12-29`; fetched 2026-12-08) |
| Guessing side may declare empty hands (often up to about three) before naming the holder | Confirmed as a widespread description | Same; also [The Games Handbook — Flower or Empty](https://www.thegameshandbook.com/game/flower-or-empty/) (fetched 2026-12-08) |
| Clean first find often worth more points; failed search awards the hiding side and may keep their turn | Confirmed as common house scoring | Wikipedia “Scoring”; Persian write-ups cited there (e.g. ISBA / Tabnak summaries linked from the article, retrieved dates on-wiki 2025-07-16) |
| Related Middle Eastern fist-hiding games (e.g. Mehbis) exist with a ring instead of a bead | Confirmed as related tradition note | Wikipedia “History and origins” |

These are evidence of play conventions, not proof of a single inventor or governing ruleset. Bazilo does **not** copy any site’s wording, graphics, TV-show card variants, software or wagering framing.

**Bazilo’s own rules** (design choices): private pass-the-phone stash instead of physical hand-shuffling on camera; English **Empty** / **Treasure** labels (not “gol/pooch” as UI verbs); fixed +2 / +1 / miss+1 team points; configurable empty limit and rounds; seed picks the first hiding team; role follows find/miss; cumulative Ranking; no object sale, Shah Gol reset, drinking, betting or money.

## Privacy

- The stash screen is a deliberate open after a covered handoff. Pause, background and restore always land on a covered pass gate—never on a live holder choice or mid-guess secret.
- The holder is omitted from the public guess board until the round reveal. Checkpoints can reconstruct the holder; they are private recovery data, never logs or shareable transcripts.
- Do not auto-speak the holder while the phone is being handed over.

## Accessibility

- No reflex timer. The guessing team may discuss before each call; someone else may tap on a player’s behalf.
- Empty/Treasure and seat names are text buttons—not colour alone. Announce eliminations, finds, misses and scores as text.
- Large targets, scalable type, predictable focus, reduced motion and high contrast supported. Theme and muted effects do not change rules.
- If someone cannot take a private stash, another teammate may enter it with consent, or the group picks another game.

## Open rule questions

1. Should the last remaining fist auto-resolve as found instead of requiring an explicit Treasure tap? (Prototype: explicit.)
2. Is +2 / +1 / miss+1 the right swing vs always +1 for any find?
3. Should roles always alternate each round instead of following find/miss?
4. Final trademark search for the working title before catalogue lock.

See [state machine](state-machine.md) and [test scenarios](test-scenarios.md).

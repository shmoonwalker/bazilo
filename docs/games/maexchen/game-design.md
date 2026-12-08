# Mäxchen

Two dice hide under a private “cup” on one phone. You look, claim a roll—truth or bluff—then pass. The next seat must **believe** (re-roll and beat the claim) or **challenge**. Lives tick down; last player with lives wins. Points and lives only—no drinks, bets or money.

**Working name:** “Mäxchen” is a common German name for this tradition and may need ordinary trademark and catalogue clearance before release; do not treat it as cleared branding. Folder / module id remains ASCII `maexchen`.

## Catalogue and setup

- ID `maexchen`; categories Dice & Luck (primary), Bluff & Deduction (secondary); tags: dice, bluff, lives, pass-and-play. Offline, one phone, lives only (no drinking, betting, wagering or money). English, Everyone/Teen-safe family content. State version 1; resumable.
- **Players:** 2–12 (best 3–8). **Length:** about 5–15 minutes on defaults (estimate, not measured). **Difficulty:** easy to learn once the ranking is taught; mid-table claims get swingy fast.
- One phone. Pass-the-phone gates for private rolls and claims; shared decide/reveal boards afterward. Named seats, large claim buttons, spoken/text rank labels—not colour alone.
- Required: distinct stable player IDs and distinct display names (case-insensitive). Settings and roster freeze on start. Fresh host-supplied seed per session.

### Settings

| Setting | Default | Range | Notes |
|---|---|---|---|
| Lives | 3 | 2–6 | Each seat starts with this many lives. Zero = eliminated for the rest of the session. |
| Mia penalty | 2 | 1–2 | Lives lost when a seat **challenges a true Mäxchen (21)**. A false 21 claim still costs the claimant **1** life. |

Reset rules to these defaults without replacing the roster. Show selections and player count before Start. No mid-session rule, seat or life editing.

## Roll ranking

Dice are **not** summed. Read the higher die as tens and the lower as units (5 and 3 → **53**). Ranking from strongest to weakest:

1. **21** — Mäxchen (beats everything)
2. **Doubles** — 66, 55, 44, 33, 22, 11 (even 11 beats any mixed roll)
3. **Mixed** — 65, 64, 63, 62, 61, 54, 53, 52, 51, 43, 42, 41, 32, 31

Teach the order once before the first round; the phone always lists legal claims that **strictly beat** the previous claim (first claim of a round may be any of the 21 values).

## How to play

1. **Pass to the roller.** Cover the phone and hand it to the named seat that opens the round (roster order at first; afterward, the seat after whoever last lost a life).
2. **Roll privately.** That seat opens the gate. The phone rolls two dice from the session seed (Park–Miller stream), shows them only here, and the seat picks a **claim**—truth, higher bluff, or (on the opening claim only) even a lower lie. Then they hide and pass on.
3. **Believe or challenge.** The next living seat opens the decide board and sees only the **claim**, never the dice.
   - **Believe** — same seat keeps the phone; a fresh private roll appears; they must claim a **strictly higher** value, then pass to the next living seat.
   - **Challenge** — reveal the dice against the claim. If the dice rank **below** the claim, the **claimant** loses 1 life. If the dice rank **equal or above**, the **challenger** loses 1 life (or the Mia penalty when the claim was a true 21).
   - **Surrender** — only when the claim is **21**. Decline without looking and lose 1 life. (Nothing can beat 21, so Believe is closed.)
4. **Next round.** After a life is lost, skip eliminated seats. The living seat **after the loser** opens the next round with a free first claim. Continue until only one seat still has lives.
5. **Finish.** That seat wins. Joint survival cannot happen on a single life loss. Replay returns to setup with a new seed on confirmed start.

Blind “pass the cup without rolling” house rules are **out of scope** for this prototype (see open questions).

## Complete example: one short challenge

Ada, Bea and Cy; lives **3**, Mia penalty **2**, seed `1` in the lab.

| Step | Seat | Dice (private) | Claim | Decision |
|---|---|---|---|---|
| 1 | Ada | 4–4 → **44** | 44 (truth) | — |
| 2 | Bea | — | 44 showing | Believe |
| 3 | Bea | 5–1 → **51** | **55** (must beat 44; 51 loses to doubles, so she bluffs) | — |
| 4 | Cy | — | 55 showing | Challenge |

Reveal: **51** is below **55** → Bea loses 1 life (2 remain). Cy starts the next round.

## Research and originality

**Inspiration only:** the German / Scandinavian two-dice bluffing tradition known as Mäxchen, Meiern, Meyer, Mia and related names—private cup roll, announced value, believe or lift. Confirmed against public sources (retrieved **2026-12-08**):

| Claim in research notes | Check | Source |
|---|---|---|
| Two dice under a cup; announce a value (truth or lie); next player believes and re-rolls higher, or opens the cup | Confirmed | [Wikipedia: Mia (game)](https://en.wikipedia.org/wiki/Mia_(game)) (fetched 2026-12-08) |
| Ranking: 21 (“Mia” / Mäxchen) highest, then doubles 66→11, then mixed 65→31; higher die read first | Confirmed | Same; also [Nordic Dice Games — Mäxchen](https://nordicdicegames.com/de/spiel/maexchen) (fetched 2026-12-08) |
| True Mia challenged costs two lives in common house rules; false claim costs the announcer one | Confirmed as a widespread variant | Wikipedia “Variations”; [dieeveryday.com — Mäxchen](https://dieeveryday.com/de/spiele/maexchen) (fetched 2026-12-08) |
| Lives (or drinking) tracking; last with lives wins | Confirmed (Bazilo uses lives only) | Wikipedia; Nordic Dice Games |

These are evidence of play conventions, not proof of a single inventor or governing ruleset. Bazilo does **not** copy any site’s wording, graphics, software or drinking framing.

**Bazilo’s own rules** (design choices): private pass-the-phone roll/claim gates; **strictly higher** claims after the first of a round; Believe / Challenge / Surrender-on-21 only (no blind pass); configurable lives and Mia penalty; English claim labels; cumulative elimination to a single winner; no drinking, wagering or money.

## Privacy

- Private roll/claim screens are a deliberate open after a covered handoff. Pause, background and restore always land on a covered pass gate—never on live dice or a mid-claim secret.
- Dice are omitted from the public decide board until a challenge reveal. Checkpoints can reconstruct dice and claims; they are private recovery data, never logs or shareable transcripts.
- Do not auto-speak dice while the phone is being handed over.

## Accessibility

- No reflex timer. Players may discuss before Challenge; someone else may tap on a player’s behalf with consent.
- Claims are named values (e.g. “fifty-five”, “Mäxchen”) plus numerals—not colour alone. Announce reveals, life losses and the winner as text.
- Large targets, scalable type, predictable focus, reduced motion and high contrast supported. Theme and muted effects do not change rules.
- If someone cannot take a private roll, another player may enter the claim with consent after looking, or the group picks another game.

## Open rule questions

1. Should opening claims allow under-reporting (classic), or require at least the true roll for clearer teaching?
2. Is default **3** lives short enough for 2-player tables, or should default stay closer to the traditional 6?
3. Add optional blind pass (re-announce same/higher without rolling) after playtests?
4. Final trademark / catalogue check for the working title “Mäxchen” before lock.

See [state machine](state-machine.md) and [test scenarios](test-scenarios.md).

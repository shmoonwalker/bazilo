# Horse Race

Four suit-horses line up at the gate. Everyone secretly backs one horse, then the table flips the stock together: matching suits gallop forward, and on the falter track a revealed link can shove a horse back. First horse past the last link wins the round. Points only—no chips, drinks or stakes.

**Working name:** “Horse Race” is a placeholder. It still needs ordinary trademark and catalogue clearance before release; do not treat it as cleared branding.

## Catalogue and setup

- ID `horse-race`; categories Cards (primary), Dice & Luck (secondary); tags: race, suits, luck, pass-and-play, points. Offline, one phone, points only (no drinking, betting, wagering or money). English, Everyone/Teen-safe family content. State version 1; resumable.
- **Players:** 2–12 (best 3–8). **Length:** about 5–15 minutes on defaults (estimate, not measured). **Difficulty:** easy to learn; falter-on is the lively default, face-up odds is the calmer read-the-board option.
- One phone. Pass-the-phone gates for private picks; shared race board afterward. Named seats, large suit buttons, text labels—not colour alone.
- Required: distinct stable player IDs and distinct display names (case-insensitive). Settings and roster freeze on start. Fresh host-supplied seed per session.

### Settings

| Setting | Default | Range | Notes |
|---|---|---|---|
| Track length | 7 | 5–9 | Links marking the course. A horse wins by moving to position `trackLength + 1` (past the last link). |
| Rounds | 3 | 1–5 | Cumulative points; final **Ranking**. |
| Falter | On | On / Off | **On:** track links start face-down; the first time any horse reaches link *N*, that link flips and its suit steps back one (not below the gate). **Off:** links are face-up for odds reading; no setbacks; if a suit appears too often on the track for a finish to remain possible, the deal reshuffles from the same Park–Miller stream. |

Reset rules to these defaults without replacing the roster. Show selections and player count before Start. No mid-session rule, seat or score editing.

## How to play

1. **Deal.** Remove the four aces as the horses (all start at the gate, position 0). Shuffle the remaining 48 cards. The first `trackLength` cards are the track links; the rest are the race stock.
2. **Pick privately.** Pass the covered phone to each seat in roster order. That player opens the gate, chooses exactly one suit (hearts, diamonds, clubs or spades), sees only their own pick, then hides and passes on. Several people may back the same horse. Picks stay off the public board until the round scores.
3. **Race.** Put the phone where everyone can see it. Anyone may tap **Flip**. Each flip reveals the next stock card; the matching horse advances one. If falter is on and the advance is the first visit to a still-hidden link, reveal that link and move its suit back one space. Continue until a horse’s position is greater than the track length (it has crossed the finish), or the stock runs out (rank by current position, earlier arrival breaking ties).
4. **Score the round.** Finishing order: the horse that crossed first is 1st; remaining horses sort by position (higher better), then by who most recently arrived at that position. Every player who picked 1st scores **3** points; every player who picked 2nd scores **1**. Others score 0 this round. Reveal picks with the awards. Nobody sits out.
5. **Finish.** Repeat through the configured rounds. Highest cumulative score wins; joint leaders share first in the Ranking. Replay returns to setup with a new seed on confirmed start.

## Complete example: one short falter race

Ada, Bea and Cy; track length **5**, falter **on**, one round, seed `1` in the lab. Picks: Ada hearts, Bea diamonds, Cy clubs.

| Flip | Card | Setback | Positions (H/D/C/S) |
|---|---|---|---|
| 1 | 5♣ | diamonds | 0 / 0 / 1 / 0 |
| 2 | 9♠ | — | 0 / 0 / 1 / 1 |
| 3 | 10♥ | — | 1 / 0 / 1 / 1 |
| 4 | 7♥ | spades | 2 / 0 / 1 / 0 |
| 5 | 8♣ | — | 2 / 0 / 2 / 0 |
| 6 | 9♥ | spades | 3 / 0 / 2 / 0 |
| 7 | 5♠ | — | 3 / 0 / 2 / 1 |
| 8 | 6♥ | diamonds | 4 / 0 / 2 / 1 |
| 9 | Q♥ | spades | 5 / 0 / 2 / 0 |
| 10 | 2♦ | — | 5 / 1 / 2 / 0 |
| 11 | 7♣ | — | 5 / 1 / 3 / 0 |
| 12 | K♥ | — | **6** / 1 / 3 / 0 |

Hearts cross the finish (position 6 on a length-5 track). Order: hearts, clubs, diamonds, spades. Ada **+3**, Cy **+1**, Bea **0**.

## Research and originality

**Inspiration only:** traditional card “horse race” / racing-aces layouts where four aces advance by suit as the stock is turned, often with a short row of track cards and (in gambling or drinking variants) bets or sips. Confirmed against public sources (retrieved **2026-12-08**):

| Claim in research notes | Check | Source |
|---|---|---|
| Four aces as horses; seven face-up track cards; advance matching suit from the stock; first past the course wins; dealer odds from suit counts on the track | Confirmed | [Pagat: Horse Race](https://www.pagat.com/race/horse_race.html) (page `Last-Modified: 2025-12-31`) |
| Same basic layout and “eight advances to clear a seven-card course” reading; odds table by suit count | Confirmed | [Gather Together Games — Horse Race](https://gathertogethergames.com/horse-race) (fetched 2026-12-08) |
| Six-card layout variant; win on reaching the end (seven advances) | Confirmed | [Denexa Games — Horse Race](https://www.denexa.com/blog/horse-race/) (fetched 2026-12-08) |
| Face-down links with a setback when a horse first reaches a new link (“faltering”) | Confirmed as a published optional rule | [GamblingNerd — How to Play Horse Race](https://www.gamblingnerd.com/blog/how-to-play-horse-race-the-card-game/) (fetched 2026-12-08); also described in party/drinking write-ups such as [The Game Farm](https://the-game-farm.com/party-games/drinking-games/horse-race-drinking-game/) |

These are evidence of play conventions, not proof of a single inventor or governing ruleset. Bazilo does **not** copy any site’s wording, graphics, odds tables, software or drinking/betting framing.

**Bazilo’s own rules** (design choices): private pass-the-phone picks instead of public bets; fixed point awards (3 for win, 1 for place) instead of money, chips or drinks; configurable track length and rounds; falter default with an optional face-up odds mode and reshuffle fairness; shared Flip on one phone; cumulative Ranking; no announcer bank, no elimination, no wagering.

## Privacy

- Private pick screens are a deliberate open after a covered handoff. Pause, background and restore always land on a covered pass gate—never on a live pick or mid-flip secret.
- Picks are omitted from the public race projection until the round board. Checkpoints can reconstruct picks and the deck; they are private recovery data, never logs or shareable transcripts.
- Do not auto-speak a pick while the phone is being handed over.

## Accessibility

- No reflex timer. Players may discuss before Flip; someone else may tap on a player’s behalf.
- Suit choices are named buttons plus text/symbols—not colour alone. Announce advances, setbacks, winners and scores as text.
- Large targets, scalable type, predictable focus, reduced motion and high contrast supported. Theme and muted effects do not change rules.
- If someone cannot take a private pick, another player may enter it with consent, or the group picks another game.

## Open rule questions

1. Should place points (2nd = 1) stay, or is win-only scoring clearer in playtests?
2. Is default track length 7 too long for 2-player tables when falter keeps shoving leaders back?
3. When the stock empties without a cross, is “rank by position” fair enough, or should that deal void and reshuffle?
4. Final trademark search for the working title before catalogue lock.

See [state machine](state-machine.md) and [test scenarios](test-scenarios.md).

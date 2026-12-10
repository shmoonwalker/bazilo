# Last Pebble

Take pebbles, pass the phone, and leave the last one for the other side. Public information throughout; no timer, drinking, wagering or elimination from the session. English only, offline on one shared phone. Points decide the series.

**Working name:** placeholder; trademark and catalogue clearance are still required before release. This prototype does not claim name clearance.

## Catalogue and setup

`last-pebble` · Strategy & Logic · easy to learn · 2–12 people (recommend 2–6) · approximately 5–10 minutes, unmeasured · state version 1, resumable. Two individuals, or exactly two nonempty teams containing every player once; teams are required above two players. Uneven teams are permitted. Snapshot distinct stable IDs, distinct case-insensitive names and team membership at start.

| Setting | Default | Choices |
|---|---|---|
| Best of | 5 | 1, 3, 5, 7; first to a majority ends the series early |
| Boards | All four, in listed order | Nonempty ordered selection without duplicates |
| Advisor round | Off | On makes round 2 an open advice round (no effect in best of 1) |

## Rules

1. The seed picks a total of 15–31 pebbles per round. Board selection cycles through the configured order. Both sides see the piles, exact counts, board rule, last take, score and named captain.
2. Side 1 opens round 1; starters alternate by round. Sides alternate moves. Teams discuss internally; the named captain confirms the move and passes the phone. Captains rotate through members on each team turn, with the starting captain advancing by one each round.
3. Choose one pile and a legal take. There is no pass and no undo after confirmation. A move removes pebbles from exactly one pile.
4. Whoever removes the final pebble **across all piles loses**. The other side receives one point. Emptying one pile while another remains does not end the round.
5. Show the loser, score and Next round. First side to `bestOf / 2 + 1` points wins; there is no series tie. Return a Winners result containing the side's stable player or team ID. Nobody is individually eliminated.

| Board | Rule |
|---|---|
| Take three | One pile; take 1–3 |
| Take four | One pile; take 1–4 |
| Two piles | Split the seeded total evenly, odd extra in pile 2; take 1–3 from either single pile |
| No repeat | One pile; take 1–3, excluding the previous take's count, including the opponent's take. Reset at each new round. If this leaves no move (one pebble after taking one), waive the ban and force the final take. Last take still loses. |

Advisor round: in round 2, anyone may offer spoken or signed advice, including the opposing team. The named captain retains the decision. There is no machine solver or private hint, and no score multiplier. Outside that round teammates may confer, opponents should not coach. This is a social convention, not speech detection.

## Worked example

A round begins with 15 on Take three. Ada takes 2 (13 remain), Bo 3 (10), Ada 1 (9), Bo 3 (6), Ada 1 (5), Bo 3 (2), Ada 1 (1), Bo 1 (0). Bo loses; Ada gets one point. In best of 5 the first side to three points wins. A known strategy is deliberately discoverable; do not imply the variants are unsolvable.

## Traditional inspiration and original choices

Sources checked 2026-12-08:

- [Nim, Wikipedia](https://en.wikipedia.org/wiki/Nim): two players remove objects from one heap per turn; normal and misère conventions exist. Bouton named and analysed Nim in 1901; earlier origins are uncertain. We do not claim a precise ancient birthplace.
- [Subtraction game, Wikipedia](https://en.wikipedia.org/wiki/Subtraction_game): legal removals can be restricted to a subtraction set; normal play rewards the last move, misère punishes it.

The 1–3 game is specifically bounded subtraction, not unrestricted Nim. Misère is traditional, **not a Bazilo invention** (a correction to the candidate write-up's classification). Bazilo's implementation choices are the seeded 15–31 boards, fixed variant rotation, no-repeat exception, team captain rotation, series scoring and advisor round. All prose is original. No commercial names, rules text, art or content are copied.

## Accessibility and lifecycle

Show numeric pile counts plus simple pebble shapes; never require counting tiny art or distinguishing colour. Large numbered take buttons, separate labelled pile selector, explicit confirmation, readable current-rule banner and named turn announcement. Support large text, screen readers, keyboard/switch focus, high contrast and reduced motion. No secret screen: `secretOnScreen()` is always false. Pause freezes input; resume preserves the exact board. No time value affects a move. Ads belong only at shell-approved boundaries, never interrupting a turn.

## Open rule questions

- Do variants and alternating starters keep solved boards enjoyable, or does play feel too mathsy?
- Is the no-repeat exception easier to explain than a separate stuck-player loss?
- Does open advice improve the social round or let one person dominate? Is best of 5 too long at 12 players?
- Trademark review remains pending.

See [state machine](state-machine.md) and [test scenarios](test-scenarios.md). Production integration is deferred.

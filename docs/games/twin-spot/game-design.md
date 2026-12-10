# Twin Spot

A shared phone flips simple shape cards. Spot a match with the previous card and tap your labelled zone. Hard mode compares two cards back. Shape **and its English name** are always shown: Circle, Triangle, Square, Star, Diamond or Cross. Never colour alone. Offline, points only, no drinking, wagering or elimination.

**Working name:** placeholder, still requires a trademark and catalogue check before release. Name clearance is not claimed.

## Catalogue and setup

`twin-spot` · Speed & Reaction (primary), Cards (secondary) · easy · 2–12 people (recommend 2–4) · roughly 3–8 minutes including instruction and discussion, not yet measured · state version 1, resumable. One shared phone lies flat; nobody needs another device. For accessibility a referee may hold it in Call-out mode.

Two to four individual zones; above four people require two to four teams, each with a nonempty distinct membership, every player exactly once. Uneven teams allowed. Team members rotate the person at the zone after every resolved match opportunity; agree roster order before play. The engine scores stable team IDs, not individual fingers; rotation is social. Roster and settings freeze at start.

| Setting | Default | Choices |
|---|---|---|
| Match opportunities | 12 | 4–20; includes missed matches, ensuring a bounded session |
| Compare | Previous | Previous (1 back) / Two back (hard round) |
| Pace | Standard | Standard 2.5 seconds; Relaxed 6 seconds; Hold (no timer) |
| Input | Tap | Tap zones / Call-out (requires Hold) |

## Cards, scoring and timing

1. Start at Ready and tap Show. The seed fixes the full stream. Every third eligible card is forced to match its comparison card; other draws may match too. Stop after the chosen number of matching opportunities, whether claimed or missed. No indefinite random drought. This interprets the research's “N matches” as opportunities, not successful claims.
2. Look at the current shape and retained comparison history. Previous mode retains one card; Two back retains two, clearly labelled “2 back” and “Previous.” Before enough history exists, there is no match. The engine does not display a live match flag.
3. Each side may attempt once per card. A correct attempt can earn one point; a false slap loses one point (negative scores are allowed). Several sides can lose one on a non-match. Later correct attempts do not incur penalties. No attempt earns zero.
4. In timed modes, touches are collected until the card's flip deadline. The earliest timestamp on a match wins. Exact timestamp tie: cyclic zone priority, rotated one zone per card, announced before that card. Arrival order does not decide. Resolve the point at the deadline, then show the next card. This deliberate bounded arbitration window avoids premature awards based on callback order.
5. Hold keeps the card until the table calls and the host taps Resolve / Next. On a non-match the table can agree “No match” and use the same control; nobody must make a false call to progress. Buffered taps use the same timestamp arbitration. Call-out replaces touches with a referee's selected winner; an incorrect call deducts one from that side. The referee can select No call. Resolve then flips the next card.
6. Finish after the last opportunity. Highest points win; equal scores share rank. Stable roster order is only display ordering for score ties, not a tiebreaker. Return all sides in a descending Ranking.

A delayed frame flips at most one card and starts its full timer at the supplied time. Never skip unseen cards. A tap exactly at or beyond the deadline is rejected for the expired card; the host must drain earlier touch events before ticking. Pause settles any already-expired card and freezes the current remaining time. Resume rebases onto the host's new monotonic clock. No background time elapses.

## Layout and modes

- Two zones: large bottom-left and bottom-right areas; three: two lower corners and one full-width upper zone; four: four corners. Central card and history never overlap the zones. Every zone has a persistent name, outline and optional colour/pattern. Use minimum 48 dp targets and scale text without hiding labels.
- Show a neutral “attempt recorded” state, not winner feedback, before arbitration. Disable the used zone for that card. Give the resolved score delta as text when the card changes.
- Call-out: players say or sign “Twin”; referee selects a labelled player/team. For an indistinguishable verbal tie, use the displayed cyclic priority. The referee may participate but cannot claim to be an automatic timing judge; rotate referees between sessions.
- Relaxed supports slower recognition. Hold and Call-out support switch/keyboard input and eliminate timed flips. Screen-reader users should prefer these modes. No mandatory sound, gesture, vibration or colour cue.
- Respect reduced motion: instant static card replacement, no flip animation, flashes, pulsing or shake. Normal motion is optional and cannot change input timing. Preserve high contrast, large text and clear focus order. Do not copy commercial card symbols or decks.

## Example

Previous mode: Circle, Triangle, Triangle. The first two cards cannot match their predecessors. A false slap on card 2 costs one point. On card 3, Alpha at 120 ms and Beta at 135 ms gives Alpha one point when the window closes. Equal 120 ms timestamps use card 3's displayed priority. Two-back mode: Circle, Triangle, Circle matches; Circle, Triangle, Triangle does not.

## Traditional inspiration and original choices

Checked 2026-12-08: [Pagat's Snap rules](https://www.pagat.com/war/snap.html) describes face-up rank matching and racing to call in a traditional children's game. Its single-pile variant compares consecutive cards. Traditional play awards piles, not Bazilo points; false calls have card penalties. The research's blanket claim that matching cards are slapped is too broad: calling is the central action in this source.

Bazilo borrows only face-up matching and quick recognition. The original implementation choices are six geometric shapes with words, one seeded stream, timestamped zones, cyclic exact-tie priority, one attempt per card, point penalties, bounded opportunity count, two-back comparisons and referee/pace modes. All prose and shape naming are original/common vocabulary. No commercial games' names, rules text, illustrations or content are copied.

## Open rule questions

- Does resolving at the flip deadline feel responsive enough at 2.5/6 seconds? Measure before shortening the arbitration window.
- Is rotating exact-tie priority understood and perceived as fair on both platforms?
- Are 12 match opportunities enough for replay, and does Two back need a practice round?
- Can 12 players see the phone and rotate zone operators comfortably? Is Call-out preferable?
- Trademark review and real-device multi-touch timing remain pending.

See [state machine](state-machine.md) and [test scenarios](test-scenarios.md). Production integration is deferred; ads only at permitted shell boundaries, never mid-card.

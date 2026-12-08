# Only If I Say

The phone is the caller. It shows a stream of short actions. Obey **only** when the line starts with this round’s magic phrase. After each card the group marks who slipped. Fewest marks wins; nobody sits out.

**Catalogue proposal:** `only-if-i-say` · Speed & Reaction / Social & Creative · caller game, reaction, honour-system judging · 3–12 people (recommend 4–10), one shared phone facing everyone, individual scores · easy to learn · roughly 5–10 minutes at defaults (estimate, not measured) · English, family content · offline and resumable, state version 1. Artwork direction: an abstract companion holding a megaphone beside large readable action text; no licensed character or commercial Simon Says branding. **Working name — still needs trademark / clearance review before release.**

## What informed these rules?

Tradition notes in the [#62 research](../../research/strategy-and-speed-candidates.md) were written without web access. Checked sources:

- [Wikipedia, *Simon Says*](https://en.wikipedia.org/wiki/Simon_Says) describes a children’s game for three or more players: one leader issues physical actions that must be followed **only** when preceded by “Simon says”; following an unmarked command or missing a marked one eliminates the player. Local names include Irish/UK “O’Grady says” and French “Jacques a dit”.
- [Word Histories, *origin of the phrase ‘Simon says’*](https://wordhistories.net/2017/04/08/simon-says/) cites mid-19th-century US print (Boston Morning Post, 1842) for an early thumb-motion form (“Simon says up / down / wiggle-waggle”), and documents French *Jacques a dit* with the same obey-only-with-phrase rule.
- [BBC Teach, playground games](https://www.bbc.co.uk/teach/microbit/articles/zkjn46f) notes the Oxford English Dictionary places the phrase in mid-19th-century US usage and that classroom versions need no equipment.
- [French Wikipedia, *Jacques a dit*](https://fr.wikipedia.org/wiki/Jacques_a_dit) matches the same leader-and-phrase structure (players eliminate themselves by obeying unmarked orders or missing marked ones).

Bazilo borrows **only** that traditional broad mechanic: a leader’s commands count when a magic phrase is present. We do **not** copy commercial Simon Says apps, electronic *Simon* sequence toys, published decks, artwork, branding, sounds or rule text. Our specific design is the phone as leader, a fresh magic phrase each round, an original action deck with seated/low-effort versions, marks instead of elimination, shared “Who slipped?” judging, pace modes including tap-to-advance, and fewest-marks scoring. These are design choices for this implementation, not claims that Bazilo invented the tradition.

## Set up the circle

1. Select the current roster or edit it. Use distinct names and stable IDs (**3–12** players). Seat everyone so they can see one phone in the middle, or have a host hold it up. No private handoffs during a round.
2. Defaults: **12** cards, **Standard** pace, standing action text. Choose **8–24** cards, pace **Standard** (about 2.5–4.5 s per card), **Relaxed** (about 5–9 s) or **Tap to advance** (no card timer), and whether to prefer **seated / low-effort** wording. Reset restores those defaults without deleting the roster. Voice readout is an optional shell preference; **text is always shown** and voice is never part of the rule logic.
3. No teams. Party team assignments from other games do not apply; the engine rejects a nonempty team list.
4. Start snapshots the choices. The seed picks the shuffled action order and a magic phrase for each **block of four cards** (a “round” of phrase variety). The ready screen shows the current phrase; the host taps **Show card** when the group is watching. Ready time never counts against anyone.

## Play one card

The phone shows one line. If the round’s magic phrase leads the line, everyone should attempt the action (standing or seated version according to the setting). If the phrase is **missing**, stay still — that card is a trick. The group judges slips socially: moving on a trick, or failing to attempt a real card in time, earns a mark. Speech, signing or a seated substitute all count as an attempt.

- **Standard / Relaxed:** a hidden card timer runs after the reveal. When it expires (or the host taps **Next** once the group is ready), the phone opens **Who slipped?**
- **Tap to advance:** there is no timer; the host taps **Next** when the group has reacted.

On **Who slipped?**, tap every player who slipped (or none). Confirm once. Marks add to each player’s total; nobody is eliminated. Then the next card appears, or after the last card the fewest marks win. Show **all** tied lowest scorers. Replay returns to setup with the same options and a fresh seed on confirmed start.

`pause(nowMs)` freezes any running card timer and covers nothing secret (`secretOnScreen` is always false). Resume continues the same card with the remaining milliseconds.

## Full example: four players, eight cards

Ada, Bo, Cy and Dee choose eight cards and Standard pace. Seed 42 (analyst example) draws the phrase **“Bazilo says”** for the first cards. Card 1 reads “Bazilo says: Touch your nose” — everyone does. Card 2 reads “Wave both hands” without the phrase; Bo and Cy wave anyway. On Who slipped? the group marks Bo and Cy. Later cards continue; at the end Ada has 0 marks, Dee 1, Bo 2, Cy 2 — **Ada wins**.

## Content, accessibility and lifecycle

`Content.kt` holds an original English pack: **at least forty** actions, every one with a seated/low-effort alternate, plus a set of magic phrases. Content is separate from logic; IDs stay stable within checkpoint version 1. Family wording only. No adult mode, drinking challenges or wagering.

Use large labeled **Show card**, **Next**, **Who slipped?** name chips, **Confirm**, **Pause** and **Resume**. Scalable text, consistent focus order and named announcements for a screen reader. Never rely on colour alone to mean “real” vs “trick”; the phrase text is the cue. Prefer seated wording when that setting is on. Respect reduced motion; no mandatory sound, flash or haptic. See [state and integration contract](state-machine.md) and [test scenarios](test-scenarios.md).

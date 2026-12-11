# Time Bomb

A loud, nervous hot-potato word game for one phone. A cartoon bomb ticks in the middle of the table, faster and faster. Say an answer, hand the phone on, hit the giant **PASS**, and pray it doesn't go **BOOM** on you. Fewest sooty marks wins; nobody sits out.

**Catalogue:** `time-bomb` · Speed & Reaction / Trivia & Words · hot potato, word association, quick thinking · 2–12 people (best 4–8), one shared phone, individual or team play · easy to learn · roughly 3–6 minutes at defaults (estimate, not measured) · English, PEGI 3 family content · offline and resumable, state version 2. The bomb is a round cartoon character with a face (it sleeps when unlit, looks at its holder, sweats when it gets hot); the BOOM is a cartoon burst with smoke puffs and confetti. Nobody is hurt: the holder just gets a sooty face. The title is a working label, not a claim of affiliation.

## What makes hot potato fun (and what we took)
- [Pass the Bomb](https://en.wikipedia.org/wiki/Pass_the_Bomb) (Piatnik): a card with a syllable, a ticking timer with a random 10–60 s fuse, the holder at the bang takes the card. The panic comes from the **unknown fuse** plus the **audible tick**; reviews describe the ticking as "nerve-wracking in the best way" and children "squeal" while they think. Letter/syllable prompts are what make people freeze.
- Catch Phrase (Hasbro): the beeping **speeds up** as the round goes on, so the table gets louder and faster with it.
- [Kabomba](https://apps.apple.com/us/app/kabomba-word-party-game/id6833220001) and similar apps: a category on a big card, a hidden timer, one tap to pass, optional starting-letter constraints.
- [Scouts](https://www.scouts.org.uk/activities/play-hot-potato/) / [Playworks](https://www.playworks.org/game-library/hot-potato/): the physical game; elimination is common there but leaves people sitting out.

What creates the laughs: brain freeze on an easy prompt, the group shouting "said it already!", near misses (passing a split second before the BOOM), and the victim's face. So Bazilo makes the **tick, the wobble and the BOOM** the stars, keeps prompts short enough to read in one glance, and marks the loser visibly (soot) instead of removing them. We borrow the broad mechanic only, not anyone's text, decks, art, sounds or software.

## Design changes from v1 (and why)
| Change | Why |
| --- | --- |
| Prompt **kinds** (Categories, Letters, Rhymes, "Something…") replace themes × Easy/Tricky. 92 short original prompts. | Letters and rhymes are what make Pass the Bomb panicky; one-glance prompts ("Rhymes with CAT") beat long questions ("What could shelter a beetle during a shower?"). One setting instead of two. |
| The tick **speeds up and the bomb wobbles harder** with elapsed time. | The rising tempo is the core of the panic (Catch Phrase). It follows *elapsed* time only (`View.heat`), and the fuse is random (20–45 s Standard, 45–75 s Relaxed), so it never tells how much time is left. No countdown is ever shown. |
| A **BOOM and standings after every round, including the last**. | v1 jumped straight to results on the last stop, skipping the best moment. The final BOOM now plays, then "Results" opens the podium. |
| Players keep their **party colour**; in teams everyone wears the **team colour**. | Who has the bomb and which team they are on reads at a glance from across the table. |

Kept: hidden random fuse, one mark per BOOM, no elimination, rotating starters, interleaved team relay, ties share the win, Standard/Relaxed pace, 1–12 rounds (default 5).

## Set up
Pick 2–12 players (distinct names) or 2–4 equal teams of at least 2. Settings: Rounds (1–12, default 5), Pace (Standard 20–45 s, Relaxed 45–75 s), Prompts (Mix, Categories, Letters, Rhymes, Something…). In teams the relay goes first member of each team, then second of each, and so on. Round one starts with the first seat; each round starts one seat later.

## Play a round
1. **Ready**: the felt table with everyone around the edge, the sleeping bomb slid toward the starter, a face-down card saying who starts. The starter taps **LIGHT IT!** (ready time never counts). Under it: "Hand it over. Never throw it."
2. **Live**: the prompt card pops up at the top (picture tile: the letters or rhyme word in giant type, or the kind's picture). The bomb is lit, ticks (sound on each tick), wobbles and stares at its holder, whose avatar is ringed and breathing.
3. The holder says one answer nobody used this round. The group judges; spoken, signed or pointed-to answers count. Then they hand the phone over and tap **PASS** (the button shows the next player's face). The bomb slides toward the next player and the phone buzzes. A double tap never passes twice.
4. **BOOM** when the hidden fuse runs out: the screen shakes and flashes, a cartoon BOOM! bursts with smoke puffs and confetti, the phone buzzes with the alert sound, and the holder's face goes sooty with "+1". Every avatar around the table now shows its soot and its mark count; team totals show under the table in team mode.
5. **Next round** (or **Results** after the last BOOM): the podium, fewest marks highest, with each block's mark count; ties share first place.

## Content, accessibility and lifecycle
`Content.kt` holds 92 original prompts: 26 categories, 24 letter challenges (starts with, contains, ends in), 20 rhymes and 22 "something…" prompts, all tagged FAMILY. No drinks, no scary or adult themes (a test rejects drink words). Decks shuffle without replacement and refill without an immediate repeat.

Pictures first: the bomb, faces, the prompt tile and the mark count (a mini bomb and ×n) carry the meaning; the words left are the prompt, names and the button labels. Large targets: PASS is full width and 120 dp tall, LIGHT IT and Next are 72–96 dp. Screen readers hear "Round 2 of 5. Rhymes with CAT", "Pass the bomb to Bea", "Bea, 1 mark, has the bomb" and "BOOM! Cy gets a mark" (assertive). Reduced motion: no shake, flash, wobble or spring; the bomb just moves to its holder, the BOOM appears still with the result on it at once (a calm reveal). Sound and vibration follow the app settings; nothing depends on hearing them. Never indicate remaining time through text, colour, labels or a bar.

Pause, Back, app switch or lock cover the prompt (the bomb goes to sleep) and freeze the fuse; **Continue** resumes with a fresh clock. See the [state and integration contract](state-machine.md) and the [test scenarios](test-scenarios.md).

# Pantomime

**Card copy:** Make a scene without saying a word. Can your partner guess before time runs out?

`pantomime` · Acting & Guessing / Social & Creative · offline, one shared phone · rotating individual or team competition · 2–12 players (teams: 4–12; recommended: 4–8) · easy rules, easy/medium/hard scenes · original family-classified English content · resumable, state v1. Artwork direction: a companion raising an imaginary umbrella; no licensed characters. Suggested discovery tags: mime, charades, partner, family, timed. For four players at default settings allow roughly 4–7 minutes; derive other estimates from **turn count × clock**, plus reading/handoffs. A long setup is not a five-minute game.

## What we borrowed, and what we didn't
- [Rules for Charades, University of Maryland-hosted account (2000)](https://www.cs.umd.edu/~nau/misc/charades.html) records one party tradition: teams exchange paper slips, an actor previews one, and teammates guess under a three-minute clock. Lower cumulative time wins in that account. It is an account of informal play, not a universal rulebook.
- [Playworks: Charades Relay](https://www.playworks.org/game-library/charades/) describes a facilitated race in which teams mime a sequence and rotate actors before anyone repeats. This supports rotation as a participation device; simultaneous teams and a running relay don't fit one phone.
- [Warner Bros.: Heads Up!](https://www.warnerbros.com/games-and-apps/heads) describes a digital variant where the **guesser** wears the phone, others clue, and a tilt draws a card. Here the **actor** privately reads the phone. We do not use a forehead screen, sensors, commercial decks, recording, or that product's branding.

These are comparisons, not claims about who invented charades. Bazilo's single designated guesser, schedule for uneven teams, single-scene point system, safe reveal gate, timer policy and English scenes below are house design. No source lists or titles were imported.

## Set up and play
1. Add uniquely named players in the order they want to play. Default: individual, one cycle, 60 seconds, all themes and difficulties. Reset restores these defaults and keeps the roster. Select 1–3 cycles, 30/60/90 seconds, one theme or all, and one difficulty or all. Show projected turns before Start. In team mode assign everyone exactly once to 2–4 teams of at least two, sizes within one. Offer balanced automatic assignment or manual editing in the shell.
2. The handoff screen names the actor and the one eligible guesser. Everyone else watches without giving clues. Pass the phone face down, then let the actor confirm their identity, read privately without a clock, and choose **Start acting** or **Pass**. Starting conceals the text; the actor can put the phone on the table.
3. Mime the scene using hands, face or body; no speech, sounds, mouthing, finger spelling, reading text aloud, or pointing to the answer in the room. No props, standing or physical contact required. The guesser can make unlimited guesses. Accept a paraphrase conveying the main action and any distinguishing twist; “a cart” is not “chasing a runaway shopping cart.” The actor signals acceptance and the actor or a helper taps **Correct** before expiry. Mistaken guesses do not stop the clock. If the group cannot agree, continue until accepted or pass/timeout.
4. Exactly one scene per turn. Correct earns one for the actor (individual) or the acting team; pass or expiry earns zero. Pass is always available to the actor privately or during play, without explanation. No steals, penalties, redraws, bonus for speed, or sudden death. Review the outcome and scores, then advance. After the final turn, all highest scorers share the win, even at zero.

## Rotation and fairness
Individual: each cycle goes once through roster order. The next player, wrapping around, guesses; acting and guessing opportunities are equal, and a two-person game simply alternates roles. Only the actor scores. As in other social guessing games, this relies on good-faith guessing; it is not adversarially enforceable.

Teams alternate in setup order. Within each team rotate actor and next-member guesser in a circle. A cycle lasts as many laps as the largest team has members; each lap gives **every team one turn with exactly one guesser**. Smaller teams may reuse a player but never get an extra scoring opportunity. Rotation continues across cycle boundaries, so no small-team member consistently takes its extra seat. This equalizes attempts and guesser count, not player ability or card difficulty. Choose a single difficulty for a closer match.

## Complete example
Fern (Ana, Ben) and Kite (Cy, Di, Eli) play one cycle, 30 seconds; names in each pair are actor → guesser. A possible shuffled deal:

1. Ana → Ben: “Peeling a long banana.” Ben says “peeling a banana”; Ana accepts. Fern 1, Kite 0.
2. Cy → Di: “Walking an invisible puppy.” Cy passes after reading. 1–0.
3. Ben → Ana: “A sleepy bear stretching.” Time runs out. 1–0.
4. Di → Eli: “Painting a fence post.” Correct. 1–1.
5. Ana → Ben: “Gathering stars in a jar.” Correct. 2–1.
6. Eli → Cy: “A rabbit washing its ears.” Correct. Results: 2–2, joint winners. Six turns, not five; everyone acted at least once.

## Content and replay
`Content.kt` holds 36 authored scenes: everyday life, wildlife, workshop and fantasy, each with three scenes at each of three levels. Easy is one recognizable action, medium adds an object or obstacle, hard combines relationships or a twist. All are tagged FAMILY (editorial classification, not a store age rating). IDs and English text are separate from rules. No proper-name trivia, sexual/drinking challenges, purchased packs or network fetches. Precompute a seeded shuffled bag from the matching pool; exhaust before repeating and never repeat across a bag boundary. A narrow filter can yield just three cards; tell players to broaden it for variety. Replay reuses the setup but takes a new seed.

## Accessibility and integration
Use large named buttons for reveal/start/correct/pass/next; no gesture-only, color-only, sound-only or motion input. Name the actor, guesser and team in text. Offer scalable text, switch control, contrast and reduced motion. Show numerical time and a visible expiry message; sound/haptics are optional shell preferences. Actors can mime seated, ask a helper to operate public controls, or pass. Guessers may speak, sign or use AAC; agree on an input method before the clock. Private reading should be deliberate and support headphones/private assistive output; never auto-announce a secret to the room. This remains a visual mime game, not a claim of full accessibility for every group.

Use the common shell for catalogue, favorites, setup/Party editors, history, settings, and confirmed exit/restart. Store one local session snapshot only on validated start; leave a prior session intact if replacement is cancelled. Home offers Resume, never auto-reveal. Instructions from pause return to pause. Results → replay setup, Explore, or Home. No camera, microphone, accounts, connectivity or framework callbacks in the engine. See [state and recovery](state-machine.md) and [verification scenarios](test-scenarios.md).

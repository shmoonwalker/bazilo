# Pantomime (v2, issue #118)

**Card copy:** Team charades: pick a card for the other team, then act without a word before the sand runs out.

`pantomime` · Acting & Guessing / Social & Creative · offline, one shared phone · 2 or more named teams · 4 or more people · original PEGI 3 English content · resumable, state v2.

## Reference experience: Ada Bazi
Pantomime v2 plays like the Persian party game **ادا بازی (Ada Bazi)** and its web version pantomin.ir. We took its logic and feel, not its words, cards or art:
- **Teams, not players.** You type a name per team, never per person. A round is one performance for every team.
- **The header is the scoreboard.** Team names and scores are always on screen; the team whose turn it is has a highlighted outline.
- **Difficulty sets points and time.** Easy = 3 points and 60 s, medium = 5 points and 70 s, hard = 10 points and 90 s. Cards show this as 1/2/3 stars.
- **Helpers cost a point.** A different word, revealing the topic (so the actor can announce it), or 30 extra seconds each cost −1.
- **Three game types:** choose a topic and difficulty, a random card for experts, and a Speed round of word after word.
- **Ready, then go.** The actor reads the card, taps "Let's go" and the sand starts; a turn ends with a result screen of that turn's points before the next team.
- Board-game editions add a sand timer and cards worth points by difficulty; the successful team adds the card's points.

What we changed for Bazilo, from the owner's own decisions:
- **The opposing team picks the challenge** (the team holding the phone flips three face-down cards and gives one). This is the default "choose" type; "Random" is the expert type.
- **Foul button** for the opposing team.
- A set number of rounds (1–5, default 3), English only, never any drink-related words or pictures.
- No game code or second-phone scoreboard (out of scope).

## Set up
Choose **Make teams** to add and name any number of teams starting at two. Use the plus and minus buttons to change the number and **New name** to roll another team name. Choose **Shuffle us** to enter a roster for this setup. Each team gets at least two people, so the team count cannot exceed half the roster rounded down. Team sizes differ by at most one. Team names are editable. A round gives each team one turn.

The scoreboard scrolls horizontally to show all teams, with the acting team brought into view. Race lanes scroll vertically. The final results show the top three on the podium and list the rest below.

## A turn
Team order follows setup. In turn *n* team *n mod T* acts and the team before it (the one that just acted, holding the phone) picks.

1. **Pick** (type "Pick for the other team"): "Owls pick for Pandas". Three face-down cards, one per difficulty, in random order. Tap to flip; each shows its category picture, stars, the challenge, its points and time. Tap **Give** under one.
2. **Hand the phone** to one actor from the acting team: a full-screen gate in that team's colour. "I'm the actor" opens the card.
3. **Peek**: hold the card to see it (screen readers tap to toggle). Before starting, the actor may ask for a new word (free the first time) or the topic. **Let's go!** starts the sand.
4. **Act** with no words, no sounds, no mouthing, no pointing at the real thing. The actor's own team guesses. The screen shows a big sand timer and the seconds; the last 10 s pulse red and vibrate. The actor can hold the small card to re-read it.
   - **Got it!** scores the card's points (minus helpers) and ends the turn.
   - **Helpers** (−1 each): New word (same difficulty; the first one each turn is free), Topic (shows the category picture and name on screen), +30 s (up to 3 times).
   - **FOUL** (red buzzer, for the opposing team): the turn ends at once and the open card scores 0. Helpers already used still cost.
   - When the sand runs out the turn ends with 0 for the open card.
5. **Result**: "Got it!" with confetti and stars flying to the team's score, or "Foul!" with a red buzzer flash, or "Time's up!". The cards with ✓/✗, the turn's points and helper cost, and a race-track scoreboard where team tokens hop from their old score to the new one. **Next** passes the phone; the team that just acted now picks.

Types:
- **Random cards (experts)**: no pick; the gate deals a random card of a random difficulty.
- **Speed**: 120 s, word after word at random difficulty. Green **Got it!** scores the word and shows the next; red **Skip** moves on with no points. Helpers are off. A foul ends the turn and the open word scores 0; words already guessed keep their points.

## Scoring and end
Turn points = sum of guessed cards' points − helper cost (can be negative). The game ends after the set number of rounds; the podium shows the teams and the final race. Equal top scores share the win.

## Content
`Content.kt`: six categories (Action, Object, Animal, Job, Movie or story, Proverb or sentence), at least 30 cards each (12 easy, 10–11 medium, 8 hard), 181 in all. Original wording, public-domain fairy tales and common sayings only, PEGI 3, nothing about drinks (a test checks a list of banned words). Card ids are part of checkpoint v2: append, never reorder or reuse.

## Look and feel
Built on the shared party-table kit (`app.bazilo.ui.table`): felt panels, team colours and avatars, card backs, the 3D `FlipCard`, `GuessBurst` and `Confetti`, `Podium`, plus new shared pieces added for this game: `SandTimer` (drawn in code), `RaceTrack` (team tokens on lanes), `StarRow` and `StarFlight` (stars flying to a score). Category pictures are drawn in code. Reduced motion turns every animation into an instant change; every control has a spoken label and a target of at least 48 dp.

# Game discovery and catalogue

Issue #4. Bazilo offers **a few games in each category**. Games can be added or removed later without changing the app: each game is its own module registered in one list (see [architecture](../architecture/application-architecture.md)). This page tracks candidates; it is not the approved launch lineup.

## Status by category
Categories: Cards; Acting & Guessing; Bluff & Deduction; Speed & Reaction; Dice & Luck; Strategy & Logic; Social & Creative; Trivia & Words. A game may belong to several categories; empty categories are hidden in the app.

**Prototype** = tested rules and Kotlin logic in [`game-lab/`](../../game-lab/README.md) with a design in [`docs/games/`](../games/). **Candidate** = idea only; each has a prototype issue. #62 candidates without one were held back ([research](strategy-and-speed-candidates.md)).

| Category | Primary games | Also appears | Gap |
|---|---|---|---|
| Cards | Bussen, Horse Race | Twin Spot | — |
| Acting & Guessing | Pantomime, Guess Me | | — |
| Bluff & Deduction | Outsider, Hidden Treasure (prototype) | Mäxchen, Code Crackers | — |
| Speed & Reaction | Time Bomb, Only If I Say (prototype), Twin Spot, Buzz Count | | Twin Spot still a candidate; see [#62 candidates](strategy-and-speed-candidates.md) |
| Dice & Luck | Mäxchen | Horse Race | — |
| Strategy & Logic | Code Crackers (prototype), Last Pebble, Fence Off | | Second prototype needed; see [#62 candidates](strategy-and-speed-candidates.md) |
| Social & Creative | Ridiculous Court, Broken Picture (prototype) | Pantomime, Only If I Say (prototype) | No primary integrated game yet |
| Trivia & Words | Word Categories | Outsider, Time Bomb, Buzz Count | No primary prototype yet |

## Games
| Game | Categories | Concept | Status |
|---|---|---|---|
| Bussen | Cards | Dutch-inspired card predictions and pyramid scoring; points instead of drinking | Integrated (#54), [design](../games/bussen/game-design.md) |
| Pantomime | Acting & Guessing, Social & Creative | Act out private scenes for a guesser or team | Integrated (#53), [design](../games/pantomime/game-design.md) |
| Outsider | Bluff & Deduction, Trivia & Words | Secret-word imposter with clues and a private vote | Integrated (#51), [design](../games/outsider/game-design.md) |
| Time Bomb | Speed & Reaction, Trivia & Words | Hidden fuse; answer a prompt and pass the phone | Integrated (#52), [design](../games/time-bomb/game-design.md) |
| Horse Race | Cards, Dice & Luck | Card-driven race with picks and points, no betting | Prototype (#55), [design](../games/horse-race/game-design.md) |
| Guess Me | Acting & Guessing | Forehead guessing; tilt control with an accessible button alternative | Prototype (#56), [design](../games/guess-me/game-design.md) |
| Hidden Treasure | Bluff & Deduction | Teams bluff about who hides the object; inspired by Iranian Gol Ya Pooch | Prototype (#57), [design](../games/hidden-treasure/game-design.md) |
| Mäxchen | Dice & Luck, Bluff & Deduction | Private dice roll, claim, believe or challenge; lives instead of drinking | Prototype (#58), [design](../games/maexchen/game-design.md) |
| Ridiculous Court | Social & Creative | Humorous accusations, defence and a group verdict | Prototype (#59), [design](../games/ridiculous-court/game-design.md) |
| Broken Picture | Social & Creative | Draw/guess chain where each player sees only the previous item | Prototype (#60), [design](../games/broken-picture/game-design.md) |
| Word Categories | Trivia & Words | Name a word for each category starting with a random letter; inspired by Esm-o Famil / Stadt Land Fluss | Prototype (#61), [design](../games/word-categories/game-design.md) |
| Code Crackers | Strategy & Logic, Bluff & Deduction | Teams deduce a secret code from exact/close clues; inspired by Bulls and Cows | Prototype (#67), [design](../games/code-crackers/game-design.md) |
| Last Pebble | Strategy & Logic | Take 1–3 from a pile; last take loses; variant boards; inspired by Nim | Candidate (#69), [research](strategy-and-speed-candidates.md) |
| Fence Off | Strategy & Logic | Draw lines, close boxes, most boxes wins; inspired by Dots and Boxes | Held back (#62), [research](strategy-and-speed-candidates.md) |
| Only If I Say | Speed & Reaction, Social & Creative | Phone calls actions; obey only with the round's magic phrase; inspired by Simon Says | Prototype (#68), [design](../games/only-if-i-say/game-design.md) |
| Twin Spot | Speed & Reaction, Cards | Tap your zone when a card matches the last; call-out mode; inspired by Snap | Candidate (#70), [research](strategy-and-speed-candidates.md) |
| Buzz Count | Speed & Reaction, Trivia & Words | Count around the circle, replacing numbers by escalating rules; inspired by Fizz buzz | Held back (#62), [research](strategy-and-speed-candidates.md) |

Every game needs original or cleared names, rules text, artwork and content. No drinking or wagering mechanics; use points or lives. English content only for V1.

## Selection criteria
Assess every candidate and record the result in its issue:
1. **Shared-device fit**: works on one phone, with clear handoffs and private moments where needed.
2. **Category balance**: fills an empty or thin category before adding a third game to a full one.
3. **Group size and length**: together the catalogue covers 2–12 players and 5–20 minute games.
4. **Replayability**: content or randomness keeps repeat sessions fresh.
5. **Accessibility**: no gesture, sound or colour is the only way to play.
6. **Effort and risk**: fits the game plug without new shell features; content is original and cleared.
7. **Playtest result**: rules understood unaided and the group wants another round (targets in [requirements](../product/requirements.md)).

## Launch lineup
Proposed: 4–6 polished games at launch, chosen from prototypes and covering at least four categories. The final lineup is decided in #4 after playtesting; more games follow after launch, one module at a time.

International inspiration includes Dutch Bussen/Toepen, Iranian Gol Ya Pooch/Esm-o Famil and German Mäxchen/Stadt Land Fluss. Inspiration is research only: Bazilo uses its own names, rules text and content.

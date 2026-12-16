# Bazilo store listing (English)

Same text for Google Play and the App Store. Character counts include spaces and were checked with Python `len()`.

| Field | Limit | Count |
| --- | --- | --- |
| App name | 30 | 6 |
| App Store subtitle | 30 | 24 |
| Play short description | 80 | 77 |
| Full description | 4000 | 1160 |
| App Store keywords | 100 | 98 |
| App Store promotional text | 170 | 139 |

## App name

Bazilo

## App Store subtitle

Party games on one phone

## Google Play short description

Four party games for one phone: act it out, pass the bomb, find the outsider.

## Full description (Play and App Store)

Bazilo turns one phone into a party. Pick a game, pass the phone around and play together in the same room.

Four games are built in, each with clear rules and quick setup:

• Pantomime – Act out a secret word while your team guesses against the sand timer. Play Classic or Speed, make your own teams or let Bazilo shuffle you.
• Time Bomb – Pass the ticking bomb around the circle. Say an answer to the prompt, hit Pass, and hope it does not go BOOM in your hands.
• Outsider – Everyone but one person knows the secret word. Give clues, then vote in private to find the bluffer.
• Bussen – A card game for the whole table. Guess red or black, higher or lower, turn the pyramid and ride the bus until you get it right.

Add your players once and use them in every game. Name your teams, pick the number of rounds and choose how hard or fast you want to play.

Made for families, friends and game nights:
• One phone, passed around – nobody else needs the app
• 2 or more players (each game shows how many it needs)
• No accounts and no sign-up
• No ads
• Works offline
• Sound, music and vibration can each be turned off

The best stories happen between turns.

## App Store keywords

```
party,charades,pantomime,group,family,friends,word,guess,teams,offline,hot potato,cards,game night
```

Comma-separated, no spaces after commas. The app name and category are indexed already, so they are not repeated.

## App Store promotional text

Pantomime, Time Bomb, Outsider and Bussen in one app. Pass one phone around the room and play together. No accounts, no ads, works offline.

## Category

- App Store: primary **Games**, subcategories **Party** and **Word**. Secondary category (optional): Entertainment.
- Google Play: **Game → Word** (Play has no Party category; Casual or Card are alternatives). Tags: Party, Word, Casual, Multiplayer (local).

## Privacy and ads

- No ads, no accounts, no data collected. Store forms: "Contains ads: No"; App Privacy: "Data Not Collected"; Play Data safety: no data collected or shared.
- No alcohol or drinking references in any text or image.

## Screenshots

Same set and captions for every device folder: `screenshots/iphone-6.9/` (1320 x 2868), `screenshots/ipad-13/` (2064 x 2752), `screenshots/play-phone/` (1080 x 1920). Play feature graphic: `feature-graphic.png` (1024 x 500). All PNG without alpha.

| # | File | Screen | Caption |
| --- | --- | --- | --- |
| 1 | `01-home.png` | Home with all four games | Four party games. One phone. |
| 2 | `02-pantomime-details.png` | Pantomime details | Act it out. Beat the clock. |
| 3 | `03-pantomime-setup.png` | Pantomime setup | Make teams or shuffle us |
| 4 | `04-time-bomb-setup.png` | Time Bomb setup | Pass the bomb before it goes BOOM |
| 5 | `05-outsider-setup.png` | Outsider setup | Who is the outsider? |
| 6 | `06-bussen-setup.png` | Bussen setup | Flip cards. Climb the pyramid. |
| 7 | `07-settings.png` | Settings | Sound, music and vibration: your call |

Rebuild: `./gradlew :composeApp:storeShots` (raw screens into `screenshots/raw/`), then `python3 scripts/store-screenshots.py`.

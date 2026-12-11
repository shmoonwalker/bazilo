# Outsider v2 — Play Brief

Design brief for redesigning **Outsider** around how a group actually plays at a table: visuals first, minimal text, and the phone used only where it beats paper. Follows the [Bussen v2 visual pilot](https://github.com/shmoonwalker/bazilo/issues/101) (PR #106) and builds on the current v1 rules in [game-design.md](game-design.md).

- **Scope:** Design brief only (no code or engine changes yet).
- **Content standard:** Family-friendly, suitable for **PEGI 3**, points only, English only for V1.

---

## 1. How the game is really played at a table

Around a real table, Outsider is a **spoken social game**. People want to look at each other's faces, hear a hesitant clue, and laugh when someone tries to bluff — not tap "next speaker" on a phone ten times a round.

Use the single shared phone **only where it genuinely beats paper**:

1. **Secret role reveal** — deals one shared word and picks one random Outsider cleanly, with no slips of paper, handwriting clues, or moderator sitting out.
2. **Discussion timer** — keeps clues and accusations punchy so talk neither drags nor rushes, while leaving control in the group's hands.
3. **Private voting** — prevents players from peeking at everyone else's pointing finger at the last split-second and tallies counts cleanly without arguments.

Everything else — giving clues around the circle, reading body language, debating who sounded vague, and judging a caught Outsider's final word guess — happens **out loud at the table**.

### Pass-the-phone vs. open-table moments

| Moment | Mode | Who looks | What the phone does |
| :--- | :--- | :--- | :--- |
| **Role handoff & secret card** | **Pass-the-phone (secret)** | One player at a time | Shows a covered handoff, then flips one private card (secret word or Outsider). |
| **Clues & discussion** | **Open-table (everyone looks)** | Everyone (phone flat in the middle) | Shows who speaks first, the theme badge, and a shared countdown timer. No per-speaker tapping. |
| **Ballot handoff & vote** | **Pass-the-phone (secret)** | One player at a time | Shows a covered handoff, then lets the voter tap one suspect avatar privately. |
| **Gather, vote reveal & unmasking** | **Open-table (everyone looks)** | Everyone (phone flat in the middle) | Waits for one tap once the phone is set down, drops vote counts on avatars, and flips the Outsider's card. |
| **Last-chance word guess** *(optional)* | **Open-table (everyone looks)** | Everyone (phone flat in the middle) | Keeps the secret word face-down until the caught Outsider speaks their guess, then flips it for the table to judge. |
| **Round recap & final podium** | **Open-table (everyone looks)** | Everyone (phone flat in the middle) | Shows the secret word, point chips earned, and — after the final round — the podium. |

---

## 2. Flow, screen by screen

Every screen leads with **pictures, avatars, cards, and icons** and keeps on-screen copy to **at most ~8 words** (excluding player names on avatar tiles).

### Screen 1 — Role handoff *(Pass-the-phone, covered)*
- **Purpose:** Make sure the right person holds the phone before their secret card opens.
- **On screen:** Round dots at the top (`● ○ ○`); large coloured player avatar + name; a large face-down plum card with a centred `?` emblem; one primary pill button: `"Show card"`. *(2–3 words)*
- **Players do:** Hand the phone to the named player. Alone, they tap `"Show card"`.

### Screen 2 — Secret card *(Pass-the-phone, secret)*
- **Purpose:** Privately show either the secret word or the Outsider role.
- **On screen:** The card flips face-up in 3D to fill the centre.
  - **Word-holder:** Warm paper card, theme icon + label at top (e.g. `Everyday`), big secret word in the centre (e.g. `Umbrella`), and `"Hide & pass"` button below. *(4 words)*
  - **Outsider:** Distinct plum/pink illustrated card showing a curious companion holding a `?`, theme icon + label at top (`Everyday`), bold `"Outsider"` title + `"Blend in"` sub-label, and `"Hide & pass"` button below. *(6 words)*
- **Players do:** Read silently, keep a straight face, and tap `"Hide & pass"`. The card flips face-down before advancing to the next seat. After the last player hides their card, the app opens Screen 3 automatically.

### Screen 3 — Table & timer *(Open-table, phone in the middle)*
- **Purpose:** Anchor spoken clues and group discussion without tapping after each speaker.
- **On screen:** Top bar with round dots and theme icon + label (`Everyday`). Centre features a large circular countdown ring (`2:00`, or a calm theme medallion when Timer is Off) with a small `+30s` chip. Below the ring sits a `"Bo starts"` pill with the starting player's avatar, beside a compact row of all player avatars in seating order. Bottom primary button: `"Vote"`. *(~6 words)*
- **Players do:** Lay the phone flat in the middle. Starting at the shown player, go around the circle out loud giving one-word or short clues (one lap, or a second lap if the table wants more), then debate freely. Tap the ring to pause/resume or `+30s` for extra talk. Whenever ready — or when the timer rings — anyone taps `"Vote"`.

### Screen 4 — Ballot handoff *(Pass-the-phone, covered)*
- **Purpose:** Hand the phone privately to the next voter so no one peeks at their pick.
- **On screen:** Ballot progress dots (`● ● ○ ○`); large coloured avatar + name of the next voter; a sealed ballot-box illustration; one primary button: `"Open ballot"`. *(3 words)*
- **Players do:** Pass the phone to the named player. Alone, they tap `"Open ballot"`.

### Screen 5 — Secret vote *(Pass-the-phone, secret)*
- **Purpose:** Let the player privately pick who they suspect is the Outsider.
- **On screen:** Small voter avatar + `"Who's the Outsider?"` at top; a 2-column (3-column for 7–10 players) grid of large tappable suspect avatar cards (colour + initial + name; the voter is omitted); bottom primary button `"Vote"` (enabled once one suspect is selected) and a subtle `"Hide"` icon button if someone glances over. *(5 words)*
- **Players do:** Tap one suspect's avatar tile, then tap `"Vote"`. A crisp haptic tick confirms the ballot and immediately covers the screen for the next voter's handoff.

### Screen 6 — Gather & reveal *(Open-table, phone in the middle)*
- **Purpose:** Ensure the phone is back on the table before playing the vote tally and unmasking.
- **On screen:**
  - **6a — Table check:** Phone-on-table illustration, `"Phone in the middle"`, and primary button `"Reveal"`. *(5 words)*
  - **6b — Reveal:** All player avatars arranged on the table. Coloured vote pips animate onto each player with a count badge (totals only — never who voted for whom). Then the spotlight flips the suspect/Outsider card in 3D:
    - **Caught:** Outsider's card flips face-up with a green ✓ badge and `"Caught!"`.
    - **Wrong suspect / Tie:** Accused player flips `"Safe"` (or tied leaders show `"Tie!"`), then the real Outsider flips with `"Escaped!"` and confetti.
    - Bottom action: if caught and **Last-chance guess** is On → `"Guess the word"` (secret word stays hidden!). Otherwise the secret word card flips face-up here, `+1` / `+2` score pills pop onto winners' avatars, and `"Next round"` (or `"Final results"`) appears. *(4–6 words)*
- **Players do:** Set the phone down, tap `"Reveal"`, react together, and tap the bottom button to continue.

### Screen 7 — Last-chance guess *(Open-table, only when Outsider is caught & option is On)*
- **Purpose:** Give a caught Outsider one spoken attempt to name the secret word and steal the round.
- **On screen:** Caught Outsider's big avatar + `"One guess!"` + theme icon; a large face-down word card in the centre labelled `"Show word"`. Once tapped, the card flips in 3D to show the secret word (`Umbrella`) above two large picture buttons: green `✓` `"Got it"` and red `✗` `"Missed"`. *(~7 words)*
- **Players do:** The Outsider says **one** word out loud to the table. Someone taps `"Show word"` to flip the card, the group agrees whether the guess matches, and taps `✓` (Outsider earns `+2`) or `✗` (every word-holder earns `+1`). Points pop onto avatars, then `"Next round"` (or `"Final results"`).

### Screen 8 — End screen *(Open-table, everyone looks)*
- **Purpose:** Celebrate the winners visually and get the group into another round fast.
- **On screen:** Headline (`"Mia wins!"` or `"Shared first!"`), stepped **Podium** with the top 3 avatars, names, and total score pills under a **confetti** burst, compact score rows for players 4th+, and the shell's `"Play again"`, `"Another game"`, and `"Home"` buttons. *(~8 words)*
- **Players do:** Celebrate the winners, then tap `"Play again"` (returns to Setup with the same party and settings), `"Another game"`, or `"Home"`.

---

## 3. Visual and fun ideas

Keep Outsider visually cohesive with Bazilo's Character-Driven brand (plum, pink, lavender, warm paper) and **reuse Bussen v2's tested visual building blocks** so the app feels like one family of table games.

### Secret card & 3D flip
- **Card look:** Reuse Bussen's **3D flip** (`rotationY` with camera perspective) and rounded warm paper face (`CardPaper` `#FFFCF6`) with a patterned plum back carrying the Bazilo mark.
  - **Word-holder face:** Clean paper card, soft theme-icon watermark behind bold high-contrast word typography, and a small corner emblem so it looks like a real tabletop clue card.
  - **Outsider face:** Deep plum card with a pink accent border and a playful abstract companion character holding a `?` (drawn in Compose, matching Bazilo's brand companions — never depicting a real-world stereotype or threatening icon).
- **Feel:** Tap-to-flip (never hold-only, for accessibility), ~340 ms 3D turn + light haptic tick. Tapping `"Hide & pass"` smoothly flips the card back face-down *before* swapping to the next player's handoff so bystanders never see a stray frame. Reduced motion swaps states instantaneously.

### Timer look
- **Circular countdown ring:** Drawn in Compose `Canvas` at the centre of the open-table screen — wide rounded stroke on a soft plum/lavender track that drains smoothly clockwise.
- **Readable escalation without panic:** Calm plum arc → warm amber in the final 30 s → coral pulse in the final 10 s, paired with bold numerals and a pulsing clock icon so colour is never the only signal.
- **Polite finish:** At `0:00`, play a gentle alert chime (`GameEffects.Cue.ALERT`) + vibration and pulse the `"Vote"` button. Never auto-advance or cut someone off mid-sentence. Tapping the ring toggles pause/resume; a subtle `+30s` pill lets the group buy extra debate time.
- **Timer Off:** Replace the ring with a calm static medallion showing the theme illustration so the middle-of-the-table screen still looks intentional and inviting.

### Vote screen with player avatars
- **Tactile avatar grid:** Reuse Bussen's **`BaziloPlayerAvatar`** and Party palette (plum, accent, secondary, and pink for the 4th slot so highlighted cards stay legible).
- **Selection feedback:** Each suspect is a generous rounded tile (≥ 48 dp target) with their coloured circle initial and name. Tapping a tile gives a crisp press scale, thick player-colour border, and a corner checkmark stamp (shape + border, never colour alone).
- **Privacy by design:** The voter's own tile is excluded; progress dots at the top show only how many ballots are in, never running totals.

### Reveal of the Outsider
- **Two-beat table drama (~2 s total, instant with reduced motion):**
  1. **Vote pips drop:** Small coloured vote dots pop onto each suspect's avatar tile in quick succession with a crisp numeral pill (`2`, `1`, `0`). Individual ballots stay secret forever.
  2. **3D card flip unmasking:**
     - **Caught:** Spotlight ring + green glow (`verdict(true)` + `VerdictBadge` ✓) + `"Caught!"` stamp. If Last-chance guess is Off, confetti fires immediately and the word card flips face-up. If On, hold the confetti and keep the word card face-down until the guess is judged!
     - **Wrong suspect:** The most-voted innocent flips first with a brief red shake (`verdict(false)`) and `"Safe"` badge; 400 ms later the true Outsider's tile flips in 3D with a pink/plum spotlight, `"Escaped!"`, and a **confetti** burst.
     - **Tie:** A `"Tie!"` pill bounces between the tied leaders, then the true Outsider flips out of the lineup with `"Escaped!"` and **confetti**.
- **Score pop:** After the outcome is settled, `+1` or `+2` chips pop briefly beside the winning avatars so everyone absorbs the score without reading a table.

### End screen
- **Stepped podium + confetti:** Reuse Bussen's **`Podium`** and **`Confetti`** directly inside `GameUi.Results(session)`:
  - Top 3 players stand on rounded vertical blocks tinted in their **player colour**, with large avatars and names on top and score pills on each block (1st place tallest in the middle; joint 1st renders equal-height tall blocks).
  - Players ranked 4th and below list cleanly in compact avatar rows underneath.
  - Plays cleanly inside the existing shell `ResultsScreen` (`GameResult.Ranking`), with zero changes required to the shell navigation.

### Reusable pieces from Bussen v2

| Bussen v2 piece | Where Outsider v2 uses it |
| :--- | :--- |
| **Player colours & `BaziloPlayerAvatar`** | Handoff headers, "Who starts" badge, avatar vote grid, reveal lineup, and podium blocks. |
| **3D card flip** (`PlayingCard` `rotationY` + `CardPaper` / plum back) | Secret word/Outsider card flip, unmasking flip on Reveal, and secret word reveal on Last-chance guess. |
| **Glow, shake & `VerdictBadge` (✓ / ✗)** | Caught vs. wrong-suspect reveal beats, and `Got it` / `Missed` feedback on Last-chance guess. |
| **`Confetti`** | Outsider escape, winning a Last-chance guess, catching the Outsider (when guess is Off or missed), and the final Podium. |
| **`Podium`** | End screen top-3 celebration with score pills (replacing Bussen's tries pills). |
| **`reducedMotion()` helper** | Instant swaps with no flip, shake, or confetti when the OS prefers reduced motion. |

---

## 4. Player count and options

### Player count
- **Minimum:** `3` players *(2 players cannot form a bluffing group or meaningful vote)*.
- **Maximum:** `10` players *(fits cleanly on a 3-column avatar vote grid; beyond 10, passing one phone twice per round drags down pacing)*.
- **Recommended:** `4–7` players *(fast handoffs, rich clue contrast, lively table talk)*.

### Options (keep only what changes how the game feels)

| Option | Values | Default | Why it stays |
| :--- | :--- | :--- | :--- |
| **Rounds** | `1` – `5` | **`3`** | Sets session length: quick ~4 min teaser (`1`), standard ~12 min match (`3`), or full ~20 min evening game (`5`). |
| **Timer** | `Off`, `1 min`, `2 min`, `3 min` | **`2 min`** | Directly shapes table tension — `1 min` is brisk and frantic, `2 min` keeps debate snappy, `Off` suits relaxed groups. |
| **Last-chance guess** | `On`, `Off` | **`On`** | Transforms clue strategy: when `On`, word-holders cannot give overly obvious clues because a caught Outsider can still steal the round; `Off` is simpler for younger kids or first rounds. |
| **Theme** | `Mix`, `Everyday`, `Outdoors`, `Making` | **`Mix`** | `Mix` gives variety out of the box (and prevents repeats across 5 rounds); specific packs let families match the mood. |
| **Words** | `Easy`, `Tricky` | **`Easy`** | Concrete familiar words (`Umbrella`, `Acorn`) keep PEGI 3 play accessible; `Tricky` (`Headwind`, `Stencil`) sharpens play for older groups. |

### Options deliberately removed from v1
- **Clue laps (`1` vs `2`):** Removed as a phone setting. Because clues happen out loud on the open-table screen without per-speaker tapping, the group simply goes around once — or twice if they feel like it — before tapping `"Vote"`.

---

## 5. Edge cases

### Tie in the vote
- **Rule:** No second ballot or runoff. A tie for the highest vote count means **the Outsider escapes** and earns **`+2`** points (word-holders earn `0`), even if the Outsider is one of the tied players.
- **Why:** Passing one phone around a second time stalls table energy; knowing a split lets the bluffer slip away makes open-table persuasion matter.
- **Visuals:** On Screen 6b, tied leaders show a `"Tie!"` pill, then the true Outsider flips in 3D with `"Escaped!"` and confetti.

### The Outsider guesses the word
- **When caught (`Last-chance guess = On`):**
  1. Screen 6b reveals who the Outsider is **without flipping the secret word**.
  2. Screen 7 gives the Outsider **one spoken guess** out loud to the table.
  3. The table taps `"Show word"` to flip the secret word card face-up and decides together whether the guess counts (plurals, minor inflections, or clearly identical words are the table's call).
  4. **Got it (`✓`):** Outsider steals the round for **`+2`** points; word-holders earn `0`.
  5. **Missed (`✗`):** Word-holders win the round for **`+1`** point each; Outsider earns `0`.
- **When the Outsider escaped (wrong suspect or tie):** They already earned `+2`, so Screen 7 is skipped and the secret word flips face-up right away on Screen 6b.
- **Accidental slip during clues/discussion:** The phone does not record or judge speech. If a word-holder accidentally says the secret word aloud (or someone accidentally glances at a card), anyone can open **Pause → Redo round** to void the round (`0` points) and deal a fresh word and Outsider.

### Someone leaves mid-game
- **Stepping away briefly:** Open **Pause** — any open secret card or ballot immediately covers, the timer pauses, and play resumes cleanly when they return.
- **Leaving for good (`Pause → Remove player`):**
  - Remove the player from the active roster for the rest of the match (their points earned in *completed* rounds can remain on the final scoreboard with a subtle muted label, or they drop cleanly from active turns).
  - **If ≥ 3 players remain and the removal happens mid-round:** Always **void the current round (`0` points) and deal a fresh round** with the remaining players. Voiding unconditionally avoids leaking whether the departing player was the Outsider, avoids a 0-Outsider round, and keeps vote math clean.
  - **If ≥ 3 players remain and the removal happens between rounds (on Screen 6b/7):** Simply deal the next round without the removed player.
  - **If fewer than 3 players remain:** End the game cleanly and go straight to Screen 8 (Podium) using the scores accumulated so far.

---

## 6. Out of scope for V1

- **Multi-device, online, or local-network play** — strictly one shared phone, offline-first.
- **Multiple Outsiders** (e.g. 2 Outsiders for 8–10 players) or extra hidden roles (decoy word / Undercover / moderator) — stick to one Outsider per round.
- **Mid-discussion interrupt button** for the Outsider to stop the clock and guess early — keep the guess as a clean post-capture beat.
- **Open-table "3-2-1 point" voting mode** — one clear secret ballot flow avoids rules branching.
- **Custom word decks or player-typed words** — use curated offline PEGI 3 English packs only.
- **Additional languages** — English only for V1.
- **Adding a new player mid-game** — start a fresh game from Setup to add someone; removing a leaver covers mid-game departures.
- **Microphone listening, voiceover, or automated clue grading** — clues and guesses stay purely human and social.
- **Mature packs, forfeits, or side penalties** — PEGI 3 family-safe content and points only.
- **Cross-session player stats or accounts** — no accounts or backend in V1.
- **Extracting shared visual components from `games/bussen` into `:ui`** — engineering follow-up when Outsider v2 implementation starts.

---

## UX, accessibility & privacy baseline

To stay aligned with Bussen v2 and Bazilo's shell contract:

- **Privacy shield:** `secretOnScreen()` is `true` only on Screen 2 (Secret card) and Screen 5 (Secret vote). Pausing, backgrounding, or switching apps immediately covers secrets and drops unconfirmed ballot selections; secrets never enter checkpoints as open screens, logs, or public accessibility announcements.
- **Accessible by default:** 48 dp minimum tap targets; colour is never the only signal (initials + names, distinct illustrations for Word vs. Outsider, `✓`/`✗` shapes, shrinking numerals on the timer); tap-to-flip rather than hold-only; full light/dark theme, large-text, and `reducedMotion()` support.
- **Word pool depth (implementation note):** Expanding each theme/difficulty pack beyond v1's 5 words is recommended during v2 implementation so repeated matches stay fresh, while keeping every word strictly English and PEGI 3.

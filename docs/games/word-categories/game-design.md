# Word Categories

One phone draws a letter and a short list of categories. Everyone races to name a fitting English word for each category that starts with that letter. When the timer ends—or someone taps **Stop**—answers are entered seat by seat, the table judges disputes, and points land for unique and shared valid words. Highest total wins. Points only—no drinks, bets or money.

**Working name:** “Word Categories” is a descriptive working title and may need ordinary trademark and catalogue clearance before release; do not treat it as cleared branding. Folder / module id remains ASCII `word-categories`. Do not ship commercial names such as Scattergories, Stadt Land Fluss, or Esm-o Famil as product branding.

## Catalogue and setup

- ID `word-categories`; category Trivia & Words (primary); tags: categories, letter, timer, group-judgement, points, pass-and-play. Offline, one phone, points only (no drinking, betting, wagering or money). English, Everyone/Teen-safe family content. State version 1; resumable.
- **Players:** 2–12 (best 3–8). **Length:** about 10–20 minutes on defaults (estimate, not measured). **Difficulty:** easy to learn; hard letters and niche categories raise the bar.
- One phone. Shared writing board for the letter, categories and timer; pass-the-phone gates while seats enter answers; shared judge board afterward. Named seats, large category labels, text—not colour alone.
- Required: distinct stable player IDs and distinct display names (case-insensitive). Settings and roster freeze on start. Fresh host-supplied seed per session.

### Settings

| Setting | Default | Range | Notes |
|---|---|---|---|
| Rounds | 3 | 1–5 | Cumulative points; final **Ranking**. |
| Categories | 6 | 4–8 | Drawn without replacement from the bundled English classic pack each round. |
| Timer | 60 s | 30–180 s | Writing window after the letter is revealed. Host supplies monotonic `nowMs`. |
| Stop early | On | On / Off | **On:** any seat may tap **Stop** once they believe they have filled every category (classic “Stop!”). **Off:** only the timer ends writing. |
| Easy letters | On | On / Off | **On:** draw from A–Z excluding **Q**, **X** and **Z**. **Off:** full A–Z. Used letters are not redrawn until the pool is exhausted within a session. |

Reset rules to these defaults without replacing the roster. Show selections and player count before Start. No mid-session rule, seat or score editing.

## How to play

1. **Reveal.** The phone shows the round number. Tap **Open** to draw the letter and category set from the session seed and start the writing timer. Ready time before Open does not count.
2. **Write.** Everyone works at once—paper, notes app, or spoken drafts. The shared screen shows only the letter, the category list and the remaining time. When the timer hits zero, writing ends. If Stop early is on, any seat may tap **Stop** to end writing immediately.
3. **Enter answers.** Pass the covered phone to each seat in roster order. That seat opens the gate, types one answer per category (or leaves a field blank), then hides and passes on. Answers stay off the public board until judging.
4. **Judge.** For each category in order, the table sees every seat’s answer. Tap any answer that the group rejects (wrong letter, off-category, nonsense, or late invention). Confirm once per category. Scoring is automatic after confirm:
   - **2** — valid and unique among the accepted answers this category
   - **1** — valid and shared with at least one other accepted answer (comparison is trimmed, case-insensitive)
   - **0** — blank or rejected
5. **Next round.** Show the round’s points, then repeat through the configured rounds with a fresh letter and category draw.
6. **Finish.** Highest cumulative score wins; joint leaders share first in the Ranking. Replay returns to setup with a new seed on confirmed start.

Answers must start with the round letter (case-insensitive). Leading spaces are ignored. The engine does not spell-check English; disputes are social and resolved on the judge board.

## Complete example: one short round

Ada, Bea and Cy; rounds **1**, categories **4**, timer **60 s**, Stop early **on**, easy letters **on**, seed `1` in the lab.

| Step | What happens |
|---|---|
| Open | Letter **W**; categories Food, Movie or show, Country, Object |
| Write | Group writes; Ada taps **Stop** |
| Enter | Ada: Waffles / Wonder Woman / Wales / Wheel · Bea: Waffles / WandaVision / Wales / Window · Cy: Wrap / Wall-E / _(blank)_ / Wheel |
| Judge Food | All accepted → Ada & Bea share **Waffles** (1 each), Cy unique **Wrap** (2) |
| Judge Movie | All accepted → each unique (2): Wonder Woman / WandaVision / Wall-E |
| Judge Country | Cy blank (0); Ada & Bea share **Wales** (1 each) |
| Judge Object | All accepted → Ada & Cy share **Wheel** (1 each), Bea unique **Window** (2) |

Round totals: Ada 1+2+1+1 = **5**, Bea 1+2+1+2 = **6**, Cy 2+2+0+1 = **5**. Bea wins.

*(Letter and categories for seed `1` are locked by the Park–Miller stream in the lab.)*

## Research and originality

**Inspiration only:** the international “categories with one letter” tradition—German/Dutch **Stadt Land Fluss**, Iranian **Esm-o Famil** (اسم فامیل), and English parlour **Categories** / Guggenheim. Confirmed against public sources (retrieved **2026-12-08**):

| Claim in research notes | Check | Source |
|---|---|---|
| Players agree categories; one shared starting letter; fill every column; first finished may call Stop, or a fixed timer ends writing | Confirmed | [Wikipedia: Stadt, Land, Fluss](https://de.wikipedia.org/wiki/Stadt,_Land,_Fluss) (fetched 2026-12-08); [Wikipedia: Categories (word game)](https://en.wikipedia.org/wiki/Categories_(word_game)) (fetched 2026-12-08) |
| Classic German columns include Stadt, Land, Fluss plus Name, Tier, Beruf, etc.; scoring often 20 unique / 10 different / 5 shared / 0 blank | Confirmed | Same German Wikipedia; [Wikibooks: Stadt-Land-Fluss](https://de.wikibooks.org/wiki/Spiele:_Stadt-Land-Fluss) (fetched 2026-12-08) |
| Persian Esm-o Famil: letter + columns such as first name, surname, city, country, animal, fruit; Stop; unique vs shared scoring | Confirmed | [Building Brains Together — Persian Games Part 2](https://www.buildingbrains.ca/blog/traditional-persian-games-part-2) (fetched 2026-12-08); encyclopedic note in [دانشنامه فرهنگ مردم ایران](https://lib.eshia.ir/12294/2/92) (fetched 2026-12-08) |
| English Categories: timed writing; unique answers worth more than shared; commercial Scattergories / Facts in Five are later products | Confirmed | English Wikipedia *Categories (word game)* citing Brandreth (1986) and noting Scattergories (1988) as a commercial reimplementation |

These are evidence of a widespread folk tradition, not proof of a single inventor or a licence to copy any commercial product’s wording, lists, dice, timers or artwork. Bazilo does **not** copy Scattergories, Kategorum, Stadt Land Fluss Extreme, or any app’s category packs.

**Bazilo’s own rules** (design choices): phone-drawn letter and category subset from an **original English** pack; configurable timer with optional Stop; pass-the-phone answer entry; table reject-then-confirm judging; compact **2 / 1 / 0** scoring (not the classic 20/10/5 ladder); easy-letter pool; cumulative multi-round ranking; no drinking, wagering or money.

## Privacy

- Answer-entry screens are a deliberate open after a covered handoff. Pause, background and restore always land on a covered pass gate—never on another seat’s live answers mid-entry.
- Until judging, other seats’ answers stay off the public writing board. Checkpoints can reconstruct answers; they are private recovery data, never logs or shareable transcripts.
- Do not auto-speak answers while the phone is being handed over.

## Accessibility

- Writing may use paper, typing, speech-to-text or a helper entering with consent. Stop and Confirm are large labeled controls; timer expiry is announced as text, not sound alone.
- Category and letter are always shown as text. Rejected answers keep a visible “rejected” state—not colour alone.
- Large targets, scalable type, predictable focus, reduced motion and high contrast supported. Theme and muted effects do not change rules.
- If someone cannot type, another player may enter their spoken answers with consent, or the group picks another game.

## Open rule questions

1. Keep compact **2 / 1 / 0** scoring, or offer a classic **20 / 10 / 5** mode after playtests?
2. Is default **60 s** long enough for eight categories, or should the default scale with category count?
3. Should easy-letters also drop **U** / **Y**, or stay at Q/X/Z only?
4. Final trademark / catalogue check for the working title “Word Categories” before lock.

See [state machine](state-machine.md) and [test scenarios](test-scenarios.md).

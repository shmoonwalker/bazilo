# Broken Picture

One shared phone starts a prompt, then the circle alternates **draw** and **guess**. Each seat sees only the previous contribution. At the end the group flips through the whole chain and laughs at how the picture broke. NoScore—no drinks, bets or money.

**Catalogue proposal:** `broken-picture` · Social & Creative · draw/guess chain, pass-the-phone, reveal · 3–12 people (recommend 4–8), one shared phone · easy to learn · roughly 8–20 minutes at defaults (estimate, not measured) · English, Everyone / Teen-safe family content · offline and resumable, state version 1. Artwork direction: an abstract torn sketchbook page beside large readable prompts; no licensed character or commercial draw-and-guess branding. **Working name — still needs trademark / clearance review before release.**

## What informed these rules?

Tradition notes in the catalogue describe a draw/guess chain where each player sees only the previous item. Checked sources (retrieved **2026-12-09**):

| Claim in research notes | Check | Source |
|---|---|---|
| Whispered message chains accumulate comic error (“telephone” / “broken telephone”) | Confirmed as a widespread children’s party tradition | [Wikipedia: Telephone (game)](https://en.wikipedia.org/wiki/Telephone_(game)) (fetched 2026-12-09) |
| Victorian “Russian Scandal” already describes sequential retelling and distortion | Confirmed in a published 1890 lecture extract | [Pitt Rivers Museum — Russian Scandal drawing game](https://web.prm.ox.ac.uk/rpr/index.php/article-index/12-articles/686-russian-scandal-drawing-game.html) (fetched 2026-12-09); Phrases.org.uk on earlier “Russian Scandal” / later UK name (fetched 2026-12-09) |
| Modern party products alternate sketch → guess → sketch in a pass-along book | Confirmed as a commercial draw-and-guess framing (inspiration only) | [Wikipedia: Telestrations](https://en.wikipedia.org/wiki/Telestrations) (fetched 2026-12-09) |

These are evidence of play conventions, not proof of a single inventor or governing ruleset. Bazilo does **not** copy any product’s wording, card lists, timers, scoring tables, artwork, software or branded names (including Telestrations, Gartic Phone and similar apps).

**Bazilo’s own rules** (design choices): one shared phone (not simultaneous sketchbooks); a seeded English prompt starts each chain; seats alternate draw and text-guess; each private seat sees only the previous link; host-paced (no engine fuse); progressive public reveal; **NoScore** entertainment finish matching the architecture note for this game; original family prompts only; strokes stored as normalized serializable marks for a headless lab and later canvas UI.

## Set up the circle

1. Select the current roster or edit it. Use distinct names and stable IDs (**3–12** players). Seat everyone so the phone can pass face-down between private turns.
2. Defaults: **1** chain (round). Choose **1–3** rounds. Reset restores that default without deleting the roster. Drawing and guessing are host-paced; optional spoken timers are a shell preference outside the rule logic.
3. No teams. Party team assignments from other games do not apply; the engine rejects a nonempty team list.
4. Start snapshots the choices. The seed shuffles the prompt pack (Park–Miller, Bussen pattern) and picks a starting seat so later rounds rotate fairly. Ready / handoff time never scores anyone.

### Settings

| Setting | Default | Range | Notes |
|---|---|---|---|
| Rounds | 1 | 1–3 | Each round is one full chain of length = player count, starting from a fresh seeded prompt. |

Lab canvas limits (fixed, not player settings): at most **16** strokes per drawing, **24** marks per stroke, marks in **0..1** normalized coordinates; guesses **1–80** trimmed characters. Empty drawings and blank guesses are rejected.

## Play one round

1. **Handoff.** The phone names the next seat and stays covered until that person opens it.
2. **First seat (draw).** Opens the gate, reads the private prompt, draws with strokes (or a lab placeholder stroke list), then covers and passes.
3. **Next seat (guess).** Opens, sees **only** the previous drawing, writes a short English guess, covers and passes.
4. **Continue.** Alternate draw ↔ guess through the roster once (chain length = player count). Odd counts end on a drawing; even counts end on a guess—both are fine for a NoScore reveal.
5. **Reveal.** The table walks the chain in order: original prompt, then each drawing or guess. Tap **Next** after each link. Secrets from unfinished private turns never appear here.
6. **More rounds or finish.** After the last reveal link of a non-final round, the next round’s first handoff begins with a new prompt and the next starter. After the last round, **RESULTS** with **NoScore** (no winners list). Replay returns to setup with the same options and a fresh seed on confirmed start.

Role rotation: for round `r`, starter = `(startOffset + r) mod n`; seat for chain link `i` = `(starter + i) mod n`.

## Full example: three players, one round

Ada, Bo and Cy; rounds **1**; seed `0` (analyst example). The seed deals prompt **“A robot watering flowers”** to Ada. Ada draws a simple stroke path. Bo guesses **“garden bot”**. Cy draws from that guess. Reveal shows prompt → Ada’s drawing → Bo’s guess → Cy’s drawing. Results: NoScore.

## Content, privacy and accessibility

`Content.kt` holds an original English pack of **at least forty** everyday / silly prompts. Family wording only. No adult mode, drinking challenges, wagering, money or trademarked character prompts.

- Private draw/guess screens open only after a covered handoff. Pause, background and restore always land on a covered pass gate—never on a live prompt, live drawing pad or guess field.
- Prior chain links stay hidden from later seats until the public reveal. Checkpoints can reconstruct strokes and guesses; they are private recovery data, never logs or shareable transcripts.
- Use large labeled **Open**, **Submit**, **Next**, **Pause** and **Resume**. Scalable text, consistent focus order and named announcements for a screen reader. Drawing is one input path; a helper may enter strokes or a short text-described placeholder with consent. Never rely on colour alone. No mandatory sound, flash or haptic. See [state and integration contract](state-machine.md) and [test scenarios](test-scenarios.md).

## Open questions (playtest)

- Should a later revision add optional light scoring (favorite drawing / favorite guess), or keep NoScore forever?
- Is ending on a drawing for odd groups fine, or should an extra pass force a final guess?
- Working title clearance before any store listing.

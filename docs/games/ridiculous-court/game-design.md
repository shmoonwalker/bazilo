# Ridiculous Court

A shared-phone improv trial: the phone deals a silly charge, names a **defendant** and a **prosecutor**, both plead out loud, then the rest of the circle cast private **guilty / not guilty** ballots. Points only—no drinks, bets or money.

**Catalogue proposal:** `ridiculous-court` · Social & Creative · roles, improv pleas, private jury vote · 3–12 people (recommend 4–8), one shared phone with pass-the-phone ballots · easy to learn · roughly 10–20 minutes at defaults (estimate, not measured) · English, Everyone / Teen-safe family content · offline and resumable, state version 1. Artwork direction: an abstract gavel and oversized charge sheet beside large role labels; no licensed character or commercial courtroom-app branding. **Working name — still needs trademark / clearance review before release.**

## What informed these rules?

Tradition notes in the catalogue describe a humorous accusation, a defence, a prosecutor and a group verdict. Checked sources (retrieved **2026-12-08**):

| Claim in research notes | Check | Source |
|---|---|---|
| Educational / party “mock trial” assigns prosecutor, defence and a deciding jury or judge | Confirmed as a broad tradition | [Wikipedia: Mock trial](https://en.wikipedia.org/wiki/Mock_trial) (fetched 2026-12-08) |
| Phone party games run absurd charges with short prosecution then defence pleas and a jury vote | Confirmed as a common digital party framing (inspiration only) | [Partizo — Objection!](https://partizo.app/en/games/objection) (fetched 2026-12-08); [PartyDen — The Courtroom](https://partyden.app/blog/the-courtroom-party-game) (fetched 2026-12-08) |
| Informal party “tribunal” improv with invented crimes and a funny verdict | Confirmed as a no-equipment parlour pattern | [Ludorules — Le Tribunal Loufoque](https://ludorules.com/jeux/le-tribunal) (fetched 2026-12-08) |

These are evidence of play conventions, not proof of a single inventor or governing ruleset. Bazilo does **not** copy any site’s wording, graphics, software, timers, objection mechanics or branded names.

**Bazilo’s own rules** (design choices): one shared phone; seeded charge deck and fair role rotation; public case brief then oral prosecution and defence (host-paced, no engine timer); private pass-the-phone jury ballots; simple plurality verdict with ties awarding nobody; points for the winning side; configurable case count; original English family charges only.

## Set up the circle

1. Select the current roster or edit it. Use distinct names and stable IDs (**3–12** players). Seat everyone so they can hear pleas; the phone is passed only for private jury votes.
2. Defaults: **6** cases. Choose **3–12** cases. Reset restores that default without deleting the roster. Speeches are host-paced (no engine fuse); optional spoken timers are a shell preference outside the rule logic.
3. No teams. Party team assignments from other games do not apply; the engine rejects a nonempty team list.
4. Start snapshots the choices. The seed shuffles the charge deck (Park–Miller, Bussen pattern) and picks a starting defendant offset so roles rotate fairly. Ready time never scores anyone.

### Settings

| Setting | Default | Range | Notes |
|---|---|---|---|
| Cases | 6 | 3–12 | Number of trials in the session. |

## Play one case

1. **Case brief (public).** The phone shows the charge plus who is **Defendant** and who is **Prosecutor**. Everyone else is the jury. Tap **Next** when the room has heard the charge.
2. **Prosecution.** The prosecutor argues that the defendant is guilty of the silly charge. Speak out loud; when the plea is done, that seat taps **Next**.
3. **Defence.** The defendant answers. Tap **Next** when finished.
4. **Jury vote (private).** Cover the phone and pass it to each juror in roster order. That seat opens the gate, chooses **Guilty** or **Not guilty**, then covers and passes on. Defendant and prosecutor do not vote on their own case.
5. **Verdict.** The phone shows the tally (counts only—never who voted which way on the public board) and awards **1 point** to the prosecutor on a guilty majority, or **1 point** to the defendant on a not-guilty majority. An exact tie awards nobody. Tap **Next** for the next case, or finish after the last case.
6. **Finish.** Highest points win. Show **all** tied leaders. Replay returns to setup with the same options and a fresh seed on confirmed start.

Role rotation: for case `i`, defendant = `(start + i) mod n`; prosecutor = `(defendant + 1) mod n`. With `cases == n`, everyone is defendant once and prosecutor once.

## Full example: three players, three cases

Ada, Bo and Cy; cases **3**; seed `1` (analyst example). Case 1 names Ada defendant, Bo prosecutor, charge **“Giving life advice to houseplants”**. Bo pleads, Ada answers, Cy alone votes **Not guilty**. Verdict: not guilty → Ada +1. Later cases continue; final standings depend on the seeded charges and ballots recorded in the lab suite.

## Content, privacy and accessibility

`Content.kt` holds an original English pack of **at least forty** silly everyday charges. Family wording only. No adult mode, drinking challenges, wagering, money or real-world criminal framing.

- Private ballot screens are a deliberate open after a covered handoff. Pause, background and restore always land on a covered pass gate—never on a live ballot choice list mid-vote.
- Individual ballots are omitted from the public verdict board; only Guilty / Not guilty counts appear. Checkpoints can reconstruct ballots; they are private recovery data, never logs or shareable transcripts.
- Use large labeled **Next**, **Guilty**, **Not guilty**, **Pause** and **Resume**. Scalable text, consistent focus order and named announcements for a screen reader. Never rely on colour alone for the verdict. No mandatory sound, flash or haptic. See [state and integration contract](state-machine.md) and [test scenarios](test-scenarios.md).

## Open questions (playtest)

- Should ties award both sides 0 forever, or let a rotating “judge” break ties?
- Is host-paced speech enough, or should Standard / Relaxed fuses return in a later revision?
- Working title clearance before any store listing.

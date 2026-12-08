# Bazilo V1 — Screen inventory

Issue #2 implementation baseline. All layouts remain subject to the selected visual identity; no Figma or additional web prototype required.

| ID | Screen / presentation | Required content and actions | States / requirements |
|---|---|---|---|
| S01 | Home / tab | Brand header, settings, resume, game finder, featured, categories, recent | First launch, returning, active session; FR-01,10,13,14 |
| S02 | Explore / tab | Search, categories, filters, game cards | All games, filtered, no results; FR-02–04 |
| S03 | Category / browse | Title, relevant game cards, filters | Empty category hidden from discovery; FR-03 |
| S04 | Search / browse | Query, results, clear search, filters | Empty query, matching, no matches; FR-04 |
| S05 | Filters / sheet | Count, duration, difficulty, category, format; apply/reset | Draft, applied, no matches; FR-04 |
| S06 | Game details / focused | Cover, name, summary, count, duration, difficulty, format, favorite, instructions, start | Valid game, missing game, incompatible current group hint; FR-05,09 |
| S07 | Instructions / focused or sheet | Objective, steps, examples, winning condition; back or setup | Entry from details or pause; FR-05 |
| S08 | Game setup / focused | Roster or count, team options, game-specific settings, reset defaults, start | Defaults, invalid count/settings, valid, replacement confirmation; FR-06–08,13 |
| S09 | Player editor / focused or sheet | Add, edit, remove, identifiers, save/return | Empty roster, duplicate/blank name, valid; FR-07 |
| S10 | Team editor / focused | Names, colors, assignments, balance, move, done | Unassigned, invalid, balanced, valid uneven where supported; FR-08 |
| S11 | Gameplay / full screen | Game-specific content, turn/score/timer where applicable, pause | Playing, safe pass/reveal, interruption; FR-11–13 |
| S12 | Pause / overlay or safe screen | Resume, rules, restart, save and exit / exit | Confirmation, unsupported save; FR-05,13 |
| S13 | Results / focused | Outcome, scores/winners if relevant, replay, another game, home | Completed, tie, cooperative/no-score outcome; FR-13 |
| S14 | Party / tab | Current roster, team summary, active game, reset group | Empty, populated, active session; FR-07,08,13 |
| S15 | Library / tab | Favorites, recently played, resume shortcut if applicable, clear history | Empty, populated; FR-09,10,13 |
| S16 | Game finder / focused | Group size required or prefilled, optional time/format/difficulty, surprise action | Default, incomplete, valid; FR-14 |
| S17 | Recommendations / focused | Ranked compatible cards, reasons, edit preferences | Matches, no exact match, no compatible games; FR-14 |
| S18 | Settings / focused | Light/dark/system, sound, vibration, privacy and ad choices, clear history/reset local data, app info | Persisted values, destructive confirmation; FR-12,15 |

S03/S04 may share Explore list implementation; S05/S07/S09/S12 presentation can adapt by device. IDs are design references, not a requirement for separate Kotlin classes.

## Shared states and copy
- No favorites: “Save games you love” + Explore games.
- No history: “Your played games will appear here” + Find a game.
- No players: “Who's playing?” + Add player; no mandatory name collection for anonymous games.
- No search match: “No games match these filters” + Clear filters; preserve query unless explicitly cleared.
- No recommendation: explain which soft preferences can change; never relax player count silently.
- Invalid setup: show specific minimum/maximum or rule conflict; retain input and guide to fix.
- Existing unfinished game: “Start a new game? This replaces your saved game.” Cancel or Replace and start.
- Corrupt save: explain resume unavailable; discard explicitly and return to Home.
- Missing artwork: accessible placeholder, not a broken image; unavailable game: return to catalogue.
- No connection banner for offline core experience.

## Cross-screen quality
Both themes, scalable text, accessible touch targets and labels, visible focus, non-color identifiers, reduced motion, visual alternatives to sound, no hidden information in pause/background snapshots. Respect safe areas and keyboard; support portrait by default. Game-specific landscape is optional.

## Implementation handoff
Issue #8 owns reusable components; #9 covers S01–05; #10 covers S09,10,14,15; #11 covers S06–08,11–13; #12 covers S16–18. Individual gameplay remains game-module scope; only shared host/pause/result contract belongs to shell. All 15 FRs map to screens or shared offline behavior.

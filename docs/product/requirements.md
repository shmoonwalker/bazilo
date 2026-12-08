# Bazilo V1 — Product requirements

## Vision
Bring groups together using one phone, without physical games or internet. Support real interactive mechanics, not merely prompts. Primary audience: friends, couples, families, travelers and party hosts. No mandatory account or onboarding.

## Requirements and acceptance criteria
P0 = foundation; P1 = still required for V1, after foundation.

| ID | Priority | Requirement | Acceptance |
|---|---|---|---|
| FR-01 | P0 | Home: featured games, categories, game finder, recent games, resume and settings | First launch opens useful offline home; empty sections hidden |
| FR-02 | P0 | Catalogue: all published games, artwork, name, summary, count, duration | Each game appears once in All Games and opens details |
| FR-03 | P0 | Categories: multiple categories per game; hide empty categories | Category results match metadata |
| FR-04 | P1 | Search case-insensitively by name, tags and description; combine/reset filters by count, duration, difficulty, category and format | Incompatible counts excluded; empty results explained |
| FR-05 | P0 | Details and instructions: objective, rules, examples, count, duration, difficulty, start | New players can learn rules; experienced players can skip; rules available during play |
| FR-06 | P0 | Game-specific settings: defaults, validation, reset, persist in session | Invalid settings cannot start; modules define supported options |
| FR-07 | P0 | Add/edit/remove players, local identifiers and colors; reuse current group | No accounts; clear identity; validate count; optional names where not required |
| FR-08 | P0 | Create teams, assign names/colors, manual and balanced automatic assignment | No duplicate team membership; validate game constraints |
| FR-09 | P1 | Add/remove favorites across screens; local persistence | Library updates immediately and survives restart |
| FR-10 | P1 | Record actual gameplay starts; unique recent games ordered by time; clear history | Viewing details does not create history; replay moves entry to top |
| FR-11 | P0 | All core features and bundled games work offline | Airplane-mode launch, discovery, setup, play and save succeed |
| FR-12 | P1 | Global sound and vibration controls; local persistence | Disabled effects stop; essential cues have visual alternatives |
| FR-13 | P0 | Pause/resume, restart, exit, safe checkpoints, background handling | Restore players, settings, score and round; protect secrets; confirm destructive actions |
| FR-14 | P1 | Offline rule-based recommendations by count, duration, format, difficulty; surprise option | Hard constraints never violated; explain matches and no-result alternatives |
| FR-15 | P1 | Light, dark and system theme; persistent selection | Theme changes preserve navigation and game state |

## Shared gameplay
Discover → details → optional instructions → setup → gameplay → results → replay or next game. Pause menu and safe checkpoint recovery. Proposed one resumable session at a time; confirm replacement. Each game may have different screens, rules and pause semantics.

## Game metadata
Stable ID, name, short/full description, artwork, categories, tags, minimum/maximum/recommended players, duration, difficulty, format, interaction mode, instructions, settings, content classification, cultural origin if applicable, state version and resume capability.

## Data
Bundle game definitions and assets. Persist preferences, favorites, history, current group/teams and active session locally. No unnecessary permissions. No personal data transmission except by the ad SDK, only as the user's consent allows (see Monetization). Provide local reset and history clearing.

## Quality targets (proposed)
Cold launch within 3 s, catalogue within 500 ms after init, search within 300 ms, smooth animations where practical. Accessible controls, contrast, scalable text, reduced motion, non-color cues, alternatives to gestures/audio. Support Android/iOS phone sizes; OS minimums TBD. Independent game logic tests and physical-device verification.

## Release gate
All 15 requirements accepted; 4–6 polished games proposed, exact lineup TBD; offline tests, interruption recovery, accessibility, Android/iOS builds, group playtesting and licensing/privacy/store review complete. No known blocking defects. Proposed playtest goals: simple game starts within 30 seconds; 90% start unaided; 80% understand rules; 70% willing to play again; satisfaction 4/5. These are targets, not measured outcomes.

## Language and monetization
English only for V1. Free with ads: a full-screen ad may appear after a game's results (at most every 2nd finished game, at least 4 minutes apart, never in the first session). Optional rewarded ads are planned after V1, once there is bonus content to unlock. Never during gameplay, setup, pause or private (secret) phases. Offline, no ads load and nothing is blocked. Ads require a consent flow where legally needed, a privacy policy and store privacy declarations.

## Out of scope
Accounts, cloud sync, permanent saved groups, online/local multiplayer rooms, remote matchmaking, tournaments, user-created packs, advanced statistics, additional languages and backend infrastructure. No real-money wagering or explicit drinking challenges; use points/lives instead.

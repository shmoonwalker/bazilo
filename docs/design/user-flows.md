# Bazilo V1 — Core user journeys

Issue #3 implementation baseline. Each journey includes entry, success, exit and recovery. No branding assumptions.

## J01 First launch and discovery
Entry: install/open in airplane mode or connected.
Flow: Home → featured/category/Explore → details → optional instructions → setup → play.
Success: first playable session without account or mandatory onboarding.
Exit: back from details restores originating list; cancel setup returns to details.
Error/interruption: missing game returns to list; invalid setup retains draft; background before start does not create recent entry.

## J02 Returning group and favorites
Entry: Home recent or Library favorite/recent.
Flow: details → setup prefilled with current compatible roster → settings → start.
Success: no re-entry of names unless group changed; favorite toggles propagate.
Exit: return to origin with list state preserved.
Error/interruption: stale game reference explained; incompatible roster prompts edit, not silent removal; active save replacement requires confirmation.

## J03 Undecided group
Entry: Home game finder.
Flow: prefill current group count if available → choose count and optional preferences → ranked matches with reasons → details → setup.
Success: every match satisfies hard player-count constraints; surprise selects only compatible game.
Exit: edit preferences or return Home; retain finder draft within flow.
Error/interruption: no exact match offers relaxing soft preferences; no compatible games explains limitation, never silently changes group size. No internet required.

## J04 Players, teams and game setup
Entry: Party or game setup.
Flow: add/edit/remove roster → choose team mode if supported → manual assignment or balance → configure game rules → validate → start.
Success: valid roster/settings snapshotted at start; shared group reusable; game module owns validation.
Exit: Party edits persist when confirmed; cancel setup abandons game-specific draft without deleting current roster. Explicitly confirm destructive group reset.
Error/interruption: blank/ambiguous names, unassigned/duplicate team members and game constraints produce inline guidance. Unsupported team mode hidden. Existing paused game snapshot unchanged by roster edits.

## J05 Gameplay and interruptions
Entry: validated start or valid saved session.
Flow: gameplay → safe checkpoint → pause → resume / rules / restart / save and exit.
Success: restore game-specific state, score, round, settings, roster and timer according to rules.
Exit: save and return Home when supported; unsupported save requires explicit exit warning; restart confirms state loss.
Error/interruption: system back opens pause; app background or process loss restores last valid checkpoint; hidden information covered until safe reveal; corrupt or incompatible state explains failure and offers explicit discard. No silent replacement of an existing saved game.

## J06 Completion and next game
Entry: game reports completion.
Flow: results → Play again (setup with previous configuration) / Another game (Explore) / Home.
Success: active session cleared only after completion recorded; recent history already recorded at start, no duplicate record.
Exit: back from results returns to safe discovery screen, not completed gameplay.
Error/interruption: ties/cooperative/no-score games show appropriate outcome; if completion interrupted, restore completed outcome or last valid checkpoint according to module contract; no duplicate completion side effects.

## J07 Settings and local data
Entry: Home settings or relevant in-game pause controls.
Flow: select system/light/dark, toggle sound/haptics, optionally clear history or reset local data.
Success: preferences apply and persist; no game state loss from theme changes.
Exit: return to caller.
Error/interruption: destructive reset requires explicit confirmation and explains impact including current save; cancel leaves data unchanged. No account or network dependency.

## Review scenarios
- Two-player first-time group in airplane mode; find compatible game and start.
- Eight-player returning group; balance teams, play, then choose another game without re-entering names.
- Search/filter no results; clear and recover.
- Pause hidden-information game; background app, reopen and resume without revealing secrets.
- Browse another game while a save exists; cancel replacement and verify save remains.
- Change theme and audio while paused; resume intact.
- Finish a game, replay with adjusted settings, confirm history stays unique.

Target: simple game start within 30 seconds; validate with actual groups later. These are design requirements, not completed usability tests.

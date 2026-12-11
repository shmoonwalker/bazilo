# Pantomime verification (v2)

## Automated
`games/pantomime/src/commonTest`:
- **PantomimeRulesTest**: content (≥30 cards per category over all three levels, unique ids and texts, no drink-related words); 3/5/10 points and 60/70/90 s; the team holding the phone picks one card per level for the next team; Got it scores and roles swap; the deadline is exact; helpers (free first new word, −1 topic, −1 +30 s, at most 3) and their cost on a failed turn; foul ends the turn with the open card at 0; Speed scores every guessed word, Skip scores none, helpers refused, a foul keeps guessed words; Random deals at the gate; the game ends after the set rounds with the top teams winning; same seed same deal, no repeats; stale and illegal moves; pause and restore keep card, time and helpers; PICK restores face down; v1 and broken saves rejected; finished saves restore to the end.
- **PantomimeGameTest**: named teams with no players are a valid setup, players are refused; a tap after the deadline ends the turn; pause flushes time and no time passes while saved; a full game through `SessionService` ends in a team ranking; a v1 envelope loads as Incompatible.

`core`: **SetupValidationTest.teamsOnlyGamesTakeNamedTeamsAndNoPlayers**.

`composeApp`: **SetupIsolationTest** (the player-leak bug: after Bussen, Pantomime's setup has no players and fresh fun team names; Play again keeps Pantomime's own teams).

Desktop play-throughs (`composeApp/src/jvmTest`, `./gradlew :composeApp:recordPlaythroughs`):
- `pantomime`: 3 teams, 1 round. Hard card picked and guessed; new word, topic, pause/resume, foul; an easy card whose sand runs out; podium.
- `pantomime-rush`: Speed, 2 teams, 1 round. Got it, Skip, time up; then a foul that keeps guessed words; podium.

## By hand on a phone
1. A party of first-timers: can each team pick, hand over and act without reading the rules?
2. Background the app while acting, reopen: the gate shows, the same card comes back with the same time.
3. Screen reader: the hold-to-peek card toggles with a tap; the sand timer speaks the seconds; Foul and Got it are named.
4. Reduced motion: no flips, bursts or hops; every state still readable.
5. Vibration off: the last ten seconds still pulse red.

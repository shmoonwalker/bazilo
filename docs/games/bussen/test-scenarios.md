# Bussen verification (v2)

Engine tests are `games/bussen/src/commonTest/.../BussenRulesTest.kt`, plug tests `BussenGameTest.kt`; they run on the Android host, iOS simulator and desktop JVM targets. Inputs and seeds are fixed; no timer, file system, network or UI.

## Automated
- `documentedExample`: seed 1 reproduces the two-seat example in the game design: every deal card and result, pyramid values 3/2/2/1/1/1, Bea keeping her seven and five, Ada playing two nines and picking Bea for 4 asks, Bea riding alone on one try.
- `deckScaling`: decks for 2, 8, 9, 10, 11, 13 and 30 players and the 3- and 5-row boundaries; a fresh view holds 52 × decks cards.
- `everyTableSizePlaysToTheEnd`: 2, 8, 9, 13 and 30 players with default, all-hard and all-small rules play to the end. Every transition is checked independently: card conservation, the judged result against the hand’s earlier cards, the flipped slot and its value, holders choosing in seat order, Play taking every card of that rank, Keep leaving the hand alone, the picked target and its asks, riders = most cards in seat order, bus references, crash and try counting.
- `theDealAsksFourRoundsInSeatOrder`, `rainbowIsASuitGuess`, `colourAndEqualRanks` (equal rank wrong on higher/lower and inside/outside, equal bounds, ace high), `rowValuesCountFromTheBottom`, `easyTurnsTheTopFirstAndHardTheBottom`.
- `matchesAreAChoiceResolvedInSeatOrder`: FLIP is refused while a choice is open; PICK needs a real target and may be the player themselves; asks = value × cards. `keptCardsStayAndCountForTheBus`: keeping everything leaves 4 cards per hand and everyone rides.
- `aMatchTakesEveryEqualRankAcrossDecks`: a 13-player (two-deck) game where one hand plays two identical cards on one flip.
- `busRidersMostCardsTiesAndEmptyHands`: a tie rides one after another; all hands empty skips the bus.
- `classicBusStartsOverAndCountsTries`, `hardBusAsksTheFourQuestionsInTurn` (questions 1, 2, 3, 4, 1 for a bus of 5; no start card; any miss restarts).
- `checkpointsRoundTripAtEveryStep` (including every pending Play/Keep and target choice), `oldAndCorruptCheckpointsFail` (a v1 save, a v2 version, wrong game, unknown or impossible moves and targets, invalid rules, duplicate IDs, malformed or extra JSON), `sameSeedSameGame` (including extreme seeds), `setupValidationAndDefaults`, `staleAndUnsupportedMovesAreRejected`.
- Plug: a full game ends `Completed(NoScore)` with `secretOnScreen()` false throughout; settings reach the engine; pause/checkpoint/restore through `SessionService` returns the same table; a v1 checkpoint is rejected; 2 and 30 players valid, 1 and 31 invalid; metadata and instructions use none of the banned words (drinking words and points).
- Desktop recordings (`./gradlew :composeApp:recordPlaythroughs`): `bussen` (3 players, defaults with a bus of 3: deal with the suit buttons, Play/Keep, a target pick, a bus restart, end) and `bussen-12-hard` (12 players, 5 rows, Hard order, Hard bus).

## Device checks (not automated)
1. Phone flat on a table with 4–8 people: are the cards readable from across the table, is the turn obvious, do picture buttons need their labels?
2. Screen reader and large text: every card is spoken (“Queen of hearts”, “face down”), the banner says who hands out how many, the try counter is announced.
3. System reduced motion: every change is instant, nothing slides, shakes or bursts, and every result is still visible.
4. 20–30 players: the table list scrolls to the current player, hands stay readable, nothing clips.
5. Background and kill mid-deal, mid-pyramid and on a crashed bus: resume shows the same table. An old v1 save offers discard.
6. Dark theme and both pyramid orders and bus modes on a real device.

# Last Pebble acceptance scenarios

Run `KOTLIN_HOME=<2.5.0 CLI> game-lab/test.sh`. `TestsKt` reports five scenario groups and an assertion count. Assertions are plain Kotlin checks; exceptions fail the suite.

1. Setup accepts two players and 3/12-player teams, rejects bad counts, best-of values, duplicate boards, IDs/names and malformed partitions. Caller collection mutation cannot change the session.
2. Full games cover every board across nine seeds with twelve players, same-seed byte-identical replay, round-trip after every move, exact majority scoring, final winners and post-final rejection.
3. Illegal pile/count/actor/round/turn/phase and paused moves leave state unchanged. Mid-game pause, repeated pause, restore, resume and alternating starters are checked.
4. Variants check take-four, independent piles, no-repeat rejection and its terminal exception, captain rotation and advisor round 2.
5. Corruption checks wrong game/version/config, every move field, pause type, unknown fields, missing fields, malformed and oversized JSON.

`LastPebblePlugTest` exercises all six handles through SessionService, persistence, resumed play and Completed(Winners). It separately exercises team mapping and invalid team-less large groups.

## Required group/device tests (not claimed complete)

- Give rules to first-time groups of 2, 6 and 12; observe unaided learning, length and requests to replay. Ask whether it felt too mathsy or one expert dominated.
- Play again once the base pattern is known; compare four boards, advisor on/off and best of 3/5. Confirm the no-repeat exception is understood before it happens.
- On Android and iOS, check large text, screen readers, focus navigation, reduced motion and labelled targets. Pause/background/kill/relaunch mid-turn and at results; verify same captain, piles and score.
- Airplane mode throughout. Confirm ads cannot interrupt a decision. A name/trademark review is still required before release.

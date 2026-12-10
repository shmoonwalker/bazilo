# Twin Spot acceptance scenarios

`TestsKt` reports six scenario groups and an assertion count via `game-lab/test.sh` with Kotlin CLI 2.5.0.

1. Setup: 2–4 individuals, twelve-player teams, invalid counts/partitions/names/settings and Call-out without Hold. Caller roster mutation is detached.
2. Full sessions: all three paces, both comparison depths, five seeds including Int extremes. Count exactly four match opportunities, score all correctly, checkpoint/restore every card to an identical paused view, resume on a new clock, compare deterministic replay and reject final moves.
3. Arbitration: reverse batch order, earliest timestamp, exact tie by cyclic priority, same-time separate batches, one penalty per side for false slaps, repeated attempts rejected.
4. Illegal commands and timing: all command phases/modes, wrong cards, IDs, empty/duplicate taps, timestamps outside window, backwards clocks, exact deadline, delayed frames, pause/checkpoint at expiry, repeated pause, reduced remaining duration, full Relaxed duration and untimed Hold.
5. Call-out: referee positive and negative scoring, No call progression, two-back matches, pause/restore and completion; touch and wrong referee commands rejected.
6. Corruption: required fields, discriminator/version/phase, config, elapsed range, unknown/duplicate/unsorted attempts, future/negative offsets, excessive outcomes and malformed/oversized JSON.

`TwinSpotPlugTest` exercises SessionService persistence, all six handles and Completed(Ranking), plus team mapping/large-group validation.

## Device and group gates (not executed by host tests)

- Android and iOS hardware: inject/record simultaneous contacts on all zones, including exact timestamps, reversed callback order, batched historical events and touches just before/at/after deadline. Convert native event time to the same monotonic clock as tick. Drain the queue before advancing its watermark. Confirm measured winner agrees with the engine across refresh rates; do not claim device fairness from unit tests.
- Pause/background/process death with pending taps and milliseconds remaining; resume the same shape/history, preserved attempts and exact remaining duration. Stale pre-pause events must not claim the resumed card.
- Two, three and four zone layouts on small phones and large-text settings; twelve-player teams for reach, sightlines and operator rotation. One device only, airplane mode.
- Reduced-motion preference: static replacement, no flash. Test screen readers/switch input in Hold/Call-out, shape-plus-word comprehension, high contrast and no audio.
- First-time groups explain Previous vs Two back, exact ties, false-slap penalties and No call unaided. Measure actual duration, perceived scoring delay, referee disputes, fairness and desire to replay. Name clearance remains a release gate.

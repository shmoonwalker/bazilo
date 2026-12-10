# Broken Picture — test scenarios

Automated host suite: `game-lab/broken-picture/test/Tests.kt` (`main`, package `app.bazilo.games.brokenpicture`). Device and group playtests stay manual.

## Automated (lab)

1. **Setup validation** — Accept 3–12 distinct players and rounds 1–3. Reject too few/many seats, blank or duplicate IDs/names, rounds out of range, and roster mutation after start (engine holds a snapshot).
2. **Documented example** — Seed `1`, three players, one round: known prompt, Ada draws, Bo guesses, Cy draws; reveal order and final NoScore match the design note; twin sessions stay bit-identical.
3. **Pause / restore covers secrets** — Mid-private draw or guess: `pause` and `restore` land on COVERED with prompt/drawing/guess hidden; wrong `resume` actor rejected; correct resume restores the private pad; checkpoint round-trips.
4. **Corrupt saves** — Reject wrong `game`/`version`, truncated JSON, oversized payload, illegal rules, and broken event journals.
5. **Replay determinism** — For every player count 3–12 and seeds `{Int.MIN_VALUE, -1, 0, 1, 42, Int.MAX_VALUE}`, two sessions with the same scripted submits share checkpoints through RESULTS.
6. **Drawing / guess guards** — Reject empty drawings, too many strokes/marks, out-of-range coordinates, blank guesses, overlong guesses, SUBMIT of the wrong kind, and NEXT before submit.

## Integration and group acceptance (manual; not claimed as executed)

1. Airplane mode: open details, configure four players, start. No account or permission.
2. Pass the phone face-down between seats; confirm each drawer sees only the prompt or prior guess, and each guesser sees only the prior drawing.
3. During a private pad use Back, lock and background. Resume must open on a cover, not a live secret. Kill mid-write: only a valid old or new checkpoint appears.
4. Play with larger text and a screen reader; a helper may enter strokes. All controls operable without colour-only cues.
5. Reveal the chain aloud; confirm NoScore results and that the group wants another round.
6. Playtest default one round with 4–8 players: can the group explain “only the previous item” unaided?

# Ridiculous Court — verification scenarios

## Executable common Kotlin checks

The runner invokes `app.bazilo.games.ridiculouscourt.TestsKt.main()` on JVM (top-level `main()` in `Tests.kt`); all assertions are plain Kotlin `check`. Engine/test sources need kotlinx.serialization JSON and its compiler plugin. No UI, sleeping, wall clock, SDK or network fixtures.

- **Setup validation:** accept 3 and 12 players, cases 3–12. Reject roster size 2 or 13; blank/duplicate IDs or names; cases outside range; nonempty teams. Mutating the caller’s roster after start must not change the live roster.
- **Documented example:** three seats, three cases, seed `1` reproduces the first charge, roles and a single-juror not-guilty path that awards the defendant; twin engines stay byte-identical through the path.
- **Illegal moves / interruptions:** reject out-of-turn/stale moves; pause and restore cover ballot choices; wrong resume actor rejected; mid-ballot checkpoints resume to the same seat; corrupt/oversize/wrong game/version journals rejected.
- **Pause / restore covers secrets:** LIVE ballots never appear on a restored view until `resume`; `checkpoint` after pause equals restore payload; RESULTS remain uncovered.
- **Seed determinism / replay matrix:** every player count 3–12 × seeds `{Int.MIN_VALUE, -1, 0, 5, 42, Int.MAX_VALUE}` completes a full session with identical twin checkpoints; different seed differs; reject post-final moves.
- **Content:** at least 40 original charges; unique stable IDs; nonblank family text.

## Integration and group acceptance (manual; not claimed as executed)

1. Airplane mode: open details, configure three players, start. No account or permission.
2. Place the phone so all can hear pleas; confirm text is always readable with voice off.
3. During a private ballot use Back, lock and background. Resume must land covered. Kill mid-write: only a valid old or new checkpoint appears.
4. Play with larger text and a screen reader. All controls operable without motion or hearing; verdict counts not colour-alone.
5. Honour-system pleas: confirm the room understands that speeches are social and only ballots are recorded.
6. Playtest default 6 cases with 4–8 players: can the group explain roles unaided, and do they want another round?

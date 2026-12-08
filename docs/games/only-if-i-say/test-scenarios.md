# Only If I Say — verification scenarios

## Executable common Kotlin checks

The runner invokes `app.bazilo.games.onlyifisay.TestsKt.main()` on JVM (top-level `main()` in `Tests.kt`); all assertions are plain Kotlin `check`. Engine/test sources need kotlinx.serialization JSON and its compiler plugin. No UI, sleeping, wall clock, SDK or network fixtures.

- **Full game to Completed (`fullGame`):** play every card for a small roster through show → advance/tick → confirmMarks; reach FINISHED with a Ranking of fewest marks; joint winners when tied.
- **Illegal moves rejected (`illegalMoves`):** out-of-phase show/advance/confirm/resume; wrong card index; negative clock; unknown mark IDs; confirm outside MARKING; advance after expiry already settled; teams nonempty; roster size 2 or 13; blank/duplicate names; cards outside 8–24.
- **Checkpoint → restore mid-game (`timing`, `independentForks`):** pause or checkpoint a LIVE card; restore yields PAUSED (or MARKING if the sample expired); resume recovers remaining fuse; continue to the same eventual mark ledger. READY, PAUSED, MARKING and FINISHED round-trip. Live receiver unchanged by `checkpoint`.
- **Pause / resume (`timing`):** pause freezes remaining milliseconds; ticks while paused do nothing; resume at a new clock origin; pause on the deadline yields MARKING rather than a resurrected fuse.
- **Seed determinism (`contentAndDraws`):** identical seed → identical phrase sequence, action IDs, real/trick flags and fuse lengths; different seed → different plan; deck exhausts without immediate repeat across refill.
- **Content (`contentAndDraws`):** at least 40 actions; every action has nonblank standing and seated text; unique stable IDs; magic phrases nonblank and distinct; family classification.
- **Corrupt saves (`corruptSaves`):** malformed, oversized, truncated JSON; wrong game/version; LIVE on disk; invalid phase; bad mark IDs; overfull ledger; READY with pending fuse; PAUSED with illegal remaining time.

## Integration and group acceptance (manual; not claimed as executed)

1. Airplane mode: open details, configure three players, start. No account or permission.
2. Place the phone face-up so all can read; play Standard, then Relaxed, then Tap. Confirm text is always readable with voice off.
3. During a LIVE card use Back, lock and background. Resume must not burn offscreen time. Kill mid-write: only a valid old or new checkpoint appears.
4. Prefer seated wording; play seated with larger text and a screen reader. All controls operable without motion or hearing.
5. Honour-system disputes: confirm that Who slipped? accepts zero marks and that nobody is eliminated.
6. Playtest default 12 cards with 4–10 players: can the group explain the magic phrase unaided, and do they want another round?

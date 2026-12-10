# Game logic lab

Playable rule prototypes for [initial collection research](https://github.com/shmoonwalker/bazilo/issues/18), not a launch decision or a mobile application. Start with a rulebook; its companion state machine describes the Kotlin boundary and its test scenarios distinguish automated checks from device and group playtests.

- [Only If I Say](../docs/games/only-if-i-say/game-design.md) — phone calls actions; obey only with the round’s magic phrase; marks instead of elimination.
- [Code Crackers](../docs/games/code-crackers/game-design.md) — rotating setter, shared exact/close clue log, optional app-set co-op code.
- [Horse Race](../docs/games/horse-race/game-design.md) — suit-horses advance from the stock; private picks; points, no betting.
- [Mäxchen](../docs/games/maexchen/game-design.md) — private dice roll, claim, believe or challenge; lives instead of drinking.
- [Hidden Treasure](../docs/games/hidden-treasure/game-design.md) — teams stash and guess who holds the object; Empty/Treasure calls; points, no wagering.
- [Guess Me](../docs/games/guess-me/game-design.md) — forehead guessing; Correct/Pass with accessible buttons; timed turns.
- [Word Categories](../docs/games/word-categories/game-design.md) — random letter and categories, timer, group judging; points instead of drinking.
- [Ridiculous Court](../docs/games/ridiculous-court/game-design.md) — silly charges, oral pleas, private jury ballots; points, no betting.
- [Broken Picture](../docs/games/broken-picture/game-design.md) — draw/guess chain; each seat sees only the previous item; NoScore reveal.

Integrated games live in `games/<id>` (Outsider: [`games/outsider`](../games/outsider), Time Bomb: [`games/time-bomb`](../games/time-bomb), Pantomime: [`games/pantomime`](../games/pantomime), Bussen: [`games/bussen`](../games/bussen)).

- [Last Pebble](../docs/games/last-pebble/game-design.md) — misère take-away, rotating boards, two sides and best-of scoring.
- [Twin Spot](../docs/games/twin-spot/game-design.md) — shape-and-name matching, timestamped zones and referee call-out mode.

## Run the host suites

Use Bash, JDK 21, `curl`, `sha256sum` or `shasum`, and the unpacked [Kotlin CLI 2.5.0 distribution](https://github.com/JetBrains/kotlin/releases/tag/v2.5.0) (zip SHA-256 `eed3e0c994d7588d27f74e80c5623a97118006d78ed2c5bb756af97903815a27`). Point `KOTLIN_HOME` to its `kotlinc` directory containing `bin/` and `lib/`. From the repository root:

```sh
export KOTLIN_HOME=/absolute/path/to/kotlinc
./game-lab/test.sh
```

`JAVA_HOME` should point to JDK 21 if this isn't the system default. The script compiles each game's source and tests separately with the distribution's serialization plugin, then runs its named suite. A failed assertion exits nonzero. Its only external library is Kotlinx Serialization JSON 1.13.0 and its core runtime, used to exercise real persistent state. First use downloads two checksum-pinned JVM jars from Maven Central into `BAZILO_TEST_CACHE` (default `~/.cache/bazilo-game-lab`, or under `XDG_CACHE_HOME`). Further runs need no network. These are **lab tool versions**, not proposed changes to the application's version catalog; the Kotlin version matches the app's (`gradle/libs.versions.toml`). No wrapper, Android/iOS SDK, signing keys or backend is needed.

## Moving a reviewed candidate into the app

The [foundation work](https://github.com/shmoonwalker/bazilo/pull/31) supplies the platform projects and a core identifier, not a callable registry, session contract or game host in the revision inspected (`f49b523`). Do not register these candidates automatically. `src/` is common-compatible Kotlin; `test/` uses `check` and a host entry point so it runs before shared test infrastructure exists. Each directory is independent: no game imports another, and there is no shared gameplay engine.

Once the [application contract](../docs/architecture/application-architecture.md) is available, move accepted source and original content together to that game's `commonMain`, split the executable checks into `commonTest` cases, and run them on the agreed Kotlin/serialization versions and targets. Write a thin adapter around the existing game-specific start/action/view/checkpoint functions. Keep metadata, setup validation, accessible controls and result mapping consistent with the linked rulebook; map Party IDs once rather than linking a running session to a mutable roster. The host supplies fresh seeds, foreground monotonic time, local atomic persistence, and privacy covers. Never put a checkpoint, seed, private prompt or raw ballot into public UI state or logs. A versioned checkpoint is a private recovery format, not a shareable game transcript.

Before release, verify OS task-switcher privacy, process death/restore, accessible controls, real-device timing and whether groups want another round. Host tests establish rules and recovery semantics; they cannot establish those outcomes.

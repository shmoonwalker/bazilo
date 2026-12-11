# Bazilo

**The best stories happen between turns.**

Bazilo is an offline-first social gaming app for Android and iOS. Friends, couples and groups can play interactive games without physical cards, boards, accounts or internet access.

## V1
A shared-device game catalogue with a few games in each category, discovery, configurable games, local players and teams, favorites, history, pause/resume, smart offline recommendations, audio/haptics, and light/dark themes.

## Project workspace
- [Product requirements](docs/product/requirements.md)
- [Roadmap](docs/product/roadmap.md)
- [Decisions](docs/product/decisions.md)
- [Game catalogue](docs/research/game-catalogue.md)
- [Market research](docs/research/market-research.md)
- [Application design](docs/design/application-design.md)
- [Brand identity](docs/design/brand-identity.md)
- [Logo and app icon](docs/design/logo-exploration/README.md)
- [Game designs](docs/games/) and [game logic lab](game-lab/README.md)
- [Application architecture](docs/architecture/application-architecture.md)
- [CI/CD and release plan](docs/deployment/ci-cd.md)
- [Publisher accounts and business details](docs/release/publisher-accounts.md)
- [Toolchain and project setup](docs/development/toolchain.md)
- [Issues](https://github.com/shmoonwalker/bazilo/issues)
- [Milestones](https://github.com/shmoonwalker/bazilo/milestones)

## Technical direction
Kotlin Multiplatform and Compose Multiplatform; local persistence; modular game logic; GitHub Actions for builds and testing. No backend for V1.

## See the app without a phone
The shared modules also build for the desktop JVM, for testing only (nothing desktop-specific ships). Scripted play-throughs tap through every game the way a person would, with fixed seeds and the test clock:

```sh
./gradlew :composeApp:recordPlaythroughs
```

This writes `composeApp/build/recordings/<flow>/frame-*.png` (one frame per 50 ms), named key steps in `<flow>/keyframes/`, and `<flow>.mp4` plus a small `<flow>.gif` when `ffmpeg` is installed. Flows: `outsider`, `time-bomb`, `pantomime`, `bussen`, `bussen-12-hard` (12 players, Hard settings, dark theme), `shell-tour` and `shell-tour-dark`. Add `--tests "*PlaythroughTest.bussen*"` to record only some flows. `./gradlew :composeApp:jvmTest` plays the same scripts without recording. `./gradlew :composeApp:run` opens the app in a phone-sized window with fresh data. In CI, the `playthroughs` job runs only when started by hand (Actions, CI, Run workflow) and uploads the `playthroughs` artifact.

## Android release

Open **Actions → Android release → Run workflow** to build a signed `.aab` (artifact `bazilo-release-aab`) for Google Play. One-time key and secret setup: [docs/development/android-release.md](docs/development/android-release.md).

## iOS release

To upload a release, open **Actions → iOS release → Run workflow**. Add these repository secrets first: `ASC_KEY_ID`, `ASC_ISSUER_ID`, and `ASC_KEY_P8` (the full App Store Connect API key text). The workflow runs only when manually dispatched and uses automatic signing for the registered `app.bazilo` bundle ID. The project is configured for team `2249VS9777`.

Local runs require an **Apple Silicon Mac**, Xcode selected with `xcode-select`, JDK 21, and an Apple developer account signed in to Xcode. Intel Macs cannot run the Kotlin/Native iOS compiler. From the repository root, run:

```sh
scripts/ios-release.sh
```

The script archives the Release app and exports/uploads it to App Store Connect. Before retrying an upload that Apple rejected or that already consumed a build number, increment `CURRENT_PROJECT_VERSION` in `iosApp/Configuration/Config.xcconfig`.

## Status
M04 technical foundation: the Kotlin/Compose Multiplatform app builds for Android and iOS with CI and shows one placeholder screen. Four candidate games exist as tested rule prototypes in `game-lab/`. Next: design system, core contracts, persistence and the app shell. English only; free with ads.

Private commercial project. No open-source license granted.

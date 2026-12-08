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

## Status
M04 technical foundation: the Kotlin/Compose Multiplatform app builds for Android and iOS with CI and shows one placeholder screen. Four candidate games exist as tested rule prototypes in `game-lab/`. Next: design system, core contracts, persistence and the app shell. English only; free with ads.

Private commercial project. No open-source license granted.

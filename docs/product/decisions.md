# Product decisions

## Confirmed
- Working name: Bazilo (formal clearance pending).
- Social gaming platform, not a drinking-game-only app.
- One shared phone; offline-first V1; no accounts or backend required.
- All fifteen selected features are release scope.
- Build application shell first, then independent game modules.
- Android and iOS using Kotlin Multiplatform / Compose as technical direction.
- Private repository; GitHub as primary project workspace.
- No AGENTS.md or CONTRIBUTING.md needed; Figma optional, not required.
- Plan CI/CD now; activate build workflows when Gradle project exists; add store distribution when credentials and builds are ready.

## Proposed / pending
- Home, Explore, Party, Library navigation.
- Final logo and app icon remain scoped to issue #6; the visual identity, light/dark palettes and typography are finalized in the brand identity specification.
- 4–6 launch games; final lineup, mechanics and player ranges TBD.
- One active saved session; 20 unique recent games.
- Local persistence library, OS minimums, signing IDs, language and pricing TBD.
- Trademark/domain clearance, store compliance and commercial validation pending.

Record new decisions here with rationale and date.

## Official visual identity — 2026-12-07

- The user selected **Option D — Character Driven** after reviewing the interactive brand exploration.
- Use expressive abstract companions, plum/pink/lavender colors, soft asymmetric shapes and a welcoming, non-childish voice as the direction for further refinement.
- The user subsequently requested finalization as the official identity. The approved visual system is specified in [brand identity](../design/brand-identity.md) and [design tokens](../design/design-tokens.json). This does not initialize production implementation. Final logo and app icon remain scoped to issue #6.
- Keep the other five exploration concepts available for reference. See [brand exploration](../design/brand-exploration.md).

## Proposed application architecture — 2026-12-07

Proposed in issue #16; awaiting user approval. See [application architecture](../architecture/application-architecture.md).
- Modules: `:androidApp` (Android entry point, required by AGP 9), `:composeApp` and pure-Kotlin `:core` at #13; `:ui` (design system, #8), `:data` (persistence) and one `:games:<id>` per game added when needed. Base package and Android applicationId `app.bazilo`.
- Games are pure state-machine engines behind one contract, registered in a static compile-time list; no reflection or dynamic loading.
- Persistence: kotlinx-serialization JSON with typed androidx DataStore, one file per concern (preferences, library, party, session). Rationale: data is tiny; SQLDelight/Room add schema and codegen without benefit.
- DI: manual constructor injection via one app container; no DI framework. Rationale: ~10 objects; keeps startup and tests simple.
- Incompatible saved state (changed `stateVersion`) is discarded with explanation; no migrations in V1.

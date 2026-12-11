# Product decisions

## Confirmed
- Working name: Bazilo (formal clearance pending).
- Social gaming platform, not a drinking-game-only app.
- One shared phone; offline-first V1; no accounts or backend required.
- All fifteen selected features are release scope.
- Build application shell first, then independent game modules.
- Android and iOS using Kotlin Multiplatform / Compose as technical direction.
- Public repository; GitHub as primary project workspace.
- No AGENTS.md or CONTRIBUTING.md needed; Figma optional, not required.
- Plan CI/CD now; activate build workflows when Gradle project exists; add store distribution when credentials and builds are ready.
- Home, Explore, Party, Library navigation (issue #2).
- Logo and app icon: Good Company (issue #6). Tagline: "The best stories happen between turns." (2026-12-08); the brand may also be used without it.
- Catalogue shape: a few games in each category; the lineup can grow or shrink without app changes.
- English only for V1. V1 ships without ads (see 2026-12-11).
- Android 8.0 (API 26) and iOS 16 minimums. Package and IDs `app.bazilo` (store signing IDs still to register).
- Publisher: the owner's existing **individual** Google Play and Apple developer accounts; no company (2026-12-08). Stores show the owner's legal name as seller; the ad account is set up as an individual to match. Tax treatment of ad income to be confirmed with an adviser (#47).

## Proposed / pending
- 4–6 launch games; final lineup, mechanics and player ranges TBD.
- One active saved session; 20 unique recent games.
- Store signing setup (issues #20, #21); what rewarded ads unlock; ad SDK choice.
- Trademark/domain clearance, store compliance and commercial validation pending.

Record new decisions here with rationale and date.

## Official visual identity — 2026-12-07

- The user selected **Option D — Character Driven** after reviewing the interactive brand exploration.
- Use expressive abstract companions, plum/pink/lavender colors, soft asymmetric shapes and a welcoming, non-childish voice as the direction for further refinement.
- The user subsequently requested finalization as the official identity. The approved visual system is specified in [brand identity](../design/brand-identity.md) and [design tokens](../design/design-tokens.json). This does not initialize production implementation. Final logo and app icon were scoped to issue #6, since completed (Good Company).
- Keep the other five exploration concepts available for reference. See [brand exploration](../design/brand-exploration.md).

## Application architecture — proposed 2026-12-07, approved 2026-12-08

Issue #16. See [application architecture](../architecture/application-architecture.md).
- Modules: `:androidApp` (Android entry point, required by AGP 9), `:composeApp` and pure-Kotlin `:core` at #13; `:ui` (design system, #8), `:data` (persistence) and one `:games:<id>` per game added when needed. Base package and Android applicationId `app.bazilo`.
- Games are independent modules behind one contract (the game plug below), registered in a static compile-time list; no reflection or dynamic loading.
- Persistence: kotlinx-serialization JSON with typed androidx DataStore, one file per concern (preferences, library, party, session). Rationale: data is tiny; SQLDelight/Room add schema and codegen without benefit.
- DI: manual constructor injection via one app container; no DI framework. Rationale: ~10 objects; keeps startup and tests simple.
- Incompatible saved state (changed `stateVersion`) is discarded with explanation; no migrations in V1.
- Game plug (2026-12-08): each game is an immutable session object with its own move functions, started from the setup and a seed, saved as a versioned private JSON checkpoint (the style of the `game-lab/` prototypes). The shell uses only six standard handles; see the architecture doc. Chosen over a single shared state/action engine so very different future games fit without changing the shell.

## V1 decisions — 2026-12-08

User decisions on the open architecture and product questions:
- Storage: small JSON files with androidx DataStore, one file per concern. A database can be added later if needed.
- Mood removed from the game finder (FR-14): it adds per-game data for little benefit with a small catalogue. Can be reintroduced later.
- A paused game whose save format changed in an app update is discarded with an explanation; no per-game save migrations in V1.
- OS minimums: Android 8.0 (API 26), iOS 16.
- Language: English only.
- Pricing: free with ads. Allowed formats: a full-screen ad between games (after results, frequency-capped) and optional rewarded ads. No banners and no paid "remove ads" for now. Never during gameplay, setup, pause or secret phases; offline shows no ads and blocks nothing. Requires consent where legally needed, a privacy policy and store privacy declarations. This replaces the earlier "no personal data transmission" stance only for the ad SDK.
- Manual dependency injection and the module plan in the architecture doc are adopted as proposed.

## Brand — 2026-12-10

Low risk to keep the name Bazilo for the store app. Evidence: [brand clearance](brand-clearance.md).

## Owner decisions — 2026-12-10

- Keep ads and declare individual-developer trader status in Google Play Console and App Store Connect. Trader contact details belong in the store listings; private address or phone details do not belong in this repository or website.
- No trademark filing for Bazilo now; [brand clearance](brand-clearance.md) assesses the current risk as low.
- The repository is public, and the android and ios checks run on every pull request.
- Bussen and every other game must never use drink-related words or pictures.
- The Google Play and Apple developer accounts are held by Farhad Razaghi, the owner's partner. He is the publisher, controller and trader shown on the store listings; Shadi Abedinpour is named as the maker. No address in the repo or on the site.

## Ads — 2026-12-08

Research: [ads](../research/ads.md).
- Audience 13+, teen-safe base content, no adult packs in V1; not in Play Families or the Apple Kids category; ad content rating capped at G to match PEGI 3 / ESRB Everyone.
- Google AdMob only (no mediation in V1) with the Google UMP SDK for EEA/UK/Swiss consent; refusing consent still allows play with non-personalised or limited ads.
- No iOS App Tracking Transparency prompt in V1.
- Full-screen ad after results only: at most every 2nd finished game, at least 4 minutes apart, never in the first session or on cold start.
- Rewarded ads postponed until there is bonus content worth unlocking (planned: a 24-hour unlock). V1 ships full-screen ads only.
- A developer website on our own domain is required (privacy policy, `app-ads.txt`).

## No ads for v1 — 2026-12-11

- 2026-12-11: v1 ships without ads on both platforms; ads or a one-time unlock purchase may come later (#43, #45).
- Android uses the same no-op ad service as iOS. The ad interface stays in the app so a later change can restore ads. The stores can declare no ads and no data collection.

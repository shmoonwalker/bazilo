# Roadmap

| Milestone | Outcome | Exit criteria |
|---|---|---|
| M01 - Product Planning | Product definition, scope, research, navigation and journeys | Requirements and screen inventory reviewed |
| M02 - Branding | Name, logo, icon, palette and typography | Visual direction approved; legal checks tracked |
| M03 - UX/UI Design | Shared design system and application shell designs | Core screen flows and both themes reviewed |
| M04 - Technical Foundation | Kotlin Multiplatform, Gradle, architecture, CI | Android/iOS compile; tests and CI pass |
| M05 - Core Application | All 15 requirements; ads and consent | Acceptance criteria pass offline; ads never block play |
| M06 - Game Integration | A few polished games per category; more prototypes | Each module tested and integrated |
| M07 - Testing | Device QA, accessibility, playtesting | No release blockers |
| M08 - V1 Release | Accounts, EU/store compliance, privacy policy, website, listings, signing, beta, submission | Release readiness and store review |

M03 and M04 may overlap: design can be implemented directly in Compose after the brand direction and navigation are settled. Figma is optional. Do not initialize game modules before the shared shell is validated. No deadlines imposed.

Start publisher accounts (#47) early: identity checks, D-U-N-S and Google Play's closed-testing period take weeks. The full list of issues per milestone is on GitHub.

Future: library expansion, optional connected features, local rooms, remote multiplayer. Validate demand before adding infrastructure.

# Application design brief

## Brand
Bazilo, inspired by Persian bazi (play). Approved tagline: The best stories happen between turns. Playful modern, expressive rather than childish. Final identity, palette and typography: [brand identity](brand-identity.md); final logo and app icon: [Good Company](logo-exploration/README.md). No Figma requirement: mockups and Compose prototypes are acceptable.

## Information architecture (proposed)
Home: featured, quick finder, recent, resume, settings.
Explore: catalogue, categories, search and filters.
Party: current players, teams, active game.
Library: favorites and recent games.
Shared routes: details, instructions, setup, gameplay, pause, results.

## Screen inventory
Home; Explore; category; search; filter sheet; game details; instructions; setup; player management; team management; gameplay; pause; results; Party; Library; recommendations; settings. Review full-screen versus sheet behavior.

## Journeys
First launch → discover → details → setup → play → results.
Returning group → favorite/recent → reuse players → play.
Undecided group → finder → compatible recommendations.
Interrupted game → resume or discard with confirmation.

## Reusable components
Game/category cards, navigation, buttons, filter chips, player avatars, team indicators, scores, timer, progress, instructions, settings, pause menu, results, dialogs, empty states. Both themes, accessible touch targets and text, visual alternatives to sound, reduced motion, privacy of hidden game information.

Deliverable: reviewable shared application shell before individual game design.

## Party-table kit (`:ui`, package `app.bazilo.ui.table`, #116)
The lively card-table look from Bussen v2 (#101), shared by every game. Bussen is drawn only with these pieces; the gallery's "Party table" section and `PartyTableKitTest` (desktop, light and dark) show each one.

| Piece | API |
|---|---|
| Table surface: green felt, radial vignette, wooden rim (light and dark variant); white text on it | `Modifier.felt(dark = …)`, `OnFelt`, `OnFeltMuted` |
| Player identity: seat colour, avatar with initial, breathing turn ring, pick chips | `seatColors`, `SeatAvatar`, `Modifier.seat`, `breathing`, `PlayerChip` |
| Cards: face, striped back with the "B" medallion, 3D flip, fly-in deal with bounce, fanned hand | `TableCard`, `CardSuit`, `PlayingCard`, `CardFace`, `CardBack`, `FannedHand`, `drawSuit` |
| Feedback: green burst, confetti and ✓, or red flash and ✗; glow and shake on a card | `GuessBurst`, `Confetti`, `VerdictBadge`, `Modifier.verdict`; games also call `effects.vibrate()` |
| Round header: big title with an icon | `RoundHeader` |
| Results: podium with confetti, players or teams (team members as a caption) | `Podium`, `PodiumEntry` |
| Picture buttons: large icon-first choices; picture-only buttons still speak their label | `PictureButton` |

All of it is still or instant with reduced motion and keeps a content description for every card, badge and picture-only button. Pictures first, very little text, and no drink-related words or pictures.

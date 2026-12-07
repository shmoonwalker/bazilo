# Bazilo brand playground

Six distinct visual concepts, six sample screens, both themes, component previews and synchronized comparison. **D — Character Driven is the official identity**, selected and finalized at the user's request. The other five concepts remain available for reference.

## Run locally

From the repository root, with Node.js 18 or newer:

```sh
node design-exploration/server.mjs
```

Open <http://127.0.0.1:4173>. No installation or build is required. All fonts and artwork are local. The server binds to loopback only. To change port: `PORT=4174 node design-exploration/server.mjs`. Stop with Ctrl+C.

Alternatively serve the `design-exploration/` directory using any static server. Opening `index.html` directly also renders the previews, but clipboard and local storage capabilities vary for file URLs.

## Review

- Select A–F, a theme and one of six screens. Cards and navigation also move between screens.
- Compare any two directions at the same screen, theme and group state. Scroll horizontally inside the comparison stage on smaller displays.
- Select compact (320), standard (375) or large (430) frames. These are frame widths; the decorative border occupies 7px on each side.
- The official D direction supports text-size previews at 100%, 150% and 200%.
- Search and filter the catalogue; add favorites; add, rename and remove players; adjust rounds and time. Invalid group size disables the ready-state button.
- Components shows buttons, categories, avatars, cards, semantic feedback and switches.
- Identity, Palette and Review expose rationale, exact colors, measured contrast, local review notes and reference lists. Export review creates JSON. Notes and lists persist in this browser; game/player/settings state is intentionally temporary.

This is a visual prototype. Game lineup, player counts, rules and game-specific options are illustrative. No individual game logic, Kotlin project, backend or production dependency is included. Sound/haptic switches demonstrate state without playing audio or vibrating the device.

## Tokens and verification

```sh
node design-exploration/sync-tokens.mjs
node docs/design/validate-tokens.mjs
node design-exploration/check.mjs
node --check design-exploration/app.js
```

The first command regenerates `brand-tokens.css` and `brand-type.css` from `docs/design/design-tokens.json`. Run it after editing official tokens. `identity.css` maps component geometry and interactions to the values documented there. Other concepts use their exploratory styles in `style.css`.

See [official identity](../docs/design/brand-identity.md), [exploration rationale](../docs/design/brand-exploration.md), and [verification record](../docs/design/verification.md). Screenshots of all original concepts are in `screenshots/`; the final official screens are in `docs/design/screenshots/`.

## Isolation and licensing

The playground stays on `design/brand-exploration`. The mergeable `design/visual-identity` branch contains documentation, JSON tokens, font assets, screenshots and a dependency-free validation script only. Do not copy this directory into the mobile application.

Outfit, DM Sans, Space Grotesk, Fraunces and Syne are bundled under the SIL Open Font License 1.1; license texts accompany the fonts. Geometric studies, companion characters and line icons are original exploration artwork. The repository's private commercial status continues to apply to original work.

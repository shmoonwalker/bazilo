# Bazilo — Official visual identity v1.0

**Approved direction: D — Character Driven.** The user selected Option D and requested this visual identity be finalized on 2026-12-07. This specification and `design-tokens.json` are the source of truth for future application design. The final logo and app icon are the **Good Company** design (issue #6, closed); see [logo and app icon](logo-exploration/README.md).

## Brand character

**The best stories happen between turns.** Bazilo brings a room of people into one shared experience. Be expressive, curious and inclusive: playful without babyish language, energetic without visual noise, premium through care and clarity. Use short invitations such as “Your people”, “Let’s play” and “Make it your game”. Explain errors plainly and offer the next step. Avoid drinking-led positioning, competitive gamer jargon, forced jokes and patronizing celebration.

Preserve plum actions, lavender feature surfaces, pink/lime companions, generous breathing room, soft asymmetric cards and labeled navigation. Do not replace these with neon gradients, black surfaces, orange-led palettes or glass effects. The other five concepts are references, not alternative themes of the official identity.

## Approved screen references

Screenshots are rendered from the finalized interactive preview, with the same four sample players and provisional Pantomime content. A decorative device frame surrounds each preview; it is not part of the application design.

| Screen | Light | Dark |
| --- | --- | --- |
| Home | [Light screenshot](screenshots/home-light.jpg) | [Dark screenshot](screenshots/home-dark.jpg) |
| Explore | [Light screenshot](screenshots/explore-light.jpg) | [Dark screenshot](screenshots/explore-dark.jpg) |
| Game details | [Light screenshot](screenshots/game-details-light.jpg) | [Dark screenshot](screenshots/game-details-dark.jpg) |
| Players | [Light screenshot](screenshots/players-light.jpg) | [Dark screenshot](screenshots/players-dark.jpg) |
| Game setup | [Light screenshot](screenshots/game-setup-light.jpg) | [Dark screenshot](screenshots/game-setup-dark.jpg) |
| Settings | [Light screenshot](screenshots/settings-light.jpg) | [Dark screenshot](screenshots/settings-dark.jpg) |

![Official light and dark home screens](screenshots/identity-overview.jpg)

[Light screen contact sheet](screenshots/screens-light.jpg) · [Dark screen contact sheet](screenshots/screens-dark.jpg) · [Components, light](screenshots/components-light.jpg) · [Components, dark](screenshots/components-dark.jpg)

## Color system

All colors are sRGB. Use semantic roles, not hardcoded hex values, in future application components. Dark mode deliberately uses deep plum, never pure black. Light and dark preserve the same hierarchy; do not mechanically invert artwork.

| Role | Light | Dark | Usage |
| --- | --- | --- | --- |
| `background` | `#F5EEF5` | `#2C2031` | Page canvas |
| `surface` | `#FFFAFF` | `#3B2B42` | Cards, inputs and navigation |
| `surfaceRaised` | `#FFFFFF` | `#49364F` | Elevated sheets and dialogs |
| `surfaceVariant` | `#EBE1EF` | `#45314C` | Subtle grouped regions |
| `text` | `#34233C` | `#FFF2FF` | Primary content |
| `textMuted` | `#746078` | `#CEB6D2` | Supporting copy, placeholders, inactive labels |
| `primary` | `#92436E` | `#EFB1D1` | Main actions and interactive emphasis |
| `onPrimary` | `#FFFFFF` | `#322037` | Content on primary buttons |
| `primaryContainer` | `#F1D9E7` | `#57324B` | Selected navigation or supporting emphasis |
| `onPrimaryContainer` | `#592A45` | `#F8D8E9` | Content inside primaryContainer |
| `secondary` | `#C2B4ED` | `#C2B4ED` | Lavender feature and illustration surfaces |
| `onSecondary` | `#34233C` | `#34233C` | Text/icons on lavender |
| `accent` | `#D3ECA2` | `#D3ECA2` | Lime highlights and companions |
| `onAccent` | `#293426` | `#293426` | Text/icons on lime |
| `outline` | `#8D7395` | `#A68BAE` | Necessary control boundaries; 3:1 minimum |
| `outlineSubtle` | `#D9CDDE` | `#654E6D` | Decorative dividers only; never sole control boundary |
| `focus` | `#75335B` | `#F7C7E0` | Keyboard focus ring |
| `scrim` | `#21172999` | `#17121DAD` | Modal backdrop; 8-digit RGBA |
| `disabledContainer` | `#E3D8E5` | `#4A394F` | Disabled fill |
| `disabledContent` | `#78677D` | `#B19AB7` | Disabled content; retain label and disabled semantics |

Pink `#E8ABC8` is an illustration color, not an error signal. Keep the primary action plum in light mode and rose-pink in dark mode. Static lavender hero art uses dark `onSecondary` text in both modes. Within that art panel, its plum CTA remains `#92436E` with white text in both themes; elsewhere buttons use the theme's `primary/onPrimary` pair. Lime is a social/play accent, not automatic success feedback.

### Semantic feedback

Pair a distinct symbol with explicit text. Success uses a check, warning a triangle, error a cross or error-circle, and information an information-circle. Never use color alone. `foreground` is for text/icons on ordinary surfaces; filled messages use `container` and `onContainer`.

| Status | Light foreground / container / onContainer | Dark foreground / container / onContainer |
| --- | --- | --- |
| Success | `#216448` / `#E4F2E8` / `#1F5139` | `#A7E8BA` / `#203D31` / `#C2F2CE` |
| Warning | `#805000` / `#FFF1D2` / `#684200` | `#F2D394` / `#493A26` / `#FFE3AF` |
| Error | `#A32949` / `#FBE5EC` / `#85213C` | `#FFB1C2` / `#502B3A` / `#FFD5DF` |
| Information | `#295D91` / `#E5EFFB` / `#234F7B` | `#AFD1FF` / `#273B53` / `#D2E5FF` |

Success confirms an action or a ready group. Warning explains a recoverable condition such as insufficient players. Error identifies invalid input and the corrective action. Information explains neutral facts such as offline availability. Do not recolor the companions to communicate validation.

## Typography

Outfit supplies approachable, geometric display type. DM Sans provides neutral, readable interface copy. Bundle the exact font files in [assets/fonts](assets/fonts); both families use SIL Open Font License 1.1, with licenses alongside them. No remote font service is required. Use real font weights; do not synthesize bold or italic. Regular body text is 400, metadata 500, titles 600 or 700, action labels 700, and the provisional wordmark 800.

Layout values map to dp; typography sizes, line heights and tracking map to sp. Web screenshots use equivalent CSS pixel values at 100% text size. Font scaling must remain enabled in the mobile application.

| Role | Family | Weight | Size | Line height | Tracking | Use |
| --- | --- | --- | --- | --- | --- | --- |
| `display` | Outfit | 700 | 34 | 38 | -0.6 | Home invitation; at most two short phrases |
| `headline` | Outfit | 700 | 30 | 34 | -0.4 | Screen titles |
| `titleLarge` | Outfit | 600 | 24 | 30 | -0.3 | Featured game and detail summary |
| `title` | Outfit | 600 | 20 | 26 | -0.2 | Instruction or setup titles |
| `titleSmall` | Outfit | 600 | 18 | 24 | 0 | Sections and game cards |
| `body` | DM Sans | 400 | 16 | 24 | 0 | Long-form instructions |
| `bodySmall` | DM Sans | 400 | 14 | 21 | 0 | Supporting paragraphs and field text |
| `label` | DM Sans | 700 | 14 | 20 | 0 | Primary actions, field labels, player names |
| `caption` | DM Sans | 500 | 12 | 16 | 0 | Metadata, chips, categories and secondary actions |
| `eyebrow` | DM Sans | 700 | 11 | 16 | 0.8 | Short section context; no long uppercase copy |
| `navigation` | DM Sans | 600 | 12 | 16 | 0 | Persistent bottom-navigation labels |
| `wordmarkStudy` | Outfit | 800 | 32 | 36 | -1.2 | Temporary text treatment only; not final logo |

Keep body and support text sentence case. Do not compress letter spacing to fit translations. Allow labels to wrap and cards to grow. At large text sizes, use one-column catalogues and a two-column navigation layout rather than clipping or shrinking text. The 11sp eyebrow is optional context, never the only place essential information appears. System status-bar text is OS-owned and excluded from this scale.

## Space, shape, borders and elevation

The spacing scale is **0, 4, 8, 12, 16, 24, 32, 40, 48dp**. Default horizontal screen padding is 24dp; compact screens use 16dp. Use 24dp between sections, 12–16dp between related blocks, 8dp between an icon and label, and 4dp only for tightly related details. Do not add arbitrary intermediate spacing.

Corner order below is logical `topStart, topEnd, bottomEnd, bottomStart`, so it mirrors with layout direction.

| Element | Values | Usage |
| --- | --- | --- |
| Small radius | 8dp | Tiny background details |
| Input / feedback | 16dp | Inputs, selects and feedback containers |
| Standard card | 24dp | Grouped settings and secondary surfaces |
| Game card | 24 / 16 / 24 / 16dp | Every catalogue/detail artwork card; no alternating random radii |
| Hero | 56 / 24 / 40 / 24dp | One dominant feature panel per screen |
| Avatar | 18 / 22 / 14 / 22dp | Abstract portrait silhouette at 40dp; scale proportionally at 48dp |
| Pill | 999dp, capped by half height | Primary/secondary buttons and filter chips |
| Border | 1dp | Controls and separators; use outline for necessary boundaries |
| Selected border | 2dp | Selection when an outline is needed |
| Focus | 3dp + 3dp offset | Visible keyboard focus, using focus color |

All actionable touch regions are at least **48 × 48dp**, even when the visual glyph is smaller. Buttons and inputs are at least 48dp high. Use 24dp icons in 48dp icon buttons, 40dp avatars (48dp in the component lab), and 56dp-high navigation items. Switches have a 56 × 48dp target with a 44 × 28dp track and 22dp thumb. No fixed text-containing heights that truncate large text.

| Elevation | Offset / blur / spread | Light shadow | Dark shadow | Use |
| --- | --- | --- | --- | --- |
| Flat 0 | 0 / 0 / 0dp | Transparent | Transparent | Cards and ordinary content |
| Raised 1 | 0, 2 / 8 / 0dp | `#34233C14` | `#17121D24` | Floating bottom navigation |
| Overlay 3 | 0, 8 / 24 / 0dp | `#34233C29` | `#17121D52` | Future dialogs/sheets only; not shown as a new flow |

Shadow colors use RGBA hex. In dark mode, surface tone plus a boundary communicates elevation; do not rely on shadows alone. Compose platform shadow rendering will differ from CSS blur, so preserve semantic levels and visually calibrate rather than treating blur as elevation dp.

## Components and states

- **Buttons:** pill shape, label typography, 24dp horizontal padding. Theme primary/onPrimary for the main action; transparent fill with primary outline for secondary. Disabled controls use explicit disabled colors at full opacity, retain readable labels and expose disabled state. A press scales to 0.98 for 120ms; avoid shifting neighbors.
- **Game cards:** asymmetric 24/16/24/16 shape, local artwork, titleSmall game name, caption metadata, consistent text padding. Whole card is actionable, with one accessible name. A favorite is a separate labeled toggle on details, never a nested button inside a card button.
- **Categories:** at least 72dp high with 12dp padding and a clear caption. Selected filter chips have both filled primary treatment and a pressed state. Collection counts remain text.
- **Players:** visible names plus colored initial avatars; identity never depends on color. Names can be edited. Use a labeled remove action. At least 48dp touch targets and a clear empty-name validation message.
- **Navigation:** Home, Explore, Party and Library remain labeled. Selected item uses primaryContainer/onPrimaryContainer and a heavier glyph. Navigation floats on surface with 24dp outer radius and 16dp active radius. Settings stays in the top bar. These are visual patterns for the proposed information architecture, not finalized game behavior.
- **Forms:** input radius 16dp, 1dp outline boundary, label above field, bodySmall input copy. Validate with explicit feedback and preserve entered content. Never rely on placeholder text as the only label.

## Iconography and illustration

Use one original rounded line-icon family throughout the application: 24 × 24 viewbox, 1.8-unit stroke, round caps and joins, optically balanced within a 20-unit safe area. Selected navigation may use 2.5-unit stroke; do not mix filled emoji, platform glyphs and unrelated icon packs. Keep text labels on persistent navigation. Decorative icons are hidden from assistive technology; icon-only actions get purpose-based labels, not glyph names. Mirror directional arrows in RTL; do not mirror clocks, numbers or brand lettering.

The three abstract companions are the signature visual device: a tall plum figure, a shorter lime figure and a pink companion on lavender. Use simple asymmetric silhouettes, two off-white eyes with dark pupils and a small expressive mouth. No clothing, age coding, gender coding, realistic anatomy, weapons or drinking imagery. Limit the visible cast to three per hero and one or two on small cards. Faces may vary without turning into new character styles. Keep eye/face features dark against light eye shapes in both themes. All illustration colors are specified in `illustration` tokens.

Illustrations are decorative. Keep them out of instruction text and focus rings; maintain at least 8dp between artwork and essential copy. Use static poses by default. Local geometric companions can later become vector assets, but do not assume any single companion is the final logo or app icon. No final logo artwork is part of this deliverable.

## Animation and interaction

Use 120ms press feedback, 160ms state transitions, 220ms entry and 160ms exit. Standard cubic-bezier is `(0.2, 0, 0, 1)`, entry `(0, 0, 0.2, 1)`, exit `(0.4, 0, 1, 1)`. Future transitions travel no more than 8dp; character tilts no more than 4°. Avoid looping bobbing, blinking, flashing, parallax, exaggerated elastic motion and ornamental delays. No motion is required to understand an action.

Reduced motion sets duration/travel/rotation to zero and press scale to 1. The web preview honors `prefers-reduced-motion`; future Compose implementation must map the equivalent platform preference. Sound and haptics are optional, never the only confirmation. Their preview switches demonstrate state only.

## Accessibility and verification

The palette validator checks 70 foreground/background pairs. All normal-text pairs meet 4.5:1; the minimum measured ratio is **5.00:1**. Necessary outlines and focus colors meet 3:1; the minimum is **3.60:1**. These checks cover theme surfaces, primary/secondary/accent pairs and all four semantic systems. Decorative outlineSubtle and disabled states are not presented as accessible boundaries for active controls.

The thresholds follow [WCAG 2.2 contrast minimum](https://www.w3.org/WAI/WCAG22/Understanding/contrast-minimum.html). Bazilo chooses a stronger 48dp touch target than the web standard's [24 CSS pixel minimum](https://www.w3.org/WAI/WCAG22/Understanding/target-size-minimum.html). Ratios are calculated from exact sRGB values without rounding before pass/fail.

Browser checks cover six screens × two themes at compact width and 200% text, keyboard focus preservation, named controls, synchronized comparison, group validation and responsive page layout. See [verification](verification.md) for the actual checked scope. This is basic design accessibility verification, not a claim of full WCAG conformance or Android/iOS screen-reader certification. Native Dynamic Type/font scaling, TalkBack, VoiceOver, RTL, focus order and physical-device safe areas must be verified when the mobile UI is implemented.

## Portable tokens and Compose handoff

[design-tokens.json](design-tokens.json) is a versioned, dependency-free specification. Its format is Bazilo portable tokens v1, not a claim of DTCG interchange compatibility. Values are explicit, not runtime web references.

- Map layout numbers to dp, typography and tracking to sp, durations to milliseconds and weight numbers to matching font resources.
- Convert `#RRGGBB` to opaque ARGB. For eight-digit `#RRGGBBAA`, move AA to the front before constructing a Compose ARGB color; do not interpret RGBA bytes as ARGB.
- Map background/surface/text/primary and their on-colors to the application theme. Keep success, warning and information in a separate semantic extension rather than overloading the theme's error role.
- Map logical corner objects to asymmetric shapes, preserving start/end direction. Pill means 50%-rounded ends; 999 is a portable sentinel, not an instruction to create invalid geometry.
- Use the named type roles directly. Do not disable platform font scaling or force single-line labels.
- Treat shadow levels as semantic depth. Native rendering needs visual calibration; the CSS blur number is not a native elevation value.
- Bundle the provided font weights and retain their license texts. No npm, browser runtime, CSS, JS or web preview dependency belongs in the mobile application.

Run `node docs/design/validate-tokens.mjs` to check the specification. It uses only Node standard-library modules and is a documentation validator, not a mobile build tool. The isolated playground and its run instructions remain on [`design/brand-exploration`](https://github.com/shmoonwalker/bazilo/tree/design/brand-exploration/design-exploration). The official identity branch contains only documentation, tokens, fonts, screenshots and this validator. No Kotlin initialization or individual game implementation is included.

# Bazilo brand exploration

The exploration responds to [issue #5](https://github.com/shmoonwalker/bazilo/issues/5), the existing product requirements, decisions, design brief and provisional game catalogue. It represents a social entertainment product for friends, couples, families and groups sharing one offline device.

The user selected **D — Character Driven** and subsequently requested it be finalized as Bazilo's official visual identity. The [brand identity specification](brand-identity.md) and [design tokens](design-tokens.json) govern further work. The playground remains on [`design/brand-exploration`](https://github.com/shmoonwalker/bazilo/tree/design/brand-exploration/design-exploration); all six alternatives are retained.

| Direction | Visual system | Strength | Tradeoff |
| --- | --- | --- | --- |
| A — Playful Modern | Outfit / DM Sans; violet, pink, lime; pill controls, oversized geometric pieces; rounded grid catalogue | Welcoming, immediate and versatile | Needs disciplined distinctive art to avoid resembling common consumer apps |
| B — Electric Gaming | Space Grotesk / DM Sans; violet, blue, pink; clipped hero, orbital art, panel lists and signal-like navigation | Strong evening entertainment presence | Gaming cues can narrow family and daytime appeal; keep glow restrained |
| C — Modern Retro | Syne / Space Grotesk; forest, cream, pink; printed counters, checkerboards, square controls and offset shadows | Recognizable tabletop connection | Dense patterns and borders can compete with instructions |
| D — Character Driven | Outfit / DM Sans; plum, lavender, pink, lime; abstract companions, asymmetric cards and floating navigation | Ownable personality and a warm, inclusive social world | Requires restrained expressions and mature copy to avoid a childish tone |
| E — Premium Playful | Fraunces / DM Sans; olive, ivory, dusty pink; arches, fine rules, editorial lists and quiet navigation | Calm, adult, premium entertainment | Needs occasional expressive moments to support energetic games |
| F — Social Frequency | Syne / Space Grotesk; forest, acid lime, pink; oversized typography, signal bands, stamped details and catalogue rails | Distinctive territory rooted in social culture | Display typography must yield to clarity in rules and setup |

Every concept includes Home, Explore, Game details, Players, Game setup and Settings, in light and dark. Same provisional games and shared state enable fair comparison. Category cards, game cards, avatars, controls and navigation are styled per concept. Component and palette inspectors expose identity choices without needing a mobile project.

The selected direction preserves its companions and shape language. Finalization increases text readability, sets consistent control sizes, adds semantic information colors and status containers, and derives its colors and type from portable tokens. Logo and app icon remain issue #6; type-based wordmarks are studies only.

Run `node design-exploration/server.mjs` on the exploration branch. No package install is required. Review screenshots and verification in [the official identity documentation](brand-identity.md).

# Audio sources

Every clip in `ui/src/commonMain/composeResources/files` is CC0 1.0 (public domain). Attribution is not required. The app ships AAC in `.m4a` so Android and iOS can both play it. Effects are mono, 96 kbps. Music is stereo, 96 kbps. The whole set is 4.61 MB.

The UI clicks (`tap`, `tap_soft`, `back`) are not recordings. `scripts/ui-clicks.py` generates them in this repository (a sine pop with a falling pitch, 5 ms fades, peak -18 to -22 dBFS so they sit well under game sounds). They are dedicated to the public domain under CC0 1.0.

Where a row says the file was edited, the edit is a trim, a loop crossfade, a pitch change, or a new arrangement of that CC0 recording. The licence of the result stays CC0.

## Effects

| File | Source | Author | Licence |
| --- | --- | --- | --- |
| `sounds/tap.m4a` | Generated in-repo by `scripts/ui-clicks.py` (40 ms pop, 1500 to 820 Hz, peak -18 dBFS) | Bazilo | CC0 |
| `sounds/tap_soft.m4a` | Generated in-repo by `scripts/ui-clicks.py` (28 ms pop, 1700 to 1150 Hz, peak -22 dBFS) | Bazilo | CC0 |
| `sounds/back.m4a` | Generated in-repo by `scripts/ui-clicks.py` (50 ms pop, 1050 to 560 Hz, peak -19 dBFS) | Bazilo | CC0 |
| `sounds/swoosh.m4a` | [Kenney Interface Sounds](https://kenney.nl/assets/interface-sounds), first 0.4 s of `scroll_001.ogg`, played quieter. Pantomime word change only; screen changes are silent | Kenney (www.kenney.nl) | CC0 |
| `sounds/slide.m4a` | [Kenney Interface Sounds](https://kenney.nl/assets/interface-sounds), first 0.32 s of `scroll_003.ogg` | Kenney (www.kenney.nl) | CC0 |
| `sounds/pop.m4a` | [Kenney Interface Sounds](https://kenney.nl/assets/interface-sounds), `pluck_001.ogg` | Kenney (www.kenney.nl) | CC0 |
| `sounds/tick.m4a` | [Kenney Interface Sounds](https://kenney.nl/assets/interface-sounds), `tick_004.ogg` | Kenney (www.kenney.nl) | CC0 |
| `sounds/ding.m4a` | [Kenney Interface Sounds](https://kenney.nl/assets/interface-sounds), `confirmation_001.ogg` | Kenney (www.kenney.nl) | CC0 |
| `sounds/flip.m4a` | [Kenney Interface Sounds](https://kenney.nl/assets/interface-sounds), `open_002.ogg` | Kenney (www.kenney.nl) | CC0 |
| `sounds/buzzer.m4a` | [Kenney Interface Sounds](https://kenney.nl/assets/interface-sounds), `error_003.ogg` | Kenney (www.kenney.nl) | CC0 |
| `sounds/boom.m4a` | [Kenney Impact Sounds](https://kenney.nl/assets/impact-sounds), `impactPunch_heavy_000.ogg` | Kenney (www.kenney.nl) | CC0 |
| `sounds/thud.m4a` | [Kenney Impact Sounds](https://kenney.nl/assets/impact-sounds), `impactSoft_heavy_000.ogg` | Kenney (www.kenney.nl) | CC0 |
| `sounds/pyramid.m4a` | [Kenney Impact Sounds](https://kenney.nl/assets/impact-sounds), `impactWood_medium_000.ogg` | Kenney (www.kenney.nl) | CC0 |
| `sounds/time_up.m4a` | [Kenney Impact Sounds](https://kenney.nl/assets/impact-sounds), first 1.1 s of `impactBell_heavy_000.ogg` | Kenney (www.kenney.nl) | CC0 |
| `sounds/caught.m4a` | [Kenney Music Jingles](https://kenney.nl/assets/music-jingles), `jingles_HIT15.ogg` | Kenney (www.kenney.nl) | CC0 |
| `sounds/escaped.m4a` | [Kenney Music Jingles](https://kenney.nl/assets/music-jingles), `jingles_PIZZI07.ogg` | Kenney (www.kenney.nl) | CC0 |
| `sounds/jingle.m4a` | [Kenney Music Jingles](https://kenney.nl/assets/music-jingles), `jingles_PIZZI03.ogg` | Kenney (www.kenney.nl) | CC0 |
| `sounds/cheer.m4a` | [Well Done](https://opengameart.org/content/well-done), first 1.4 s. The page was relicensed to CC0 on 2024-10-05. | qubodup | CC0 |
| `sounds/fuse.m4a` | [Simple Fuse Sound](https://opengameart.org/content/simple-fuse-sound). That file is itself an edit of [freesound 111325](https://freesound.org/people/j1987/sounds/111325/), which is also CC0. | themightyglider, from j1987 | CC0 |
| `sounds/whoosh.m4a` | [Air whoosh](https://opengameart.org/content/air-whoosh), 0.45 s starting at 1.10 s of `whoosh2.wav` | pyranostudios | CC0 |
| `sounds/horn.m4a` | [Bus horn](https://bigsoundbank.com/bus-horn-s3594.html), pitched up a minor third and trimmed to 1.05 s | Joseph SARDIN and Axeline T. | CC0 |
| `sounds/drum_roll.m4a` | [An Interesting Snare Drum Sound](https://opengameart.org/content/an-interesting-snare-drum-sound). The roll is this hit played faster and faster for 1.7 s. | Spring Spring | CC0 |

## Music

Each game track is about 40% as loud as the menu theme when it plays. `bussen.m4a`, `time_bomb.m4a` and `pantomime.m4a` are excerpts with a 0.4 s crossfade at the join so the file can loop. `theme.m4a` and `outsider.m4a` are the source loops unchanged except for the AAC encode.

| File | Length | Source | Author | Licence |
| --- | --- | --- | --- | --- |
| `music/theme.m4a` | 64 s | [Children's March Theme](https://opengameart.org/content/childrens-march-theme) | Cleyton Kauffman | CC0 |
| `music/bussen.m4a` | 82 s | [Banana Track](https://opengameart.org/content/banana-track) | skrjablin | CC0 |
| `music/time_bomb.m4a` | 75 s | [Johnny Whispers](https://opengameart.org/content/johnny-whispers) | iamoneabe | CC0 |
| `music/outsider.m4a` | 69 s | [Crouch jumping in your walls](https://opengameart.org/content/crouch-jumping-in-your-walls) | Fupi | CC0 |
| `music/pantomime.m4a` | 82 s | [Goofy Attitude](https://opengameart.org/content/goofy-attitude) | SkyleTheFrench | CC0 |

# Bazilo V1 — Information architecture

Implementation baseline for issue #2. Visual styling is intentionally independent of branding work. User review pending.

## Primary navigation
Four persistent bottom destinations on discovery/root screens: Home, Explore, Party, Library. Settings is a top-level action on Home, not a fifth tab. Each tab retains its browsing position and search/filter state during the current app run. Reselecting a tab returns to its root. The app launches on Home; a saved session is offered, never silently opened.

| Destination | Purpose | Primary action | Content order |
|---|---|---|---|
| Home | Start playing quickly | Find a game | Resume banner if available; game finder; featured games; categories; recent games if present |
| Explore | Browse everything | Search | Search field; category chips; filter action; game results; clear filters/no-results state |
| Party | Manage the current group | Add players | Active session shortcut if present; roster; teams; reset group |
| Library | Return to familiar games | Open favorite/recent game | Favorites and Recently played sections; clear history action |

Home is editorial discovery, Explore is the complete catalogue, Party owns the current group, Library owns personal discovery history. Game cards use the same details route everywhere. No account, onboarding gate, store or online room in V1.

## Sitemap
```mermaid
flowchart TD
  Launch --> Home
  Home <--> Explore
  Explore <--> Party
  Party <--> Library
  Home --> Settings
  Home --> Finder
  Finder --> Recommendations
  Home --> Details
  Explore --> Details
  Library --> Details
  Recommendations --> Details
  Explore --> Category
  Explore --> Search
  Search --> Filters
  Party --> Players
  Party --> Teams
  Details --> Instructions
  Details --> Setup
  Instructions --> Setup
  Setup --> Players
  Setup --> Teams
  Setup --> Gameplay
  Gameplay --> Pause
  Pause --> Gameplay
  Pause --> Instructions
  Pause --> Home
  Gameplay --> Results
  Results --> Setup
  Results --> Explore
  Results --> Home
  Home --> Resume
  Party --> Resume
  Library --> Resume
  Resume --> Gameplay
```

## Navigation rules
- Root tabs appear on Home, Explore, Party and Library and their catalogue browsing views; hide on focused details, finder, setup, gameplay, results and settings. Use a labeled back control on focused screens.
- Opening details records its origin. Back returns to the same list, position and filters. Instructions opened from pause return to pause, not setup.
- Setup is a single screen with progressive sections (players, teams if supported, settings). Player/team editors can be reached from Party or setup; return to caller with updated draft. Start is the primary CTA; errors inline and focus the first invalid section.
- Gameplay uses full available space, no tab navigation. Back opens pause or a safe exit confirmation; never drops state silently. Results offers Play again (setup with previous configuration), Another game (Explore), Home. No automatic replay.
- A single active saved game is the V1 baseline. Exploring other games is safe; only starting another game prompts replacement. Save a valid checkpoint before leaving; if resume is unsupported explain before exit. A paused session holds its own roster/settings snapshot, unaffected by Party edits.
- Resume shortcuts refer to the same session and route, not separate saves. Invalid/incompatible saves show a recoverable message and an explicit discard action.
- Android system back and iOS navigation gestures follow the same logical rules. Backgrounding during hidden-information games covers secrets; resume via safe reveal/pass screen. Do not rely on gestures alone.
- No network loading or authentication states for core features. Local startup, missing assets and corrupt data have safe fallback states.

## Route contract (logical identifiers, not library choice)
| Route | Parameters / context |
|---|---|
| home, explore, party, library, settings | none |
| category | categoryId |
| search | query and filter state |
| filters | current filter draft |
| finder, recommendations | preference draft and result context |
| game/details | gameId, origin |
| game/instructions | gameId, caller (details or pause) |
| game/setup | gameId, optional replay configuration |
| players, teams | caller and setup draft context |
| game/play | sessionId |
| game/pause | sessionId |
| game/results | completed session/result ID |
| game/resume | active session ID |

Pass stable IDs, not full mutable objects. Resolve data through local state. Unknown game IDs return a helpful message and safe origin. Route names may change during technical implementation without altering behavior.

## Ownership
Catalogue metadata drives cards, categories, search and recommendations. Party roster and teams are shared local data. Setup edits a draft; a game start snapshots participants and settings. Favoriting updates all views. Recent history records actual gameplay start, not details views. Preferences apply immediately and persist. No detailed permanent game statistics.

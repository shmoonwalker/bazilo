# Outsider state machine (v1)

```mermaid
stateDiagram-v2
    [*] --> RolePass: validated start / deal
    RolePass --> PrivateRole: intended recipient reveals
    PrivateRole --> RolePass: cover (same player) or acknowledge (next player)
    PrivateRole --> Clues: last acknowledgment
    Clues --> Clues: clue done or passed / next seat
    Clues --> Discuss: last seat of last lap
    Discuss --> VotePass: start vote
    VotePass --> PrivateBallot: intended voter opens
    PrivateBallot --> VotePass: cover (same voter) or confirm (next voter)
    PrivateBallot --> RoundResult: last vote / score, rounds remain
    PrivateBallot --> Finished: last vote / score, final round
    RoundResult --> RolePass: next round / deal
    Finished --> [*]
```

PrivateRole and PrivateBallot are **transient overlays**. The public phase remains `ROLE_PASS` or `VOTE_PASS` even while an overlay is open. Pause covers either overlay and freezes all gameplay; resume and restore always leave private content covered. No elapsed time or timer reconstruction.

## Contract

`Outsider.start(config, seed)` snapshots validated players and settings; `publicView()` is safe for the shared play screen. It exposes scores, selected settings, named recipient/clue giver and lap. It has no seed, current word, role map, vote targets or running tally. Newly dealt roles are independent of previous scores. At `ROUND_RESULT`/`FINISHED` the **completed** round's word, outsider, aggregate tally and point deltas are public; winners are only present at `FINISHED`. The next deal clears this result.

The session is immutable. Every legal transition returns a successor. For example, `val opened = current.openPrivate(actor)` leaves `current` covered; show `opened.view` privately and retain `opened.session` as the active session. On confirmation, `val next = opened.session.hideAndPass(actor)` advances only `next`. The same convention applies to clues, votes, `cover`, `pause`, `resume` and `nextRound`. Ignoring a return value leaves the session unchanged. Two successors of the same state have independent votes, scores, draw position and journal.

- Role handoff: `openPrivate(actor).view` is a `PrivateView.Role` only for the current player. A null word means outsider, not a missing asset. `hideAndPass(actor)` requires an open card and advances once.
- Clue acknowledgment: `finishClue(actor)` consumes exactly one seat/lap. The seeded start seat need not match the first handoff. No secret card can be reopened in clues or discussion.
- `startVote()` requires `DISCUSS`. `openPrivate(actor).view` now lists only eligible candidate IDs, with no role or previous selections. Keep any unconfirmed selection in ephemeral UI memory. `castVote(actor, target)` requires an open ballot and an eligible target. Commit closes the overlay in the successor. Last commit resolves and scores in the same transition. `nextRound()` is legal only for a non-final result.
- `cover()` does not acknowledge, advance or save a selection. `pause()` and `resume()` are idempotent and clear private overlays. Once the host has received a private object, it must drop its own references on cover, navigation or loss of focus; the engine cannot erase a retained UI object. The shared-device model assumes the named person actually holds the phone; actor IDs are turn guards, not authentication.
- Call actions serially against the current session. Illegal inputs throw `IllegalArgumentException` without consuming turns, votes, or points. Replace the active reference with its successor; do not retain older sessions in navigation history or an undo stack. Covering a successor cannot revoke a previously retained private view or opened session. Disable stale controls immediately; never apply a late input to another round. Render from the new public projection after success.

## Checkpoint and privacy boundary

`checkpoint()` returns private JSON: discriminator `game: outsider`, `version: 1`, frozen config, initial seed, accepted moves (kind, round, actor, optional target) and pause flag. **Not a public presentation object.** It contains individual votes and can reconstruct all past/future deals. Store only in app-private local persistence, never routes, shared snapshots, logs, analytics or exports. It is not encrypted or authenticated by the prototype.

`restore(json)` builds a separate engine: size-bound parse, strict schema/discriminator/version, config and journal length bounds, deterministic replay with phase, recipient, target, round and terminal guards. Only after full success may the shell adopt it. Scores/results cannot be independently forged as serialized aggregates; a deliberately rewritten *legal* history is not detectable. Reject corrupt/incompatible saves, explain, and offer explicit discard; never silently start a replacement. Preserve the v1 deck ordering, generator and reduction rules for old saves, or add a new version and deliberate migration policy.

Safe checkpoints exist before first reveal and after every accepted move; an open overlay serializes like its covered handoff. A confirmed last vote and its resulting score form one checkpoint. A process loss before acknowledgment repeats the same role/ballot; after durable confirmation it advances once. Host must atomically replace the complete save before showing the next turn. On write failure retain the previous durable save, block further play, and retry storing the same new state (not replaying the input). Background immediately obscures the display, drops pending ballot selections, pauses and saves. Never restore a screenshot, spoken announcement, or saved navigation overlay containing secrets.

## Shell integration, not lab code

Offline Details → optional Rules → Setup; Start only after validation and confirmation of any active-session replacement. Record history at actual start. Hide tabs during play. System back opens Pause; Rules from Pause returns there. Save and exit returns Home; Home/Party/Library resume links target the same session and ask before opening. Pause is unaffected by edits to the shared Party roster or theme/audio settings. Restart requires confirmation and creates a fresh deal/scoreboard; cancellation resumes covered. No accounts, platform clocks, SDKs or storage APIs in this module.

For `FINISHED`, persist the result idempotently by host session ID before clearing the active slot. Restore of a final checkpoint returns the same final scores without another ballot or scoring call. Replay returns to Setup with previous settings, not directly into another match. Another game → Explore; Home exits. Host owns route IDs, player colors/art, atomic storage, local reset, privacy shield, accessibility behavior and device-level validation.

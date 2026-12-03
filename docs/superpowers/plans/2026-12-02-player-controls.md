# Player controls implementation plan

> Draft recommendation, not approved for implementation. The user requested a plan for the player and separately authorized removing the filter sheet's duplicate Settings action. This delivery changes only that filter action.
> For implementation, use superpowers:executing-plans and request an independent reviewer after verification. Do not commit, push, or switch branches.

**Goal:** Make the player's secondary controls easier to scan without hiding everyday playback controls.

**Architecture:** Reuse the existing PlayerControls callbacks, PlayerToggle, download state and Material bottom sheets. Keep presentation state local to the player; no playback/service/database changes or new dependencies.

**Tech stack:** Kotlin, Jetpack Compose, Material 3, Robolectric and Android instrumentation.

## Proposed design

The supplied screenshot and NowPlayingOverlay.kt show seven equally weighted actions: Lyrics, Queue, Shuffle, Repeat, Sleep timer, Share and Download. These mix navigation, persistent playback modes and occasional song actions, making users decipher a long row of symbols.

Recommended bottom row, in order: **Lyrics · Queue · Shuffle · Repeat · More**.

- Keep Lyrics and Queue as direct navigation controls. Give these two and More short visible labels; keep shuffle/repeat compact with existing selected state and spoken mode labels.
- Put Sleep timer, Share song and Download in a Material modal bottom sheet opened by More. Use vertically arranged, full-width labelled rows, existing icons and at least 48dp hit targets.
- Preserve current download behavior: unavailable action is omitted; queued/downloading/saved/failed states and retry/cancel/remove actions come from the existing DownloadButton contract. Do not replace it with a simplistic download toggle.
- Show the timer's current state in the sheet, and use the existing selected tint on More while a timer is active. Its accessibility description must announce that state. Do not invent a countdown from the current Boolean; use the real sleep timer state if a remaining time is displayed.
- Dismiss More before opening the existing sleep timer sheet or launching the system share sheet. Handle Back and scrim dismissal without changing playback or the active lyrics/queue tab. Download actions may keep More open so progress stays visible.
- Keep five fixed positions; do not reorder controls based on listening history. Use existing album-derived colors and shape tokens, without adding separate decorative tiles behind every icon.
- Preserve the current portrait lyrics play/pause affordance when transport folds away. Budget for its extra 48dp target; at narrow widths or large text, let labelled controls wrap into a second row rather than shrink targets or cut labels. Check the side-by-side tablet lyrics layout separately.
- Leave artwork, halftone treatment, title/source badge, transport, progress, volume and top speed/equalizer controls as they are.

## Alternatives considered

- **Three controls (Lyrics, Queue, More):** cleanest row, but adds a tap for shuffle and repeat and hides their state. Choose this only if the user values maximum reduction over immediate playback-mode access.
- **Two rows containing all seven actions:** keeps everything one tap away, but uses more vertical space and preserves the visual load. Not recommended for this screenshot.

## Implementation steps after design selection

- [ ] Add PlayerActionsTest.kt using the repository's Robolectric Compose test setup. Cover five resting actions, open/close More, current shuffle/repeat selection, timer state, download states and exact callback routing. First demonstrate failures against the current seven-action row.
- [ ] In ui/screens/NowPlayingOverlay.kt, replace the three occasional inline actions with More. Extract only the action row/sheet into ui/screens/PlayerActions.kt if needed for focused testing; leave the hero and transport in place. Reuse PlayerToggle and PlayerDownloadButton rather than duplicate their behavior.
- [ ] Add UI cases for lyrics play/pause, tablet lyrics, bare controls, unavailable download, long labels and 2x text at narrow phone width. Assert non-overlapping minimum-size targets, accessibility names/state and no playback change on dismissal.
- [ ] Add a real-player instrumentation flow using demo playback: open More, set timer through the existing sheet and assert timer state; dismiss More and verify playback continues; check share intent and download state through the established test seams. Verify persisted shuffle/repeat preferences through existing callbacks.
- [ ] Run Plus unit/integration/performance suites, lint and device tests. Run standard and no-Cast JVM/lint checks because the player is shared. Retain existing performance budgets; introduce no new thresholds without user agreement.
- [ ] Inspect actual phone and tablet layouts, light/dark, normal/2x text, portrait lyrics and landscape lyrics. Check motion with reduced animations. Performance and gesture smoothness need a device observation; do not infer them from screenshots.
- [ ] Ask another agent to review the code, tests and actual screenshots. Address its findings before delivering.
- [ ] Build a clean signed preview, advance both versions beyond the latest delivered artifact, confirm signing certificate continuity, and place the APK in the repository root. Update .handoff/HANDOFF.md with results and limitations.

## Review focus

1. More must not layer a second modal above the timer sheet or trigger an action again after dismissal.
2. Changing tracks while More is open must use the new track's share/download callbacks and state. DownloadIndicators.kt currently remembers pending/remove-menu state without a track key: key the reused download subtree by track identity (including server) or reset that transient state explicitly. Test changing tracks while a download is pending and while its removal menu is open.
3. Lyrics keeps reachable play/pause and selected navigation on phones and tablets.
4. Hidden timer/download controls retain accessible status and existing failure/retry behavior.
5. Five controls plus the lyrics play/pause affordance must fit without shrinking hit areas.

## Evidence and limits

Design reviewed from the user's screenshot and current source. The static mobile detector scanned NowPlayingOverlay.kt and reported no findings; it cannot assess this row's visual density. The proposed player layout has not been built, rendered or usability-tested. No player code changes are included in the filter correction.

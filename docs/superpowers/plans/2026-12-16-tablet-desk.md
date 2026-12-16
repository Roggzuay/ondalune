# Tablet desk Implementation Plan

> Executed natively in one session, task by task. Steps use checkbox (`- [x]`) syntax for tracking.

**Goal:** Let tablet owners arrange the app: navigation, sidebar, a side panel, album pages and the player.

**Architecture:** One more `OptionGroup` (`tablet`) in `PageOptionFields`, saved in the same JSON as the other pages and left
out of `Themed`, like `actions`. `tabletDesk()` gives the options in force: the user's on a tablet, the defaults elsewhere.

**Tech Stack:** Kotlin, Compose, Material 3, Haze, Robolectric.

**Spec:** [2026-12-16-tablet-desk-design.md](../specs/2026-12-16-tablet-desk-design.md)

## Global Constraints

- Defaults draw 2.5.0 exactly. Never in a theme, always in a backup.
- Tablet = `smallestScreenWidthDp >= 600`. Panel, sidebar options and album split need 840 dp of window.
- Panel needs 480 dp left for the page. Widths: sidebar 200..320 (232), panel 280..440 (340), split 30..50 (38) percent.
- 16 ms theme and 100 ms tap budgets stay. Working tree stays uncommitted until the user has tested.

## Review Focus

- Saved panel on a window made narrow (split screen): no panel, mini player back.
- Nothing playing with the panel on: the page keeps the whole width.
- Navigation at the bottom with Ball: the ball rolls, and no rail is left behind.
- Long playlist list in a short window: pages and Settings stay reachable.
- Short landscape tablet (960x600): album beside its songs scrolls, nothing is cut off.

### Task 1: Options

**Files:** `data/model/PageOptions.kt`, `data/look/PageOptionFields.kt`, `ui/components/PageOptionHelpers.kt`; test `PageOptionsTest.kt`, `BackupTest.kt`, `TabletDeskTest.kt`

**Produces:** `TabletOptions`, `TabletNavPlace`, `SidebarStyle`, `SidebarList`, `SidePanel`, `PlayerBeside`, `TabletDesk` (presets), `TabletOptions.panelFits(window: Float, sidebar: Float): Boolean`, `@Composable tabletDesk(): TabletOptions`

- [x] Unit: every field round-trips; wrong types and out-of-range values fall back; `tablet` is refused by a theme import and never exported; kept in a backup; `panelFits` at its edges; each preset is recognised as itself, a changed one as none
- [x] Implement; tile counts use the tablet's when set, else Library's

### Task 2: Navigation and sidebar

**Files:** `MainShellScreen.kt`, `TabletLayout.kt`; test `TabletDeskIntegrationTest.kt`

- [x] Integration: bottom place shows the dock (Ball too) and no sidebar or rail, at 1280 and 800 dp; the fold survives a new start; glass, width; playlists and albums listed under the pages open their page; Settings always reachable
- [x] Implement

### Task 3: Side panel

**Files:** create `ui/screens/TabletPanel.kt`; `NowPlayingOverlay.kt` (queue list out of its sheet, so both share it); `MainShellScreen.kt`

- [x] Integration: each panel shows its content and controls call the player; hidden when nothing plays or the page would get under 480 dp; mini player hidden only with the now-playing panel
- [x] Implement

### Task 4: Album pages and player

**Files:** `HomeAndLibraryScreens.kt`, `NowPlayingOverlay.kt`

- [x] Integration: split album keeps its header while songs scroll, for each header, also at 960x600; player shows up next beside the cover, lyrics take its place when opened; cover on the right
- [x] Implement

### Task 5: Tablet layout group

**Files:** create `ui/screens/appearance/TabletControls.kt`; `AppearanceSettings.kt`

- [x] Integration: absent on a phone; presets apply and can be reset; tapping a part of the map opens its options; options that need more width say so
- [x] Implement

### Task 6: Ship check

- [x] Version 2.5.1 (490100; planned as 2.6.0), changelog, fastlane note; device E2E for a preset surviving a restart, on a tablet-sized screen
- [x] All stages, both builds; optimized preview to Blip; left uncommitted for the user's test

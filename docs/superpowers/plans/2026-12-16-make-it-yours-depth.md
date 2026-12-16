# Navigation order and deep customisation: implementation plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Let people choose which icon sits in which navigation slot, and give every main page the depth of control shown in the Symfonium screenshots, plus two things only Ondalune has.

**Architecture:** The navigation layout becomes an ordered list of destinations that always share the bar evenly. All new options live in one `PageOptions` value with one field table per group; that table drives saving, theme JSON (import, export, strict errors) and reset, so an option is declared once. Screens read it from `LocalStyleSpec`.

**Tech Stack:** Kotlin, Jetpack Compose, Material 3 Expressive, SharedPreferences, org.json, Robolectric, instrumented Compose tests.

**Spec:** `docs/superpowers/specs/2026-12-15-customization-references.md` (map of the nine screenshots) and the request of 2026-12-16: "re-order where each icon is located, home button in the middle, favorites on the left and lists on far right"; "copy the same features it had but not completely, Ondalune should have something unique of its own".

This replaces `2026-12-15-navigation-placement.md`, which read "positioning" as free placement with gaps.

## Global Constraints

- Every default equals today's look and behaviour. An upgrade changes nothing until someone changes an option.
- Theme files stay `version: 1`. Files saved with the old `{id, space}` buttons still load; their order is kept and their gaps are dropped.
- Behaviour (swipes, taps, start page) is saved and backed up but never travels in a theme file.
- Unknown or damaged saved values fall back to that one option's default, never to a crash or a full reset.
- Budgets: 16 ms to parse and apply a theme; 100 ms from tap to first frame on the device.
- Home and Library can't be taken off the bar, and Settings is always reachable.
- Check order: unit, integration, e2e, perf, ship; both `default` and `fdroid`.
- No commits or pushes. The preview goes to the phone first.

## Review Focus

1. An old saved `home@0.1;library@0.3;…` string or old theme file: the order survives, nothing resets.
2. Seven-entry, duplicate, empty or unknown navigation lists: the bar still shows Home and Library.
3. A destination taken off the bar while it is open, or chosen as the start page: the page stays reachable and Back goes Home.
4. Large text, narrow screens and six entries: every slot stays at least 48 dp wide and tappable.
5. A theme that sets one album option: the other album options stay as the person had them.

## What each screenshot control becomes

| Symfonium | Ondalune |
|---|---|
| Main navigation entries, order | **Task 1**: 3 to 6 entries from seven, dragged into order |
| Portrait style, bar transparency | Style exists; transparency and labels in **Task 3** |
| Landscape style, rail on the right | Rail exists; right side in **Task 3** |
| Search button in the top bar | **Task 3** |
| Default track action, expand player | **Task 5** |
| Swipe left, swipe right, long press starts multi-select | **Task 5** |
| Two extra track details, centre text, single line, favourite and offline marks, item counts | **Task 5** |
| Library shortcuts, columns portrait and landscape, spacing | **Task 4** |
| Home rows: order, visibility, gear per row, shortcuts | Order exists; gear and shortcuts in **Task 6** |
| Album header: size, background, overlay, title place, bold, favourite button | **Task 7** |
| Artist page | **Task 7** |
| Theme, font, colours, import, save, catalog | Exists (themes work) |
| Restore defaults per page | Every group, through the field table (**Task 2**) |
| Drop targets, audiobook action, internet radio | Skipped: Ondalune has no drag-and-drop queueing, audiobooks or radio |
| User rating as track detail | Skipped: the app no longer shows ratings; plays, key, BPM and others are offered instead |
| Weighted shuffle | Skipped: Smart Shuffle already has its own setting |
| Playback and slow-preparation messages, always-show filter bar, inverted sort arrows, hide back button, skip genre/artist details | Skipped: low value here, and each would add a switch most people never need |

**Only in Ondalune**

- **Customise this page (Task 8):** each page opens its own controls over itself, so the page changes live behind the sheet. Symfonium sends you to a settings tree.
- **Remix this look (Task 9):** spin a whole matching look like a slot machine, lock the reels you like, spin the rest, undo in one tap.

---

### Task 1: Navigation order

**Files:** rewrite `data/model/NavigationLayout.kt`, `ui/components/NavigationButtonLayout.kt`, `ui/screens/appearance/NavigationLayoutEditor.kt`; modify `ExpressiveComponents.kt` (`DockItems`), `MainShellScreen.kt`, `TabletLayout.kt`, `LookCodec.kt`, theme schema, fixtures and built-in themes. Tests: `NavigationLayoutTest`, `NavigationPlacementIntegrationTest`, `NavigationSettingsTest`, `NavigationPlacementE2ETest`, fixtures.

**Interfaces, produces:**
`NavigationLayout(ids: List<String>)` with `sanitized()`, `encode()`, `moved(id, toIndex)`, `with(id)`, `without(id)`, `slots(width): List<NavigationSlot>`; companion `Known`, `Required`, `Default`, `MinShown = 3`, `MaxShown = 6`, `decode(String?)`, `indexAt(x, width, count)`.

- [x] Unit tests: Favourites, Library, Home, Artists, Playlists puts Home's centre at exactly `width / 2` and all slots at `width / 5`; legacy `artists@0;home@0.2;…` decodes to its order; duplicates, unknown ids, two entries and seven entries are repaired; Home and Library can't be removed
- [x] Rewrite the model; run until green
- [x] Integration tests: dragging an icon over another swaps them and saves once; a cancelled drag saves nothing; Move left/right and the accessibility actions match; adding and removing entries; six entries at 320 dp stay 48 dp or wider; both bar styles draw the saved order
- [x] Editor and dock; tablet sidebar and rail use the same order; Search opens search, Settings opens Settings
- [x] Pages left off the bar stay reachable: Artists and Playlists return as Library tabs, Favourites as a Library chip
- [x] Theme JSON writes `"buttons": ["favourites", …]` and reads both forms
- [x] E2E: set Favourites first, Home in the middle, Playlists last; check positions on the real bar, tap each, recreate the activity, check again, reset

### Task 2: One table for every option

**Files:** create `data/model/PageOptions.kt`, `data/look/OptionTable.kt`, `data/look/PageOptionFields.kt`; modify `SubsonicModels.kt`, `SettingsStore.kt`, `StyleSpec.kt`, `Look.kt`, `LookCodec.kt`, `LookApplier.kt`, schema. Test: `PageOptionsTest`, `PageOptionsIntegrationTest`.

**Interfaces, produces:** `PageOptions(nav, lists, home, library, album, artist, actions)`; `OptionField<G>(name, type, get, set)`; `OptionGroup<G>(key, default, fields)` with `read(JSONObject)` lenient, `patch(JSONObject, path, errors)` strict, `write(G)`; `OptionPatch(values)`; `SettingsStore.setPages(transform)` and `resetPages(group)`; `StyleSpec.pages`. Saved as one JSON string in `cfg_pages`.

- [x] Unit test that walks every field of every group: a non-default value survives saving, loading, export and import; a wrong type falls back when loading and is an error at its exact path when importing
- [x] Test that `actions` never appears in exported JSON and is refused on import
- [x] Test that the schema lists exactly the fields and choices in the tables
- [x] Implement; add Library, Album page and Artist page to the parts of a theme people can choose on import

### Task 3: Navigation options

`labels` always / selected / never (always), `transparency` 0 to 100 (40, today's glass), `railOnRight` (off), `searchButton` (on; stays on unless Search is in the bar).

- [x] Unit: `barAlpha(base, 40) == base`, 0 is solid, 100 is clear
- [x] Integration: each label mode; icons keep their spoken names when labels are hidden

### Task 4: Library

`tabs` order and visibility, `columnsPortrait` and `columnsLandscape` (0 = automatic), `spacing` tight / normal / airy.

- [x] Unit: column choice for every width and setting. Integration: grid honours both; hidden tabs never strand the open one

### Task 5: Lists and gestures

`detail` and `secondDetail` (duration, plays): none, duration, plays, year, genre, BPM, key, track number, album. `centreTiles`, `singleLine`, `heart`, `offlineBadge`, `counts`. Gestures: `swipeRight` (favourite), `swipeLeft` (play next), `tap` (play), `longPress` (options), `expandPlayer`, `startPage`.

- [x] Unit: the detail line for a track with missing values has no stray separators. Integration: each gesture calls exactly its action, both swipes can be off

### Task 6: Home rows

Per-row `items` 4 to 30 (12) and `size` small / normal / large, behind a gear on each row of the Home editor; quick actions can be chosen and ordered.

- [x] Unit: round trip of per-row options. Integration: row length and size change; actions keep the chosen order

### Task 7: Album and artist pages

Album: `header` card / poster / banner, `coverSize`, `titleAlign`, `boldTitle`, `backdrop` blur / sharp / plain, `dim`, `favouriteButton`. Artist: `headerHeight`, `titleAlign`, `boldTitle`.

- [x] Integration: each header shows the cover, title, Play and Shuffle; long titles and large text don't clip; Back works in each

### Task 8: Customise this page

- [x] One set of controls per page, used both in a sheet opened from Home, Library, Album and Artist and in Appearance under Pages; each with its own reset
- [x] E2E: open an album, change its header from the page, see it change, recreate, still changed

### Task 9: Remix this look

`LookRemix.roll(settings, locked: Set<LookSection>, seed: Long): Look`, pure. Colours, fonts, shapes, hero, player and album page are drawn from combinations that belong together, not from independent random picks.

- [x] Unit: same seed gives the same look; locked parts never change; text contrast holds at 4.5:1 for 500 seeds; private settings untouched
- [x] Integration: spin, lock, spin, keep, undo. Reels don't spin with reduced motion

### Task 10: Ship check

- [ ] 10 stages green for both variants, device E2E, 16 ms and 100 ms budgets
      (2026-12-16: 8 of 10 green. Device E2E default stopped at test 19 of 33 on leftover test data, since fixed
      but not re-run; device E2E fdroid not run. Both need a device.)
- [ ] 2.5.0, changelogs, docs, handoff; upgrade smoke test over 2.4.2; optimized preview to Blip
      (2026-12-16: all but the upgrade smoke test, which needs a device.)

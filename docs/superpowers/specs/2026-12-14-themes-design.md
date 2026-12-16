# Ondalune — Themes (the look-and-feel engine)

Status: design, written 2026-12-14. Project 3 of 4 from the 2026-12-07 request (remix presets →
adaptive widgets → **themes** → DJ transitions). It starts after the widgets project ships.
Plan: `docs/superpowers/plans/2026-12-14-themes.md`. Its section "Changes to the spec from the
plan review" corrects §3.1 (the hero box ends at 540 dp, `variant`, no `buttonShape`), §4 (UUID
`id`), §7 (`transitionKey`), §8 (the VIEW filter, Undo) and §2 (the `Haptics` label). Where the
two disagree, that section wins.

## Intent

The user asked for this on 2026-12-07: "an engine or a manager that can make the user fully
customize how the app looks and feels and can make backup/presets out of it as JSON format, Just
like an app called 'Symfonium'". On 2026-12-14 they kept it third in line and asked for the plan
"detailed as much as possible". The same day they added:

> "add more verieties to the hero section, currently it has only one look with shapes the change
> images based on the mix but i want more shapes and layouts, either add it to the custome theme
> section or a section of it's own with presets"

What that means here:

- The listener can set everything about how Ondalune looks and feels, not only the few choices
  Appearance offers today.
- The Home hero (Your Mix) gets a choice of layouts and shape sets, picked from presets.
- A complete look can be saved as a **theme** and switched in one tap. It can be shared as a JSON
  file that anyone can open in Ondalune.
- Ondalune ships a few built-in themes, so the engine is useful before anyone makes one.

## Context: how it works today

- **Settings.** `PlayerCustomizationSettings` (`data/model/SubsonicModels.kt`) is stored by
  `SettingsStore` (`ui/viewmodel/SettingsStore.kt`) as `cfg_*` keys in SharedPreferences.
  - Appearance already offers:
    - `themeMode` (System, Light, Dark, Black);
    - `appColorSource` (COVER "Follow the cover", SOLID "One steady colour");
    - `headerFont` and `bodyFont` (`AppFont`: Theme, System and 10 bundled typefaces);
    - `cornerStylePreset` (EXPRESSIVE_ROUNDED, PILL_ORGANIC, SHARP_STUDIO);
    - `homeSections`, `playerBackgroundStyle` and `seekBarStyle`;
    - `dockStyle` and `hideMiniPlayerOnScroll`;
    - some player toggles.
  - `AppearanceSettingsContent` lives in `ui/screens/AppearanceSettings.kt`.
- **Style.** `StyleSpec` (`ui/theme/StyleSpec.kt`) has 16 fields:
  - fonts and `paletteStyle`;
  - `cornerFactor`, `standardShapes`, `artShape`, `rowArtShape`;
  - `cardRows`, `nowPlayingRow`, `cardTiles`, `artBorder`;
  - `monoBadges`, `eyebrows`, `pureBlack`, `shelfPlayButtons`, `defaultHome`.

  Only one instance exists, `OndaluneStyle`. `OndaluneExpressiveTheme` (`ui/theme/Theme.kt`)
  hard-codes `spec = OndaluneStyle` and provides it as `LocalStyleSpec`. Each field is read in
  only 1–3 places.
- **Colour.** `buildOndaluneColorScheme(context, seedHex, isDark, isAmoled)` picks the scheme like
  this:

  | Case | Scheme |
  |---|---|
  | No seed, Android 12+ | The phone's Material You scheme |
  | No seed, below Android 12 (minSdk is 24) | Ondalune coral `#FF6B5B` |
  | A seed | materialkolor `dynamicColorScheme` with `OndaluneStyle.paletteStyle` (Vibrant), or Monochrome for grey seeds, `SPEC_2025` |

  There is no colour the listener picks.
- **Seed priority.** In `MainShellScreen.kt` (~line 721) an artist portrait wins. The cover is
  used next, only when COVER is chosen. Otherwise there is no seed.
- **Fades.** A change of `transitionKey` fades the whole scheme over 380 ms. `FadingColors`
  explains why an app-wide fade on every track change stutters.
- **Home hero.** `YourMixHero` (`ui/screens/HomeSections.kt` ~171–340) draws one fixed collage
  with five `MixPiece`s:

  | Piece | Size | Position |
  |---|---|---|
  | Circle | 104 dp | x 0.0w, y 250 dp |
  | Pill, tilted −36° | 0.78w × 168 dp | x 0.14w, y 300 dp |
  | Cookie6Sided | 70 dp | x 0.66w, y 236 dp |
  | Circle | 132 dp | x w−136 dp, y 404 dp |
  | Cookie9Sided | 96 dp | x 4 dp, y 420 dp |

  - `MixPlayButton` morphs Circle to Cookie9Sided.
  - Only the covers change between mixes. Positions mix width fractions and dp; `rise` shifts
    the shapes up.
  - The entrance pop-in (`resting`, by order) and the launch zoom (`flyOut` from the button's
    centre) work from each piece's centre, so they work for any arrangement.
  - `mixArt` takes the first 5 albums, and `cover(i % size)` wraps.
  - Wide screens (≥ 600 dp) put the collage beside the title, at a width of
    `min(0.58 × width, 470 dp)` (`HomeSections.kt:246`). `rise` (200 dp) lifts the pieces there.
  - The entrance plays only on first appearance and after a launch. "New mix" replays nothing
    today.
- **Sharing files.** The `${applicationId}.share` FileProvider (`data/local/ShareFileProvider.kt`,
  `res/xml/share_paths.xml`, `cache/shared/`) is already in every build. The now-playing card and
  the problem report use it.
- **Seek bar.** No UI reads `seekBarStyle`. The player reads `animatedSquigglyWave`
  (`MainShellScreen.kt:1405`), and `setAnimatedSquigglyWave` writes both
  (`SettingsStore.kt:183-188`).
- **Other callers of `buildOndaluneColorScheme`:**
  - the player's cover scheme (`MainShellScreen.kt:715`, `:1383`);
  - `resolveDynamicSurfacePalette` for widgets and the notification (`Theme.kt:215`);
  - the launcher-icon colour (`OndaluneViewModel.kt:2046`).

  Inside the function, the palette is hard-coded (`Theme.kt:183`). The app theme remembers its
  scheme by `(seedHex, isDark, isAmoled)` (`Theme.kt:261`).
- **Backup.** `OndaluneBackup` (`data/backup/OndaluneBackup.kt`) already carries every `cfg_*`
  key, so appearance survives a full backup. A theme is a unit for sharing, not a second backup.
- **Widgets and notification** use `resolveDynamicSurfacePalette`, which is always dark. The
  widgets project owns that.
- **Remix plan, not built yet.**
  - Part 5 adds:
    - a FileProvider with authority `${applicationId}.presets` in both builds;
    - a VIEW intent-filter for `.ondalune-preset.json`;
    - routing in `MainActivity`;
    - `PresetSheets`.
  - Part 6 adds `GalleryClient`, `GalleryPublish` and the `Roggzuay/ondalune-presets`
    repository. Creating that repository needs the user's yes.

### Symfonium: what we take and what we don't (research 2026-12-07)

- **Taken:**
  - JSON export and import of a whole look;
  - a palette-style picker (TonalSpot, Vibrant, Expressive, Neutral, Monochrome, Fidelity,
    Content, Rainbow, FruitSalad) with contrast;
  - a picked seed colour;
  - modes including black;
  - a live preview before applying;
  - later, import of Material Theme Builder JSON.
- **Improved on:**
  - Forum reports of "invalid theme" give no reason. Our errors name the field that failed.
  - Symfonium's full-style format is undocumented. Ours is a public JSON Schema with fixtures.
- **Not taken:**
  - three separate file kinds; we use one file with sections;
  - Google Fonts by name, because it needs the network;
  - signed APK icon packs.

## Goals

1. **Every knob.** The listener can set every look-and-feel choice, both those in Appearance today
   and those hard-coded in `StyleSpec`. Three colour controls are new: a picked colour, palette
   style and contrast.
2. **Home hero variety.** The hero offers:
   - 8 layout presets;
   - 6 shape sets, which combine with any layout;
   - an option to deal a new layout and shape set with each new mix.
   It has its own Appearance group with a live preview, and a long-press on the hero opens it.
3. **Themes.** The listener can save the current look under a name, and can apply any saved or
   built-in theme in one tap with Undo. Themes can be renamed, deleted and duplicated.
4. **Files.** A theme can be shared as `.ondalune-theme.json`, exported to a file, or copied as
   text. It can be imported from a file, through "Open with Ondalune", or from pasted text.
   Every import goes through a preview.
5. **Partial apply.** A theme is made of sections, and import lets the listener untick
   sections. A missing section, or a missing field, leaves the listener's own setting alone.
6. **Built-in themes.** About 6, with original names, checked by the same validator as imports.
7. **No change on upgrade.** Every new setting defaults to today's `OndaluneStyle` value or
   today's hero.
8. **Later parts:**
   - Part 6: themes in the GitHub gallery.
   - Part 7 (optional): hand-set colour roles and Material Theme Builder import.

## Non-goals

- **Free-form layout editing**, such as dragging hero pieces or moving elements on a screen.
  Presets cover it. Free placement breaks across versions and screen sizes, and it would be a
  project of its own.
- **Widget and notification colours.** Project 2 owns them. A later theme-file version can add a
  `widgets` section once that project has shipped its settings.
- **The launcher icon** (`appIconVariant`, `iconFollowsTheme`). Switching the launcher alias
  disturbs the home screen, so a theme must not do it as a side effect.
- **Downloadable fonts or icon packs.**
- **Text size.** The phone's font scale covers it.
- **Per-screen themes.**

## Anti-goals: failures even if it works

- **A theme that changes behaviour.** It must never touch sound, crossfade, servers, updates,
  lyrics, downloads, motion artwork (which fetches video), 120 Hz, or anything else outside the
  allowlist in §4.
- **A theme that makes the app reach the network,** open a link, or show markup.
- **Unreadable text from a shared theme.** Parts 1–5 can't produce it, because schemes are
  generated. Part 7 adds a contrast guard before hand-set colours exist.
- **An upgrade that changes the look** for someone who never opens these settings.
- **A colour flash or stutter on apply.** Apply fades once, through the existing
  `transitionKey`.
- **A hero that slows Home.**
  - The entrance and the launch zoom must stay smooth with up to 8 pieces.
  - Pieces animate in the draw layer only, as now.
  - Reduced motion is respected.
- **Losing the previous look with no way back.** The user disliked short timers on 2026-12-13
  (the saved-sound strip), so Undo must not live only in a snackbar that times out.

## Constraints

- **Stack.** Kotlin, Compose, Material 3 Expressive. JSON goes through `org.json`, as in
  `OndaluneBackup` and `RecipeCodec`. No new serialization library.
- **Both builds** (GitHub and F-Droid, `-Pondalune.selfUpdate=false`) get every part. No network
  until Part 6, and then only while the gallery tab is open.
- **No new FileProvider.** Theme files are shared through the existing `${applicationId}.share`
  provider (`ShareFileProvider.uriFor`), written to `cache/shared/themes/`. Its `shared/` path
  already covers that folder. Sharing therefore doesn't depend on remix Part 5.
  - The `.ondalune-theme.json` VIEW intent-filter and the `MainActivity` routing are this
    project's.
  - If remix Task 5.1 has already added a preset VIEW route by then, the theme route goes in the
    same `when` and is not duplicated.
- **No Room change.** Saved themes are files (§6).
- **No fixed version numbers.** Remix 2.4.0 and 2.5.0, and widgets, land first. Each release takes
  the next versionCode under the build file's rule: "Bump for every delivered update, including
  previews."
- **AGENTS.md test stages.** unit → integration → e2e → perf, all passing before "done".
  - Integration classes go in `integrationTests` in `app/build.gradle.kts`.
  - Perf classes are named `*PerformanceTest`.
- **User workflow, per release.** Nothing is committed inside a release.
  1. Build the preview.
  2. Send it with `blip --file=<apk>`, no `--peer`.
  3. The user tests it.
  4. Ask once, as a yes/no, about a subagent review.
  5. Fix.
  6. Commit.
  7. Push and watch CI.
- **Copy.** Plain words and sentence case.

## Approaches

1. **Chosen: a picked colour with a generated scheme, every other knob exposed, hero presets,
   and one file with sections.**
   - Colours are one seed, a palette style and contrast. The scheme is always generated, so it
     is readable by construction.
   - It is cheap: the wiring exists. `StyleSpec` only needs to come from settings, and the hero's
     five hard-coded pieces become data.
   - Hand-set colours come later and are optional.
2. **Every colour role by hand from the start.** This is the most control. It needs a contrast
   guard, a 30+ role editor and Material Theme Builder import before anything ships. It is kept
   as Part 7.
3. **A theme as a raw snapshot of `cfg_*` keys.** Almost free, but rejected:
   - internal key names become a public format and break on any rename;
   - nothing validates it;
   - behaviour keys leak into it.
4. **A free-form hero or layout editor.** Rejected; see Non-goals.

The user didn't pick when asked on 2026-12-14, so the recommendation stands: approach 1 now and
approach 2 as Part 7. The user can change this at review.

## Design

### 1. New settings (engine)

New fields go in `PlayerCustomizationSettings`, each saved by `SettingsStore`. The defaults
reproduce today's look exactly.

| Field | Type, default | Key |
|---|---|---|
| `colorSeedHex` | `String = "#FF6B5B"` | `cfg_color_seed` |
| `paletteStyle` | `ThemePalette = VIBRANT` | `cfg_palette_style` |
| `contrast` | `Float = 0f` (−1..1) | `cfg_contrast` |
| `artShape` | `ArtShape = SQUIRCLE` | `cfg_art_shape` |
| `rowArtShape` | `ArtShape = SQUIRCLE` | `cfg_row_art_shape` |
| `artBorder` | `Boolean = true` | `cfg_art_border` |
| `standardShapes` | `Boolean = false` | `cfg_standard_shapes` |
| `cardRows` | `Boolean = false` | `cfg_card_rows` |
| `cardTiles` | `Boolean = true` | `cfg_card_tiles` |
| `shelfPlayButtons` | `Boolean = false` | `cfg_shelf_play` |
| `nowPlayingRow` | `NowPlayingRow = FIXED` | `cfg_now_playing_row` |
| `monoBadges` | `Boolean = true` | `cfg_mono_badges` |
| `eyebrows` | `Boolean = false` | `cfg_eyebrows` |
| `motionStyle` | `MotionStyle = EXPRESSIVE` (EXPRESSIVE, CALM) | `cfg_motion_style` |
| `heroLayout` | `HeroLayout = SCATTER` | `cfg_hero_layout` |
| `heroShapes` | `HeroShapeSet = CLASSIC` | `cfg_hero_shapes` |
| `heroVariety` | `HeroVariety = FIXED` (FIXED, EACH_MIX) | `cfg_hero_variety` |

- **`AppColorSource` gains `CUSTOM`** ("My colour"), which uses `colorSeedHex`. The two existing
  values keep their names, so stored prefs still parse.
- **`ThemePalette` is an app enum:** TONAL_SPOT, NEUTRAL, VIBRANT, EXPRESSIVE, RAINBOW,
  FRUIT_SALAD, MONOCHROME, FIDELITY, CONTENT. It maps 1:1 to materialkolor `PaletteStyle`, so the
  model doesn't depend on a library enum.
- **`fun PlayerCustomizationSettings.styleSpec(): StyleSpec`** goes in `StyleSpec.kt`.
  - `pureBlack = themeMode == AMOLED`.
  - `cornerFactor`, AUTO font resolution and `defaultHome` keep `OndaluneStyle` values.
  - `OndaluneExpressiveTheme` gains `spec: StyleSpec = OndaluneStyle`.
  - `MainShellScreen` passes `customizationSettings.styleSpec()`.
- **`buildOndaluneColorScheme`** gains two parameters:
  - `palette: ThemePalette = ThemePalette.VIBRANT`;
  - `contrast: Double = 0.0`.

  They are used on the seeded path, replacing the hard-coded `OndaluneStyle.paletteStyle` at
  `Theme.kt:183`. The grey-seed Monochrome rule is kept.
  - **The scope of palette and contrast** (builder-check call): every scheme the app paints from
    a seed for its own screens follows the listener's palette and contrast. That means:
    - the app theme with cover or My colour;
    - the player's cover scheme (`MainShellScreen.kt:715`, `:1383`), under every colour source;
    - artist pages.
  - **Callers left on the defaults:**
    - widgets and the notification (`resolveDynamicSurfacePalette`, which project 2 owns);
    - the launcher-icon colour (`OndaluneViewModel.kt:2046`).
  - **The Material You path** (SOLID on Android 12+) ignores both for the app shell. The player
    still follows them.
  - **UI text** under the two controls: "Shapes the colours made from your colour and from
    covers. Your phone's own colours stay as they are."
  - **Cache key.** The `remember` key at `Theme.kt:261` adds palette and contrast.
- **Seed priority** becomes: artist portrait, then cover (COVER), then `colorSeedHex` (CUSTOM),
  then none.
- **`motionStyle = CALM`** uses `MotionScheme.standard()`. The system's reduced-motion setting
  still wins.

### 2. Customise UI (Appearance)

`AppearanceSettingsContent` keeps its order. The existing tile and switch components are reused.

- **Theme (extended):**
  - a third colour-source tile, "My colour", opens the colour picker (§2a);
  - **Palette style**: tiles, each with a three-swatch miniature from the current seed;
  - **Contrast**: a slider from Softer to Stronger, with the default in the middle.
- **Home hero (new):** see §3.
- **Artwork (new):**
  - **Cover shape**: 13 tiles from `ArtShape`, drawn with `artShape()`;
  - **List cover shape**: the same tiles;
  - **Cover outline**: a switch.
- **Lists (new):**
  - **Rows as cards** and **Tiles as cards**;
  - **Play buttons on shelves**;
  - **Now playing row**: 5 tiles (Fixed, Tonal, Tertiary, Solid, Soft), each a mini row.
- **Fonts (extended):**
  - **Mono badges**: codec and bitrate in monospace;
  - **Small labels over titles** (`eyebrows`).
- **Corners (extended):** **Standard Material shapes**.
- **Feel (new):**
  - **Motion**: Expressive or Calm tiles;
  - **Haptic wobble**, moved here from where it is today.

#### 2a. Colour picker

A bottom sheet with:

- a hue ring plus saturation and brightness;
- 12 swatches, including warm cream, atomic teal, chrome silver and coral;
- a hex field that accepts `#RRGGBB`;
- a live strip of the generated scheme (primary, secondary, tertiary, surface, on-surface).

Saving writes `colorSeedHex` and selects CUSTOM.

### 3. Home hero layouts and shapes

#### 3.1 The model

The hero becomes data in `ui/screens/hero/HeroLayouts.kt`:

```kotlin
enum class HeroRole { ROUND, LONG, ACCENT, BIG }   // which shape of the set a piece takes

/** A length along the collage: a fraction of its width plus a fixed dp offset, e.g. w − 136 dp = Span(1f, (-136).dp). */
data class Span(val ofWidth: Float = 0f, val plus: Dp = 0.dp)

data class HeroPiece(
    val role: HeroRole,
    val cover: Int,          // which mix cover (index into mixArt covers, wrapping)
    val x: Span,             // left edge, from the collage's left
    val y: Dp,               // top, in the collage box (see below)
    val width: Span,
    val height: Span? = null,      // null = same as width
    val rotation: Float = 0f,
    val sway: Float,         // phase for `resting`
    val order: Int,          // entrance order for `resting`
)

data class HeroArrangement(val pieces: List<HeroPiece>, val buttonShape: HeroRole)

enum class HeroLayout { SCATTER, ORBIT, STACK, MOSAIC, BLOOM, SKYLINE, DUO, CONFETTI }

enum class HeroShapeSet { CLASSIC, PETALS, SPIKY, GEOMETRIC, PIXEL, MIXED }
```

- **The collage box** (builder-check call) is the rectangle the pieces may use: `w` wide from the
  collage's `left`, and from y = 220 dp to y = 560 dp in today's coordinates, before `rise` is
  subtracted.
  - `w` is the full content width on phones, and `min(0.58 × width, 470 dp)` on wide screens.
  - The bounds test checks every piece's rotated bounding box against it. It allows the 7 dp
    sway and the 0.6–1.0 entrance scale, which only shrink pieces.
- **Covers.** `mixArt` takes up to **8** albums (from 5). A layout with more pieces than covers
  repeats covers through `cover % size`, as today.
- `fun HeroLayout.arrangement(): HeroArrangement` holds the preset tables. Scatter's table
  reproduces today's five calls exactly, including cover indices 1, 0, 4, 2, 3 and sway phases
  1.4, 0, 2.2, 3.1, 4.4.
- `fun HeroShapeSet.shapeFor(role: HeroRole, index: Int, mixKey: Int): Shape` returns cached
  `PolygonShape`s from `MaterialShapes`, as `StyleSpec.artShape` does.
- `YourMixHero` draws `arrangement.pieces` in order, calling `MixPiece` with the same entrance
  and launch modifiers.
- `MixPlayButton` morphs from Circle to the set's button shape.

#### 3.2 Layout presets

All pieces stay inside the collage box at the content widths that matter:

- phones at 320, 360 and 411 dp;
- wide screens where w = 348 dp (a 600 dp window) and w = 470 dp (an 810 dp or wider window).

| Layout | Pieces | Arrangement |
|---|---|---|
| Scatter (default) | 5 | Today's collage, exactly (the table in Context). |
| Orbit | 6 | One BIG circle like a record, left of centre. Five small ROUND pieces on an ellipse around it, each slightly larger than the last. |
| Stack | 4 | LONG pieces fanned like a hand of cards from a point below the middle, rotations −14°, −5°, +5°, +14°. |
| Mosaic | 6 | A loose 3 × 2 grid with alternating large and small sizes, tilted ±4°. |
| Bloom | 6 | ACCENT petals at equal angles round a centre, each turned to face outwards. |
| Skyline | 5 | Tall LONG pieces side by side at different heights, like equaliser bars. |
| Duo | 2 | Two big overlapping pieces, BIG and LONG, for a quiet look. |
| Confetti | 8 | Small mixed pieces scattered over the whole box, with larger rotations. |

The play button keeps its place (top end on phones, top start on wide screens). No preset puts a
piece over the button's centre.

#### 3.3 Shape sets

Each set maps the four roles to `MaterialShapes`.

| Set | ROUND | LONG | ACCENT | BIG | Button morph |
|---|---|---|---|---|---|
| Classic (default) | Circle | pill (`RoundedCornerShape(50)`) | Cookie6Sided / Cookie9Sided | Circle | Circle → Cookie9Sided |
| Petals | Flower | Oval | Clover4Leaf | Puffy | Circle → Flower |
| Spiky | Sunny | Slanted | Burst | VerySunny | Circle → SoftBurst |
| Geometric | Pentagon | Pill | Diamond / Triangle | Square | Circle → Gem |
| Pixel | PixelCircle | Square | PixelTriangle | PixelCircle | Square → PixelCircle |
| Mixed | Each piece gets a different shape, chosen by its index and the mix (`mixKey`), so it is stable for one mix and new with the next. | | | | Circle → Cookie9Sided |

- **Classic on Scatter must draw exactly today's collage.** A test pins it.
- Every `MaterialShapes` name above was checked on 2026-12-14 against the material3 version in
  use (1.5.0-beta02), and all exist. If a later library update removes one, the builder swaps in
  the nearest shape and updates this table.

#### 3.4 Variety

- **FIXED** always uses the chosen layout and set.
- **EACH_MIX** ("A new style with each mix") deals a layout and a set from `mixKey`, the hash of
  the current mix's track ids.
  - **The style stays put while the mix is the same.** That includes after a restart, because the
    deal is stored.
  - **Stored state** (builder-check call). `cfg_hero_last` holds `"<mixKey>:<LAYOUT>:<SET>"`.
    1. When `mixKey` changes, the deal is the pair at `mixKey mod 48` (8 layouts × 6 sets).
    2. If that equals the stored pair, it steps to the next pair.
    3. The new pair is stored.

    `cfg_hero_last` is not part of a theme. The backup may carry it, which is harmless.
- **New behaviour: the entrance on a new mix.** When the hero's covers change because of "New
  mix", the pop-in entrance replays, under both FIXED and EACH_MIX. Today nothing replays. Under
  reduced motion the change is instant.

#### 3.5 UI

The **Home hero** group in Appearance has:

- **A live preview.** This is the real `YourMixHero` composable scaled to about 60%, with the
  listener's own covers. Tapping it replays the entrance instead of starting a mix.
- **Layout.** 8 tiles, each a schematic of its pieces drawn in the current shape set.
- **Shapes.** 6 chips, each showing its four shapes.
- **A new style with each mix.** A switch.

**Long-press on the hero** on Home opens the same controls in a bottom sheet, titled "Hero
style". A tap still plays.

### 4. The theme file

In code the model is called `Look`, because `Theme` is taken by Compose. In the UI it is a
"theme".

- One JSON document, `.ondalune-theme.json`, `application/json`, ≤ 16 KB.

```json
{
  "format": "ondalune-theme",
  "version": 1,
  "id": "6d1e…uuid",
  "name": "Atomic Teal",
  "author": "rogg",
  "description": "Cream and teal, rounded and calm.",
  "createdAt": "2026-12-14T10:00:00Z",
  "colors":     { "mode": "dark", "source": "custom", "seed": "#2BB3A3", "palette": "expressive", "contrast": 0.25 },
  "text":       { "header": "syne", "body": "figtree", "monoBadges": true, "eyebrows": true },
  "shapes":     { "corners": "pill", "art": "cookie", "rowArt": "circle", "artBorder": false, "standardShapes": false },
  "lists":      { "cardRows": true, "cardTiles": true, "shelfPlayButtons": true, "nowPlayingRow": "tonal", "codecBadges": true },
  "home":       { "sections": ["yourMix", "jumpBackIn", "recentlyAdded", "favouriteTracks"] },
  "hero":       { "layout": "orbit", "shapes": "petals", "variety": "fixed" },
  "player":     { "background": "meshSpin", "seekBar": "squiggly", "remainingTime": false, "formatBadge": true, "starButton": true },
  "navigation": { "dock": "floating", "hideMiniPlayerOnScroll": true },
  "feel":       { "motion": "expressive", "haptics": true }
}
```

**The allowlist.** A theme carries only these settings. Anything else is rejected.

| Section | Field | Setting | Values |
|---|---|---|---|
| colors | mode | themeMode | system, light, dark, black |
| | source | appColorSource | system (SOLID), cover (COVER), custom (CUSTOM) |
| | seed | colorSeedHex | `#RRGGBB`. Required when source = custom. |
| | palette | paletteStyle | tonalSpot, neutral, vibrant, expressive, rainbow, fruitSalad, monochrome, fidelity, content |
| | contrast | contrast | number, −1.0..1.0 |
| text | header, body | headerFont, bodyFont | theme, system, figtree, unbounded, flexWide, robotoFlex, bricolage, syne, fraunces, spaceGrotesk, fredoka, mono |
| | monoBadges, eyebrows | same | boolean |
| shapes | corners | cornerStylePreset | expressive, pill, studio |
| | art, rowArt | artShape, rowArtShape | squircle, rounded, square, circle, pill, flower, cookie, clover, sunny, puffy, gem, arch, mixed |
| | artBorder, standardShapes | same | boolean |
| lists | cardRows, cardTiles, shelfPlayButtons | same | boolean |
| | nowPlayingRow | same | fixed, tonal, tertiary, solid, soft |
| | codecBadges | showCodecBadgesInLists | boolean |
| home | sections | homeSections | `"default"` (the built-in order; stored as an empty list), or a list of 1..N unique `HomeSection` names in camelCase |
| hero | layout | heroLayout | scatter, orbit, stack, mosaic, bloom, skyline, duo, confetti |
| | shapes | heroShapes | classic, petals, spiky, geometric, pixel, mixed |
| | variety | heroVariety | fixed, eachMix |
| player | background | playerBackgroundStyle | artworkGlow, meshSpin, comic, ripple, artworkReactive, tide, lava, orbits, stardust |
| | seekBar | animatedSquigglyWave (and seekBarStyle, through the existing paired setter) | squiggly, linear |
| | remainingTime, formatBadge, starButton | showRemainingTime, showTechnicalFormatBadge, showPlayerStarButton | boolean |
| navigation | dock | dockStyle | floating, standard (STATIC) |
| | hideMiniPlayerOnScroll | same | boolean |
| feel | motion | motionStyle | expressive, calm |
| | haptics | hapticWobbleButtons | boolean |

**Rules:**

- **JSON names are their own vocabulary.** `LookCodec` maps them to enum constants in explicit,
  exhaustive tables, so renaming a Kotlin constant can't break old files. A test pins every name.
- **Absent means "keep yours"**, for a section or a field. A present section may be partial.
- **Strict reading. Every failure names its path**, for example `colors.seed: "#12345" is not a
  colour like #2BB3A3`.
  - Rejected:
    - an unknown key or enum name;
    - a number out of range (never clamped);
    - a wrong type;
    - duplicate or empty home sections;
    - `custom` with no seed;
    - a file over 16 KB;
    - a `format` other than `ondalune-theme`.
  - A newer `version` gets "Update Ondalune to use this theme."
- **Text rules follow presets.**
  - `name` 1–60 characters, `author` ≤ 40, `description` ≤ 280.
  - No control characters, no `<` or `>`, no URLs.
  - Text is always shown as plain text.
- **Schema.** `themes/schema/ondalune-theme.schema.json` (JSON Schema 2020-12) with
  `themes/schema/fixtures/{valid,invalid}/*.json`.
  - An app unit test runs every fixture through the Kotlin validator.
  - The Part 6 gallery check runs the same fixtures, so the two can't drift.
- **Export writes every section.**

### 5. Built-in themes

- They live in `app/src/main/assets/themes/*.ondalune-theme.json`, read through the same
  validator.
- A unit test loads every asset and fails on any rejection.
- They are read-only. "Duplicate" makes an editable copy.

| Name | Idea |
|---|---|
| Ondalune | Today's defaults exactly. "Back to default" is just this theme. |
| Atomic | Retro-futurist. Teal seed, Syne / Space Grotesk, pill corners, gem covers, mesh background, Orbit hero with Geometric shapes. |
| Rubber Hose | Warm cartoon. Cream-orange seed, Fredoka, puffy covers, comic background, soft row, wobble on, Bloom hero with Petals. |
| Chrome Y2K | Silver-blue seed, Fidelity palette, Unbounded / Flex Wide, circle covers, ripple background, Confetti hero with Pixel shapes. |
| Paper | Light mode, Monochrome palette, Fraunces / Figtree, square covers, linear seek bar, Calm motion, Stack hero with Geometric shapes. |
| Midnight | Black mode, cover colours, Neutral palette, Space Grotesk, studio corners, mono badges, Skyline hero with Classic shapes. |

The builder tunes the values on a device. The names are original, with no game, studio or brand
names.

### 6. Saved themes and the active theme

- **Files.** One file per theme at `filesDir/themes/<id>.ondalune-theme.json`. `LookRepository`
  lists them newest first.
  - The cap is 50. A 51st save asks the listener to delete one.
  - There is no Room table: themes need no queries, and files avoid a schema bump while remix and
    widgets also migrate.
- **Active theme.** `cfg_active_theme` holds the last applied id. Built-ins are
  `builtin:<file>`.
  - **"Edited"** shows when current settings differ from that theme in any field it sets.
  - The row then offers **Update "<name>"** (own themes only) and **Save as new**.
- **Undo without a timer.**
  - Before every apply, the full current look is saved to `cfg_previous_look` as theme JSON.
  - The snackbar "Applied <name> · Undo" uses the long duration.
  - After that, the Themes row keeps an **Undo** chip until the next apply or until Appearance
    is left.
- **Backup.** `OndaluneBackup.encode` gains a `"themes"` array holding each saved theme's JSON
  text.
  - No version bump, as with `rememberedLoops`.
  - Restore writes the themes that pass the validator and counts the rest as skipped.
  - `BackupData.summary()` adds "N themes".

### 7. Applying a theme

- **`LookApplier.apply(settings, look, sections: Set<LookSection>): PlayerCustomizationSettings`**
  is pure. It copies only present fields of the chosen sections.
- **`ThemeController`**, in the ViewModel layer, applies a theme in four steps:
  1. Save the previous look.
  2. Run `settingsStore.update { LookApplier.apply(it, look, sections) }`: one write and one
     recomposition.
  3. Set `cfg_active_theme`.
  4. Bump an apply counter that `MainShellScreen` folds into `transitionKey` (`"theme:<n>"`).
  The colours then fade once over the existing 380 ms, and everything else lands in that frame.

### 8. The Themes UI

At the top of Appearance there is a **Themes** row, a horizontal list of cards:

```
Themes                                              Import ▾
┌────────┐ ┌────────┐ ┌────────┐ ┌────────┐ ┌──────┐
│▓▓ ♪ ▢▢ │ │▓▓ ♪ ○○ │ │░░ ♪ ◇◇ │ │▓▓ ♪ ▢▢ │ │  +   │
│ ━━━━   │ │ ━━━━   │ │ ━━━━   │ │ ━━━━   │ │ Save │
│Ondalune│ │ Atomic │ │ Paper  │ │My night│ │ look │
└────────┘ └────────┘ └────────┘ └────────┘ └──────┘
 ● in use · Edited          [Undo]
```

- **Cards are live miniatures** (`ThemePreview`).
  - Each shows a tiny hero schematic, a shelf, a mini-player row and a button, inside a nested
    `MaterialExpressiveTheme` built from that theme.
  - Cards are a fixed size, and only visible cards are drawn.
  - A cover-source theme previews with the current cover's seed, or coral when nothing is
    playing.
  - A system-source theme previews Material You on Android 12+, and coral below that.
- **Tap applies it** with Undo (§6).
- **The ⋮ menu or a long-press** offers:
  - Apply some parts… (the section sheet)
  - Rename
  - Duplicate
  - Update from current look (own themes only)
  - Share
  - Export to file
  - Copy as text
  - Delete (own themes only; it asks first)
- **"Save look"** asks for a name and an optional description, then saves every section.
- **Import ▾**: From file (SAF `OpenDocument`, `application/json`) or Paste text. "Open with
  Ondalune" on a `.ondalune-theme.json` arrives through the VIEW intent-filter.
- **The import preview** shows:
  - the name, author and description;
  - the miniature in light and dark;
  - one checkbox row per present section, ticked by default, with a summary such as "Fonts: Syne
    and Figtree" or "Hero: Orbit, Petals";
  - **Try** (apply with Undo, not saved), **Save**, and **Save and apply**.

  An invalid file shows only the path-named reasons.
- **Share** sends `ACTION_SEND` with a content URI for
  `cache/shared/themes/<slug>.ondalune-theme.json` from the existing `share` FileProvider (`ShareFileProvider.uriFor`), plus the JSON as
  `EXTRA_TEXT`.

### 9. Gallery (Part 6)

- **Repository.** The same repo, `Roggzuay/ondalune-presets`, under
  `themes/<github-login>/<slug>.json`, with `themes/index.json` rebuilt by the same workflow.
- **Index entries carry:**
  - `path`, `sha256`, `updatedAt`;
  - `name`, `author`, `githubUser`, `description`;
  - `preview`: mode, seed, palette, header font, art shape, hero layout and set, background.
    That is enough to draw the miniature without downloading. No screenshots.
- **The check.** The remix `check_pr.py` routes `themes/**` to the theme schema with the same
  rules:
  - only the author's own folder;
  - at most 5 files;
  - a size cap;
  - no checkout of PR content.
- **In the app, a Browse tab:**
  - **Try** applies with Undo.
  - **Save** verifies the sha256 and validates the file.
  - **Share to gallery** uses `GalleryPublish.proposeUrl`.
- **No network** unless Browse is open.
- **Depends on** remix Part 6 and the user's yes.

### 10. Hand-set colours and Material Theme Builder import (Part 7, optional)

- **The format.** `colors.scheme: { "light": {role: "#RRGGBB"…}, "dark": {…} }`, with roles named
  as in Material 3 `ColorScheme`. Roles left out are generated from `seed`. This is
  `version: 2`; version 1 apps reject it with the update message.
- **Contrast guard.** It uses the WCAG ratio for every text-on-fill pair:
  - onX over X;
  - onSurface and onSurfaceVariant over every surface container;
  - the inverse pair.

  | Ratio | Result |
  |---|---|
  | Below 3:1 | Rejected, naming the pair |
  | 3:1 to 4.5:1 | Shown with "Some text may be hard to read" and the pairs |

  It runs on import and in the editor.
- **Editor.** Appearance → Theme → "Edit colours":
  - roles grouped by family;
  - the colour picker for each role;
  - a light/dark switch;
  - a live miniature.
- **Material Theme Builder import.** It reads `schemes.light`, `schemes.dark` and `seed` from an
  export and ignores the rest. The cap is 256 KB. The file then goes through the normal import
  preview.

## Delivery order

| Release | Parts | Contents | When |
|---|---|---|---|
| "Make it yours" | Parts 1–3 (engine, Customise, Home hero) | New settings, colour picker, palette, contrast, shapes, lists, feel, hero layouts and shape sets. No theme files yet. | First |
| "Themes" | Parts 4–5 (theme file, Themes UI) | Built-ins, save, apply, Undo, share, import, backup. | Second |
| Gallery | Part 6 | | After remix Part 6 and the user's yes |
| Hand-set colours | Part 7 | | Only if still wanted after Parts 1–5 |

## Testing (AGENTS.md layers)

- **Unit:**
  - **Settings and defaults:** defaults match `OndaluneStyle` field by field; every new key
    round-trips; the `styleSpec()` mapping is right; the colour pipeline uses palette and
    contrast only on seeded paths.
  - **Hero geometry:**
    - Scatter + Classic equals today's five pieces;
    - every preset stays inside the box at phone widths 320, 360 and 411 dp, and at wide-screen w = 348 and 470 dp;
    - no piece covers the button centre;
    - Mixed is stable for one `mixKey`;
    - EACH_MIX never repeats the last pair.
  - **Theme files:**
    - `LookCodec` round-trips;
    - every invalid fixture is rejected with the expected path;
    - the name tables are pinned and exhaustive;
    - `LookApplier` changes only the chosen sections and present fields;
    - "edited" detection works.
  - **Storage and backup:**
    - the repository's cap, rename and delete work;
    - the backup `themes` array is read and written;
    - old backups still read.
- **Integration** (classes added to `integrationTests`):
  - `ThemeEngineIntegrationTest`: settings → `OndaluneExpressiveTheme` → resolved typography,
    shapes, `LocalStyleSpec` and scheme.
  - `HeroLayoutIntegrationTest`: settings → `YourMixHero` → piece count, shapes and bounds, read
    through test tags in a Robolectric compose test.
  - `ThemeImportIntegrationTest`: text → validator → preview model → apply → persisted prefs →
    resolved theme.
  - `ThemeBackupIntegrationTest`: save themes → back up → clear → restore → list.
- **E2E (androidTest):**
  - `CustomiseE2ETest`: choose My colour, a palette, a cover shape and Calm motion, recreate the
    activity, and they persist.
  - `HeroStyleE2ETest`: long-press the hero → choose Orbit and Petals → Home shows 6 pieces → the
    choice persists after recreation → a tap still plays.
  - `ThemesE2ETest`:
    - apply a built-in, then Undo;
    - save the look;
    - check the share intent;
    - VIEW-intent import of a fixture → Try → Save and apply → the persisted prefs equal the
      fixture;
    - an invalid file shows the named error and changes nothing.
- **Perf** (`*PerformanceTest`; budgets are open decision 1). Each runs 10 warm-ups and 20 runs
  and prints `elapsedMs` and `budgetMs`, as `EffectChainPerformanceTest` does.
  - `LookCodecPerformanceTest`: decode and validate a 16 KB theme.
  - `ThemeApplyPerformanceTest`: `LookApplier.apply` plus a seeded scheme build.
  - `HeroArrangementPerformanceTest`: building the arrangement and its shapes for the 8-piece
    Confetti layout.

## Calls made after the builder check (2026-12-14, Sonnet 5.5)

The user can overrule any of these at review.

1. **Seek bar.** The file has one `player.seekBar` field (`squiggly` or `linear`) that drives
   `animatedSquigglyWave` through the existing paired setter. There is no separate
   `animatedWave` field: `seekBarStyle` alone does nothing on screen, so two fields could
   disagree.
2. **Home order.** `home.sections` accepts `"default"`, so the built-in Ondalune theme really
   resets Home, and exporting a default-Home look writes `"default"`. A theme may hide Your Mix.
   When it does, the import preview says "This theme hides the Your Mix hero" and leaves the
   Home section ticked. The listener decides.
3. **Hero geometry.** Positions use `Span` (a fraction of the width plus dp), and the bounds
   rule uses a defined collage box. `mixArt` takes up to 8 covers. Scatter's table reproduces
   today's call arguments exactly.
4. **Palette and contrast scope.** They apply to the app's own seeded schemes, including the
   player's cover scheme. They don't apply to widgets, the notification or the launcher icon.
5. **EACH_MIX** is stored in `cfg_hero_last`, so "never the same pair twice in a row" holds across
   restarts.
6. **Sharing** uses the existing `share` FileProvider. There is no dependency on remix Part 5 for
   sharing.
7. **"New mix" replays the hero's entrance.** This is new behaviour; reduced motion skips it.

## Left to the builder

- The colour picker's internals, the swatches, and how the miniatures are drawn.
- The exact values of the built-in themes and the hero preset coordinates, tuned on a device
  within the bounds rules.
- Swapping a `MaterialShapes` name that doesn't exist for the nearest one.
- Where each new control sits within its Appearance group.
- The wording of section summaries.

## Open decisions (the user's)

1. **Performance budgets** (AGENTS.md: ask). Proposed:
   - decode and validate a 16 KB theme in ≤ 20 ms median (JVM);
   - apply plus a scheme build in ≤ 16 ms median (JVM);
   - Confetti arrangement build in ≤ 4 ms median (JVM);
   - on the device, from tapping a theme to the first frame in ≤ 100 ms.
2. **The approach.** By default approach 1 now and Part 7 (hand-set colours) later. Part 7 could
   be dropped or brought forward.
3. **The built-in theme list and names, and the hero preset list and names.**
4. **The gallery.** Themes in the same `ondalune-presets` repo (proposed), or a separate one.

# Ondalune — Remix presets (shareable sound presets)

Date: 2026-12-07
Status: approved 2026-12-07. Project 1 of 4 (then adaptive widgets, the look-and-feel
engine, DJ transitions between songs).

## Intent

A preset is **a remix recipe**: the user builds it on a song they love, saves it, and shares
it, and anyone can apply it to any song. In the user's words:

> let's say I have a favorite song, with that amount of reverb and this type of pitch and that
> set of eq band and I wanna save it and share it with people, it'll kinda be like i made a
> remix but instead it's the same song with those presets.
>
> what will be shared is the preset itself whether the eq is included or not, though it's not
> worth sharing if it's only reverb and pitch and speed, that's why I need more

Three things follow from that:

1. The sound engine needs **more to offer** than speed, pitch, and reverb, and the EQ has to
   actually work (today only 3 of its 5 bands do anything; see Context).
2. A preset can carry **moments tied to its song**: a loop at 1:12, a start at the drop, the
   filter opening on the chorus. They play only when the listener has that same song; on any
   other song only the sound applies.
3. Presets are shared **as files and through a gallery on GitHub**. Any valid file goes live
   without a human review; validation is the gatekeeper.

## Context: how it works today

Paths are under `app/src/main/java/io/github/roggzuay/ondalune/`.

- **Own audio engine**, not Media3: `audio/OndaluneAudioEngine.kt` decodes with
  MediaExtractor + MediaCodec into float PCM and writes one `AudioTrack`.
  - The DSP chain is in `processRealtimeStereoChunk` (around L1224): vinyl → EQ → reverb
    (`audio/OndaluneReverbDsp.kt`) → crossfeed → master gain and clamp.
  - Speed and pitch go through `PlaybackParams` (around L1573).
  - A fallback path uses `MediaPlayer` with `android.media.audiofx`; it applies only the
    preset's bands, never custom ones (L1470, L1504–1571).
  - Nothing applies while casting.
- **The EQ bug.** The UI shows 5 bands (60 Hz, 230 Hz, 910 Hz, 3.6 kHz, 14 kHz, ±10 dB). The
  engine splits the signal with one-pole filters into 3 ranges, cornered near 590 Hz and
  3.4 kHz, and reads only `bands[0]`, `bands[2]`, and `bands[4]` (L1240–1274). Bands 2 and 4
  do nothing on any output, and the engine clamps at ±12 while the UI and storage use ±10
  (L985). The user had noticed this and put it down to Bluetooth.
- **Two-song mixing exists.** `audio/PcmSources.kt` `TransitionMixer` (L544) mixes two
  decoders sample by sample for an equal-power crossfade.
- **Tempo exists, sometimes.** `data/model/SongFeatures.kt` estimates BPM by onset
  autocorrelation. Analysis is off by default and covers only downloaded files
  (`data/local/SongAnalysis.kt`). It gives a tempo, not where the downbeat falls.
- **Audible position exists.** `audio/AudibleClock.kt` drives lyric timing.
- **Sound model and storage.**
  - `data/model/SoundProfiles.kt` `StoredSound` holds speed, pitch mode and ratio, reverb, EQ
    preset, and EQ bands as a comma string.
  - It is `@Embedded` in the Room entity `SoundProfile`, keyed on serverId + scope
    (TRACK or ALBUM) + scopeId, and in `PlayHistoryEntry`. The database is at version 11.
  - The live sound lives in SharedPreferences (`ui/viewmodel/SoundController.kt`).
  - Named EQ curves are a prefs string (`eq_curves`, at most 12).
  - `ui/viewmodel/SoundProfileController.kt` looks up track then album and glides into a
    profile with `blendTo`.
- **Backup.** `data/backup/OndaluneBackup.kt` writes `format: "ondalune-backup"`, version 1,
  with org.json. Profiles are keyed by a hashed server key. Restore goes through SAF.
- **Network.** OkHttp and org.json; there is no serialization library. The update checker
  (`data/update/Updates.kt`) reads GitHub with ETag caching and is gated by
  `BuildConfig.SELF_UPDATE`, which is off in the F-Droid build. `Diagnostics.kt` lists the
  hosts the app contacts.
- **FileProvider** is removed in the F-Droid manifest (`src/noSelfUpdate/AndroidManifest.xml`).
- **UI.**
  - The sound lab is `SonicLabModalOverlay`, and speed, pitch, and reverb are in
    `SpeedPitchStudioModal`, both in `ui/screens/DiscoverAndServerScreens.kt`.
  - Saved sounds are in `ui/screens/SoundProfilesSheet.kt`.
  - The progress bar is in `NowPlayingOverlay.kt`.

## Goals

- The EQ does what its sliders say, at every band, on every output.
- New effects that make a preset worth sharing: filter, echo, movement, width, character,
  and punch (listed below).
- Live **marks**: while a song plays, tapping Mark records a moment. The Mark button can be
  set to fire a loop, a stutter, or another quick action instantly.
- One **recipe** format (versioned JSON) used for on-device storage, backup, file sharing, and
  the gallery.
- Share a preset as a file through any app. Browse, try, and save presets from an in-app
  gallery backed by GitHub. Publish to the gallery from the app.
- Gallery submissions merge automatically when valid. No preset can carry anything that runs.

## Non-goals

- **Headphone-correction EQ** (AutoEq or Equalizer APO files). That corrects a device, which
  is a different job from a remix.
- **A waveform timeline editor.** Marks are made live; a timeline may come later.
- **Transitions between songs.** Crossfade styles, beat-matched blends, and AutoMix are
  project 4. This project only keeps the existing crossfade working.
- **Any Ondalune server, account system, or website.**
- **Effects while casting.** Same as today.

## Anti-goals: failures even if it works

- Tapping Mark has **audible lag**.
- A preset from the gallery can make the app fetch, open, or run anything, or show text that
  isn't plain text.
- Effects at their neutral values **cost CPU or change the sound**. A bypassed stage must be
  bit-transparent, apart from float rounding.
- Playback stutters or frames drop with every effect on.
- A user's existing per-song and per-album sounds are lost in the migration.
- A preset made for one song fires its 1:12 loop on a different song.

## Constraints

- minSdk 24, targetSdk 36, compileSdk 37. Two variants: GitHub and F-Droid
  (`-Pondalune.selfUpdate=false`). The gallery ships in both builds.
- GPL-3.0 app on F-Droid, so no proprietary libraries. No new libraries are needed: every
  effect is a few hundred lines of DSP (biquads, delay lines, LFOs, waveshapers).
- JSON goes through org.json, as in backup. Adding kotlinx.serialization is not justified.
- AGENTS.md test layers apply: unit, integration, E2E, and perf, with CI blocking in that
  order.
- Release flow as for 2.2.x: a preview APK to device m3q, the user tests, an optional review,
  then commit and release.

## Approaches

- **A. One recipe format everywhere** (chosen by the user).
  - A preset is one versioned JSON document: effects, marks, the song it was made on, and
    metadata.
  - That same document is what Room stores per track or album, what backup carries, what a
    shared file holds, and what the gallery serves.
  - One schema file defines validity for the repo check and the app.
  - Costs one data migration now; adding an effect later needs no further migration.
- **B. Grow what's there.** A Room column per new effect, a table for marks, and a separate
  export format. Quicker to start, but every effect means another migration, and storage,
  backup, and shared files drift apart. Not chosen.
- **Dropped: Media3/ExoPlayer plus a DSP library.** It would throw away the working engine,
  crossfade, gapless playback, and vinyl effect for no gain.

## Design

### 1. EQ fix

- **The five bands.** Replace the one-pole 3-way split with **five peaking biquads** (RBJ
  cookbook) at 60, 230, 910, 3600, and 14000 Hz, Q ≈ 1.1. The builder may tune Q so adjacent
  bands sum smoothly.
- **Shelves.** Add two shelving biquads: **Bass** (low shelf, 100 Hz) and **Treble** (high
  shelf, 10 kHz).
- **Range.** Every control is ±12 dB, the same in the UI, storage, and engine. Existing
  stored ±10 values carry over unchanged.
- **Efficiency.** Coefficients are recomputed only when a value or the sample rate changes;
  a band at 0 dB is skipped.
- **Headroom.** Add the boosts and pull down the pre-gain by the largest boost, so the chain
  can't clip. The existing master clamp stays as a last guard.
- **The MediaPlayer fallback.** It maps custom bands onto the device `Equalizer`'s nearest
  bands, instead of using only the preset's bands.
- **The response curve.** `EqResponseCurveCanvas` draws the real biquad response, so the
  picture matches the sound.
- **Ships first.** This can go out as its own patch (2.2.4) before anything else.

### 2. Effects

Each effect is a stage with a neutral setting at which it is bypassed. Ranges are the
recipe's validation ranges.

| Effect | Parameters |
|---|---|
| Filter | mode off / low-pass / high-pass; cutoff 20 Hz–20 kHz (log); resonance 0.5–8 |
| Echo | time 20–2000 ms **or** a tempo division (1/16 … 1 bar) when BPM is known; feedback 0–0.9; mix 0–1; ping-pong on/off; tone (high-cut) 1–20 kHz |
| Movement | kind off / chorus / flanger; rate 0.05–8 Hz; depth 0–1; mix 0–1; feedback 0–0.9 (flanger) |
| 8D pan | rotation period 2–30 s; depth 0–1 |
| Width | 0 (mono) … 1 (as recorded) … 2 (wide), mid/side |
| Tape warmth | drive 0–1 (soft saturation, level-compensated) |
| Lo-fi | bit depth 4–16; rate reduction 1–16×; mix 0–1 |
| Punch | one 0–1 macro driving a compressor (threshold, ratio, attack, release, makeup). Raw controls are not exposed |
| Existing | speed, pitch mode and ratio, reverb (all parameters). These move into the recipe |
| Vinyl | today a global setting (`customizationSettings.vinylMode`). A recipe *may* carry it. **Absent means "keep the listener's setting"**, the same rule as EQ, so migrated profiles change nothing (call made after review) |

- **Not in a recipe.** Crossfeed stays a global listening-comfort setting. ReplayGain is also
  global.
- **Paths without the engine.** The Dolby passthrough and MediaPlayer fallback paths can't run
  the new effects or marks. They behave like casting: the base sound applies where it can, and
  the lab shows a note.
- **Chain order** (the builder may refine it with a reason):
  1. source, with marks applied
  2. filter
  3. EQ and shelves
  4. tape warmth
  5. lo-fi
  6. punch
  7. movement
  8. echo
  9. reverb
  10. width
  11. 8D pan
  12. crossfeed (global)
  13. master gain and limiter

  Speed and pitch stay on `PlaybackParams`.

  Marks act on the source, so echo and reverb tails ring naturally across a loop or stutter,
  the way a DJ effect does.
- **During a crossfade** both songs share the one chain, as today. A recipe change glides with
  the existing `blendTo`, extended to the new parameters. Stepped parameters (modes, on/off,
  bit depth) switch at the glide midpoint, behind a 20 ms crossfade so they don't click.

### 3. Live marks

Player shortcuts and Loop supersede this section’s Mark UI: see [the December 10 design](2026-12-10-player-shortcuts-design.md).

**A moment** is `{ atMs, action, params }`, in song time (time in the original track, before
speed). Actions:

- `start`: playback of this song starts here.
- `end`: the song ends here, with `fadeMs`.
- `loop`: `lengthBeats` (1, 2, 4, 8, or 16), or `lengthMs` when tempo is unknown, plus
  `repeats` (1–16).
- `stutter`: `sliceBeats` (1/4, 1/8, or 1/16), or `sliceMs`, plus `holdMs`.
- `change`: a partial set of effect parameters and `glideMs` (0–10000). This covers "filter
  sweep" and "echo throw".
- `fadeIn` and `fadeOut`, each with `ms`.

At most 64 moments per recipe.

**The Mark button** lives in the sound lab. Its mode is set there and remembered:

- **Ask** (the default): records the audible position, then a sheet asks for the action.
- **Loop** (with its length), **Stutter** (with its slice), **Sweep**, and **Echo throw**
  (each with its settings) fire **instantly** at the audible position and are recorded.
- Stutter lasts **while Mark is held**, and the hold length is recorded. A tap during a
  running loop ends it early.

**No lag.** The tap time is the **audible** position from `AudibleClock`, not the decoder
position. The engine keeps a ring buffer of recent source PCM (pre-DSP, about 20 s, position
stamped).

- **Loop:** the audio from the tap point is already queued in the `AudioTrack`, and that is
  the loop's first pass. The engine keeps writing to tap + length, then replays from the ring
  buffer. No flush and no seek, so it works on streams too.
- **Stutter:** slices shorter than the output latency need the queued audio replaced. The
  engine flushes and refills with a short (≤5 ms) crossfade. The builder measures the
  `AudioTrack` latency and may shrink the buffer while the lab is open, to keep this
  glitch-free.

**Beat snapping** is off by default; a toggle sits in the lab. It needs tempo, which comes
from `SongFeatures`. When the song has no analysis, the lab offers to analyse it now (for
streams, from the downloaded or cached audio, or by asking to download). Without tempo,
lengths are in milliseconds. Snapping uses a tempo grid anchored at the recipe's first mark;
the analyser provides no downbeat.

**Where marks go** (call made after review). Opening the lab on a song starts a **draft**
for that song: the live sound plus any marks tapped.

- **Save** turns the draft into the song's track profile, the same as "Save sound" today.
- **Share** turns it into a preset.
- **Closing without saving** keeps the sound, as now, but drops the marks. Marks never carry
  to the next song.
- **A saved remix replays its moments on every play of that song.** That is the point: the
  song now has a remix. With auto-apply off, it is offered first, like today's profiles.
- **`change` moments are a temporary layer** over the recipe's base sound:
  - The scheduler works out the layer from the playback position, so seeking backwards before
    a change undoes it.
  - The layer is cleared when the song ends.
  - The base sound carries on as it does today.

**Tempo is stored with the recipe** (call made after review). `madeOn.bpm` holds the tempo the
maker's beat lengths were based on, so a matching listener needs no analysis of their own.
If the analyser landed on half or double the real tempo, the maker still heard the result and
kept it, so the stored value reproduces what they heard. Without tempo, moments use ms.

**Saved marks play back** from the engine's position scheduler. They run only when the
current song **matches** the recipe's song (section 5).

**The marks UI:**

- Marks show as dots on the progress bar.
- A list shows each mark's time, action, and settings, with −/+ buttons nudging by 0.1 s, a
  ▶ that plays from 2 s before the mark, and delete.

### 4. The recipe format

One JSON document. File extension `.ondalune-preset.json`, MIME `application/json`.

```json
{
  "format": "ondalune-preset",
  "version": 1,
  "id": "3f0c…uuid",
  "name": "Underwater 3AM",
  "author": "rogg",
  "description": "Slowed, muffled, wide. Opens up on the drop.",
  "createdAt": "2026-12-07T21:00:00Z",
  "madeOn": { "title": "…", "artist": "…", "album": "…", "durationMs": 214000, "musicBrainzId": "…", "bpm": 92.0 },
  "sound": {
    "speed": 0.85, "pitch": { "mode": "TIME_STRETCH_PRESERVE_PITCH", "ratio": 0.89 },
    "eq": { "bandsDb": [3, 1, -2, 0, -4], "bassDb": 2, "trebleDb": -3 },
    "filter": { "mode": "LOW_PASS", "cutoffHz": 900, "resonance": 1.2 },
    "reverb": { "preset": "CUSTOM", "mix": 0.35, "roomSize": 0.7, "decay": 0.6, "damping": 0.4 }
  },
  "moments": [
    { "atMs": 72000, "action": "loop", "lengthBeats": 4, "repeats": 2 },
    { "atMs": 123000, "action": "change", "glideMs": 2000, "set": { "filter": { "cutoffHz": 20000 } } }
  ]
}
```

- **Absent means neutral.** Omitted effects are neutral, **except `eq`**: absent means "keep
  the listener's current EQ", which the user asked for. The listener's EQ often corrects their
  headphones. `vinyl` follows the same rule.
- **"Include my EQ"** is a toggle on both Save and Share. It defaults to on when the EQ isn't
  flat, and off otherwise. The migration converts stored flat EQ (all bands 0) to absent, so
  applying an old profile no longer flattens a listener's headphone EQ. This is a small
  behaviour change in the direction the user asked for (call made after review).
- **Text fields:**
  - Limits: `name` ≤ 60 characters, `author` ≤ 40, `description` ≤ 280.
  - No control characters, no `<` or `>`, and no URLs (rejected with a pattern).
  - The app renders all text as plain text, never as links or markup.
- **Strict validation.**
  - Unknown fields are **rejected** in the gallery check.
  - The app rejects any file whose `version` is newer than it supports, with "update Ondalune
    to use this preset".
  - Values outside range are rejected, never clamped.
  - The whole file must be ≤ 32 KB.
- **The schema** lives at `presets/schema/ondalune-preset.schema.json` (JSON Schema 2020-12).
  Fixtures `presets/schema/fixtures/{valid,invalid}/*.json` are run by the gallery check
  **and** by an app unit test against the Kotlin validator, so the two cannot drift.
- **Storage (Room 11 → 12, hand-written migration with a migration test).**
  - `sound_profiles` gets a `recipe TEXT` column. Each row's embedded `StoredSound` is
    converted to a recipe with no `madeOn` and no moments; the old columns are dropped.
  - `PlayHistoryEntry` is converted the same way.
  - A new `presets` table holds `id`, `recipe`, `source` (MINE / GALLERY / FILE),
    `galleryPath`, `galleryUser`, and `updatedAt`.
  - Applying a saved preset to a song copies its recipe into that song's profile. They are
    independent after that.
  - The live sound in prefs becomes one recipe JSON under one key.
  - `eq_curves` stays as it is: an EQ-only quick list.
- **Backup v2** carries the `presets` table and recipe-JSON profiles. It still reads v1,
  converting with the same code as the migration.

### 5. Song matching

A recipe's moments apply when the current song matches `madeOn`:

1. Both have a MusicBrainz recording ID (from OpenSubsonic) and the IDs are equal. Otherwise:
2. normalised title **and** normalised artist are equal, **and** durations are within ±2 s.
   Normalising means lowercase, folding diacritics, collapsing whitespace, and dropping a
   trailing "(Remastered …)" or "- Remaster" suffix. The duration check rules out radio edits
   and other masters whose timing differs.

No match means the sound applies and the moments are skipped, and the UI says so ("Moments
are for *Song* by *Artist*").

When a **saved** preset (mine, from a file, or saved from the gallery) matches the song now
playing, Ondalune offers it the way it offers track profiles today.

- **The remote gallery index is never checked on song start.** The app connects only when
  the gallery is open.
- **Precedence:** the track profile first, then the album profile, then a matching saved
  preset.
- **Only profiles auto-apply** (when that setting is on). A matching preset is always offered,
  never applied silently (call made after review).

`SubsonicTrack` doesn't parse the OpenSubsonic MusicBrainz recording ID yet. Parsing it is
part of step 2.

### 6. Sharing as a file

- **Share** builds the recipe file and sends `ACTION_SEND` through a FileProvider present in
  **both** builds (its own authority, not the updater's). A copy-as-text action is also
  offered.
- **Import:**
  - from the gallery screen ("Open file", SAF);
  - from "Open with Ondalune" on `.ondalune-preset.json` files;
  - from pasted text.
- **Every import** runs the same validator and shows a preview before saving: name, author,
  effects summary, whether it has EQ, and moments with match status.

### 7. The gallery (GitHub)

**Repo.** Presets live in `presets/<github-login>/<slug>.json` in the gallery repository (see
open decision 1). A workflow regenerates `presets/index.json` on every push to `presets/**`.
For each preset the index carries:

- `path`, `sha256`, and `updatedAt`;
- `name`, `author`, `githubUser`, and `description`;
- `madeOn` title and artist;
- `hasEq`, the effects used, and the moment count.

**Publishing from the app ("Share to gallery").**

1. The first time, the app asks for the user's GitHub username and remembers it.
2. The app opens `https://github.com/<repo>/new/main/presets/<login>?filename=<slug>.json&value=<url-encoded recipe>`
   in the browser. GitHub forks and opens a pull request for non-collaborators.
3. If the encoded URL is too long (the builder verifies GitHub's real limit), the app copies
   the recipe to the clipboard, opens the same page without `value`, and says "paste, then
   Propose".

**The auto-merge check** is a `pull_request_target` workflow in the gallery repo. It **never
checks out or runs the PR's content**. Steps:

1. List the PR's files through the API. Every file must be under
   `presets/<PR author login>/`, end in `.json`, and be added or modified. At most 5 files,
   no other paths, and no renames out of the folder. Because the path must contain the
   author's login, only the original author can change their own presets.
2. Fetch each file's blob through the API as data. It must be ≤ 32 KB, parse as JSON, pass
   the schema (with the validator from the base branch), and pass the text rules.
3. If everything passes, merge (squash). If anything fails, comment with the exact reasons
   and leave the PR open.

Use least-privilege `permissions:` and a concurrency group so two PRs can't race the index.

**In the app.**

- Reads `index.json` from `raw.githubusercontent.com`, cached with ETag like the updater.
- Lists presets with search and an "is the song in my library?" badge, computed lazily for
  visible rows through the server's search.
- **Try** applies the preset to the current song without saving.
- **Save** downloads the file, checks it against the index `sha256`, validates it, and stores
  it with source GALLERY.
- Both builds. The app connects only when the gallery is opened. Add `raw.githubusercontent.com`
  and `github.com` to the `Diagnostics.kt` host list.

**Takedown.** The repo owner deletes the file, and the next index rebuild drops it. Saved
copies on phones stay, since they're local data.

## Delivery order

Each step is a preview to m3q, then a release.

1. **2.2.4: the EQ fix** (section 1). Small and independent.
2. **The recipe format and Room migration** (sections 4 and 5), plus backup v2. No visible
   change except that the EQ shelves appear.
3. **New effects** (section 2), with their UI in the sound lab.
4. **Live marks** (section 3).
5. **File sharing** (section 6).
6. **The gallery** (section 7), with the gallery repo, schema, and workflows.

Steps 2–4 can ship as one minor release (2.3), and steps 5–6 as the next (2.4).

## Testing (AGENTS.md layers)

- **Unit**
  - The EQ fix's regression test: each biquad stage's response at its centre frequency is
    within 0.5 dB of its setting, for sine sweeps at 44.1 and 48 kHz. Bands 2 and 4 must
    measurably change their frequency.
  - Every effect is bit-transparent at neutral.
  - Each effect's response at a known setting.
  - Recipe parse and validate against all fixtures.
  - Matching rules.
  - The mark scheduler: a loop of N repeats produces the expected sample count; a stutter
    replays the slice.
- **Integration**
  - Recipe → engine chain → output for a synthetic source.
  - The Room 11→12 migration on a populated v11 database, with no profile lost.
  - Backup v1 → restore into v12.
- **E2E (device)**
  - On the sound lab: set Mark to Loop, tap Mark, save as a preset, export, delete, import,
    and assert the stored recipe and the loop moment.
  - A gallery browse → Try → Save against a MockWebServer index.
  - The gallery check workflow tested with good and bad fixture PRs. Run locally with the
    script, since the workflow can't run in unit CI.
- **Perf**
  - The full chain with every effect on processes 1 s of 48 kHz stereo within budget.
  - The Mark-to-audible-loop latency is measured on device.
  - **Both budgets are open decisions** (AGENTS.md: don't assume thresholds).

## Left to the builder

- Exact Q values, shelf frequencies within ±20%, and the compressor curve behind the Punch
  macro.
- DSP implementation details: delay interpolation and LFO shapes.
- The sound lab layout for the new effects, within the existing Material 3 Expressive style.
- Ring-buffer size, within reason, and the stutter flush strategy, provided the "no audible
  lag" anti-goal holds.
- Slug rules for gallery file names, and the gallery list layout.

## Decisions (user, 2026-12-07)

1. **The gallery lives in a separate repo, `Roggzuay/ondalune-presets`.**
   - The auto-merge bot holds write access only there, so a flaw in it can never reach app
     code.
   - Preset merges don't trigger app builds.
   - The schema and fixtures live in the app repo (`presets/schema/`), and the gallery repo's
     workflow reads them pinned to a commit.
   - The gallery paths in section 7 are relative to that repo.
2. **Perf budgets:**
   - Full chain with every effect on: **≤ 50 ms per 1 s of 48 kHz stereo** on the CI runner
     (JVM perf test).
   - Mark tap to engine trigger: **≤ 30 ms**.

Status: approved 2026-12-07.

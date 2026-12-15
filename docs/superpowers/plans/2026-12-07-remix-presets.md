# Remix Presets Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A remix recipe — EQ that works, new effects, live marks, one JSON format — shared as files
and through an auto-merging GitHub gallery.

**Architecture:**
- Everything runs inside Ondalune's own PCM engine (`OndaluneAudioEngine`).
- New DSP stages are small `StereoFx` classes chained by `EffectChain`.
- Marks act on source PCM through a ring buffer before the chain.
- One versioned JSON recipe (`SoundRecipe`, `RecipeCodec`) is used for Room storage, backup, file
  sharing and the gallery. A JSON Schema plus shared fixtures keep the app validator and the
  gallery check identical.

**Tech Stack:** Kotlin, Jetpack Compose (Material 3 Expressive), Room, org.json, OkHttp, Robolectric/JUnit4, Compose UI tests, Python 3 + `jsonschema` (gallery check only), GitHub Actions.

**Spec:** `docs/superpowers/specs/2026-12-07-remix-presets-design.md` (approved 2026-12-07). Read it with this plan; section numbers below (§n) refer to it.

## Status (2026-12-13)

| Part / task | State | Shipped in |
|---|---|---|
| Part 1: Tasks 1.1, 1.2 | Done | 2.2.4 (2bd4a5c) |
| Part 2: Tasks 2.1–2.4 | Done | 2.3.0 (1bf7c4c) |
| Part 3: Tasks 3.1–3.3 | Done | 2.3.0 (1bf7c4c) |
| Task 4.1: Source ring buffer | Done | 2.3.0, built for the Loop shortcut |
| Task 4.2: Moment player | **Partial.** The loop path shipped with the Loop shortcut (plan `2026-12-10-player-shortcuts.md`). Stutter, the change layer (sweep, echo throw), fades, start/end moments, `release()` and `replaceQueuedAudio()` are still open. See the note in Task 4.2. | 2.3.0 (loop only) |
| Task 4.3: Mark button, draft, marks list | Open | 2.4.0 (480000) |
| Part 5: Task 5.1 | Open | 2.5.0 (490000), with Part 6 |
| Part 6: Tasks 6.1–6.3 | Open. Task 6.2 creates a public repo: ask first. | 2.5.0 (490000) |

The remaining 4.2 work and Task 4.3 ship together as 2.4.0. Part 5 and Part 6 move to 2.5.0. The ledger is `.superpowers/sdd/2026-12-07-remix-presets/progress.md`.

## Global Constraints

**Platform and dependencies**
- minSdk 24, targetSdk 36, compileSdk 37.
- Build with `JAVA_HOME=/usr/lib/jvm/java-21-openjdk`.
- Every task must pass in both variants: default and `-Pondalune.selfUpdate=false`.
- No new app libraries. JSON goes through `org.json`, HTTP through OkHttp.

**EQ values**
- Band centres: 60, 230, 910, 3600, 14000 Hz. Q ≈ 1.1.
- Shelves: bass 100 Hz (low shelf), treble 10 kHz (high shelf).
- Every EQ control is clamped to ±12 dB in the UI, in storage and in the engine.

**Recipe rules**
- Absent effect = neutral. Exceptions: `eq` and `vinyl`, where absent = keep the listener's setting.
- Validation rejects out-of-range values; it never clamps.
- Recipe file ≤ 32 KB.
- Text limits: `name` ≤ 60, `author` ≤ 40, `description` ≤ 280.
- Text must not contain control characters, `<`, `>` or URLs.
- At most 64 moments per recipe.
- Format string `"ondalune-preset"`, `version` 1.
- File extension `.ondalune-preset.json`.

**Matching**
- Equal MusicBrainz recording IDs. Otherwise, normalised title and artist are equal and the
  durations are within ±2 s.

**Performance budgets**
- Full chain with every effect on: ≤ 50 ms per 1 s of 48 kHz stereo (JVM perf test).
- Mark tap to engine trigger: ≤ 30 ms (device test).

**Gallery**
- Lives in the separate repo `Roggzuay/ondalune-presets`.
- The schema and fixtures live in this repo under `presets/schema/`. The gallery workflow pins
  them to a commit.

**Tests and CI**
- Integration tests: add the class name to `integrationTests` in `app/build.gradle.kts`.
- Performance tests: the class name ends in `PerformanceTest`.
- Device E2E tests: `app/src/androidTest/...`, named `*E2ETest`.

**Workflow** (overrides the template's per-task commits)
- Each Part ends with these steps, in order:
  1. Run unit, integration and perf for both variants.
  2. Build a preview APK and send it with `blip --file=<apk>` (no `--peer`; the user picks the phone).
  3. The user tests it.
  4. Ask once (yes/no) about a subagent review.
  5. Fix what the review finds.
  6. Commit.
- Tasks inside a Part don't commit.
- Never commit the repo-root APKs/PNGs or `.handoff/`.
- Never bypass the gitleaks hook.
- Never weaken or delete tests.

## Review Focus

These are failure modes the spec implies but doesn't spell out. Each is pinned by a test in the
task named.

1. **Sample rate changes mid-queue** (a 44.1 kHz song, then 96 kHz): every biquad must recompute
   its coefficients for the new rate. Test in Task 1.1 (`bandCentresHoldAt96k`).
2. **Seeking or skipping while a loop or stutter runs:** the effect ends at once, with no stale
   ring-buffer audio after the seek. Test in Task 4.2 (`seekCancelsRunningLoop`).
3. **Crossfade starting while a loop runs:** the loop stops before the transition, and the
   incoming song is never looped. Test in Task 4.2 (`transitionEndsLoop`).
4. **A mark near the end of a song:** a loop that would run past the song's last frame plays only
   the audio that exists, with no crash or silence gap. Test in Task 4.2
   (`loopPastSongEndClamps`).
5. **Non-Latin and emoji names** (Arabic, Japanese, emoji) must pass validation, while control
   characters and bidi-override characters (U+202A–U+202E, U+2066–U+2069) are rejected. Test in
   Task 2.1 fixtures (`valid/arabic-emoji-name.json`, `invalid/bidi-override.json`).

---

## Part 1 — EQ fix (ships as 2.2.4)

### Task 1.1: Biquad and five-band EQ DSP

**Files:**
- Create: `app/src/main/java/io/github/roggzuay/ondalune/audio/Biquad.kt`
- Create: `app/src/main/java/io/github/roggzuay/ondalune/audio/OndaluneEqDsp.kt`
- Test: `app/src/test/java/io/github/roggzuay/ondalune/EqDspTest.kt` (plain JUnit, no Robolectric)

**Interfaces:**
- Produces:
  - `class Biquad`:
    - setters: `setPeaking(sampleRate: Int, hz: Float, q: Float, gainDb: Float)`,
      `setLowShelf(sampleRate: Int, hz: Float, gainDb: Float)`,
      `setHighShelf(sampleRate: Int, hz: Float, gainDb: Float)`,
      `setLowPass(sampleRate: Int, hz: Float, q: Float)`,
      `setHighPass(sampleRate: Int, hz: Float, q: Float)`;
    - `processStereo(samples: FloatArray, frames: Int)`, which keeps separate L and R state;
    - `reset()`;
    - `magnitudeDbAt(hz: Float, sampleRate: Int): Float`.
    - Uses RBJ cookbook coefficients and transposed direct form II, with Double state.
  - `class OndaluneEqDsp`:
    - `set(bandsDb: List<Float>, bassDb: Float = 0f, trebleDb: Float = 0f)`, which clamps every
      value to ±12;
    - `process(samples: FloatArray, frames: Int, sampleRate: Int)`;
    - `val isActive: Boolean`;
    - `responseDbAt(hz: Float, sampleRate: Int = 48_000): Float`, which includes the pre-gain;
    - `companion object { val CentresHz = floatArrayOf(60f, 230f, 910f, 3600f, 14000f); const val BandQ = 1.1f; const val BassShelfHz = 100f; const val TrebleShelfHz = 10_000f; const val MaxDb = 12f }`.
  - Pre-gain = −(largest positive setting) dB.
  - Coefficients are recomputed only when a value or the sample rate changes.
  - Bands at 0 dB are skipped.

- [x] **Step 1: Write the failing tests**

Helper: `gainDbAt(eq, hz, rate)` feeds a 2 s sine at −12 dBFS through `process` and measures the RMS of the last 0.5 s against the input RMS.

```kotlin
@Test fun eachBandMovesItsOwnCentre() = listOf(44_100, 48_000).forEach { rate ->
    OndaluneEqDsp.CentresHz.forEachIndexed { i, hz ->
        val eq = OndaluneEqDsp().apply { set(List(5) { if (it == i) 6f else 0f }) }
        // pre-gain pulls everything down 6 dB, so the boosted centre nets ~0 and a far band nets ~-6
        assertEquals(0f, gainDbAt(eq, hz, rate), 0.5f)
    }
}
@Test fun bandsTwoAndFourChangeTheSound() {      // the regression: these did nothing before
    for (i in listOf(1, 3)) {
        val eq = OndaluneEqDsp().apply { set(List(5) { if (it == i) 6f else 0f }) }
        val centre = OndaluneEqDsp.CentresHz[i]
        assertTrue(gainDbAt(eq, centre, 48_000) - gainDbAt(eq, 20f * centre, 48_000) > 5f)
    }
}
@Test fun flatIsBitTransparent()                 // all 0 dB: output array == input array exactly
@Test fun settingsClampAtTwelve()                // set(listOf(20f,0f,0f,0f,0f)) -> responseDbAt(60f) relative to 1 kHz ≈ 12 ±0.5
@Test fun boostNeverClips()                      // full-scale 60 Hz sine, band 0 at +12 -> every output |s| <= 1.0
@Test fun shelvesLiftTheirEnds()                 // set(flat, bassDb=6f): gain(40 Hz) - gain(1 kHz) > 5; trebleDb=6f: gain(16 kHz) - gain(1 kHz) > 5
@Test fun bandCentresHoldAt96k()                 // process at 44_100 then at 96_000 on the same instance; centre check holds at 96k
@Test fun responseMatchesMeasurement()           // for 9 log-spaced freqs, |responseDbAt - gainDbAt| < 0.5
```

- [x] **Step 2: Run, expect a compile failure**

Run: `./gradlew testDebugUnitTest --tests '*EqDspTest' -q 2>&1 | tail -n 20`
Expected: unresolved `OndaluneEqDsp`.

- [x] **Step 3: Implement `Biquad` and `OndaluneEqDsp` with the interfaces above**

- [x] **Step 4: Run and expect a pass**

Run: the Step 2 command.
Expected: `BUILD SUCCESSFUL`, 8 tests.

### Task 1.2: Wire the EQ into the engine, the ±12 range, the fallback and the curve

**Files:**
- Modify `audio/OndaluneAudioEngine.kt`:
  - `customEqBandsDb` and `setEqualizerBandsDb` (~L980–992);
  - the EQ block in `processRealtimeStereoChunk` (~L1240–1274);
  - `setEqualizerPresetLive` (~L1470).
- Modify `ui/viewmodel/SoundController.kt`: clamps at L63, L106, L449 and L483.
- Modify `data/model/SoundProfiles.kt`: clamp at L176.
- Modify `data/model/SubsonicModels.kt`: `EqualizerPreset` comment, so it reads ±12.
- Modify `ui/screens/DiscoverAndServerScreens.kt`:
  - slider `valueRange` at L3614;
  - `EqResponseCurveCanvas` (L3794).
- Create `audio/HardwareEqMapping.kt`.
- Test `app/src/test/java/io/github/roggzuay/ondalune/EngineEqTest.kt` (Robolectric, sdk 36, using the engine the way `CrossfeedTest` does).
- Test `app/src/test/java/io/github/roggzuay/ondalune/HardwareEqMappingTest.kt`.

**Interfaces:**
- Consumes: `OndaluneEqDsp` (Task 1.1).
- Produces `fun hardwareBandLevelsMb(centresMilliHz: IntArray, minMb: Int, maxMb: Int, eq: OndaluneEqDsp): ShortArray`:
  - Each device band gets our curve's `responseDbAt(centre)` × 100, clamped to [min, max].
  - It is called from `setEqualizerBandsDb` and `setEqualizerPresetLive` whenever `hardwareEqualizer != null`.
- The engine keeps an `OndaluneEqDsp` instance and drops `lowState*`, `highState*`, `eqRate`, `eqLowCoeff` and `eqHighCoeff`.
- Keep today's rule: an all-zero custom list falls back to the preset's bands.
- `EqResponseCurveCanvas` draws `OndaluneEqDsp().apply { set(bandsDb) }.responseDbAt(hz)`.

- [x] **Step 1: Write the failing tests**

```kotlin
// EngineEqTest
@Test fun secondBandIsHeardThroughTheEngine() {
    engine.setEqualizerBandsDb(listOf(0f, 6f, 0f, 0f, 0f))
    assertTrue(engineGainDbAt(230f) - engineGainDbAt(60f) > 5f)   // failed before: band 1 was ignored
}
@Test fun fourthBandIsHeardThroughTheEngine()   // listOf(0,0,0,6,0): gain(3600) - gain(910) > 5
@Test fun twelveIsKeptNotTen()                  // SoundController.updateCustomEqBand(0, 12f) -> customEqBands.value[0] == 12f
// HardwareEqMappingTest
@Test fun deviceBandsFollowOurCurve()           // centres {60k,230k,910k,3600k,14000k} mHz, bands +6 on index 2 -> result[2] ≈ 600 - pre-gain; others lower
@Test fun clampedToDeviceRange()                // min -1500, max 1500, +12 everywhere -> no value outside range
```

- [x] **Step 2: Run and expect failures**

Run: `./gradlew testDebugUnitTest --tests '*EngineEqTest' --tests '*HardwareEqMappingTest' -q 2>&1 | tail -n 20`
Expected: the band 1 and band 3 tests FAIL. The mapping test fails to compile.

- [x] **Step 3: Implement the wiring above**

- [x] **Step 4: Run the whole unit suite in both variants**

Run: `./gradlew testDebugUnitTest -q 2>&1 | tail -n 20 && ./gradlew testDebugUnitTest -Pondalune.selfUpdate=false -q 2>&1 | tail -n 20`
Expected: both `BUILD SUCCESSFUL`. `SoundControllerTest` and `SoundGlideTest` still pass.

- [x] **Step 5: Run the Part 1 release steps (Global Constraints → Workflow)**

Bump to 2.2.4 (versionCode 468800). Add the CHANGELOG entry "The EQ's 230 Hz and 3.6 kHz bands now work". Add the fastlane changelog `468800.txt`.

---

## Part 2 — Recipe format, storage and matching

Implementation complete in the working tree (2026-12-08). Unit and integration stages pass in both distributions. Part-end device/performance/build verification is recorded in `.handoff/HANDOFF.md`; user testing, the subsequent requested review, and any commit remain separate checkpoints. No commit or push is authorized in this takeover.

### Task 2.1: Recipe model, codec, schema and shared fixtures

**Files:**
- Create: `app/src/main/java/io/github/roggzuay/ondalune/data/recipe/SoundRecipe.kt`
- Create: `app/src/main/java/io/github/roggzuay/ondalune/data/recipe/RecipeCodec.kt`
- Create: `presets/schema/ondalune-preset.schema.json` (JSON Schema 2020-12, `additionalProperties: false` at every level)
- Create: `presets/schema/fixtures/valid/*.json`:
  - `minimal.json`
  - `full-every-effect.json`
  - `eq-absent.json`
  - `arabic-emoji-name.json`
  - `moments-all-actions.json`
- Create: `presets/schema/fixtures/invalid/*.json`, each with a `_why` sibling file `<name>.why.txt`:
  - `unknown-field.json`
  - `speed-out-of-range.json`
  - `url-in-description.json`
  - `html-in-name.json`
  - `bidi-override.json`
  - `version-2.json`
  - `65-moments.json`
  - `oversize.json` (> 32 KB)
  - `wrong-format.json`
- Test: `app/src/test/java/io/github/roggzuay/ondalune/RecipeCodecTest.kt`
- Test: `app/src/test/java/io/github/roggzuay/ondalune/RecipeFixturesTest.kt`, which reads `../presets/schema/fixtures` (Gradle runs unit tests with `app/` as the working directory).

**Interfaces:**
- Produces, in `data/recipe/SoundRecipe.kt`, all fields as in spec §4 and the ranges in §2:
  - `data class SoundRecipe(val id: String, val name: String = "", val author: String = "", val description: String = "", val createdAt: String? = null, val madeOn: MadeOn? = null, val sound: RecipeSound = RecipeSound(), val moments: List<Moment> = emptyList())`
  - `data class MadeOn(val title: String, val artist: String, val album: String? = null, val durationMs: Long, val musicBrainzId: String? = null, val bpm: Float? = null)`
  - `data class RecipeSound(val speed: Float? = null, val pitch: RecipePitch? = null, val eq: RecipeEq? = null, val vinyl: VinylMode? = null, val reverb: ReverbState? = null, val filter: FilterSettings? = null, val echo: EchoSettings? = null, val movement: MovementSettings? = null, val pan8d: AutoPanSettings? = null, val width: Float? = null, val warmth: Float? = null, val lofi: LofiSettings? = null, val punch: Float? = null)`
    - In a base sound, null means neutral (for `eq` and `vinyl`, null means keep the listener's).
    - In a `Moment.Change`, null means unchanged.
  - `RecipePitch(mode: PitchCorrectionMode, ratio: Float)`
  - `RecipeEq(bandsDb: List<Float> /*size 5*/, bassDb: Float = 0f, trebleDb: Float = 0f)`
  - `FilterSettings(mode: FilterMode /*OFF, LOW_PASS, HIGH_PASS*/, cutoffHz: Float, resonance: Float)`
  - `EchoSettings(timeMs: Float? , division: EchoDivision? /*one of the two*/, feedback: Float, mix: Float, pingPong: Boolean, toneHz: Float)`
  - `MovementSettings(kind: MovementKind /*OFF, CHORUS, FLANGER*/, rateHz: Float, depth: Float, mix: Float, feedback: Float)`
  - `AutoPanSettings(periodSec: Float, depth: Float)`
  - `LofiSettings(bits: Int, rateReduction: Int, mix: Float)`
  - `sealed interface Moment { val atMs: Long }`, with:
    - `Start`
    - `End(fadeMs)`
    - `Loop(lengthBeats: Float?, lengthMs: Long?, repeats: Int)`
    - `Stutter(sliceBeats: Float?, sliceMs: Long?, holdMs: Long)`
    - `Change(set: RecipeSound, glideMs: Long)`
    - `FadeIn(ms)`
    - `FadeOut(ms)`
    - JSON `action` names: `start`, `end`, `loop`, `stutter`, `change`, `fadeIn`, `fadeOut`.
- Produces, in `data/recipe/RecipeCodec.kt`:
  - `object RecipeCodec { const val Format = "ondalune-preset"; const val Version = 1; const val MaxBytes = 32 * 1024; fun encode(recipe: SoundRecipe): String; fun decode(text: String): RecipeResult }`
  - `sealed interface RecipeResult { data class Ok(val recipe: SoundRecipe) : RecipeResult; data class Rejected(val reasons: List<String>) : RecipeResult }`
  - A `version` above `Version` gives the single reason `"newer-version"`, which the UI turns into "Update Ondalune to use this preset".

- [x] **Step 1: Write the schema and fixtures** (values from spec §2, §3 and §4)

- [x] **Step 2: Write the failing tests**

```kotlin
// RecipeFixturesTest
@Test fun everyValidFixtureDecodes()     // each valid/*.json -> RecipeResult.Ok
@Test fun everyInvalidFixtureIsRejected() // each invalid/*.json -> RecipeResult.Rejected, reasons non-empty
@Test fun newerVersionSaysUpdate()        // invalid/version-2.json -> reasons == listOf("newer-version")
// RecipeCodecTest
@Test fun roundTripIsLossless()           // decode(encode(full)) == full, for valid/full-every-effect.json
@Test fun absentEqStaysAbsent()           // valid/eq-absent.json -> recipe.sound.eq == null
@Test fun outOfRangeIsRejectedNotClamped() // speed 2.5 -> Rejected, reason mentions "sound.speed"
```

- [x] **Step 3: Run and expect a compile failure**

Run: `./gradlew testDebugUnitTest --tests '*Recipe*' -q 2>&1 | tail -n 20`
Expected: unresolved `RecipeCodec`.

- [x] **Step 4: Implement the model and codec**

Strict org.json walk: reject unknown keys at every level, check types, ranges, text rules and size.

- [x] **Step 5: Run and expect a pass**

Run: the Step 3 command.
Expected: PASS.

### Task 2.2: Room 11→12, saved presets table, MusicBrainz ID

**Files:**
- Create: `app/src/main/java/io/github/roggzuay/ondalune/data/recipe/RecipeConversions.kt`
- Create: `app/src/main/java/io/github/roggzuay/ondalune/data/recipe/SavedPreset.kt`, holding the entity and its DAO.
- Modify: `data/model/SoundProfiles.kt`. `SoundProfile` and `PlayHistoryEntry` replace `@Embedded sound: StoredSound` with `recipe: String` and add `val sound: SoundRecipe get() = …`.
- Modify: `data/local/OndaluneDatabase.kt`. Change to version 12, add `MIGRATION_11_12`, and register `SavedPreset` and its DAO.
- Modify: `data/model/SubsonicModels.kt`. Add `val musicBrainzId: String? = null` to `SubsonicTrack`.
- Modify: `data/network/OpenSubsonicClient.kt`. In `parseSong` (L438), set `musicBrainzId = s.optString("musicBrainzId").ifBlank { null }`.
- Modify: every caller of `profile.sound` / `StoredSound`, found with `grep -rn "StoredSound\|\.sound\b" app/src/main/java`. Each one moves to `SoundRecipe` and the conversions.
- Test: `app/src/test/java/io/github/roggzuay/ondalune/DatabaseMigrationTest.kt`. Extend it; it is an integration test, so add it to `integrationTests`.
- Test: `app/src/test/java/io/github/roggzuay/ondalune/RecipeConversionsTest.kt`

**Interfaces:**
- Consumes: `SoundRecipe`, `RecipeCodec` (Task 2.1).
- Produces, in `RecipeConversions.kt`:
  - `fun StoredSound.toRecipe(id: String): SoundRecipe`. Flat EQ becomes `eq = null`; dry reverb becomes `reverb = null`.
  - `fun SoundSnapshot.toRecipeSound(includeEq: Boolean): RecipeSound`
  - `fun RecipeSound.toSnapshot(listener: SoundSnapshot): SoundSnapshot`. A null `eq` keeps `listener`'s EQ.
- Produces, in `SavedPreset.kt`:
  - `@Entity(tableName = "presets") data class SavedPreset(@PrimaryKey val id: String, val recipe: String, val source: String /*MINE|GALLERY|FILE*/, val galleryPath: String? = null, val galleryUser: String? = null, val updatedAt: Long)`
  - `@Dao interface SavedPresetDao { @Query("SELECT * FROM presets ORDER BY updatedAt DESC") fun all(): Flow<List<SavedPreset>>; @Upsert suspend fun upsert(p: SavedPreset); @Query("DELETE FROM presets WHERE id = :id") suspend fun delete(id: String) }`
- `MIGRATION_11_12`:
  - rebuilds `sound_profiles` and `play_history` with a `recipe TEXT NOT NULL` column, filled by reading each old row and applying `toRecipe` and `RecipeCodec.encode`;
  - creates `presets`;
  - adds the nullable `musicBrainzId` column to the tracks table.

- [x] **Step 1: Write the failing tests**

```kotlin
@Test fun migrate11to12KeepsEveryProfile()  // seed v11 with 3 profiles (one flat EQ, one custom EQ+reverb, one speed-only) and 2 history rows
                                            // -> v12: 3 profiles, recipes decode Ok; flat one has eq == null; custom keeps bands and reverb
@Test fun absentEqKeepsListenersEq()        // RecipeSound(eq = null).toSnapshot(listener with bands [3,0,0,0,-2]) keeps [3,0,0,0,-2]
@Test fun flatStoredEqBecomesAbsent()       // StoredSound(eqBandsDb = "0,0,0,0,0").toRecipe("x").sound.eq == null
@Test fun musicBrainzIdIsParsed()           // OpenSubsonic song JSON with "musicBrainzId":"abc" -> track.musicBrainzId == "abc"
```

- [x] **Step 2: Run and expect failures**

Run: `./gradlew testDebugUnitTest --tests '*DatabaseMigrationTest' --tests '*RecipeConversionsTest' -q 2>&1 | tail -n 20`
Expected: FAIL or a compile error.

- [x] **Step 3: Implement the migration, entities, conversions and callers**

- [x] **Step 4: Run the full unit suite in both variants**

Use the Part 1 Task 1.2 Step 4 command.
Expected: PASS. `SoundProfileTest` and `SoundProfileControllerTest` pass after their callers move to the recipe.

### Task 2.3: Backup v2

**Files:**
- Modify: `data/backup/OndaluneBackup.kt`:
  - set `Version = 2`;
  - write `soundProfiles[].recipe` as a JSON object;
  - add `presets[]`;
  - `decode` still accepts v1, converting `PortableProfile` through `toRecipe`.
- Modify: `ui/viewmodel/BackupController.kt`. Restore upserts `SavedPreset` rows.
- Test: `app/src/test/java/io/github/roggzuay/ondalune/BackupTest.kt` (extend).

**Interfaces:**
- Consumes: `RecipeCodec`, `toRecipe`, `SavedPresetDao` (Tasks 2.1–2.2).
- Produces: `BackupData.presets: List<SavedPreset>`.

- [x] **Step 1: Failing tests:** `v2RoundTripKeepsPresetsAndRecipes`, `v1FileStillRestores` (a v1 JSON fixture with one profile → one recipe profile), `v3IsRefused` (`decode` returns null).
- [x] **Step 2: Run** `./gradlew testDebugUnitTest --tests '*BackupTest' -q 2>&1 | tail -n 20`. Expected: the new tests FAIL.
- [x] **Step 3: Implement.**
- [x] **Step 4: Run.** Expected: all `BackupTest` tests PASS.

### Task 2.4: Song matching, preset offer precedence, shelves UI

**Files:**
- Create: `app/src/main/java/io/github/roggzuay/ondalune/data/recipe/SongMatch.kt`
- Modify: `ui/viewmodel/SoundProfileController.kt`. `profileFor` and `onTrackStarted` (L241–L252) apply the precedence below.
- Modify: `ui/viewmodel/SoundController.kt`:
  - add `bassDb` and `trebleDb` to the live state, in prefs `eq_bass` and `eq_treble`, clamped ±12;
  - pass them to `engine.setEqualizerBandsDb(bands, bass, treble)`. Extend the engine signature with defaults of 0.
- Modify: `ui/screens/DiscoverAndServerScreens.kt`. Add Bass and Treble sliders under the five bands in `SonicLabModalOverlay`.
- Test: `app/src/test/java/io/github/roggzuay/ondalune/SongMatchTest.kt`
- Test: `app/src/test/java/io/github/roggzuay/ondalune/SoundProfileControllerTest.kt` (extend)

**Interfaces:**
- Produces, in `SongMatch.kt`:
  - `fun normalizeForMatch(s: String): String`. It lowercases, folds diacritics (NFD, then drops combining marks), collapses whitespace, and drops a trailing `(… remaster…)`, `[… remaster…]` or `- … remaster…`.
  - `fun MadeOn.matches(track: SubsonicTrack): Boolean`
- Precedence on song start: track profile, then album profile, then a matching `SavedPreset` (offer only, never auto-apply).

- [x] **Step 1: Failing tests:**
  - `sameMbidMatchesEvenIfTitlesDiffer`
  - `titleArtistAndDurationWithinTwoSecondsMatch`
  - `durationThreeSecondsOffDoesNotMatch`
  - `remasterSuffixIsIgnored` ("Song (2011 Remaster)" == "Song")
  - `diacriticsFold` ("Beyoncé" == "beyonce")
  - `matchingPresetIsOfferedNotApplied` (auto-apply on, no profile, a matching saved preset → an offer, the engine sound unchanged)
  - `trackProfileBeatsMatchingPreset`
- [x] **Step 2: Run** `./gradlew testDebugUnitTest --tests '*SongMatchTest' --tests '*SoundProfileControllerTest' -q 2>&1 | tail -n 20`. Expected: FAIL.
- [x] **Step 3: Implement.**
- [x] **Step 4: Run.** Expected: PASS.

---

## Part 3 — New effects

### Task 3.1: Effect stages

**Files:**
- Create, in `app/src/main/java/io/github/roggzuay/ondalune/audio/fx/`:
  - `StereoFx.kt`
  - `FilterFx.kt`
  - `EchoFx.kt`
  - `MovementFx.kt`
  - `AutoPanFx.kt`
  - `WidthFx.kt`
  - `WarmthFx.kt`
  - `LofiFx.kt`
  - `PunchFx.kt`
- Test: `app/src/test/java/io/github/roggzuay/ondalune/EffectStagesTest.kt` (plain JUnit)

**Interfaces:**
- Consumes: `Biquad` (Task 1.1); the settings classes (Task 2.1).
- Produces:
  - `interface StereoFx { val isNeutral: Boolean; fun process(samples: FloatArray, frames: Int, sampleRate: Int); fun reset() }`
  - Each stage has `fun set(settings: <its type>?, tempoBpm: Float? = null)`. A null setting is neutral.
  - Neutral stages return without touching `samples`.
  - `EchoFx` resolves `division` from `tempoBpm` and falls back to `timeMs`.
  - `PunchFx` maps its 0–1 macro to a compressor: threshold 0 → −24 dB, ratio 1 → 6, attack 10 ms, release 120 ms, auto makeup. The builder may tune these.

- [x] **Step 1: Failing tests**, one block per stage:
  - `<stage>NeutralIsBitTransparent`: a null setting leaves the array identical.
  - `lowPassCutsAboveCutoff`: cutoff 1 kHz → gain at 8 kHz < −20 dB.
  - `highPassCutsBelowCutoff`
  - `echoRepeatsAfterDelay`: an impulse with timeMs 250 → an energy peak at 250 ms ± 1 ms.
  - `echoDivisionFollowsTempo`: 1/4 at 120 BPM → 500 ms.
  - `widthZeroIsMono`: L == R afterwards.
  - `autoPanMovesEnergyBetweenSides`: the L/R RMS ratio crosses 1 within one period.
  - `lofiFourBitsQuantises`: ≤ 16 distinct levels at mix 1.
  - `warmthIsLevelCompensated`: the RMS change is within 1 dB at drive 1.
  - `punchReducesPeaks`: a crest-factor drop of at least 3 dB at macro 1.
  - `chorusAndFlangerChangeSpectrum`: the output differs and its RMS is within 1.5 dB of the input.
- [x] **Step 2: Run** `./gradlew testDebugUnitTest --tests '*EffectStagesTest' -q 2>&1 | tail -n 20`. Expected: compile failure.
- [x] **Step 3: Implement each stage.**
- [x] **Step 4: Run.** Expected: PASS.

### Task 3.2: Effect chain, glide, live sound as a recipe

**Files:**
- Create: `app/src/main/java/io/github/roggzuay/ondalune/audio/fx/EffectChain.kt`
- Modify: `audio/OndaluneAudioEngine.kt`. In `processRealtimeStereoChunk`, the order becomes:
  1. vinyl
  2. `chain.processPre`: filter → EQ → warmth → lofi → punch → movement → echo
  3. the reverb `dsp`
  4. `chain.processPost`: width → 8D pan
  5. crossfeed
  6. master
- Modify: `data/model/SoundProfiles.kt`. Add `fun RecipeSound.blendTo(target: RecipeSound, t: Float): RecipeSound` next to the existing `blendTo`.
- Modify: `ui/viewmodel/SoundController.kt`:
  - the live sound persists as one recipe JSON under prefs key `sound_live`;
  - on first run it reads the legacy `eq_*`, `dsp_*` and `reverb_*` keys, writes `sound_live`, and keeps the legacy keys for backup v1 compatibility;
  - it exposes `val liveSound: StateFlow<RecipeSound>` and `fun updateLiveSound(transform: (RecipeSound) -> RecipeSound)`.
- Test: `app/src/test/java/io/github/roggzuay/ondalune/EffectChainTest.kt` (an integration test; add it to `integrationTests`)
- Test: `app/src/test/java/io/github/roggzuay/ondalune/EffectChainPerformanceTest.kt`
- Test: `app/src/test/java/io/github/roggzuay/ondalune/SoundGlideTest.kt` (extend)

**Interfaces:**
- Consumes: the stages (Task 3.1), `OndaluneEqDsp` (Task 1.1), `RecipeSound` (Task 2.1).
- Produces:
  - `class EffectChain { fun apply(sound: RecipeSound, listenerEq: RecipeEq?, tempoBpm: Float?); fun processPre(samples: FloatArray, frames: Int, sampleRate: Int); fun processPost(samples: FloatArray, frames: Int, sampleRate: Int); fun reset() }`
  - A stepped parameter change (mode, on/off, bits, rate reduction) crossfades the old and new stage output over 20 ms.
  - The engine exposes `fun setRecipeSound(sound: RecipeSound, listenerEq: RecipeEq?, tempoBpm: Float?)`.

- [x] **Step 1: Failing tests:**
  - `neutralRecipeIsBitTransparentThroughEngine`
  - `recipeFromFixtureChangesOutput` (valid/full-every-effect.json)
  - `steppedSwitchHasNoClick`: the max sample-to-sample jump across a filter-mode switch stays below 0.05 on a −12 dBFS 440 Hz sine.
  - `glideSwitchesSteppedAtMidpoint`
  - `legacyPrefsMigrateToLiveRecipe`
  - `EffectChainPerformanceTest.fullChainWithEveryEffectOnStaysWithinFiftyMsPerSecond`: 10 warm-up runs, then the median of 20 runs over 48 000 frames of stereo. Assert `median <= 50` and print `elapsedMs` and `budgetMs=50`, as `LyricsSearchPerformanceTest` does.
- [x] **Step 2: Run** `./gradlew testDebugUnitTest --tests '*EffectChain*' --tests '*SoundGlideTest' -q 2>&1 | tail -n 20`. Expected: FAIL.
- [x] **Step 3: Implement.**
- [x] **Step 4: Run, then the full suite in both variants.** Expected: PASS.

### Task 3.3: Sound lab UI for the new effects

**Files:**
- Create: `app/src/main/java/io/github/roggzuay/ondalune/ui/screens/sound/EffectsPanel.kt`. It is a new file because `DiscoverAndServerScreens.kt` is already 4.8k lines.
- Modify: `ui/screens/DiscoverAndServerScreens.kt`. `SonicLabModalOverlay` hosts `EffectsPanel`.
- Test: `app/src/test/java/io/github/roggzuay/ondalune/EffectsPanelTest.kt` (Compose, Robolectric)

**Interfaces:**
- Consumes: `SoundController.liveSound` and `updateLiveSound` (Task 3.2).
- Produces: `@Composable fun EffectsPanel(sound: RecipeSound, tempoBpm: Float?, onChange: ((RecipeSound) -> RecipeSound) -> Unit, modifier: Modifier = Modifier)`.
- Layout:
  - one expandable card per effect (§2 table), each with a neutral "off" state and a reset;
  - the echo division picker is shown only when `tempoBpm != null`;
  - the Dolby, MediaPlayer and cast paths show the §2 note instead of controls.

- [x] **Step 1: Failing tests:** `everyEffectCardIsShown`, `movingFilterCutoffUpdatesSound`, `echoDivisionHiddenWithoutTempo`, `resetReturnsEffectToNull`.
- [x] **Step 2: Run** `./gradlew testDebugUnitTest --tests '*EffectsPanelTest' -q 2>&1 | tail -n 20`. Expected: FAIL.
- [x] **Step 3: Implement.**
- [x] **Step 4: Run.** Expected: PASS. (Parts 2–3 shipped in 2.3.0, with Task 4.1 and the loop path of Task 4.2.)

---

## Part 4 — Live marks

### Task 4.1: Source ring buffer

**Files:**
- Create: `app/src/main/java/io/github/roggzuay/ondalune/audio/SourceRingBuffer.kt`
- Test: `app/src/test/java/io/github/roggzuay/ondalune/SourceRingBufferTest.kt`

**Interfaces:**
- Produces: `class SourceRingBuffer(capacityFrames: Int) { fun write(samples: FloatArray, frames: Int, firstSongFrame: Long); fun read(fromSongFrame: Long, dest: FloatArray, frames: Int): Int /*frames available, 0 if evicted*/; fun clear() }`
- Capacity is 20 s at the current rate (§3).

- [x] **Step 1: Failing tests:** `readsBackWhatWasWritten`, `evictedRangeReturnsZero`, `readAcrossWrapIsContiguous`, `clearForgetsEverything`.
- [x] **Step 2: Run** `./gradlew testDebugUnitTest --tests '*SourceRingBufferTest' -q 2>&1 | tail -n 20`. Expected: compile failure.
- [x] **Step 3: Implement.**
- [x] **Step 4: Run.** Expected: PASS.

### Task 4.2: Moment player in the engine

> **Status 2026-12-13: partial.** `MomentPlayer.kt`, the engine wiring and `AudibleClock` shipped in 2.3.0 for the Loop shortcut. The shipped API is loop-only and differs from the interface below:
> - `trigger(startSongMs, lengthMs, repeats, sampleRate)`, `rearm`, `stop`, `cancel`, `reset`, `trackChanged`;
> - `schedule(loops: List<Moment.Loop>)`, reached through `OndaluneAudioEngine.scheduleLoops`;
> - `process`, `render`, `decoderFramesWanted` and `setSongEnd`, using two heads (decoder and output).
>
> `LoopController` schedules remembered loops plus track and album profile loops. This covers Ruling 10 for loops.
>
> **Still to do:**
> - `Stutter`, `Change` (sweep, echo throw), `FadeIn`, `FadeOut`, `Start` and `End` moments;
> - `release()`, `changeLayerAt()` and `replaceQueuedAudio()`;
> - scheduling every moment kind, not only loops.
>
> Extend the shipped API; don't replace it. `LoopController`, the Loop menu and `LoopShortcutIntegrationTest` depend on it.
>
> Test status:
> - Covered: `loopRepeatsExactFrameCount` (as `loopPlaysExactlyRepeatsPasses`), `loopInBeatsUsesBpm`, `seekCancelsRunningLoop` and `loopPastSongEndClamps`.
> - Open: `stutterReplaysSlice`, `transitionEndsLoop` (crossfade path; `trackChangeDropsLoopAndSchedule` covers only a track change), `changeLayerUndoneBySeekBack`, `nonMatchingSongSchedulesNothing`, `fadeInStartsSilent` and `startMomentSkipsIntro`.
>
> This remainder ships with Task 4.3.

**Files:**
- Create: `app/src/main/java/io/github/roggzuay/ondalune/audio/MomentPlayer.kt`
- Modify: `audio/OndaluneAudioEngine.kt`:
  - in the PCM write loop, the source chunk passes through `momentPlayer.process` before `processRealtimeStereoChunk`;
  - seek, skip and transition start call `momentPlayer.cancel()`;
  - `AudibleClock` supplies the audible song position.
- Test: `app/src/test/java/io/github/roggzuay/ondalune/MomentPlayerTest.kt`

**Interfaces:**
- Consumes: `SourceRingBuffer` (Task 4.1), `Moment` (Task 2.1), `EffectChain.apply` (Task 3.2) for the `change` layer.
- Produces:
  - `class MomentPlayer(ring: SourceRingBuffer)`, with these members:
    - `fun schedule(moments: List<Moment>, bpm: Float?)`, given an empty list when the song doesn't match;
    - `fun trigger(moment: Moment, audibleSongMs: Long)`, the instant path;
    - `fun release(audibleSongMs: Long): Moment.Stutter?`, which ends a held stutter and returns the `Moment.Stutter` with its `holdMs` filled in, or null if no stutter was held;
    - `fun process(samples: FloatArray, frames: Int, songFrame: Long, sampleRate: Int)`;
    - `fun changeLayerAt(songMs: Long): RecipeSound?`, which recomputes from position, so a backwards seek undoes the change;
    - `fun cancel()`.
  - `fun beatsToMs(beats: Float, bpm: Float): Long = (beats * 60_000f / bpm).roundToLong()`
  - The engine gets `fun replaceQueuedAudio()`, which flushes the `AudioTrack` and refills with a ≤ 5 ms crossfade. Only stutter slices shorter than the measured output latency use it.

- [ ] **Step 1: Failing tests:**
  - `loopRepeatsExactFrameCount`: Loop(lengthMs 500, repeats 2) at 48 kHz → output frames 0–24 000 equal the source and 24 000–48 000 repeat it.
  - `stutterReplaysSlice`
  - `loopInBeatsUsesBpm`: 4 beats at 120 BPM → 2000 ms.
  - `seekCancelsRunningLoop`
  - `transitionEndsLoop`
  - `loopPastSongEndClamps`
  - `changeLayerUndoneBySeekBack`
  - `nonMatchingSongSchedulesNothing`
  - `fadeInStartsSilent`
  - `startMomentSkipsIntro`: the engine starts at `atMs`.
- [ ] **Step 2: Run** `./gradlew testDebugUnitTest --tests '*MomentPlayerTest' -q 2>&1 | tail -n 20`. Expected: compile failure.
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run.** Expected: PASS.

### Task 4.3: Mark button, draft, marks list

**Files:**
- Create: `app/src/main/java/io/github/roggzuay/ondalune/ui/viewmodel/RemixDraftController.kt`
- Create: `app/src/main/java/io/github/roggzuay/ondalune/ui/screens/sound/MarkControls.kt`, holding the Mark button, the mode picker and the marks list.
- Modify: `ui/screens/DiscoverAndServerScreens.kt`, so the lab hosts `MarkControls`.
- Modify: `ui/screens/NowPlayingOverlay.kt`, adding mark dots on the progress bar.
- Modify: `OndaluneViewModel.kt`, which owns the controller.
- Test: `app/src/test/java/io/github/roggzuay/ondalune/RemixDraftControllerTest.kt`
- Test: `app/src/androidTest/java/io/github/roggzuay/ondalune/MarkLatencyE2ETest.kt`

**Interfaces:**
- Consumes: `MomentPlayer.trigger` and `release` (Task 4.2), `SoundController.liveSound` (Task 3.2), `toRecipe` (Task 2.2), `SongFeatures` / `SubsonicTrack.bpm` for tempo.
- Produces:
  - `enum class MarkMode { ASK, LOOP, STUTTER, SWEEP, ECHO_THROW }`
  - `data class MarkSettings(val mode: MarkMode = MarkMode.ASK, val loopBeats: Float = 4f, val loopMs: Long = 2000, val sliceBeats: Float = 0.125f, val sliceMs: Long = 125, val snapToBeat: Boolean = false)`, persisted under `cfg_mark_*`
  - `class RemixDraftController`, with these members:
    - `val draft: StateFlow<RemixDraft?>`
    - `fun open(track: SubsonicTrack)`
    - `fun press(audibleMs: Long)`
    - `fun release(audibleMs: Long)`
    - `fun choose(index: Int, moment: Moment)` (ASK mode)
    - `fun nudge(index: Int, deltaMs: Long)`, by ±100 ms
    - `fun delete(index: Int)`
    - `fun save()` (to the track profile)
    - `fun toPreset(includeEq: Boolean): SoundRecipe`
    - `fun discard()`
  - `data class RemixDraft(val track: SubsonicTrack, val moments: List<Moment>, val bpm: Float?)`
  - Tempo source order: `SubsonicTrack.bpm` when > 0, then a `SongFeatures` analysis, then none (ms lengths).
  - With no tempo, the lab shows "Analyse tempo" (spec §3). For a downloaded or cached file it runs `SongAnalysis` on that file. For a stream it asks to download first. The draft's `bpm` updates when the analysis finishes.

- [ ] **Step 1: Failing tests:**
  - `loopModeTriggersOnPress`: the engine trigger is called within the same `press` call.
  - `askModeRecordsWithoutTriggering`
  - `stutterRecordsHoldLength`
  - `closingWithoutSaveDropsMarks`
  - `saveWritesMomentsToTrackProfile`
  - `presetCarriesBpmAndMadeOn`
  - `includeEqFalseOmitsEq`
  - `marksNeverCarryToNextSong`
  - `offersAnalysisWhenNoTempo`: no track bpm and no `SongFeatures` → `draft.bpm == null`, and the lab state exposes the analyse action. When the analysis completes with 120, `draft.bpm == 120f`.
  - Device test `MarkLatencyE2ETest.tapToTriggerWithinThirtyMs`, on the emulator with a local test file: the median of 20 taps from `press()` to `MomentPlayer` trigger is ≤ 30 ms.
- [ ] **Step 2: Run** `./gradlew testDebugUnitTest --tests '*RemixDraftControllerTest' -q 2>&1 | tail -n 20`. Expected: FAIL.
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run, then on the emulator** run `./gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.roggzuay.ondalune.MarkLatencyE2ETest 2>&1 | tail -n 15`. Expected: PASS.
- [ ] **Step 5: Run the Part 4 release steps** as 2.4.0 (versionCode 480000). This includes the rest of Task 4.2.

---

## Part 5 — Sharing as a file

### Task 5.1: Export, import, preview, saved presets

**Files:**
- Create: `app/src/main/java/io/github/roggzuay/ondalune/data/recipe/PresetRepository.kt`
- Create: `app/src/main/java/io/github/roggzuay/ondalune/ui/screens/sound/PresetSheets.kt`, holding the share sheet, import preview and saved list.
- Create: `app/src/main/res/xml/preset_paths.xml` (cache/presets)
- Modify: `app/src/main/AndroidManifest.xml`:
  - a FileProvider with authority `${applicationId}.presets`, present in both builds;
  - a VIEW intent-filter for `application/json` and `application/octet-stream` with `pathPattern` `.*\\.ondalune-preset\\.json`.
- Modify: `MainActivity`, which routes VIEW intents to the import preview.
- Test: `app/src/test/java/io/github/roggzuay/ondalune/PresetRepositoryTest.kt`
- Test: `app/src/androidTest/java/io/github/roggzuay/ondalune/PresetShareE2ETest.kt`

**Interfaces:**
- Consumes: `RecipeCodec`, `SavedPresetDao`, `MadeOn.matches` (Part 2); `RemixDraftController.toPreset` (Task 4.3).
- Produces:
  - `class PresetRepository(dao: SavedPresetDao)`, with these members:
    - `val presets: Flow<List<SoundRecipe>>`
    - `suspend fun save(recipe: SoundRecipe, source: String, galleryPath: String? = null, galleryUser: String? = null)`
    - `suspend fun delete(id: String)`
    - `suspend fun matchingFor(track: SubsonicTrack): SoundRecipe?`
    - `fun importText(text: String): RecipeResult`, which uses the same validator
    - `fun shareIntent(context: Context, recipe: SoundRecipe): Intent`, an `ACTION_SEND` with a content URI and a copy-text extra
  - The preview shows: name, author, an effects summary, "Includes EQ" yes/no, and the moment count with a match status ("Moments are for *Song* by *Artist*").

- [ ] **Step 1: Failing tests:**
  - `importRejectsInvalidFixtures`
  - `importAcceptsValidFixtures`
  - `matchingForFindsMadeOnSong`
  - `shareIntentCarriesContentUri` (Robolectric)
  - E2E `setMarkToLoopTapSaveExportDeleteImport`, which asserts that the restored preset has one `Loop` moment and the same `madeOn`.
- [ ] **Step 2: Run** `./gradlew testDebugUnitTest --tests '*PresetRepositoryTest' -q 2>&1 | tail -n 20`. Expected: FAIL.
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run, then the E2E test on the emulator.** Expected: PASS.

---

## Part 6 — Gallery

### Task 6.1: The gallery check script (this repo)

**Files:**
- Create: `tools/preset-check/check_pr.py`
- Create: `tools/preset-check/build_index.py`
- Create: `tools/preset-check/requirements.txt` (`jsonschema==4.*` pinned to an exact version at implementation time)
- Test: `tools/preset-check/test_check_pr.py` (pytest)
- Modify: `.github/workflows/build.yml`. The unit stage gains `python -m pip install -r tools/preset-check/requirements.txt && python -m pytest tools/preset-check -q`.

**Interfaces:**
- Produces:
  - `check_pr.py --author <login> --files <json list of {filename,status,size}> --blob-dir <dir> --schema presets/schema/ondalune-preset.schema.json`, which exits 0 or 1 and prints reasons.
  - The rules are §7 step 1–2 exactly:
    - files under `presets/<author>/`, ending `.json`, status added or modified;
    - at most 5 files, no other paths;
    - each file ≤ 32 KB, valid against the schema, and passing the text rules.
  - `build_index.py <presets dir> > index.json` produces `{ "version": 1, "presets": [ { path, sha256, updatedAt, name, author, githubUser, description, madeOnTitle, madeOnArtist, hasEq, effects, momentCount } ] }`.

- [ ] **Step 1: Failing tests:**
  - `test_valid_fixture_passes`
  - `test_every_invalid_fixture_fails`, which runs the shared fixtures, so the app and the check agree
  - `test_other_users_folder_rejected`
  - `test_non_preset_path_rejected` (e.g. `.github/workflows/x.yml`)
  - `test_six_files_rejected`
  - `test_rename_out_of_folder_rejected`
  - `test_index_lists_every_preset_with_sha256`
- [ ] **Step 2: Run** `python -m pytest tools/preset-check -q 2>&1 | tail -n 15`. Expected: FAIL (module missing).
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run.** Expected: PASS.

### Task 6.2: Gallery repository `Roggzuay/ondalune-presets`

Creating the repo is outward-facing, so ask the user before Step 1.

**Files (in the new repo):**
- `.github/workflows/check.yml`:
  - triggered by `pull_request_target`, with `permissions: contents: write, pull-requests: write`;
  - never checks out the PR head;
  - lists files with `gh api repos/{repo}/pulls/{n}/files`;
  - fetches blobs as data;
  - downloads `check_pr.py` and the schema from this repo at a pinned commit SHA and verifies their sha256;
  - on success runs `gh pr merge --squash`; on failure comments the reasons;
  - `concurrency: presets-main`.
- `.github/workflows/index.yml`:
  - triggered by `push` to `presets/**`;
  - runs `build_index.py` at the pinned SHA;
  - commits `presets/index.json`;
  - uses the same concurrency group.
- `README.md`: how to share from the app, the rules, takedown by deleting a file.
- `presets/index.json`: `{ "version": 1, "presets": [] }`.

- [ ] **Step 1: Create the repo and push the files** after the user says yes.
- [ ] **Step 2: Verify with three PRs from a second account or a fork:**
  1. A valid preset in the author's own folder. Expected: merged automatically, and `index.json` lists it.
  2. A file under another user's folder. Expected: a comment with the reason, not merged.
  3. A change adding `.github/workflows/evil.yml`. Expected: rejected, and the workflow never ran its contents.

  Record the three PR links in the Part 6 summary.

### Task 6.3: In-app gallery and publishing

**Files:**
- Create: `app/src/main/java/io/github/roggzuay/ondalune/data/gallery/GalleryClient.kt`
- Create: `app/src/main/java/io/github/roggzuay/ondalune/data/gallery/GalleryPublish.kt`
- Create: `app/src/main/java/io/github/roggzuay/ondalune/ui/screens/GalleryScreen.kt`
- Modify: `Diagnostics.kt` (L191). Add `raw.githubusercontent.com` and `github.com` to the host list.
- Modify: the navigation entry from the sound lab ("Gallery").
- Test: `app/src/test/java/io/github/roggzuay/ondalune/GalleryClientTest.kt` (MockWebServer; an integration test, so add it to `integrationTests`)
- Test: `app/src/test/java/io/github/roggzuay/ondalune/GalleryPublishTest.kt`
- Test: `app/src/androidTest/java/io/github/roggzuay/ondalune/GalleryE2ETest.kt`

**Interfaces:**
- Consumes: `RecipeCodec`, `PresetRepository.save` (Part 5).
- Produces:
  - `class GalleryClient(http: OkHttpClient, prefs: SharedPreferences, baseUrl: String = "https://raw.githubusercontent.com/Roggzuay/ondalune-presets/main/")`, with:
    - `suspend fun index(): Result<List<GalleryEntry>>`, which uses an ETag cached in prefs `gallery_etag` / `gallery_index`;
    - `suspend fun download(entry: GalleryEntry): RecipeResult`, which verifies sha256 before decoding.
  - `data class GalleryEntry(...)` mirrors the `build_index.py` fields.
  - `object GalleryPublish { const val Repo = "Roggzuay/ondalune-presets"; const val MaxUrlChars: Int /*set from Step 0*/; fun slugFor(name: String): String; fun proposeUrl(login: String, slug: String, recipeJson: String): Uri? /*null when too long*/ }`
  - The GitHub login is stored in prefs `cfg_gallery_login`.
  - No network call happens unless `GalleryScreen` is open.

- [ ] **Step 0: Spike (throwaway):** find GitHub's real limit for `new/main/...?value=`. Try increasing payload sizes in a browser against a scratch repo; the user does this with their own account. Set `MaxUrlChars` to the largest size that worked, minus 10%. Record the result in the task notes.
- [ ] **Step 1: Failing tests:**
  - `indexUsesEtagAndCache`: the second call sends `If-None-Match`, a 304 returns the cached list.
  - `shaMismatchRejected`
  - `invalidRecipeRejectedEvenFromGallery`
  - `slugIsUrlSafeAndStable` ("Underwater 3AM" → `underwater-3am`)
  - `proposeUrlEncodesValue`
  - `tooLongReturnsNull`
  - `noRequestUntilScreenOpens`
  - E2E `browseTrySave`, against a MockWebServer index (base URL injected): the list shows an entry, Try changes the live sound without saving, and Save adds a GALLERY preset.
- [ ] **Step 2: Run** `./gradlew testDebugUnitTest --tests '*Gallery*' -q 2>&1 | tail -n 20`. Expected: FAIL.
- [ ] **Step 3: Implement.** If `proposeUrl` returns null, copy to the clipboard and open the page without `value`, with the message "Paste, then Propose".
- [ ] **Step 4: Run the unit and integration tests, then `GalleryE2ETest` on the emulator.** Expected: PASS.
- [ ] **Step 5: Run the Part 5 + 6 release steps** as 2.5.0 (versionCode 490000).

# Player Shortcuts and Loop Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [x]`) syntax for tracking.

**Goal:** Holding the full player's play/pause opens Punch/Lofi/Echo/Filter/Loop shortcuts whose menus replace the cover, plus All sounds and Reset all; Loop repeats a stretch of the current song gaplessly and can be remembered per song.

**Architecture:** Engine: a pre-DSP `SourceRingBuffer` and a loop-only `MomentPlayer` in the PCM write loop. Logic: `resetAllSound()` / per-effect reset, a `LoopController` (touch-down capture, fire, re-arm, remember), a Room table of remembered loops. UI: effect controls extracted from `EffectsPanel` and reused in a `ShortcutRing` + `ShortcutMenu` hosted in the player's cover slot (the slot lyrics already use).

**Tech Stack:** Kotlin, Jetpack Compose (Material 3), Room, Robolectric/JUnit4, Compose UI tests on emulator.

**Spec:** `docs/superpowers/specs/2026-12-10-player-shortcuts-design.md` (supersedes Part 4 of `docs/superpowers/plans/2026-12-07-remix-presets.md`).

## Global Constraints

- Build with `JAVA_HOME=/usr/lib/jvm/java-21-openjdk`; always pass `--no-configuration-cache`.
- Unit: `./gradlew testDebugUnitTest -PtestStage=unit`; integration: `-PtestStage=integration` (classes listed in `integrationTests` in `app/build.gradle.kts`); perf: `-PtestStage=perf` (`*PerformanceTest`). Every stage also passes with `-Pondalune.selfUpdate=false`.
- Device E2E: `./gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=<FQCN>`; grant `POST_NOTIFICATIONS` at test start (see `EqualizerE2ETest`).
- No new dependencies. Recipe format unchanged (`Moment.Loop` in `data/recipe/SoundRecipe.kt`).
- **No commits.** Work stays in the working tree; the user commits after device testing. Never stage or commit repo-root `*.apk`, `*.png` or `.handoff/`.
- Never weaken or delete an existing test.
- Full player only; the mini player's play/pause keeps today's behaviour.
- Loop lengths: beats {1, 2, 4, 8, 16} when tempo known, else seconds {0.5, 1, 2, 4, 8}; defaults 4 beats / 2 s. Repeats = total plays including the first, offered 2–16, default 4.
- Loop trigger budget: shortcut choice → engine trigger ≤ 30 ms. Loop seam sample-exact.
- Touch-down cut-off: if > 8 000 ms passed since touch-down, the loop starts at the current audible position.
- Release: 2.3.0, versionCode 470000.

## Review Focus

1. **Loop unavailable** (casting, Dolby passthrough, MediaPlayer fallback, paused, mid-transition): the Loop shortcut is dimmed and choosing it does nothing — Task 5 `loopUnavailableWhen*` tests.
2. **Hold vs tap**: a press released before the long-press timeout, or dragged off the button, is a plain play/pause exactly once; a long press never toggles playback — Task 7 E2E `tapStillTogglesOnce`.
3. **Start point evicted** (seek or track start just before the press, so the ring buffer lacks it): the loop starts at the earliest available frame ≥ requested or the current position, never silence — Task 2 `evictedStartFallsBackWithoutSilence`.
4. **Track change while the ring or a menu is open**: menu closes, settings kept, no loop fired on the new song from the old song's touch-down — Task 5 `trackChangeDropsPendingPress`.
5. **Remember spam / limit**: toggling Remember quickly yields exactly one row; the 65th loop for a track is refused with a visible message — Task 3 `rememberIsIdempotent`, `sixtyFifthLoopRefused`.

---

### Task 1: SourceRingBuffer

**Files:**
- Create: `app/src/main/java/io/github/roggzuay/ondalune/audio/SourceRingBuffer.kt`
- Test: `app/src/test/java/io/github/roggzuay/ondalune/SourceRingBufferTest.kt`

**Interfaces:**
- Produces: `class SourceRingBuffer(capacityFrames: Int, channels: Int = 2)` with
  `fun write(samples: FloatArray, frames: Int, firstSongFrame: Long)`,
  `fun read(fromSongFrame: Long, dest: FloatArray, frames: Int): Int` (frames copied; 0 if `fromSongFrame` is evicted or not yet written),
  `fun oldestSongFrame(): Long?`, `fun newestSongFrameExclusive(): Long?`, `fun clear()`.
  Interleaved stereo. A write whose `firstSongFrame` is not contiguous with the previous write (seek) clears first.

- [x] **Step 1: Failing tests** `readsBackWhatWasWritten`, `evictedRangeReturnsZero`, `readAcrossWrapIsContiguous`, `nonContiguousWriteClears`, `clearForgetsEverything`, `partialReadAtNewestEdgeReturnsAvailableFrames`.
- [x] **Step 2: Run** `./gradlew testDebugUnitTest --tests '*SourceRingBufferTest' --no-configuration-cache -q 2>&1 | tail -n 20` — expect compile failure.
- [x] **Step 3: Implement.** Preallocated `FloatArray`; no allocation in `write`/`read`.
- [x] **Step 4: Run** — expect PASS.

### Task 2: MomentPlayer (loop only) in the engine

**Files:**
- Create: `app/src/main/java/io/github/roggzuay/ondalune/audio/MomentPlayer.kt`
- Modify: `audio/OndaluneAudioEngine.kt` — PCM write loop (~L823, before `processRealtimeStereoChunk`), `seekTo` (~L1380), `playTrack` (~L419), transition start, `audiblePositionMs` (~L1404).
- Test: `app/src/test/java/io/github/roggzuay/ondalune/MomentPlayerTest.kt` (unit), `app/src/test/java/io/github/roggzuay/ondalune/EngineLoopTest.kt` (Robolectric sdk 36, set up like `EngineEqTest`; add `"*EngineLoopTest"` to `integrationTests`).

**Interfaces:**
- Consumes: `SourceRingBuffer` (Task 1), `Moment.Loop`.
- Produces:
  - `data class LoopState(val startSongMs: Long, val lengthMs: Long, val repeats: Int, val passIndex: Int)`
  - `class MomentPlayer(ring: SourceRingBuffer)`:
    `fun trigger(startSongMs: Long, lengthMs: Long, repeats: Int, sampleRate: Int)`,
    `fun rearm(lengthMs: Long, repeats: Int)` (same start),
    `fun stop()` (no further passes; audio continues from where it is — no jump),
    `fun cancel()` (immediate, used by seek/skip/transition),
    `fun schedule(loops: List<Moment.Loop>)` (fires each when playback crosses `atMs`; uses `lengthMs`),
    `fun process(samples: FloatArray, frames: Int, songFrame: Long, sampleRate: Int)` (replaces samples in place with loop audio when active),
    `val state: StateFlow<LoopState?>`.
  - `fun beatsToMs(beats: Float, bpm: Float): Long = (beats * 60_000f / bpm).roundToLong()` (top-level in `MomentPlayer.kt`).
  - Engine: `fun triggerLoop(startSongMs: Long, lengthMs: Long, repeats: Int): Boolean` (false when the PCM engine isn't the active path), `fun rearmLoop(lengthMs: Long, repeats: Int)`, `fun stopLoop()`, `fun scheduleLoops(loops: List<Moment.Loop>)`, `val loopState: StateFlow<LoopState?>`, `fun canLoop(): Boolean` (PCM engine active, not Dolby passthrough, not mid-transition).
- Behaviour: the ring receives pre-DSP source PCM stamped with song frames (song time, before speed). First pass = audio already written from the start point; later passes read from the ring. While looping, the decoder's output is held back (not dropped) and resumes from the loop end, so no seek is needed. Loops past song end clamp to the end. Effects (`EffectChain`) still apply after the loop stage.

- [x] **Step 1: Failing tests** (`MomentPlayerTest`):
  - `loopPlaysExactlyRepeatsPasses`: trigger(start 0, 500 ms, repeats 2) at 48 kHz on a ramp signal → output frames 0–24 000 equal source 0–24 000, frames 24 000–48 000 equal source 0–24 000 again, then source continues from 24 000.
  - `loopInBeatsUsesBpm`: `beatsToMs(4f, 120f) == 2000L`.
  - `stopFinishesWithoutJump`: stop mid-pass 2 → no pass 3 and no discontinuity larger than the ramp's own step.
  - `cancelIsImmediate`, `loopPastSongEndClamps`, `rearmKeepsStart`, `scheduledLoopFiresAtAtMs`, `evictedStartFallsBackWithoutSilence`.
  - `EngineLoopTest`: `seekCancelsRunningLoop`, `trackChangeCancelsLoop`, `canLoopFalseWhenNotPcmPath`, `effectsApplyToLoopedAudio` (an effect change is audible on pass 2).
- [x] **Step 2: Run** `./gradlew testDebugUnitTest --tests '*MomentPlayerTest' --tests '*EngineLoopTest' --no-configuration-cache -q 2>&1 | tail -n 20` — expect failure.
- [x] **Step 3: Implement.** No allocation in `process`.
- [x] **Step 4: Run** — PASS; then the whole unit stage in both variants.

### Task 3: Remembered loops storage

**Files:**
- Create: `app/src/main/java/io/github/roggzuay/ondalune/data/model/RememberedLoop.kt` (entity; DAO methods added in the existing DAO's style)
- Modify: `data/local/OndaluneDatabase.kt` (entities, `version = 13`, `MIGRATION_12_13`, `addMigrations`), `data/backup/OndaluneBackup.kt` + `ui/viewmodel/BackupController.kt` (include table), `ui/viewmodel/SoundProfileController.kt` (saving a track profile / exporting a preset for a track appends its remembered loops as `Moment.Loop(atMs, lengthMs = …, repeats)`).
- Generate: `app/schemas/io.github.roggzuay.ondalune.data.local.OndaluneDatabase/13.json`
- Test: `DatabaseMigrationTest.kt` (add 12→13), `BackupTest.kt` (round trip), new `app/src/test/java/io/github/roggzuay/ondalune/RememberedLoopTest.kt`.

**Interfaces:**
- Produces: `@Entity(tableName = "remembered_loop", primaryKeys = ["trackId", "atMs"]) data class RememberedLoop(val trackId: String, val atMs: Long, val lengthMs: Long, val repeats: Int)` with `companion object { const val MaxPerTrack = 64 }`; DAO: `suspend fun rememberedLoops(trackId: String): List<RememberedLoop>`, `suspend fun countRememberedLoops(trackId: String): Int`, `suspend fun insertRememberedLoop(loop: RememberedLoop)` (REPLACE), `suspend fun deleteRememberedLoop(trackId: String, atMs: Long)`, `suspend fun allRememberedLoops(): List<RememberedLoop>` (backup).
- `trackId` uses the same track key the track-scoped sound profiles use (match `SoundProfile`'s key exactly).

- [x] **Step 1: Failing tests:** `migrate12To13KeepsProfilesAndCreatesTable`; `backupRoundTripKeepsRememberedLoops`; `olderBackupWithoutLoopsStillRestores`; `rememberIsIdempotent` (same trackId+atMs twice → 1 row); `sixtyFifthLoopRefused`; `profileSaveCarriesRememberedLoopsAsMoments`; `rememberNeverCreatesOrChangesSoundProfile`.
- [x] **Step 2: Run** `--tests '*DatabaseMigrationTest' --tests '*BackupTest' --tests '*RememberedLoopTest'` — expect failure.
- [x] **Step 3: Implement**; build once to export `13.json`.
- [x] **Step 4: Run** — PASS (migration/backup tests run in the integration stage).

### Task 4: Reset all and per-effect shortcut state

**Files:**
- Modify: `ui/viewmodel/SoundController.kt`, `ui/viewmodel/OndaluneViewModel.kt` (crossfeed/vinyl via existing `setCrossfeed` / `setVinylMode`)
- Test: `app/src/test/java/io/github/roggzuay/ondalune/SoundShortcutsTest.kt`

**Interfaces:**
- Produces:
  - `enum class SoundShortcut { PUNCH, LOFI, ECHO, FILTER, LOOP }` (in `SoundController.kt`)
  - `fun RecipeSound.isOn(shortcut: SoundShortcut): Boolean` — the same conditions as `EffectsPanel`'s cards: PUNCH `punch != null`, LOFI `lofi != null`, ECHO `echo != null`, FILTER `filter?.mode` set and not `OFF`; LOOP → false (loop state lives in `LoopController`).
  - `fun RecipeSound.withShortcutDefault(shortcut: SoundShortcut): RecipeSound` — turns the effect on with the same defaults the lab's enable switch uses (`defaultFilter`, `defaultEcho`, …; move them to a shared internal place if private).
  - `fun SoundController.resetShortcut(shortcut: SoundShortcut)` — that one field to null via `updateLiveSound`.
  - `fun OndaluneViewModel.resetAllSound()` — EQ preset `FLAT_STUDIO`, all five custom bands 0, bass 0, treble 0, crossfeed `OFF`, vinyl `OFF`, the eight effects (filter, echo, movement, pan8d, width, warmth, lofi, punch) null, running loop stopped (`engine.stopLoop()`). Leaves speed, pitch, reverb, stream quality, saved EQ curves and remembered loops untouched.

- [x] **Step 1: Failing tests:** `isOnMatchesLabCards` (each shortcut, on/off); `resetShortcutTouchesOnlyThatEffect` (all eight set → reset ECHO → only echo null); `resetAllFlattensEqAndEffects` (asserts every listed value); `resetAllKeepsSpeedPitchReverb`; `resetAllKeepsSavedCurves`; `withShortcutDefaultMatchesLabEnable`.
- [x] **Step 2: Run** `--tests '*SoundShortcutsTest'` — expect failure.
- [x] **Step 3: Implement.**
- [x] **Step 4: Run** — PASS; `SoundControllerTest` and `EffectsPanelTest` still pass.

### Task 5: LoopController

**Files:**
- Create: `app/src/main/java/io/github/roggzuay/ondalune/ui/viewmodel/LoopController.kt`
- Modify: `ui/viewmodel/OndaluneViewModel.kt` — owns the controller; on every song start calls `engine.scheduleLoops(...)` with the track's remembered loops ∪ `Moment.Loop`s of the applied track/album profile recipe ∪ those of an accepted saved preset. Remembered loops are scheduled regardless of `autoApply`; non-loop moments are ignored.
- Test: `app/src/test/java/io/github/roggzuay/ondalune/LoopControllerTest.kt`; integration `app/src/test/java/io/github/roggzuay/ondalune/LoopShortcutIntegrationTest.kt` (add to `integrationTests`); perf `app/src/test/java/io/github/roggzuay/ondalune/LoopTriggerPerformanceTest.kt`.

**Interfaces:**
- Consumes: engine loop API (Task 2), DAO (Task 3), `SubsonicTrack.bpm`, `SongFeatures`.
- Produces:
  - `data class LoopSettings(val beats: Float = 4f, val seconds: Float = 2f, val repeats: Int = 4)`, persisted as `cfg_loop_beats`, `cfg_loop_seconds`, `cfg_loop_repeats`.
  - `data class LoopUi(val available: Boolean, val running: LoopState?, val tempoBpm: Float?, val settings: LoopSettings, val remembered: Boolean, val message: String?)`
  - `class LoopController` with `val ui: StateFlow<LoopUi>`, `fun press(nowMs: Long = SystemClock.elapsedRealtime())` (records `engine.audiblePositionMs()`, the time and the track), `fun fire(nowMs: Long = SystemClock.elapsedRealtime()): Boolean`, `fun setLength(value: Float)` (beats or seconds by the current unit; re-arms if running), `fun setRepeats(n: Int)` (2..16; re-arms), `fun stop()`, `fun setRemember(on: Boolean)`, `fun onTrackChanged()`.
  - Tempo: `track.bpm > 0` → that; else the `SongFeatures` tempo if present; else null (seconds unit).
  - `fire` start = the recorded press position if ≤ 8 000 ms old and the same track, else the current audible position. Returns false and does nothing when `!engine.canLoop()` or paused.
  - `setRemember(true)` stores `RememberedLoop(trackId, startSongMs, lengthMs resolved, repeats)`; at the cap sets `message = "This song already has 64 loops"`.

- [x] **Step 1: Failing tests:** `fireUsesPressPosition`; `fireAfterEightSecondsUsesCurrentPosition`; `trackChangeDropsPendingPress`; `loopUnavailableWhenCasting`, `loopUnavailableWhenPaused`, `loopUnavailableMidTransition` (fake engine); `beatsWhenTempoKnownSecondsOtherwise`; `lastUsedRememberedPerUnit`; `setRepeatsRearms`; `rememberWritesResolvedMs`; `rememberOffDeletes`; `rememberedLoopsScheduledWithAutoApplyOff`; integration `holdThenLoopTriggersEngineFromTouchDown` (real engine as in `EngineEqTest`); perf `fireToEngineTriggerUnder30ms` (median of 20 `fire()` calls to the engine's `triggerLoop` entry ≤ 30 ms).
- [x] **Step 2: Run** `--tests '*LoopControllerTest' --tests '*LoopShortcutIntegrationTest'` and the perf test with `-PtestStage=perf` — expect failure.
- [x] **Step 3: Implement.**
- [x] **Step 4: Run** — PASS.

### Task 6: Extract shared effect controls

**Files:**
- Create: `app/src/main/java/io/github/roggzuay/ondalune/ui/screens/sound/EffectControls.kt`
- Modify: `ui/screens/sound/EffectsPanel.kt` (cards call the extracted composables; no visible change)
- Test: existing `EffectsPanelTest.kt` stays green unchanged; new `app/src/test/java/io/github/roggzuay/ondalune/EffectControlsTest.kt`.

**Interfaces:**
- Produces: `@Composable fun FilterControls(sound: RecipeSound, onChange: ((RecipeSound) -> RecipeSound) -> Unit)`, `EchoControls(sound: RecipeSound, tempoBpm: Float?, onChange: …)`, `LofiControls(sound, onChange)`, `PunchControls(sound, onChange)` — exactly the bodies now inside each `EffectCard`, with the same test tags (`effect_filter_cutoff`, `effect_echo_mix`, …). Filter keeps its mode choice (Low-pass / High-pass), since cutoff means nothing without it.

- [x] **Step 1: Failing test** `EffectControlsTest.echoControlsAloneChangeMix` (Robolectric compose: render `EchoControls` alone, set `effect_echo_mix` progress → the transform passed to `onChange` updates `echo.mix`).
- [x] **Step 2: Run** — compile failure.
- [x] **Step 3: Move the code; no behaviour change.**
- [x] **Step 4: Run** `--tests '*EffectControlsTest' --tests '*EffectsPanelTest' --tests '*EffectsLabHostTest'` — PASS.

### Task 7: Shortcut ring, menus, gesture

**Files:**
- Create: `app/src/main/java/io/github/roggzuay/ondalune/ui/screens/sound/PlayerShortcuts.kt` (`ShortcutRing`, `ShortcutMenu`, five icons as `ImageVector`s built in code — the queue Repeat icon is not reused for Loop)
- Modify: `ui/components/ExpressiveComponents.kt` (`ExpressiveTransportGroup`: optional `onPlayPress: (() -> Unit)?`, `onPlayLongPress: (() -> Unit)?`; null keeps today's behaviour — the mini player passes null); `ui/screens/NowPlayingOverlay.kt` (state `shortcutsOpen`, `openShortcut: SoundShortcut?`; ring just above the transport; menu in the cover slot like `lyricsSlot`; closes on Done, Back, lyrics, track change, collapse); `ui/screens/MainShellScreen.kt` (wire: `liveSound`, `LoopController.ui`, `resetShortcut`, `resetAllSound`, open Sonic Lab).
- Test: `app/src/test/java/io/github/roggzuay/ondalune/PlayerShortcutsTest.kt` (Robolectric compose); `app/src/androidTest/java/io/github/roggzuay/ondalune/PlayerShortcutsE2ETest.kt`.

**Interfaces:**
- Consumes: Tasks 4–6.
- `@Composable fun ShortcutRing(visible: Boolean, sound: RecipeSound, loop: LoopUi, onChoose: (SoundShortcut) -> Unit, onAllSounds: () -> Unit, onResetAll: () -> Unit, onDismiss: () -> Unit)` — tags `shortcut_ring`, `shortcut_punch|lofi|echo|filter|loop`, `shortcut_all_sounds`, `shortcut_reset_all`; each shortcut's `stateDescription` is "On"/"Off"; Loop disabled when `!loop.available`.
- `@Composable fun ShortcutMenu(shortcut: SoundShortcut, sound: RecipeSound, tempoBpm: Float?, loop: LoopUi, onChange: ((RecipeSound) -> RecipeSound) -> Unit, onLoopLength: (Float) -> Unit, onLoopRepeats: (Int) -> Unit, onLoopRemember: (Boolean) -> Unit, onDone: () -> Unit)` — tag `shortcut_menu_<name>`, Done `shortcut_done`, Remember switch `loop_remember`.
- Choose rules: highlighted effect → `resetShortcut`, ring closes; off effect → `withShortcutDefault`, then its menu opens; Loop → running ? `stop()` : `fire()` then the Loop menu opens.
- Touch-down on play calls `LoopController.press()`.
- Motion: ring buttons spring in (`spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow)`) with a 30 ms stagger; menu fades/scales in over the blurred background; `HapticFeedbackType.LongPress` on open.
- "All sounds" opens the existing Sonic Lab overlay (same as the top-bar icon).

- [x] **Step 1: Failing tests:** Robolectric `highlightedShortcutResetsInsteadOfOpening`, `offShortcutOpensMenuWithDefault`, `loopDisabledWhenUnavailable`, `doneClosesMenu`. E2E: `holdOpensRingAndEchoMenuPersists` (hold play → `shortcut_echo` → set `effect_echo_mix` → Done → echo present in the `dsp_recipe` pref, Echo "On"); `chooseHighlightedEchoResets`; `resetAllFlattens` (`eq_bands` all 0.0, `eq_bass` 0, `eq_treble` 0, effects null); `loopRunsFromShortcut` (local test track; engine `loopState` non-null); `tapStillTogglesOnce`. Restore prefs/server in `finally` as `EqualizerE2ETest` does.
- [x] **Step 2: Run** the Robolectric tests — fail; the E2E class on the emulator — fail.
- [x] **Step 3: Implement.**
- [x] **Step 4: Run** `--tests '*PlayerShortcutsTest'` and `connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.roggzuay.ondalune.PlayerShortcutsE2ETest` — PASS.

### Task 8: Release 2.3.0 and full verification

**Files:** `app/build.gradle.kts` (versionCode 470000, versionName 2.3.0), `CHANGELOG.md` (2.3.0: hold play/pause for Punch, Lo-fi, Echo, Filter and Loop; Reset all; remembered loops), `fastlane/metadata/android/en-US/changelogs/470000.txt` (≤ 500 chars), `docs/superpowers/specs/2026-12-07-remix-presets-design.md` (one-line pointer at §3 to the new spec).

- [x] **Step 1:** Bump and write the notes.
- [x] **Step 2:** CI order, both variants: unit → integration → full `connectedDebugAndroidTest` → perf → `lint assembleDebug`. All PASS; show tails.
- [x] **Step 3:** `assemblePreview`; copy to the repo root as `ondalune-2.3.0-preview-shortcuts.apk` (never committed).

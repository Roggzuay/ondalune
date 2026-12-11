# Player shortcuts and Loop — design

Date: 2026-12-10. Status: draft for approval.
Supersedes: Part 4 ("Live marks", §3 Mark button) of
`docs/superpowers/specs/2026-12-07-remix-presets-design.md`. The engine parts of §3 (ring buffer,
no-lag loop, audible clock) stay; the Mark button, its modes, the Ask sheet, stutter, sweep and
echo throw are dropped from this round.

## Why

The user tested the 2.2.6 effects (EQ, Echo, Filter, Lo-fi, Punch, …) and likes how they sound,
but reaching them is hard: every effect sits in the Sonic Lab sheet behind the top-bar sound icon,
and resetting means hunting through eight cards, each with its own Reset. The user wants the
favourite effects one gesture away from the player, a one-tap way back to normal, and the loop
("a certain part repeated multiple times") that the plan promised but never shipped.

## Goals

1. Holding the full player's play/pause button opens a **shortcut ring** of five buttons:
   **Punch, Lofi, Echo, Filter, Loop**, each with its own icon. It springs up with a bouncy, smooth
   animation.
2. Choosing a shortcut shows its **mini menu in the cover's place**, over the same blurred,
   still-animating background. A **Done** button closes it and the cover returns. Settings apply
   live while the menu is open.
3. A shortcut whose effect is on (or, for Loop, a loop is running) is **highlighted** in the ring.
   Choosing a highlighted shortcut **resets** that effect (Loop: stops the loop) instead of opening
   its menu.
4. Under the ring: **All sounds** (opens the Sonic Lab at its effects) and **Reset all**.
5. **Loop**: repeats a stretch of the current song, gapless, also on streams. It lives only for the
   current song, unless the user turns on **Remember** in the Loop menu, which saves it to that
   song's profile so it replays every time the song plays.

## Non-goals

- Stutter, sweep, echo throw, the Mark button and its modes, the "what did you mark?" sheet,
  nudging marks, a marks list, mark dots on the progress bar. (Old Task 4.3 scope.)
- Beat snapping and the "Analyse tempo" flow. Loop uses beats when the track has a tempo,
  seconds otherwise.
- Shortcuts on the mini player. Holding play/pause there keeps today's behaviour.
- Customising which effects appear in the ring.

## Anti-goals (failure even if it "works")

- A plain tap on play/pause ever fails to play/pause, or plays/pauses as a side effect of a hold.
- The loop starts noticeably later than the moment the user pressed.
- An audible gap, click or re-buffer at each loop repeat.
- A shortcut menu that hides the progress bar or the transport controls, or reflows them.
- Resetting one shortcut silently resets something else.

## Approaches considered

**Where the loop control lives** (user chose B):
- A. Its own button next to the progress bar: instant, but one more button on the player.
- **B. Fifth shortcut in the hold ring (chosen).** Tidy. Its drawback — the hold costs ~½ s, so the
  loop would start late — is removed by starting the loop at the **touch-down** moment (see Loop).
- C. Tap the artwork: no new button, but too easy to hit by accident.

**How the loop replays** (user chose A):
- **A. Engine ring buffer (chosen).** The engine keeps the last ~20 s of source audio and replays
  the looped stretch from it. Gapless, beat-tight, works on streams, can reach back to touch-down.
  This is old Tasks 4.1–4.2.
- B. Seek back on each pass: cheap, but a gap per repeat, re-buffering on streams, and it cannot
  reach back cleanly.

**Screen**: one sensible way. Lyrics already take the cover's place over the blurred picture
(`lyricsSlot` in `NowPlayingOverlay.kt`), so the mini menus use that same slot. Nothing below the
cover moves.

## Design

### Gesture and ring

- Full player only (`PlayerControls` in `ui/screens/NowPlayingOverlay.kt`). Tap = play/pause as
  today. Long press (system long-press timeout) opens the ring with a haptic tick; the hold never
  toggles playback.
- On touch-down the player records `pressAudibleMs = engine.audiblePositionMs()`. Loop uses it.
- The ring sits just above the transport row, over the cover area's lower edge; it springs in
  (scale + offset, a low-damping spring, staggered per button) and closes with a quick fade.
  Below the five buttons: **All sounds** and **Reset all** as two small text pills.
- Tapping outside the ring, Back, or choosing anything closes the ring.
- Icons: one distinct icon per shortcut (Punch, Lofi, Echo, Filter, Loop). The existing Repeat
  icon (queue repeat) must not be reused for Loop.

### Mini menus (cover slot)

Each menu reuses the controls from `ui/screens/sound/EffectsPanel.kt`, extracted so the lab card
and the mini menu share one composable per effect (one source of truth for ranges and labels):

| Shortcut | Controls |
|---|---|
| Punch | amount |
| Lofi | bit depth, rate reduction, mix |
| Echo | timing (beat divisions when tempo is known, else ms), feedback, mix |
| Filter | cutoff, resonance |
| Loop | length, repeats, Remember |

- Opening Punch/Lofi/Echo/Filter while that effect is off turns it on at its default values, so
  the user hears something immediately.
- Changes go through `SoundController.updateLiveSound` exactly as the lab does today (live,
  persisted, saved with profiles and backups).
- **Done** closes the menu; the cover fades back. Back does the same. Leaving the player, opening
  lyrics or changing track also closes it (keeping the settings).
- While a menu is open, the transport row and progress bar stay where they are and work.

### Highlight and reset

- "On" for an effect means its `RecipeSound` field is set and not at its neutral value, exactly
  the condition the lab card already uses for its Reset button. It reflects the live sound,
  whatever set it (the user, a profile or a preset). Resetting changes the live sound only,
  never a saved profile, the same as the lab's Reset today.
- Choosing a highlighted effect shortcut resets that one effect (same as its lab card's Reset).
- Choosing a highlighted Loop stops the running loop (audio continues from where the loop's
  current pass is, no jump). It does not delete a remembered loop; that is done in the Loop menu by
  turning Remember off.
- **Reset all** (user decision) switches off everything sound-shaping in the Sonic Lab:
  - EQ flattened: preset `FLAT_STUDIO`, all five bands 0 dB, Bass 0, Treble 0;
  - Crossfeed off, Vinyl off;
  - all eight effects off (Filter, Echo, Movement, 8D, Width, Warmth, Lo-fi, Punch);
  - a running loop stops (remembered loops are kept).
  It does **not** touch speed/pitch or reverb (each has its own reset), stream quality, or saved
  EQ curves.

### Loop

- Choosing Loop **fires immediately** with the last-used length and repeats, starting at
  `pressAudibleMs` (the touch-down of the hold that opened the ring). The Loop menu then opens.
- If more than 8 s have passed since touch-down, the loop starts at the current audible position
  instead (builder's call on the exact cut-off; must stay inside the ring buffer).
- Length: 1, 2, 4, 8 or 16 beats when the track has a tempo (`SubsonicTrack.bpm` > 0, then
  `SongFeatures`), else 0.5, 1, 2, 4 or 8 s. Default 4 beats / 2 s. Repeats: 1–16, default 4.
  Last-used values are remembered app-wide.
- Changing length or repeats while a loop runs re-arms it from the same start point.
- A loop ends after its repeats, on seek, skip, track change, transition start, or when stopped;
  a loop that would run past the song end is clamped.
- While paused, the Loop shortcut is dimmed and does nothing.
- **Repeats** means total plays of the stretch, the first included: ×4 plays it four times. The
  menu offers 2–16 (the format's 1 is never written by this UI).
- Loops run in song time (source frames, before speed). A speed or pitch change does not touch a
  running loop's start or length. *(My call: the ring buffer is pre-speed source PCM.)*
- Last-used length is remembered twice, app-wide: one value in beats and one in seconds; the menu
  uses whichever unit the current track has.
- During a crossfade/transition the Loop shortcut is dimmed, like when paused.
- **Remember** (off by default) saves the running loop for this song, kept **apart from sound
  profiles**. *(My call. Writing it into a track profile would make that profile apply its own
  sound and hide an album profile; a loop must never change the user's sound.)*
  - Storage: a small Room table of remembered loops keyed by track id
    (`trackId, atMs, lengthMs, repeats`), one DB version bump with a migration test. Length is
    stored resolved in ms, so replay never depends on tempo being available.
  - Every play of that track schedules its remembered loops, whatever the profile `autoApply`
    setting is.
  - Turning Remember off deletes that loop. At most 64 per track (recipe format limit).
  - Saving a track profile or exporting a preset for that track includes its remembered loops as
    `Moment.Loop` entries; importing/applying a preset with loops does not write to this table
    (preset moments follow old Ruling 10).
  - Included in backups.

### Engine (old Tasks 4.1–4.2, trimmed)

- `SourceRingBuffer`: pre-DSP source PCM, ~20 s at the current rate, stamped with song frames.
- `MomentPlayer`: `schedule(moments, bpm)`, `trigger(loop, fromSongMs)`, `stop()`, `cancel()`,
  `process(...)` in the PCM write loop before `processRealtimeStereoChunk`, so effects still apply
  to the looped audio. Loop only: no stutter, no change layer, no `replaceQueuedAudio`.
- The first pass is the audio already queued from the start point; later passes come from the ring
  buffer. No flush, no seek.

## Constraints

- Kotlin/Compose, existing engine (`OndaluneAudioEngine`, `EffectChain`), existing recipe format
  (`Moment.Loop` already in `SoundRecipe.kt`); no new dependencies.
- AGENTS.md test layers: unit, integration, E2E, perf, in the existing CI stages, both variants
  (`-Pondalune.selfUpdate=false`).
- Perf budget (from the recipe spec): Loop choice to engine trigger ≤ 30 ms; loop repeat seam
  sample-exact (no gap).
- Uncommitted 2.2.4–2.2.6 work is in the tree; this ships on top of it as 2.3.0
  (versionCode 470000), replacing old Part 4.

## Tests the builder must include

- Unit: ring buffer (read back, eviction, wrap, clear); loop exact frame count, beats→ms, seek /
  skip / transition cancel, end clamp, stop mid-pass continues without a jump; "on" detection and
  per-shortcut reset; Remember adds/removes exactly one row and never creates or changes a sound
  profile; remembered loops schedule on replay with `autoApply` off; ×N plays exactly N passes;
  DB migration test for the new table; backup round trip keeps remembered loops.
- Integration: hold → Loop fires from `pressAudibleMs` through controller → engine.
- E2E (device): hold play → Echo → change mix → Done → setting persisted and Echo highlighted;
  hold → Echo again → reset; hold → Loop → loop running; Reset all; a plain tap still toggles.
- Perf: Loop choice to trigger ≤ 30 ms.

## Left to the builder

Exact icons and spring values, ring geometry on tablets, the 8 s cut-off, test tags, how the
extracted effect controls are named.


# Navigation placement implementation plan

> Replaced on 2026-12-16 by `docs/superpowers/plans/2026-12-16-make-it-yours-depth.md`: the request was to re-order icons, not to place them freely.

> Execute inline using superpowers:executing-plans; no subagents or commits.

**Goal:** Let people freely place navigation buttons and retain intentional gaps.
**Architecture:** A validated model stores order and free-space fractions. A shared geometry
function lays out touch targets on any width. Appearance edits a draft; the shell consumes saved
positions. Both tap targets and the existing sliding lens use the same resolved bounds.
**Tech stack:** Kotlin, Compose, SharedPreferences, Robolectric, device Compose tests.
**Spec:** `docs/superpowers/specs/2026-12-15-navigation-placement.md`.

Constraints: preserve existing dirty theme work, current appearance and five destinations.
Open edited code in VS Code. JDK21; no configuration cache. No commit/push/branch switch.
Existing CI is GitHub Actions with unit → integration → E2E → perf → ship; retain it.
No new latency threshold without the user's answer; run existing performance gates.

- [x] Add failing model tests: arbitrary gaps/order, resize/narrow widths, collision handling,
  invalid storage and hit testing. Implement NavigationLayout and SettingsStore persistence.
- [x] Add editor/dock integration tests: drag/cancel, precise slider, reset, both bar styles,
  large text/RTL, tap through a moved button, gaps and sliding selection. Implement the editor
  and use shared geometry in ExpressiveNavigationDock; wire Appearance and shell.
- [x] Add device test through actual Appearance → drag → persisted preference → recreate →
  moved navigation → reset. Run ordered stages for both distributions; keep all assertions.
- [x] Advance preview version from 480100, build/install signed optimized preview, inspect
  native UI, queue via existing Blip workflow and rewrite handoff/memory.

Reference map: nine supplied Symfonium screenshots cover theme/typography; navigation entries,
orientation and transparency; media-list metadata, overlays and gestures; Home section order,
visibility and per-section options; Library shortcuts/grid; Album header/title controls;
per-group restore defaults; import/save/catalog. Preserve Ondalune's current look. Exact scope
beyond navigation is pending the user's response, rather than inferred from every screenshot.

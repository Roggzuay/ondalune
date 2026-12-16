# Animation refinements

**Goal:** Finish the user's feedback on the 2.4.0 preview: calm Comic, joined glass,
more player scenes, and waves returning to the shrinking logo as Home arrives from the edges.

**Design:** Preserve the splash handover and opening rings. During the exit, the rings return
to their grooves while the logo shrinks and Home becomes visible. Home's covers, heading and
controls arrive from different directions and settle with a small overshoot. Read the shared
reveal clock in graphics layers, keeping library composition out of the per-frame work.
Reduced motion and direct launches skip the entire reveal. Preserve total intro pacing below
the existing 2-second test limit. Keep the nine backdrop choices already partially implemented.

**Constraints:** Work on feat/themes; no commits, pushes or branch switches. No subagents.
No new dependencies. Never weaken tests. Preview version must advance from 480000/2.4.0.

- [x] Cover all backdrop names and persistence, fixed Comic positions, glass continuity,
  bounded scene geometry, and actual drawing in both current and fallback Android rendering.
- [x] Add failing tests for returning rings, continuous logo shrink, staggered arrivals,
  reduced-motion/direct-route reset, and rendered Home reveal; implement the transition.
- [x] Run unit → integration → device E2E → perf → lint/build for both distributions.
  Preserve existing performance thresholds; no new latency budget is assumed.
- [x] Advance preview version, build signed preview, check an upgrade and startup on ci36,
  send via the already authorized Blip workflow, and update changelog and handoff.

Release A Parts 1–3 are already implemented. Parts 4+ and publishing remain outside this pass.

Verified preview: `ondalune-2.4.1-preview-motion.apk` (480100), queued in Blip; phone receipt
is unconfirmed. Final results: `.handoff/verification-themes-takeover/checks.json`.

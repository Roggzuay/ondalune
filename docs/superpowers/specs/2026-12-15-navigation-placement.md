# Free navigation placement

> Replaced on 2026-12-16 by `docs/superpowers/plans/2026-12-16-make-it-yours-depth.md`: the request was to re-order icons, not to place them freely.

The user chose “Freely position buttons with gaps” and supplied nine Symfonium screenshots
as references for deeper customization, while explicitly liking the current preview's appearance.

Add an editor inside Appearance → Navigation bar. All five existing destinations remain
available. Drag a button horizontally to change its position and order. A selected-button
position slider provides a precise, accessible alternative. Reset restores the current order
and even spacing. Preserve Standard/Floating styling and label/icon treatment.

Store each destination's order and share of available horizontal space. Reserve a touch-width
for each button before allocating gaps; positions stay separate and inside the bar on resize.
Keep visual left-to-right placement consistent in RTL, with labels still using the locale.
Invalid, duplicate, unknown, nonfinite or incomplete stored layouts fall back to defaults.
Read the same geometry for rendering and the long-press sliding lens. Gaps do not activate
navigation on tap; a held slide uses the closest button. Persist only completed editor changes,
not every drag event; cancellation restores saved positions. Reset affects navigation only.

The user's selection authorizes free placement. Concrete implementation choices above follow
that choice; there is no new dependency, branch, commit, push or external publication.

Reference scope still awaiting clarification: exact feature parity versus customization-depth
inspiration. Independently complete navigation placement while mapping the broader controls.

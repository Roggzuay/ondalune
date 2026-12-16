# Customization references — Symfonium screenshots

The user likes the current Ondalune preview and wants greater control on top of that appearance.
Nine supplied screenshots are the reference for customization depth. Named copies are kept
locally in `.handoff/verification-navigation/references/` (47751.jpg through47767.jpg). Do not replace Ondalune's
visual identity with Symfonium's colours, cards, typography or layout.

| Reference | Controls shown | Ondalune direction / current evidence |
| --- | --- | --- |
| 47751 — Interface settings | Grouped settings, change/import/save/catalog, page-specific options | Themes Release A exists; sharing/import/catalog are later theme-plan parts. Keep groups discoverable. |
| 47753 — Theme/font/colours | Theme mode, colour source/palette, player source, surface-colour exclusions, instant updates, typography, reset | Existing theme mode, source, palette, contrast, heading/body fonts and calm motion; surface exclusions and instant colour updates need explicit new design. |
| 47755 — Navigation/media start | Choose entries, portrait/landscape style, labels, transparency, rail side, search button, skip detail pages | Current bar has Standard/Floating and fixed five entries. Active work adds free horizontal positions with gaps and reset. Optional entries, labels, rail placement and navigation behavior are separate controls. |
| 47757 — Navigation/media actions | Play-next/add-to-playlist drop targets, playback messages, default tap actions, shuffle weighting, auto-expand | Capture as behavior customization; do not change playback defaults when adding appearance controls. |
| 47759 — Media lists | Counts, filter chips, action-row style/hidden buttons, sort arrows, back/filter bar, two metadata fields | Existing row/tile cards and codec badges. Metadata selection and action visibility need per-list presentation settings. |
| 47761 — Media lists continued | Centre grid text, one-line text rows, favourite/offline badges, left/right swipe actions, long-press multi-select, reset | These are independent appearance and gesture options; safe defaults must retain current interactions. |
| 47763 — Home | Reorder/hide sections, configure each section, custom shortcuts | Existing Home order/visibility and hero layouts/shapes. Extend individual section options without discarding current hero. |
| 47765 — Library | Shortcut selection, grid/list style, portrait/landscape columns, spacing, reset | Existing category view/sort/columns in TabDisplayPreference. Add explicit shortcut/spacing and orientation overrides as needed. |
| 47767 — Album | Header height/background/animation/overlay/opacity, image visibility, title placement/bold/scale, favourite button | New page-specific presentation settings, preserving today's page as default. Artist settings page is listed in overview but no detailed Artist screenshot was supplied. |

Product rules: keep today's defaults; show useful previews for placement/header changes;
reset each group independently; persist edits; make drag controls accessible without dragging;
keep navigation available on narrow screens, large text and rotation; avoid silent gesture changes.

Confirmed scope (2026-12-16): use these as inspiration for Ondalune, choosing portable
presentation controls that can be shared as JSON. Reuse the existing themes schema and
import/export plan, including navigation order. Changed later on 2026-12-16: the user wants Symfonium's depth of
control copied, though not every option, plus features unique to Ondalune. The plan is
`../plans/2026-12-16-make-it-yours-depth.md`. The user confirmed the proposed16ms local theme
parsing/application budget. This map is not a claim that every listed capability is implemented.

Suggested sequence after the navigation preview: expose Library shortcut/layout overrides,
then per-Home-section controls, list metadata/overlays and gesture choices, and Album/Artist
presentation. Keep these as separate groups with independent resets and current defaults.
Theme import/save/catalog should reuse the existing themes plan rather than a second format.
Specific per-section options and Artist details are not visible in the supplied screenshots;
choose them with the user when those groups are designed.

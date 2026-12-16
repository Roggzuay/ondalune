# Tablets: arrange the desk

Asked for on 2026-12-16: "consider an upgraded more detailed customization for the tablets, make a plan for that then
execute it". Released as 2.5.1.

## Today

From 840 dp: a labelled sidebar (232 dp, or 88 folded; the fold is forgotten at every start), lyrics beside the cover in the
player, a wide artist page. From 640 to 840 dp: an icon rail. No option is for tablets only, the dock styles (Ball included)
never show on one, the queue is always a sheet, and album pages are the phone's, stretched.

## What it gets

A **Tablet layout** group in Appearance, with a small live map of the screen. Tapping a part of the map opens its options.
Four ready-made desks set everything at once: **Classic** (as today), **Studio**, **Gallery**, **Listening**.

| Part | Options |
|---|---|
| Navigation | beside the page, or at the bottom with the bar style you picked (Ball too) |
| Sidebar | plain or floating glass; 200 to 320 dp; folded or open, remembered; under the pages: nothing, playlists or recent albums |
| Side panel | none, now playing, up next or lyrics, opposite the sidebar; 280 to 440 dp |
| Pages | Library tiles upright 0 to 10 and sideways 0 to 14; album cover and buttons stay beside the songs, at 30 to 50% |
| Player | beside the cover: lyrics when opened, or up next; cover on the left or right; small, normal, large |

## Rules

- Untouched, a tablet looks exactly as in 2.5.0.
- Options belong to the device, so they are saved and backed up but are **not part of a theme**. 2.5.0 also refuses a theme
  file with a field it does not know, so adding them there would break sharing between versions.
- They act on devices at least 600 dp on their short side. A phone held sideways never follows them.
- From 640 to 840 dp (a small tablet upright): navigation place and tiles apply. The sidebar options, the side panel and the
  album beside its songs need 840 dp, and the group says so when the screen is narrower.
- The panel only stands beside a page that keeps at least 480 dp; otherwise the mini player shows as usual.
- While the panel shows the playing song, the mini player makes room. Up next and lyrics keep it.
- Every part works with the sidebar on the right, right-to-left, large text and reduced motion.

## Left out

Two open pages side by side (library list and album): it changes how Back works everywhere. Worth its own version.

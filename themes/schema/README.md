# Ondalune theme format

`ondalune-theme.schema.json` describes the version 1 portable appearance format.
Files are UTF-8, at most 16 KiB including any leading BOM. A newer version requires an app update.
Omitted sections and fields preserve the recipient’s current choices.

`navigation.buttons` lists the bar's icons from left to right: three to six of `home`, `library`,
`favourites`, `playlists`, `artists`, `search` and `settings`, each once, always with `home` and
`library`. They share the bar evenly. Built-in themes leave it out, so picking one keeps your order.

Themes made by 2.4.0 to 2.4.2 hold five `{id, space}` objects instead. They still load: the order
is kept and the gaps are dropped. Their `space` must be between 0 and 1 and nondecreasing, which
JSON Schema can't express; the out-of-order fixture tests it.

Pages have sections of their own. Every field is optional, and one left out keeps the reader's choice:

| Section | What it holds |
| --- | --- |
| `navigation` | also `labels`, `transparency` (0 solid, 40 usual, 100 clear), the rail's side and the search button |
| `lists` | lines in a song row, its two details, cover size, heart, badges, counts |
| `home` | also items and size per row, and the Quick actions |
| `library` | tabs in order, tiles across (0 = automatic), spacing |
| `album` | header, cover size, title, backdrop, `dim` (0–100, 50 usual), favourite button, track numbers |
| `artist` | portrait height in percent, title, sections in order |

The schema lists each field with its choices and range. `LookFixturesTest` fails if it and the app's
tables (`PageOptionFields.kt`) differ. What taps and swipes do is never part of a theme: a file that
has `actions` is refused.

The application also enforces the byte limit and nesting limit before parsing. `LookFixturesTest`
checks every fixture against the app codec and keeps schema constants and enum names aligned.
Themes carry presentation choices only. Accounts, playback, downloads, widgets and device
preferences belong to backups, not shared themes.

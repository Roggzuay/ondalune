<div align="center">

<img src="docs/icon.png" width="128" alt="Ondalune icon: the Lunar O, a white disc whose opening ends in a wave, on black with two faint record grooves" />

# Ondalune

**A music player for your own server, made to feel alive.**

[![Build](https://github.com/Roggzuay/ondalune/actions/workflows/build.yml/badge.svg)](https://github.com/Roggzuay/ondalune/actions/workflows/build.yml)
[![Latest release](https://img.shields.io/github/v/release/Roggzuay/ondalune)](https://github.com/Roggzuay/ondalune/releases/latest)
[![License: GPL-3.0](https://img.shields.io/github/license/Roggzuay/ondalune)](LICENSE)

Ondalune streams your library from Navidrome, Jellyfin or any Subsonic/OpenSubsonic server, and
the music stored on your phone, and plays it
through a hand-tuned audio engine: real-time speed and pitch control, a live studio reverb,
synced lyrics, and a player that takes its colours and motion from whatever is playing.

[Download the latest APK](https://github.com/Roggzuay/ondalune/releases/latest) ·
[Report a bug](https://github.com/Roggzuay/ondalune/issues/new/choose) ·
[Support on Ko-fi](https://ko-fi.com/roggzuay)

<a href="https://github.com/Roggzuay/ondalune/releases/download/v1.8.0/Ondalune-launch-film.mp4"><img src="docs/launch-film.jpg" width="640" alt="A still from the Ondalune launch film: the player taking its colours from the cover. Opens the one-minute film." /></a>

**[Watch the launch film](https://github.com/Roggzuay/ondalune/releases/download/v1.8.0/Ondalune-launch-film.mp4)** (1 min) ·
[vertical cut](https://github.com/Roggzuay/ondalune/releases/download/v1.8.0/Ondalune-launch-film-vertical.mp4)

<img src="docs/demo/player.gif" width="260" alt="Tapping Your Mix opens the player; swiping the cover skips songs and the colours follow each new cover" />

<img src="docs/screenshots/home.jpg" width="200" alt="Home with the Your Mix hero and its artwork collage" />
<img src="docs/screenshots/player.jpg" width="200" alt="Now playing: the cover fills the screen and the controls take its colours" />
<img src="docs/screenshots/artist.jpg" width="200" alt="An artist page, the artwork running to the top of the screen" />
<img src="docs/screenshots/library.jpg" width="200" alt="Library in tiles layout" />

**Light mode, search and settings:** a proper light mode that takes its colour from the song, search with the best match on top, and settings in plain words. [Watch the video](docs/demo/new-look.mp4)

<img src="docs/screenshots/new-light-home.jpg" width="200" alt="Home in the new light mode" />
<img src="docs/screenshots/new-dark-home.jpg" width="200" alt="Home in dark mode, coloured from the playing cover" />
<img src="docs/screenshots/new-light-search.jpg" width="200" alt="Search with the best match at the top and filter chips" />
<img src="docs/screenshots/new-light-settings.jpg" width="200" alt="Settings sections in plain words" />

<sub>The album art in these screenshots is public-domain painting, so the shots can be shared freely. Ondalune ships no artwork: it shows what your own library holds.</sub>

</div>

---

## Why Ondalune

Your music already lives on your server. Ondalune is about how it feels when it plays: a home
screen that hands you something to listen to, sound you can bend and shape, and an interface you
can make your own, down to the font on the headings.

## Highlights

### 🎚️ Speed & pitch engine
Change playback speed from **0.80× to 2.00×** and choose how pitch behaves:

- **Preserve key**: time-stretches the audio so vocals and instruments stay in their original key, at any speed.
- **Analog varispeed**: pitch rises and falls with speed, like a tape deck or a turntable.
- **Independent tuning**: set speed and pitch separately, with pitch shifting of up to **±12 semitones**.

There's a live BPM and semitone readout, quick speed chips, and a one-tap **432 Hz** tuning shortcut.

<p align="center">
<img src="docs/demo/speed-pitch.gif" width="240" alt="Slowing a song to 0.80× and switching to analog varispeed" />
</p>

### 🌊 Live studio reverb
A real-time stereo reverb runs on the audio stream itself, not as a filter on top of it. Pick a
room, from a tight **Small Booth** through **Mastering Studio**, **Symphony Hall** and
**Cathedral Arena** to **Dreamscape Wash**, the long shimmering tail made for slowed + reverb
listening. Then shape it yourself with wet/dry mix, room size, decay time and high-frequency
damping. Five-band EQ presets sit alongside it.

<p align="center">
<img src="docs/demo/reverb.gif" width="240" alt="Turning on the live reverb and picking the Mastering Studio room" />
</p>

### 🔁 Seamless transitions
- **Gapless playback**: the next song is decoded ahead of time and starts on the very next sample, so live albums and DJ mixes flow without a click or a pause.
- **Crossfade** (up to 12 s): songs blend with an equal-power fade. Tracks that follow each other on the same album stay gapless instead.
- **ReplayGain**: track or album levelling from your files' ReplayGain tags. It never boosts a song into clipping, and it applies before the crossfade, so fades stay even.

### 🌙 Your Mix
Home opens on **Your Mix**: a big, playful hero where covers from your own library float in
morphing shapes. Tap play and the shapes shatter, the button swells to fill the screen, and you
land in the player with a fresh mix built from your favourites, your most-played tracks and the
music that sounds like them.

<p align="center">
<img src="docs/demo/your-mix.gif" width="240" alt="Ondalune opening on Your Mix, then the play button filling the screen into the player" />
</p>

### 🎨 A player that follows the artwork
Colours are read from the actual cover, region by region, so the player, the background, the
lock screen and the notification all match what's playing. Black-and-white covers get a
black-and-white theme instead of a guessed colour. Choose from five animated backgrounds:
Living Artwork, Velvet Mesh, Aurora, Halo and Still. They move with the music and rest when you
pause.

<p align="center">
<img src="docs/screenshots/player-2.jpg" width="220" alt="Now playing in deep blue, taken from the cover" />
<img src="docs/screenshots/artist-2.jpg" width="220" alt="An artist page in green, taken from the artwork" />
<img src="docs/screenshots/artist-3.jpg" width="220" alt="An artist page in blue and amber, taken from the artwork" />
</p>

### 🎞️ Moving artwork
When an album's cover moves, the player plays it. Ondalune never downloads artwork from a third
party: it reads an animated `cover.webp`, `cover.gif`, `cover.mp4` or `cover.webm` sitting next to
the songs in a music folder on this phone, or the album cover on your Subsonic server when that
cover is animated. It asks the server for the cover at its original size and reads the first 4 KB
to tell — a still cover costs four kilobytes and is dropped.

Because it is your server handing the file over, **it depends on your server**: one that resizes
or re-encodes covers flattens an animated one into a still frame before Ondalune sees it.
Navidrome serves the original and is what this was built against.

Covers load the first time you play an album unless you turn on **Settings → Motion artwork →
Whole library, in the background**, which walks the library once a day (never on low battery) so a
cover is ready before you press play. Still covers are already kept on the phone after every sync.

**[How moving artwork works, and how to make it →](docs/motion-artwork.md)** — file names and
formats, which servers work, pre-loading and storage, the tools for making your own, and whose
responsibility the artwork is.

### 🎤 Synced lyrics
Time-synced lyrics from your server scroll with the song, and you can tap any line to jump to it.
Plain lyrics work too. Big home-screen widgets can show the current line.

<p align="center">
<img src="docs/demo/lyrics.gif" width="240" alt="Switching from the cover to synced lyrics" />
</p>

### ✨ Make it yours
- **Two interface styles**: Signature and Bloom. Each changes the type, shapes and buttons, not just the colours.
- **Separate fonts** for headings and for song text, from nine typefaces.
- **App colours from the cover**: every page can follow the playing song, or keep one steady palette.
- **Home layout editor**: drag sections into the order you like and hide the ones you don't use.
- **Four layouts** for every collection: Compact, Rows, Tiles and Cards.
- **Material You**, light, dark and pure-black AMOLED themes.
- **Four launcher icons** (Moonlight, Paper, Slate and Graphite), including themed icons on Android 13 and newer.

<p align="center">
<img src="docs/demo/themes.gif" width="220" alt="Switching between interface styles in Appearance" />
<img src="docs/screenshots/appearance.jpg" width="220" alt="Appearance settings: the theme tiles and the choice of where the app's colours come from" />
</p>

### 👆 Built for your thumbs
- Swipe the cover to skip, or swipe the mini player.
- Drag the mini player up to open the player, and pull the player down to close it: the cover travels with your finger.
- Swipe a song to favourite it or to play it next.
- Long-press to select songs, then **Select all** to queue, favourite or download a whole list at once.

### 📥 Offline and everywhere else
- **Offline downloads** are stored privately inside the app, with live progress.
- **Smart shuffle** weighs your ratings, favourites and play counts.
- **When the queue runs out**, Ondalune keeps the music going with similar tracks.
- **Sleep timer**, and **scrobbling** back to your server.
- **Background playback** keeps going on the lock screen and through screen-off.
- **Media notification and resizable widgets** with a blurred-artwork background.

<p align="center">
<img src="docs/screenshots/downloads.jpg" width="220" alt="The library filtered to the music saved on this phone" />
<img src="docs/screenshots/library-filter.jpg" width="220" alt="Library filter: downloaded only, hide short tracks, lossless only" />
<img src="docs/screenshots/settings.jpg" width="220" alt="Settings sections" />
</p>

## Music sources

Ondalune works with servers that speak the Subsonic API, including **Navidrome**, **Gonic** and
**Airsonic-Advanced**, and it uses OpenSubsonic extensions such as structured lyrics when the
server offers them. It also works with **Jellyfin**. You can add more than one server and switch
between them. Your server's playlists show up in Ondalune, marked as the server's, next to the
ones you make in the app.

Add **music folders on this phone** (Settings → Music sources) and the songs in those folders,
and only those, join your server's library: same Home, mixes, search and queue, playable without
a connection, with lyrics from `.lrc` files beside them. You pick each folder in Android's own
folder picker, so Ondalune needs no storage permission and never reads anything else. It reads
FLAC, MP3, AAC and ALAC (`.m4a`), Ogg Vorbis, Opus and WAV. Song details you correct in the app (title, artist, genre, year) stay corrected
after every sync, and are never written to the server or your files.

- **Security:** passwords are encrypted on your phone with a key from Android's hardware-backed
  Keystore, and token authentication is used where the server supports it. For Jellyfin the
  password is used once to sign in and isn't kept; only the sign-in token is stored, encrypted.
- **Home networks:** plain `http://` addresses work (the app tells you they aren't encrypted).
  Servers with a self-signed or private certificate work once you install that certificate on
  your phone.

## Privacy

No ads, no analytics, no trackers, no account. Ondalune connects only to the servers you add
(and image links they hand out), to Wikipedia for missing artist bios, to LRCLIB for missing
lyrics (you can turn this off), to GitHub once a day to check for updates (GitHub release only,
you can turn this off), and to Ko-fi if you tap the support button. See [PRIVACY.md](PRIVACY.md)
or Settings → Privacy in the app.

## Install

1. Download `Ondalune-<version>.apk` from [Releases](https://github.com/Roggzuay/ondalune/releases).
2. Open it on your phone and allow installs from your browser or file manager when Android asks.
3. Add your server, or tap **Start Listening** to try the built-in demo library first.

Requires Android 7.0 or newer. Releases are signed with this certificate (SHA-256):

```
2B:46:08:12:5F:82:67:85:2D:26:C8:0B:C6:56:90:A1:FE:42:55:DE:5B:EC:A9:F4:B7:AF:A5:F7:5E:35:74:30
```

Updates install over the previous version, so your settings and downloads stay put.

## Build from source

You need JDK 21 and the Android SDK with platform 37 (Android 17).

```sh
git clone https://github.com/Roggzuay/ondalune.git
cd ondalune
./gradlew assembleDebug          # app/build/outputs/apk/debug/
./gradlew testDebugUnitTest      # unit tests
```

`./gradlew assembleRelease` builds the optimized release APK. It's signed only if a
`keystore.properties` file exists in the project root (never commit it):

```properties
storeFile=/path/to/your-release.jks
storePassword=…
keyAlias=…
keyPassword=…
```

The launcher icons are generated by `tools/icongen.py` from one Lunar O path; run it to change colours or add a variant (`python3 tools/icongen.py app/src/main/res <preview_dir> app/src/main/java/io/github/roggzuay/ondalune/ui/components/LauncherIconGeometry.kt`).

Release APKs are built and signed locally from a clean checkout of the release tag. The version is
written in `app/build.gradle.kts` (`versionCode`, `versionName`) and bumped in each release commit,
so anyone, F-Droid included, can rebuild a tag and get the same APK:

```sh
./gradlew assembleRelease                              # the GitHub build, with the in-app updater
./gradlew assembleRelease -Pondalune.selfUpdate=false  # without it (F-Droid)
```

The version code for each release is the name of its file in `fastlane/metadata/android/en-US/changelogs/`.
To check commits for secrets before they leave your machine, run `git config core.hooksPath tools/git-hooks`
(needs [Gitleaks](https://github.com/gitleaks/gitleaks)).

## Contributing

Bug reports and ideas are very welcome. Please open an issue first for anything bigger than a
small fix, so we can agree on the approach. See [CONTRIBUTING.md](CONTRIBUTING.md).
For security problems, please follow [SECURITY.md](SECURITY.md) instead of opening a public issue.

## Support

Ondalune is free and stays free. If it has become part of your day,
[a coffee on Ko-fi](https://ko-fi.com/roggzuay) is a lovely way to say thanks and keeps the
updates coming.

## Licence

Ondalune is free software, released under the [GNU General Public License v3.0 or later](LICENSE).
Bundled fonts are under the SIL Open Font License 1.1, and the libraries it uses are under the
Apache 2.0 or MIT licences. Full notices are in [NOTICE.md](NOTICE.md) and inside the app under
**Settings → About & licences**.

The launch film uses "Mountains" by Aquatone, from [*Synthetic Clouds*](https://archive.org/details/aquatone-synthetic-clouds),
under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/), trimmed with fades. Album covers in the
film and screenshots come from Creative Commons netlabel releases (CC BY / CC0).

Subsonic, OpenSubsonic, Navidrome, Gonic and Airsonic are trademarks or names of their
respective owners. Ondalune is an independent project and isn't affiliated with or endorsed by
any of them.

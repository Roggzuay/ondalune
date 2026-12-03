# Privacy policy

_Last updated: 3 December 2026 (crash file and diagnostic reports)_

Ondalune is a music player for servers you run or have an account on. It is built so that your
listening stays between your phone and the servers and services you choose.

This policy covers every version: the GitHub release, F-Droid and Google Play. Where they differ,
it says so. The app shows the same policy in **Settings → Privacy**.

## What Ondalune does not do

- No Ondalune accounts, ads, analytics, automatic crash reporting or tracking SDKs.
- No data is sent to the developer. There is no Ondalune server.

## Network connections

Ondalune only connects to:

| Where | When | What is sent |
|---|---|---|
| The music servers you add | While you browse, play, download or sync | Your username and an authentication token or password, and standard Subsonic API requests (for example, which song to stream or scrobble) |
| Google, YouTube and their media and image hosts | Only in the GitHub build, and only after you sign in to YouTube Music: when you sign in, browse, search or play | Sign-in details go to Google's page; session cookies authenticate library, search and like requests. Playback and image requests identify the songs or images being fetched. No Ondalune authentication server is involved |
| `lrclib.net` | When a song has no lyrics from your server and **Settings → Lyrics → Find missing lyrics online** is on (the default), and when you search for lyrics yourself | The song's title, artist, album and length. Never the audio. Lyrics you pick are kept on your phone |
| `en.wikipedia.org` | When an artist page has no biography from your server (or, for music on your phone, no biography yet) | The artist's name |
| `api.github.com` | At most once a day in the background (only with a network and enough battery), to check for a newer Ondalune, and when you tap **Check now**. Turn the daily check off in **Settings → Updates → Check automatically**. Builds from F-Droid and Google Play never make this check | A standard request for the latest release. Like any website, GitHub sees your IP address |
| `github.com` (release downloads) | Only when you tap **Update** in the update notice | A standard download of the new version's APK. Not in F-Droid or Google Play builds |
| Cast devices on your own network | Only in the GitHub build, and only once **Settings → Music sources → Play on another device** is switched on. Off (the default) Ondalune never starts the Cast framework and nothing looks for a device | Google Play services looks around your network for Cast devices and, when you pick one, hands it the address your server streams the song from. The device fetches the song itself; Ondalune sends it no audio and no account details. Not in the F-Droid build, which has no Cast code at all |
| `api.listenbrainz.org` | Only when you have put a ListenBrainz token into **Settings → Music sources → ListenBrainz**. Nothing is sent before that, and the switch stops it without forgetting the token | The playing song's title, artist, album, length and track number, the time a play finished, and the name "Ondalune" as the player it came from. Nothing about you beyond the token that says which account it is. A play that could not be sent is kept on your phone and goes with the next one |
| `ko-fi.com` | Only if you tap **Buy me a coffee** | Nothing beyond opening the page in your browser |
| Image hosts your server links to | When showing artist photos or covers whose address your server returns (Navidrome, for example, may link artist photos on Last.fm or Wikimedia) | An ordinary image request |

## YouTube Music in the GitHub build (optional)

F-Droid and Google Play builds do not include this integration. In the GitHub build it is off until
you sign in to YouTube Music, and nothing is sent to Google or YouTube before that. Signing in
opens Google's page inside the app. Ondalune saves the session cookies encrypted locally, rather
than your Google password. These cookies grant account access, so sign in only if you trust the app.
Sign-in and YouTube Music requests go directly to Google and YouTube, without an Ondalune backend.

When sign-in closes, including cancellation, the app clears the embedded browser's cookies,
cache and site data. The browser uses its own storage while sign-in is open; if Android kills the
process before cleanup, browser state may remain until the next sign-in attempt. Browser state
and the database holding saved sessions are excluded from Android cloud backup and device transfer.
The settings backup file does not contain session cookies either.

This integration uses an unofficial YouTube API. Google can change or block it, and your account's
access to YouTube could be affected. Ondalune cannot guarantee account safety.

## The backup file

**Settings → Backup** writes one file, wherever you pick, holding your settings, your equalizer
curves, the sounds you have saved for songs and albums, and the song details you have corrected.
It is the only thing Ondalune writes outside its own private storage.

It does not contain your passwords, your usernames or your servers' addresses. Anything belonging
to a server travels under a one-way name worked out from that server's address and username, so
another phone with the same server matches it without the file ever naming where your music lives.

Being honest about the limit of that: because two phones have to reach the same name without
talking to each other, the name cannot be salted, and an address and username together are not
very hard to guess at. Someone who had your backup file and wanted to know whether your server is
at a particular address could test that guess. The name is deliberately slow to compute, so
testing millions of guesses costs real time, but it is a check they could make. What they cannot
do is read the address out of the file.

## Data stored on your phone

- **Your ListenBrainz token**, if you add one, is encrypted with the same Keystore key as your server passwords, and is never written into a backup file.
- **Server details.** Passwords are encrypted with a key held in Android's Keystore, which never
  leaves the device. For a Jellyfin server the password is only used to sign in and isn't stored;
  the sign-in token Jellyfin returns is kept instead, encrypted the same way.
- **Song details you edit** (title, artist, genre, year). They are kept in the app's own
  storage and never sent to your server or written to your files.
- **Your library cache, settings, queue, downloaded songs and the lyrics you choose.**
- **Music folders on this phone, only the ones you add** (Settings → Music sources). Each folder
  is picked in Android's folder picker, which lets Ondalune read that folder (and the folders in
  it) and nothing else; no storage permission is asked for. Ondalune reads the songs' tags,
  `.lrc` lyrics and cover pictures, and plays the songs from where they are. It doesn't copy,
  change or upload them; an embedded cover is saved once per album in its private storage.
  Removing a folder removes its songs from Ondalune's library and gives back the access; the files
  stay on your phone.
- **Song analysis, only if you turn it on** (Settings → Playback → Song analysis). Ondalune reads up
  to 45 seconds of songs stored on your phone (your downloads, and your own music when that is on) and keeps an estimate of their tempo, energy, brightness
  and beat strength in its private storage. The audio never leaves the phone, and turning the setting
  off deletes the results.

- **The last crash**, if Ondalune crashes: the error and where in the code it happened, written to a
  file so the next launch can offer to report it. Nothing is sent. Choosing "Not now" stops the
  question; the file is kept until a newer crash replaces it, so a later report can still include it.
- **Diagnostic reports, only when you make one** (Settings → Report a problem). The report is a
  text file you share yourself, with whichever app you pick. It holds the app version, the build
  (GitHub, F-Droid or Google Play), the Android version, the phone model, the kinds of music source
  in use, the last crash and the app's recent log. Android only lets an app read its own log, so
  nothing from other apps is in it. Before you see it, the phone removes server addresses, user
  names, passwords, tokens, IP and email addresses and Google sign-in cookies. Read it before you
  share it. "Open bug form on GitHub" opens GitHub's own form in your browser with the version,
  phone and source kinds filled in; GitHub handles what you post there under its own policy.

All of this is stored in the app's private storage, which other apps can't read. Uninstalling
Ondalune deletes it.

Android's cloud backup may include your settings. It never includes the server database or your
downloads.

## Servers without HTTPS

Plain `http://` addresses are allowed, because many home servers have no certificate. Anything
sent to such a server, including your password, can be read by others on the same network; the
app says so when you enter one. Use `https://` for servers reached over the internet.

## Permissions

| Permission | Why |
|---|---|
| Internet, network state | To reach your music server |
| Notifications | Playback controls, download progress, and (if you leave it on) a quiet note when a new version is out |
| Foreground service (media playback), wake lock | To keep music playing with the screen off |
| Ignore battery optimisations | Only requested if you agree, so phone battery savers don't stop playback on the lock screen. |
| Vibrate | Haptic feedback on gestures |
| Install apps | Only after you tap **Update**: hands the downloaded update to Android's installer. Android asks you to allow this once and to confirm every update, and only accepts an update signed with the same key as your installed Ondalune. Not in builds from F-Droid or Google Play, which the store updates |
| Delete apps | Only when you choose to go back to an earlier version: Android asks you to confirm removing the current one first. Not in F-Droid or Google Play builds |

## Google Play

If you installed Ondalune from Google Play, Google handles the install and updates under
[Google's privacy policy](https://policies.google.com/privacy). Ondalune itself adds nothing for
Google: no Play services, Firebase or Google analytics are in the app.

## Children

Ondalune is not directed at children and collects no personal data from anyone.

## Changes

Changes are published in this file with the date at the top; the full history is in the
repository's commit log.

## Contact

Questions about privacy: open an issue at <https://github.com/Roggzuay/ondalune/issues>.

# YouTube Music source — design

Status: approved approach, step 0 (spike) in progress. Branch `feat/ytm-source`.

## Goal

A signed-in YouTube Music library plays through Ondalune's own player, so every
Ondalune feature (EQ, reverb, sound profiles, lyrics, artwork colour, mixes) works on it.

## Decisions (2026-11-30)

| Question | Answer |
|---|---|
| Distribution | Separate build ("Ondalune+"), GitHub Releases only. The F-Droid and regular builds never contain YouTube code. |
| Test account | None spare. The owner tests on device with his own account; agents never sign in. |
| Time-to-first-audio budget | < 2.5 s on Wi-Fi, from tap to first audio frame. |
| Offline downloads | Out of scope for v1. `downloadUrl` returns null. |

## Risks

- Unofficial API, against YouTube ToS. YouTube can break it at any time.
- PO tokens and SABR streaming (2025–26) are the main blockers for third-party clients.
- Small risk to the signed-in Google account.

## Architecture

```
:app                      MusicSource interface, SourceType, UI (unchanged contract)
:source-youtube           YouTubeMusicSource : MusicSource
   ├─ auth/               WebView sign-in on music.youtube.com, cookie store (encrypted),
   │                      SAPISIDHASH header
   ├─ innertube/          WEB_REMIX client: browse (library, playlists, artists), like
   └─ stream/             NewPipe Extractor (JitPack, GPL-3.0) for stream URLs + PO token
                          provider (WebView BotGuard, ported from NewPipe)
```

- Only the `plus` build variant depends on `:source-youtube`. The other variants
  see `SourceType.YOUTUBE_MUSIC` hidden and `MusicSources.forServer` never reaches it.
- JitPack is added as a repository with a content filter that only allows
  `com.github.TeamNewPipe`, so other dependencies keep resolving from Google/Maven Central.

### MusicSource mapping

| Method | YouTube Music |
|---|---|
| `ping` | Account check (signed-in browse returns the account name) |
| `fetchLibrary` | Liked songs, saved albums, saved playlists, subscribed artists, paged |
| `playablePath` | Resolve a stream URL at play time. Never stored: URLs expire after hours |
| `lyrics` | Existing Ondalune lyric providers (YouTube lyrics are not synced) |
| `setFavourite` | Like / remove like |
| `playlists`, `playlistSongs`, `addToPlaylist`, `deletePlaylist` | YouTube playlists |
| `reportPlayed` | No-op in v1 |
| `downloadUrl` | null (v1) |

New optional methods for later steps, defaulting to null for existing sources:
`search`, `homeFeed`, `radio(trackId)`.

### Failure handling

A typed `SourceBroken` error ("YouTube changed something — update Ondalune+") instead of
silent skips. Sign-out clears cookies and the PO token cache.

## Findings so far (2026-11-30)

- **Streams resolve without an account.** Headless JVM probe: NewPipe Extractor v0.27.1
  resolved 5/5 public tracks through the VISIONOS client. No PO token, no SABR. Formats are
  progressive HTTP: opus 251 (160k) and m4a 140 (128k). Range requests deep into the file
  return 206.
- **Resolving takes 1.8–3.7 s per track**, too slow for the 2.5 s budget. To fix in step 1:
  prefetch the next queued tracks' URLs, and consider calling the InnerTube `player`
  endpoint directly with one client instead of the full `StreamInfo`.
- **The engine is not ExoPlayer.** It decodes with MediaExtractor/MediaCodec and runs its own
  DSP on the decoded audio, so EQ and reverb apply to opus and AAC as well.
- **`setDataSourceOf` sends no headers.** If googlevideo starts requiring the resolving
  client's User-Agent, use `MediaExtractor.setDataSource(url, headers)` and let
  `playablePath` carry headers.
- **CI uses `assembleDebug` / `assembleRelease`.** Adding a `plus` flavor renames them, so the
  workflows and the F-Droid recipe must change in the same commit.

## Steps

0. **Spike** (throwaway, this branch): sign in, list liked songs, play 10 of them through
   ExoPlayer with EQ and reverb. Exit: works on the owner's phone. If not, stop.
1. `:source-youtube` module + `plus` variant + `YouTubeMusicSource` for the mapping above.
2. Search, home feed, radio.
3. Breakage handling + nightly canary (separate workflow, does not block releases).
4. Later: offline downloads.

## Tests

- Unit: parsers against recorded InnerTube JSON (MockWebServer); SAPISIDHASH; cookie store.
- Integration: sign-in cookies → library fetch → stream resolve, against MockWebServer.
- E2E: sign in → browse → play, with a fake source on the emulator.
- Perf: time to first audio < 2.5 s (fake source in CI; real measurement on device).
- Canary (nightly, non-blocking): resolve and fetch one public track from real YouTube.

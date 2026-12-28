# Changelog

## 2.5.4 (2026-12-28)

### Fixed
- **Recently added shows new albums.** After your server has scanned in new music, newly added albums now show up on Home when you open the app, without repeated searches or refreshes.

## 2.5.3 (2026-12-21)

Patches and improvements.

### Fixed
- **Songs try again when the connection drops.** A song that stopped loading because the connection dropped stayed stuck until you skipped away and back. It now picks up again by itself, from where it stopped, once the connection is back.
- **Faster streams.** Songs from your server and from YouTube Music took longer to start than they should, and YouTube Music could stream slowly. Both start and play faster now.
- **Bass stays where you put it.** Scrolling the equalizer could nudge the Bass and Treble sliders, and a song's saved sound could stay on after the app restarted. Neither happens now.

## 2.5.2 (2026-12-18)

Patches and improvements.

### New
- **Pick the part to loop.** The Loop card has a bar for the whole song. Drag along it and the loop moves with your finger, and so does what you hear. If the loop is remembered, Ondalune remembers the new place.
- **See the song on the bar.** For songs on your phone (downloads, songs saved ahead, your own music), the bar shows where the song is loud and quiet, so you can find the drop or the chorus by eye. A song that only streams keeps the plain bar.
- **Arrows move by the beat.** A tap on an arrow moves the loop one beat of the song's tempo. Hold an arrow to move it a tenth of a second at a time. A song with no known tempo moves a tenth of a second per tap.
- **Loop from here.** Tap Play on and the song carries on past the loop. Tap Loop here the moment you hear the part start, and it loops from there. It counts from when your finger lands, a tenth of a second back for the time it takes to react.

### Fixed
- The Ball opens and closes more smoothly, above all the first time you tap it. Its glass is smooth again, with no grain, and catches the light along its top edge.
- After installing or updating, the app ran slower than it should until the phone had a night on the charger. An old setting had kept most of it from being prepared when it was installed.
- The chosen pitch mode was hard to read in strong colours, and so were a few icons like it.
- The Loop card said "1 beats".
- The sheet that customizes album, library and artist pages stopped taking taps once you pulled it up: Card, Poster, the sizes and the switches flashed but didn't change, and the sheet jumped between half and full height. It now stops just under the status bar and every tap counts.

## 2.5.1 (2026-12-17)

This one is for tablets. Nothing moves until you go to Settings → Appearance → Tablet layout and move it. Phones look the same as in 2.5.0.

### New on tablets
- **Four layouts to start from.** Classic is the one you know. Studio has your playlists on one side and the queue on the other. Gallery runs covers from edge to edge, with the bar at the bottom. Listening leaves the player open next to whatever you're browsing. There's a little drawing of the screen too: tap a part of it to change only that part.
- **A side panel** for the player, the queue or the lyrics. Switch between them with the icons at its top, and make it wider or narrower.
- **More in the sidebar.** It can list your playlists or newest albums, turn to glass, and change width. Fold it and it's still folded tomorrow.
- **The navigation bar can sit at the bottom**, in any of its three styles. Yes, the Ball too.
- **Albums can keep their cover in view** while the songs scroll past beside it.
- **Choose how many covers go in a row**, upright and sideways. Your phone keeps its own numbers.
- **In the full player**, the queue can sit beside the cover, and the cover can move to the right or change size.

### Fixed
- Ondalune called your tablet a phone all over Settings. It knows the difference now.
- The mini player was half hidden behind a tablet's taskbar or three-button navigation.
- On a tablet, artist photos stopped at a hard edge beside the sidebar.
- The playing song's artist and number were hard to read in a tablet's queue.

### Changed
- The "What's new in 2.5" tour has been rewritten, and on a tablet it starts with the new layouts.

## 2.5.0 (2026-12-16)

After the update, a short guide shows what is new and where to find it. It stays in Settings → What's new in 2.5. The app looks as you left it until you change something, apart from what is listed under Changed: artist pages, the tablet's navigation, and album pages if you use the Banner header.

### New
- **Themes.** Six built-in themes, your own saved looks, and one-tap switching with Undo. Share or export your look as a file, then preview, try or apply parts of it on another phone.
- **Remix.** Spin a whole new look like a fruit machine. Every spin comes from one of six moods, so the parts suit each other. Lock the reels you like, spin the rest, and undo it all with one tap.
- **Put the navigation bar's icons in any order.** Drag them in Appearance → Navigation bar: Home in the middle, Favourites on the left, whatever suits you. Show three to six of them, including Search and Settings; a page you leave out moves to the top of Library. You can also hide the labels, make the bar clearer or more solid, and put the tablet sidebar on the right.
- **Ball, a third navigation bar.** A small glass ball sits in the bottom right corner beside the mini player. Tap it and it rolls to the left, unrolling the bar behind it. Choosing a page, Back, or touching the page rolls it up again.
- **Every page can be customized from the page itself.** Look for the sliders button on album and artist pages, and for Customize in Library's view menu.
  - **Album pages:** three headers (Card, Poster, Banner), cover size, where the title sits, what's behind the page and how dim it is, a heart for the whole album, track numbers.
  - **Artist pages:** portrait height, where the name sits, and which sections show in which order.
  - **Library:** which tabs show and in what order, how many tiles across upright and sideways, and the space between them.
  - **Home:** how many items each row holds and how big they are, and which shortcuts Quick actions has.
- **Song rows show what you want to know:** pick two details out of length, plays, year, genre, BPM, key, track number and album, plus one to three lines, cover size, file type, heart and the on-this-phone mark.
- **Choose what a tap, a hold and each swipe do** on a song, whether playing opens the full player, and which page Ondalune opens on.
- **Four player backgrounds** in the cover's colours: Tide, Lava lamp, Orbits and Stardust. In Orbits the next song's cover is the ball in the middle and the two after it circle it like comets; when the song changes, each moves up a place.
- **More in Appearance:** a colour of your own for the whole app, palette style and contrast, 13 cover shapes with their own choice for lists, cover outlines, list and badge styles, and springy or calm motion.
- **Eight layouts and six shape sets for Your Mix on Home**, or a new style with each mix. Hold a cover or the play button to change it.

### Changed
- An artist's portrait, and an album's cover with the Banner header, start at the top edge of the screen with the header on them. The rest of the page is a blur of the same picture.
- On tablets the navigation rail and sidebar are clear, so they stand on the page's own background.
- The Orbits background, if you use it, is the new one above.
- Comic's dots stay in place and gently change their ink; Glass is one smooth sheet.
- The launch waves return to the shrinking logo while Home's covers and controls bounce into place, and Your Mix's covers pop in again with each new mix.
- The Haptics switch is now in Appearance → Feel.

### Fixed
- Restoring a backup could close the app, and keep closing it at every start, when a sound setting such as speed or bass was at a whole number. Restoring works now, and an app already caught by this starts again after updating.
- Swiping a song did its action several times over, so a swipe could add a favourite and take it straight off again. One swipe now does it once, when you lift your finger, and dragging back calls it off.

## 2.3.1 (2026-12-15)

### Changed
- "Apply last audio profile?" stays above the song title for the whole song until you tap it. It used to disappear after 15 seconds, often while the song was still loading.

### Fixed
- Putting a saved sound on late in a song keeps the EQ, bass and treble you changed while it played.
- If you reset the sound and then put the saved one on, the next song goes back to the reset sound, not the one before it.

## 2.3.0 (2026-12-10)

### New
- Hold play/pause in the full player for Punch, Lo-fi, Echo, Filter and Loop. Adjust each over the artwork; choose an active shortcut to reset it.
- Reset all flattens the EQ and switches off the effects, crossfeed, vinyl and running loop while keeping speed, pitch, reverb and saved curves.
- Repeat a stretch of the current song gaplessly, with beat or second lengths and 2–16 plays. Remember a loop to hear it again on future plays; remembered loops are included in backups and track sound profiles.
- Bass and Treble controls in the sound lab, saved with your sound profiles.
- Filter, Echo, Movement, 8D pan, Width, Warmth, Lo-fi and Punch controls in the sound lab. Each effect can be reset separately and is saved with your sound profiles and backups.
- Echo can follow the playing song's tempo when BPM is available.

### Changed
- Saved sounds and play history use the remix recipe format. Older profiles and backup files still load; a saved flat EQ keeps your current headphone EQ.
- Backups carry locally saved remix presets. A matching preset is offered when its song starts and waits for your tap.

## 2.2.4 (2026-12-07)

### Fixed
- The EQ's 230 Hz and 3.6 kHz bands now work. Only three of the five sliders did anything before; each slider now moves its own part of the sound, and the curve on screen is the curve you hear. Boosting no longer makes the music clip: the whole sound is turned down by the height of the boost.

### Changed
- Each EQ band goes up to 12 dB (it stopped at 10 dB). Your saved curves and sound profiles keep their values.
- Phones with a built-in equalizer follow the same curve.

## 2.2.3 (2026-12-06)

### Changed
- **Album pages sit on their cover.** The whole page, top bar included, lies on the album's cover, blurred like the player's background, and stays still while the songs scroll over it. The album's header card and the back and download buttons are frosted glass that shows the cover through it. On phones before Android 12, and for albums without a cover, the page looks as before.

## 2.2.2 (2026-12-04)

### Fixed
- The opening stuttered and was over almost before it began. It now waits until the app is drawing smoothly before the rings move (the icon holds still meanwhile, just as the splash left it), takes about 1.8 seconds instead of 1.1, and the library sync and folder rescan wait until it has finished instead of running under it.

## 2.2.1 (2026-12-03)

### New
- **YouTube Music as a music source**, in the GitHub build. Sign in when the update opens, or later in **Settings → Music sources**, and your songs, likes, albums and playlists sit next to your server's music. Search reaches songs beyond your library too. YouTube Music joins the server in use rather than replacing it, and the library filter shows one source or both. Songs from YouTube Music stream only: Ondalune never downloads anything from YouTube. Nothing goes to Google or YouTube unless you sign in. The F-Droid build has no YouTube Music code at all.
- **Report a problem**, in Settings, opens the bug form on GitHub with the version and phone filled in, and shares a diagnostic report you can read first. Server addresses, names, passwords and sign-in details are removed on your phone. Nothing is sent by itself.
- If Ondalune closes on its own, it offers to report it the next time you open it.
- **A new icon, the Lunar O.** If you chose Paper, Slate or Graphite, your choice stays, with the new shape. The themed icon uses it too.
- **A shorter opening:** the icon's grooves ripple out once, the name fades in, and the app is there. Opening from a notification, a widget or a song file goes straight to it.

### Changed
- One GitHub build and one F-Droid build. The GitHub build has YouTube Music and in-app updates; the F-Droid build has neither.

### Fixed
- Sharing a now-playing card did not work in the F-Droid build.

## 2.1.1 (2026-11-29)

### New
- **Search a line you remember.** Type words from a song's lyrics into the search bar and the song comes up under Lyrics, with the line that matched under its title. It searches the words Ondalune already has: the lyrics written into your files, and the lyrics of every song you have played.
- **Collect your server's lyrics**, in Settings → Lyrics. A job in the background asks your own server for the lyrics of songs nobody has played yet, so searching finds those too. Off until you switch it on: it is one request per song, only your server is asked, and it picks up where it left off rather than starting again. New songs are collected as they appear.
- A short **introduction to lyric search** the first time there is a library to search, with a recording of each part.

### Fixed
- A reverb preset picked from the player was left out of a saved sound: the song kept the speed and the pitch and none of the reverb. Picking a preset now reaches the strip that offers to save the sound, and a preset picked while a saved sound is easing in stops that slide instead of being written over by it. Sounds already saved without their reverb need saving again.
- A lyrics request that never reached the server was reported as "this song has no lyrics". An unreachable server is now told apart from a real answer, so it is asked again rather than remembered as a song without words.

## 2.1.0 (2026-11-27)

### New
- **Sound Profiles.** Slow a song down, drop it a few semitones, give it a long tail, and Ondalune offers to keep that for the song, or for the whole album. A saved sound is never put on behind your back: the player offers it on a quiet strip above the title and waits for a tap.
- Ondalune writes down every play with the speed, pitch and reverb that were on at the time, saved or not, and a new Home card shows those plays with a tag across the cover saying what was done. Tapping one plays the song that way again, even if it is the song already playing.
- **Settings → Sound Profiles** keeps every sound you have saved, with the two switches that govern them and a way to forget any of them.
- A saved sound is not snapped on. Tap the strip and the song **eases into it** over three and a half seconds, speed, pitch and reverb travelling together, with the strip reading “Easing into your sound” while it moves and “Playing your saved sound” once it arrives. Reset the sound yourself while it is moving and the slide is dropped rather than landing on top of you.
- **Keep a history of sounds**, in Settings, governs that record on its own. It is worked out and kept on this phone, so it no longer hangs off whether you report plays to your server.
- **Five player backgrounds worth choosing between**, and a page in Settings that shows what each one does. Blurred cover holds still. **Mesh** lays thick textured glass over the cover, its facets shifting as you watch. **Comic** breaks the cover's colours into printed dots that drift past and surge on the kick. **Ripple** puts a heartbeat in the middle and a ring wherever the kick lands. **Night light** has the blurred cover breathing and drifting with the music. The four that move read the music itself, and only while the player is on screen.
- **Headphone crossfeed**, in Sonic Lab: a little of each side sent to the other ear, so hard-panned records stop splitting your head in two. Four settings, off by default.
- **Vinyl**, also in Sonic Lab: a record under the music, with the groove's hiss and crackle, the platter's drift, the roll-off a cut gives both ends, and the needle landing at the start of every song. Three records to choose from.
- **Your own equalizer curves.** Shape the five bands, give the shape a name, and it waits as a chip under the sliders.
- **Backup**, in Settings: one file with every setting, your curves, your saved sounds and the song details you have corrected. Your servers and passwords are not in it, and the card says so.
- **Casting.** Play on a Chromecast, a speaker or a TV, through the same device picker the rest of Android uses. Off until you switch it on in **Settings → Music sources → Play on another device**: until then Ondalune never starts the Cast framework and nothing goes looking around your network. The player says plainly that the sound engine stays on the phone while it is playing elsewhere, because a receiver plays the file itself. Only in the GitHub build: the Cast SDK is Google's and proprietary, so the F-Droid build cannot carry it. New, and not yet tried on every kind of device.
- **ListenBrainz.** An open record of what you listen to that you can take with you. Off until you put a token in, and the card says exactly what leaves the phone. A listen that could not be sent is kept and goes with the next one.
- **Your listening**: what you played, for how long, when, and how much of it you bent out of shape. Worked out on the phone and sent nowhere. It says the date Ondalune started counting rather than overstating what it can see.
- **Share a song** as a picture in its own colours, made on the phone and handed to Android's share sheet.
- **Make a mix** from three dials — energy, familiarity and era — instead of the recipe the app picked. Everything in the middle is Your Mix.

### Changed
- The equalizer bands themselves are now remembered between launches, not just the preset.

## 2.0.0 (2026-11-24)

### New
- A new look: the app wears your phone's colours, and the player is painted from the cover — the picture, then the same cover blurred behind everything.
- The whole app can follow the playing cover's colours, or keep one steady palette. Settings → Appearance → Theme.
- The repeat button now cycles off, repeat all, repeat one. Repeat off plays to the end of the queue and stops; repeat all starts it again.
- The navigation bar and the mini player blend into the page over a soft blur, and that is the new default. A note on first launch says where to change it back.
- The player has a volume slider under the transport, which follows the buttons on the side of the phone.
- Moving album covers: an animated cover on your server, or a cover.mp4, cover.webm, animated cover.webp or cover.gif in a music folder on this phone. Settings explains it, and covers can be pre-loaded so none of them loads while you wait.
- Open song files from any app with Ondalune, and pick it as your music player.

### Changed
- Appearance is rebuilt: theme, fonts, Home layout, navigation bar and corner roundness are collapsed groups that each show what they are set to, with previews drawn in the colours and shapes they produce.
- The Home layout editor separates the rows shown on Home from the hidden ones, with counts and clearer drag handles.
- Artwork shape is gone; covers use the theme's own shape.

### Fixes & improvements
- Repeat is remembered across restarts; it used to reset every launch.
- Android 7 no longer inherits the launcher's hidden-from-Recents flags, so Ondalune stays in recent apps after you leave it.
- Dolby Atmos songs play on tablets and phones without Dolby.

## 1.8.1 (2026-11-20)

### New
- Hold an album, artist, playlist or mix for quick options: play, shuffle, queue, download, add to a playlist and more.
- App-icon shortcuts: hold the Ondalune icon to play Your Mix, shuffle your favourites or shuffle everything, without opening the app.
- Ask your assistant to "Play … on Ondalune", and a headphone or car play button starts Your Mix even when the app is closed.
- A play/pause button while lyrics are open, and the audio quality details show where the sound goes out.
- Livelier, calmer motion: the heart pops when you favourite, the mini player resists once a swipe will skip, and lists slide instead of jumping.

### Fixes & improvements
- Switching between dark and light no longer closes the app when the icon follows the theme.
- Opening the app shows one splash, without a sideways slide.
- Faster transitions for things you do often, and Reduce animations is respected in more places.

## 1.8.0 (2026-11-18)

### New
- A new look: a proper light mode where the status bar stays readable, clearer search with the best match on top, player buttons that show when they're on, and album pages with one title.
- Settings in plain words, one row per choice, with the section title in the top bar.
- Updates show up when you open the app or pull Home down, once per version. The previous version is one tap away, with a clear warning that going back clears the app's data.

### Fixes & improvements
- Switching between dark and light no longer restarts the app.
- Removing downloads asks first and shows how much space it frees.
- Empty Favourites and Playlists tell you how to fill them; Library no longer repeats Artists and Playlists from the bottom bar.
- "1 song", not "1 songs". The battery tip waits until you've left the app with music playing.

## 1.6.1 (2026-11-08)

- **Fixes & improvements:**
  - The audio quality line under the cover is no longer cut off on taller phones (such as the Galaxy S26 Ultra); it is more compact, and the cover is a little larger there.
  - Back takes you to where you were on the previous page, such as your place in Artists after opening an artist, instead of its top.
  - Pressing Home or any other tab closes search and clears it.

## 1.6.0 (2026-11-05)

- **Your server's playlists:** Navidrome and other OpenSubsonic playlists appear in Playlists, marked as the server's, with their songs and covers, and refresh with the library or the refresh button. Your own server playlists can be added to and deleted from Ondalune; playlists shared with you are read-only. Playlists made in Ondalune stay separate.
- **Music folders on this phone:** pick the folders your music is in (Settings → Music sources); only those are read, with no storage permission. Add, remove and rescan them, and Ondalune looks for changes when it opens. Ringtones, recordings and other sounds stay out.
- **Your Mix, freshly dealt:** every play draws a new mix from your whole library, favouring what you love without one artist taking over. A **New mix** button sits under it.
- **Ratings are gone:** the stars are removed from the player and lists, and no longer weigh on Your Mix or Smart Shuffle. Hearts remain.
- **Real tempo only:** the speed controls show a song's tempo only when it's known (its tag or a confident song analysis), and show when it's being analysed.
- **Audio quality under the cover:** the file's format, what actually plays, how it goes out and what changes the sound, without claims the app can't back up.
- **Downloads are easy to find:** a one-time hint after your first download, and the **Downloaded** filter says what plays offline, including partly downloaded albums.
- **Update notices:** a background check once a day, a quiet notification once per version, and an indicator on Home until you update. Updates follow how Ondalune was installed.
- **Fixes & improvements:**
  - Songs no longer show made-up details when the server leaves them out (format, bit depth, tempo, year).
  - "Bit-perfect" labels removed: Ondalune's engine outputs 16-bit PCM.

## 1.5.0 (2026-11-05)

- **Music on this phone:** turn it on in Settings → Music sources and the songs stored on your phone join your library: Home, mixes, search and the queue. They play offline, show their embedded covers, read lyrics from a matching `.lrc` file, and update when you add or delete files.
- **Jellyfin:** add a Jellyfin server alongside OpenSubsonic ones. Your password is used once to sign in; only the sign-in token is kept, encrypted.
- **Edit song details:** change a song's title, artist, genre and year from its options. Edits stay in the app, survive every sync, and **Use original** puts the server's details back.
- **A player that moves with you:** the player grows out of the mini player, and the cover travels from the thumbnail to the middle of the screen. Drag the mini player up, or the player down, and it follows your finger.
- **Smoother song changes:** the old cover fades away as the new one fades and grows into place, the player's colours fade to the new cover, and lyrics glide from line to line. Scroll the lyrics yourself and they wait a moment before following again.
- **Fixes & improvements:**
  - Sonic Lab's mood cards play your Upbeat and Calm mixes, or offer to turn on song analysis.
  - The player and the queue open without a bounce.

## 1.4.0 (2026-11-05)

- **Artist pages:** a full-size portrait running to the top of the screen, and the whole app takes on its colours while you're there. Play, shuffle, favourite, download and share, the latest release, popular songs, albums, singles and EPs, and similar artists. Tablets show the portrait beside the lists.
- **Mixes for you:** genre, artist, favourites, new-music and forgotten-favourites mixes made from your library, on Home.
- **Smarter autoplay:** when the queue ends, songs like the last ones play next, favouring songs you love and leaving out what you just heard. Turn it off in Settings → Playback.
- **Song analysis (optional, off by default):** estimates the tempo and energy of downloaded songs on your phone, for Upbeat and Calm mixes and smoother autoplay.
- **Downloads:** the cloud you tap turns into a progress ring; a button bottom-right opens the downloads sheet with pause, resume, cancel and retry, and tapping a song plays it from its album.
- **Fixes & improvements:**
  - Home sections can be switched off again.
  - Newly synced albums show on Home right away.
  - The Your Mix launch covers the top bar and tab bar as it grows.
  - Swiping the cover in the player moves straight sideways and responds to a quick flick.
  - The sync count climbs steadily instead of in jumps.
  - Ondalune no longer crashes on Android 7 when adding a server.

## 1.3.0 (2026-11-02)

- **Downloads page:** see what's downloading, waiting, failed or saved, and cancel, retry or remove from one place. Open it from the filter button, the download ring in the top bar, or Settings → Sound & streaming.
- **Downloads that recover:** a failed download is tried again on its own and waits for a connection, and downloads cut off by closing the app carry on the next time you open it.
- **Download from the player:** download the playing song from the player; a tick shows once it's on your phone.
- **Fresher shuffle:** favourites lead less often, songs you just heard move to the back, and the same artist doesn't play twice close together.
- **Fixes & improvements:**
  - Two songs no longer play at once when a song was slow to load and you picked another.
  - The launch animation starts where the splash screen leaves the icon.
  - The tab bar is as wide as the mini player.

## 1.2.1 (2026-11-02)

- Bug fix.

## 1.2.0 (2026-11-02)

- **Update notices:** when a new version is out, a quiet card on Home says so. Check any time in Settings → Updates, or turn the daily check off.
- **Update from the app:** read what's new, then download and install the update without leaving Ondalune. Android asks you to allow installs once and to confirm each update, and only accepts updates signed by Ondalune.

## 1.1.0 (2026-11-02)

- **A calmer look:** colour now comes from your music, not the buttons. Labels, cards and controls are quieter so album art stands out.
- **Hold to reset:** hold the speed button in the player to reset speed, pitch and reverb at once.
- **Slide between tabs:** hold the tab bar and slide; a glass square follows your finger and opens the tab you let go on.
- **What's new:** after big updates, a short note shows what changed.
- **Fixes & improvements**, including a crash while the library syncs.

## 1.0.5 (2026-11-01)

- The mini player stays hidden until you play something. Before, it showed a song that wasn't playing, on a first launch even a song from the built-in demo library ("Rain on Shimokitazawa").
- On launch, Ondalune only brings back the song you last played, ready to resume from headphones or the notification.
- The mini player slides away as you scroll down a list and comes back as soon as you scroll up. Turn this off in Settings → Appearance → Hide mini player while scrolling.

## 1.0.4 (2026-11-01)

- Album cards on Home and in the library open the album wherever you tap them; tapping the artist name under an album no longer jumps to the artist's page. Artist names link only from the full-screen player.
- Back from a page opened from the player, "Go to artist/album" or the Top artists row returns to where you were (including the page and scroll position on Home), instead of leaving you on the Artists list.
- Home keeps its scroll position while an album or artist page is open.
- Playing from a playlist: the full-screen player shows "Playing from playlist" and its name; tap it to open the playlist. Tap the album name under the song title to open the album.

## 1.0.3 (2026-10-31)

- New Your Mix launch: as the play button zooms into the player, the artwork shapes and the title rush away from it and grow, instead of shattering.
- Smoother launch: the mix starts playing and the player opens once the zoom covers the screen, so starting playback no longer stutters the animation. The shapes and title redraw from cached layers instead of being recut every frame.

## 1.0.2 (2026-10-31)

- Your Mix on tablets, landscape screens and unfolded foldables: the title and play button sit on the left and the artwork collage stays at its intended size beside them, instead of stretching across the screen.
- The tilted artwork in Your Mix always fills its shape.
- The launch animation from Your Mix covers wide screens completely.

## 1.0.1 (2026-10-31)

- New app icon: a white crescent moon cradling a waveform, on black. Choose Moonlight, Paper, Slate or Graphite in Settings → App icon; themed icons on Android 13+ use the new shape.
- Splash screen and launch animation match the new icon.

## 1.0.0 (2026-10-31)

First public release.

- **Playback:**
  - Streaming from Subsonic and OpenSubsonic servers, with offline downloads
  - Smart shuffle, smart queue continuation, sleep timer and scrobbling
- **Sound:**
  - Speed and pitch engine, with preserve-key, varispeed and independent semitone modes
  - Live studio reverb with presets and custom room controls
  - Five-band EQ presets
- Gapless playback, album-aware crossfade (up to 12 s) and ReplayGain (track or album) with clipping protection
- **Lyrics:** time-synced lyrics with tap-to-seek, plus a lyrics line on tall widgets
- **Your Mix:** a home hero with an animated launch into the player
- **Look:**
  - Artwork-driven colours and five animated player backgrounds
  - Six interface styles, separate heading and body fonts, and artwork shapes
  - A drag-to-reorder Home layout
  - Eight launcher icons, with themed-icon support
- **Gestures:** swipe the cover or the mini player to skip, swipe a row to favourite or play next, and multi-select with Select all
- **Background playback:** media notification and resizable widgets, and lock-screen playback with an optional battery-optimisation prompt
- **About & licences** screen

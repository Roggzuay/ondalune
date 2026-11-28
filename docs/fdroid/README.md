# Submitting Ondalune to F-Droid

F-Droid builds apps from source; it does not take uploaded APKs. Inclusion happens through a
merge request to [fdroiddata](https://gitlab.com/fdroid/fdroiddata) that adds a build recipe.
Nothing here is submitted yet. Ondalune is not on F-Droid until that merge request is accepted and
F-Droid has built and published it.

## Where things stand (28 November 2026)

- **Licence and dependencies:** GPL-3.0-or-later; every runtime dependency of the F-Droid build is
  free software (AndroidX, Kotlin, OkHttp, Coil, Haze, MaterialKolor, WorkManager), from Google
  Maven and Maven Central only. No Google Play Services, Firebase, analytics, ads or proprietary
  binaries. `dependenciesInfo` (Google's encrypted dependency blob) is off.
- **The recipe is filled in** for 2.1.0: `io.github.roggzuay.ondalune.yml` names versionName
  `2.1.0`, versionCode `468200` and commit `7e6b97e26e5e69ece06fb8b177aaa5cf9433b181`, which is
  what the `v2.1.0` tag points at.
- **The reference binary exists:** `Ondalune-2.1.0-fdroid.apk` is attached to the v2.1.0 GitHub
  release, built from a clean checkout of the tag with `-Pondalune.selfUpdate=false`, signed with
  the release key, SHA-256
  `56577a00a4d8af92dfa96811fa5200af866caf40b059771e2fdad0e4308468aa`.
- **Verified on that APK:** 4.54 MB; versionCode 468200; no `com.google.android.gms` class in the
  dex at all, so no Cast SDK; no `REQUEST_INSTALL_PACKAGES` permission and no in-app installer;
  not debuggable; signer SHA-256 matches `RELEASE_CERT_SHA256`; the only native libraries are
  AndroidX's `libandroidx.graphics.path.so`, which comes from its published AAR.
- **Reproducibility:** two independent clean clones of the tag, built one after the other on the
  same machine with JDK 21, produced byte-identical APKs. That proves the build is deterministic
  here; it does not prove F-Droid's container reproduces it, which is what their verification of
  `Binaries` actually checks.
- **Network:** only the user's own servers, Wikipedia (artist bios), and, if the user switches it
  on, ListenBrainz. The F-Droid build never talks to GitHub. No anti-features expected.

## What was changed for F-Droid

- `versionCode` and `versionName` are written literally in `app/build.gradle.kts` and bumped in
  each release commit (F-Droid reads them without running Gradle).
- `-Pondalune.selfUpdate=false` builds without the GitHub update check, the in-app installer, the
  `REQUEST_INSTALL_PACKAGES` permission and its FileProvider. F-Droid's Inclusion Policy only
  allows an app to fetch executables with opt-in consent that explains the user is bypassing
  F-Droid's checks; the F-Droid build has no updater at all, and F-Droid delivers its updates.
  A GitHub copy recognises an F-Droid install and points to F-Droid instead of offering an APK.
- The Cast flag follows the updater flag, so `-Pondalune.selfUpdate=false` already drops the
  proprietary Cast SDK. The recipe also passes `-Pondalune.cast=false` so the intent is on the
  face of the recipe and survives a change to that default.
- `gradle-wrapper.properties` pins the Gradle distribution's SHA-256.
- Store text in `fastlane/metadata/android/en-US/` (title, short and full description, icon,
  screenshots, one changelog per version code) follows F-Droid's limits and allowed HTML.

## Blockers before submitting

1. **Maturity.** Inclusion Policy, Quality Control, item 6: "The application should have been
   actively developed for at least 3 months", with three exceptions — the app "has been proven to
   have some users", the author "has been maintaining other apps on F-Droid", or the app "is
   developed only for an event". The public repository started on 30 October 2026, so three months
   is around **30 January 2027**. Submitting earlier means arguing the first exception.
2. **2.1.0 has no F-Droid changelog.** `changelogs/468200.txt` was written after `v2.1.0` was
   tagged, so it is not in the tree F-Droid would build. The listing's "What's New" would be empty
   for 2.1.0 and correct from the next tag on.

## Checklist for an F-Droid release

- [ ] Release commit: bump `versionCode`/`versionName`, add `changelogs/<versionCode>.txt`, update
      `CHANGELOG.md`; tag `vX.Y.Z`; push the commit and the tag.
- [ ] From a clean checkout of the tag (clone it; do not build from the working tree — AGP records
      the checked-out commit in `META-INF/version-control-info.textproto`), with JDK 21:
  - `./gradlew assembleRelease` → `Ondalune-X.Y.Z.apk` (GitHub build)
  - `./gradlew assembleRelease -Pondalune.selfUpdate=false` → `Ondalune-X.Y.Z-fdroid.apk`
  - both signed with the release key; upload both to the GitHub release.
- [ ] Build the `-fdroid` APK twice from separate clean clones and check the two are identical.
- [ ] Fill in `docs/fdroid/io.github.roggzuay.ondalune.yml`: version name and code, the full
      40-character commit of the tag, `CurrentVersion` and `CurrentVersionCode`.

## Submitting (needs the owner's go-ahead)

1. Fork https://gitlab.com/fdroid/fdroiddata (public fork), and create a branch named
   `io.github.roggzuay.ondalune` from `master`.
2. Add `metadata/io.github.roggzuay.ondalune.yml` from this folder.
3. Optionally check it in their build container: `fdroid readmeta`,
   `fdroid rewritemeta io.github.roggzuay.ondalune`,
   `fdroid checkupdates --allow-dirty io.github.roggzuay.ondalune`,
   `fdroid lint io.github.roggzuay.ondalune`, `fdroid build io.github.roggzuay.ondalune`.
4. Commit as `New App: io.github.roggzuay.ondalune`, push, and let the fork's pipelines run. Fix
   whatever they report before opening the merge request.
5. Open a merge request against fdroiddata from that branch, titled **New app: Ondalune**, using
   the default template. Say in it that you are the app's author, that the build drops the
   proprietary Cast SDK and the in-app updater through `-Pondalune.selfUpdate=false`, and that
   `Binaries` points at a developer-signed APK for reproducible-build verification.
6. The one thing only their CI can settle is the `sudo: apt-get install openjdk-21-jdk-headless`
   step — if their image already provides JDK 21, drop it.
7. After it is merged, F-Droid builds and publishes the app. Later tags are picked up
   automatically (`AutoUpdateMode: Version`, `UpdateCheckMode: Tags ^v[0-9.]+$`, which ignores
   `-preview` tags), as long as each release has its literal version and its `-fdroid` APK
   uploaded.

Sources: [Inclusion Policy](https://f-droid.org/docs/Inclusion_Policy/),
[Quick Start Guide](https://f-droid.org/docs/Submitting_to_F-Droid_Quick_Start_Guide/),
[Build Metadata Reference](https://f-droid.org/docs/Build_Metadata_Reference/),
[Reproducible Builds](https://f-droid.org/docs/Reproducible_Builds/).

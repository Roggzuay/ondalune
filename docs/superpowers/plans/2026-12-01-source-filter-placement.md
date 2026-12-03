# Source filter placement correction

User supplied marked screenshots: remove the global source pills, especially on Home. Put choices beside the existing collection controls in Library and Favourites, with matching placement for Artists and Playlists.

1. Regress the actual activity: no pills on Home/search/settings; choices belong to the scrolling collection and its controls. Retain source-result and preference-persistence checks.
2. Remove MainShell's app-bar slot. Pass the same source-control composable into each collection. Append choices to Library's category row and Favourites' All/Songs/Albums row; use Artists' and Playlists' collection-control rows. Preserve global filter semantics and both existing dropdowns.
3. Run focused device test, JVM suites, device suite and lint. Inspect real emulator placement. Build signed 2.1.5-preview (468304), verify version/certificate, save APK in subwave. Update handoff, no commits.

# HerMusic — Echo Music-inspired UI update

This update keeps the existing HerMusic Android project, package name (`com.ajash.music`), Taylor Swift album catalogue/artwork, Swiftie/Scarlet appearance modes, YouTube Music search/streaming repository, Media3 playback service, playlists, and LRCLIB lyrics integration.

## UI changes in this update

- Replaced the Home screen's Featured Collection / Featured Albums panels with Taylor Swift-focused sections: Most Played, New Releases, and Underrated Deep Cuts.
- Most Played and Deep Cuts display attributed Spotify stream snapshots from Kworb dated December 6, 2026.
- New Releases reports the December 2026 status from SwiftieStats (no new songs or versions reported through December 6, 2026).
- Song rows open the existing YouTube Music search flow for the exact Taylor Swift track title.
- Removed the Featured Albums panel from the blank Search screen; the full album catalogue remains available in Library.
- This version uses dated source snapshots. It does not yet automatically refresh those rankings every day; the UI labels the data as a snapshot rather than pretending it is live.
- Restyled the full-screen player artwork as a large rounded-square cover, retaining the existing playback, seek, shuffle, repeat, and lyrics actions.
- Refined the mini-player surface and bottom navigation selected-state treatment.

## Existing capabilities retained

- Home, Search, Library, Playlists, Player, Lyrics, Reminders, and Settings pages.
- YouTube Music search and stream resolution through the existing repository.
- Media3 service-backed playback and queue controls.
- LRCLIB synced lyrics with active-line scrolling and plain-lyrics fallback.
- Persistent playlist and appearance preferences.
- Existing Taylor Swift artwork and Swiftie/Scarlet themes.

## Reference and licensing note

The UI direction is inspired by the public Echo Music project: https://github.com/EchoMusicApp/Echo-Music . This update does not copy Echo Music source files. It modifies HerMusic's existing Compose UI. HerMusic's existing third-party notices and licenses remain in the project.

## Build status

Not build-verified in this environment. The Gradle wrapper attempted to download Gradle 9.6.0, but network DNS resolution for `services.gradle.org` was unavailable. Build locally with:

```bash
./gradlew :app:assembleDebug
```

The Android SDK and a working Gradle distribution must be installed/configured on the build machine.

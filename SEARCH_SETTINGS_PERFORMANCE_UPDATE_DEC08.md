# HerMusic search, source settings and performance update — 8 Dec 2026

## Changes

- Added a single **Music sources** section in Settings with independent ON/OFF controls for YouTube Music, Echo and Monochrome. Each choice is saved on the device.
- Search now queries only enabled sources. It shows the first available results as soon as a provider responds, then appends results from the other enabled sources. Older searches are prevented from overwriting a newer query or source selection.
- Search result rows show the track title, artist, duration and artwork only. Provider names and FLAC/source badges were removed from search results.
- Removed the playback-speed selector and playback-speed state handling from the player UI.
- Search result rows no longer launch extra artwork lookups when the provider has no artwork; they use the existing placeholder instead.
- Reduced Echo and Monochrome catalogue-search connection/read timeouts so unavailable services fail sooner.
- Deferred saved-history/playlist metadata refresh until the Library page is opened instead of starting that network batch during app launch.
- Parallelized the three non-primary artist catalogue requests used by the Home page.
- Kept the existing liked-songs persistence and Library liked-tracks list intact.

## Verification

- Confirmed the old playback-speed state, callback and player control are absent from `HerMusicRoot.kt`.
- Confirmed Echo/Monochrome source badges and provider footer text are absent from search results.
- Confirmed the three source toggles and their preference keys are present.
- Confirmed liked-track storage and Library state refresh code remain present.
- `./gradlew --no-daemon testDebugUnitTest assembleDebug` could not run: the Gradle wrapper needed to download Gradle 9.6.0 from `services.gradle.org`, but this environment could not resolve the host (`UnknownHostException`). No successful Android build or device test is claimed.
- Reduced the YouTube Music search request timeout as well, so a stalled catalogue does not hold the search screen for the previous 15–20 second window.

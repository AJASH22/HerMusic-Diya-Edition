# HerMusic – consolidated repair and verification report

This source update consolidates the requested Home, artwork, metadata, player, collection, playlist, settings, and local-audio work. It is based on the latest HerMusic project source available in this conversation.

## Changes in this source update

### Home, artist data and artwork
- Keeps Recently Played visible on Home and stores the latest 20 played tracks when listening history is enabled.
- Refreshes saved Recently Played and playlist-track metadata on cold app launch, using bounded concurrency and conservative title/artist matching.
- Adds Home artist-photo rows for Taylor Swift, Olivia Rodrigo, Sabrina Carpenter and Gracie Abrams. Portraits are requested from Wikipedia's page-image API; initials are shown as a fallback if no portrait is returned.
- Refreshes song picks for Olivia Rodrigo, Sabrina Carpenter and Gracie Abrams from Apple's public Search catalogue when Home opens.
- Refreshes Taylor Swift catalogue picks and recent catalogue entries when Home opens. The New Releases section labels these as catalogue entries and filters by returned release dates; this is not a label/distributor-confirmed release feed.
- Taylor Swift Most Played rows use the public Kworb Spotify track table, including the source's own last-updated date. The Underrated section is explicitly described as lower lifetime-stream entries from that same table, not as an objective or fan-voted ranking.
- Adds strict title-and-artist matching for catalogue artwork lookup, plus local album-art fallbacks where a remote thumbnail is absent. This avoids selecting a cover solely because a song title happens to be similar.

### Search, collections and albums
- Browse by Collection uses app collection filters and album detail pages rather than only replacing the search text.
- Album detail pages request track metadata from Apple's public catalogue and resolve each track separately for online playback. The catalogue provides metadata, not audio files.
- Album-to-playlist actions add the album reference and attempt to resolve a matched playable tracklist. A retry action remains available for albums whose catalogue data could not be resolved.

### Player and queue
- Keeps playback in the Media3 player service, with Now Playing, progress, lyrics, shuffle, repeat, previous and next controls.
- Uses independently tested queue-navigation rules. Repeat-one applies on natural completion; manual skip continues to navigate the queue.
- Adds an Equalizer shortcut on Now Playing as well as the Settings page.
- Fixes the history listener to read the latest Compose queue/history state instead of values captured when the listener was first created.
- The playback service publishes the Media3 audio session ID through `Player.Listener`, so Android audio effects can attach to the active playback session.

### Playlists and library
- Separates playlist mutations into pure operations: create, rename, add/remove song, add/remove album, and batch-add/deduplicate tracks.
- Adds “create playlist and add” actions in the song and album dialogs even when other playlists already exist.
- Keeps playlist data persisted locally.
- Studio/live albums open album detail pages; playlist album references include Open and Load Tracks actions.
- Adds an Offline library tab with multi-file audio import. Selected local files are copied to HerMusic's private storage, metadata and embedded cover art are read where available, and the resulting local tracks can be played without internet and added to playlists. This does not download YouTube Music streams.

### Settings
- Adds visible Equalizer access from Settings and Now Playing.
- Provides device-session equalizer bands and Normal/Pop/Rock/Classical/Jazz presets where the Android device exposes an Equalizer effect.
- Provides BassBoost and Virtualizer controls when the device exposes those effects and strength control.
- Adds Autoplay Next, Listening History, editable local profile name, appearance/accent controls, compact album cards, cache clearing, and local-storage/privacy information.
- The equalizer is tied to Android's current audio session and device audio-effect implementation; availability and effect behavior can differ by device.

## Verification completed in this environment

| Check | Result | Notes |
|---|---|---|
| Pure Kotlin queue tests | PASS | 7 assertions executed in the lightweight harness |
| Pure Kotlin playlist tests | PASS | 9 assertions executed in the lightweight harness |
| Pure Kotlin track-match tests | PASS | 4 assertions executed in the lightweight harness |
| AndroidManifest XML parse | PASS | Parsed with Python's XML parser |
| Feature-presence source checks | PASS | Home sections, artist lists, equalizer entry/shortcut, local import, album tracklist lookup, and launch refresh were found |
| Streaming repository isolated compile | PASS with warnings | Compiled against lightweight no-op JSON/NewPipe stubs; this does not validate real library API compatibility or runtime networking |
| Full UI source compile | NOT AVAILABLE | Android/Compose/Media3 dependencies and Android SDK are not installed in this environment; a parser scan did not find Kotlin syntax-token errors, but unresolved types prevent a full type-check |
| Clean Android Gradle build | BLOCKED | `./gradlew clean :app:assembleDebug --stacktrace` attempted to download Gradle 9.6.0 and failed with `UnknownHostException: services.gradle.org` |
| APK install / real-device playback | NOT RUN | No APK could be produced here and no connected Android device is available in this environment |

## Important limits

- YouTube Music/NewPipe playback is an unofficial online-stream integration. It depends on third-party service responses and temporary stream URLs, which may change or stop working. This source update does not add an unauthorized stream downloader.
- Offline playback is provided for audio files the user selects and is authorized to use. HerMusic copies those files into its private storage for offline playback.
- Artist portraits and catalogue/song artwork require network access unless a local fallback exists.
- Most Played data is only as current as the public Kworb source's own update cadence. New Releases are recent entries returned by Apple's Search catalogue, not independently verified label release announcements.
- The equalizer only works where the phone's Android audio-effect provider supports the relevant effect and grants control for the active session.
- This is a source project, not a verified APK. A successful Gradle build and on-device regression pass are still required before calling the update fully verified.

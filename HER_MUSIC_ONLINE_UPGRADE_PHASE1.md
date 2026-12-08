# HerMusic – Online Upgrade Phase 1

## Selected direction

Online streaming only. Keep the existing YouTube Music stream resolver and Spotify catalogue metadata integration. Do not add a local lossless-library feature in this phase.

## Changes in this source update

- Added a dedicated **Liked** filter to Library.
- Liked online tracks now save their display metadata (title, artist, duration, artwork, Spotify metadata and video ID) alongside the existing liked-ID set.
- The Library Liked view renders saved tracks and lets the user remove them.
- The full player Like action writes through the same metadata store and refreshes the Library state.
- The player now displays the resolved stream's reported bitrate and codec rather than a generic “Best available stream” label.
- Settings now accurately explains that the YouTube Music source is compressed and that a higher bitrate does not make it lossless.

## Known compatibility note

Older installs may contain liked IDs without saved track metadata. Those IDs cannot be reconstructed into complete song rows without looking up their original track information. Newly liked online tracks will be saved with metadata.

## Lossless playback addition

- Added the Media3 `lib-decoder-flac` decoder extension and enabled extension renderers in the playback service.
- Existing device-file import now treats Android metadata extraction as best-effort, so FLAC files can still be imported when a device cannot read their embedded tags.
- Imported FLAC files are labelled `FLAC · Lossless`. WAV/AIFF/M4A are not automatically called lossless because those containers can hold different codecs.
- YouTube Music remains a compressed online source and is not labelled lossless.

## Next planned phases

1. Improve online track matching and Spotify-inspired recommendations using available listening history and metadata (not Spotify's private ranking algorithm).
2. Improve lyric-provider handling while using providers that permit the intended display/use. Do not scrape Genius pages with LyricsGenius-style scraping: its documentation explains that its lyric retrieval scrapes Genius pages and violates Genius terms.
3. Refine player UI, queue gestures, waveform presentation and lyrics synchronization.
4. Add tests and build/install verification on a configured Android SDK environment.

## Third-party project boundaries

- spotDL is MIT-licensed and is a Python downloader that matches Spotify metadata to YouTube sources; it is not an Android streaming SDK. This app will use compatible metadata/matching concepts, not integrate unauthorized downloading.
- LyricsGenius is a Python wrapper; its documentation describes scraping Genius lyrics pages and warns that this violates Genius terms. Do not copy that scraping behavior into HerMusic.
- YumaPlayer is GPL-3.0. Do not copy/adapt its code unless the project intentionally accepts GPL-3.0 obligations. Its UI/architecture may be studied for inspiration and independently implemented.

## Verification

The Gradle compile task was attempted in this environment but could not start because the Gradle distribution host was unreachable (`UnknownHostException: services.gradle.org`). Therefore this source update is not build-verified here. Run `./gradlew :app:assembleDebug` on the Fedora development machine with network access and Android SDK configured before installing it.

## References

- https://github.com/spotDL/spotify-downloader
- https://spotdl.readthedocs.io/en/latest/
- https://lyricsgenius.readthedocs.io/en/master/how_it_works.html
- https://github.com/MuwMx/YumaPlayer

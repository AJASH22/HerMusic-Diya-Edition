# HerMusic – Online FLAC and matching update

Date: 2026-12-08

## Implemented in this source update

- Corrected the Media3 FLAC extension coordinate to `androidx.media3:media3-decoder-flac:1.11.1` (the published artifact name; `lib-decoder-flac` is the internal module key, not the Maven artifact).
- Added a direct HTTPS FLAC source for user-owned or otherwise authorized media URLs.
- Added URL validation, a bounded HTTP HEAD inspection, MIME/path checks, redirect downgrade protection, and clear source labels.
- Reads only the first 42 bytes of a range-capable FLAC URL to parse STREAMINFO sample rate, bit depth and channel count; it does not download the audio file during inspection.
- Routed direct FLAC URLs through the existing Media3 playback service without transcoding.
- Kept YouTube Music as its own compressed online source; YouTube Music audio is never upsampled or labelled lossless.
- Kept imported local audio playback and format-aware labels.
- Improved Spotify metadata matching with ISRC priority when an expected ISRC is available, album-title confidence, tighter duration scoring, accent normalization, and explicit recording-version compatibility checks.
- Kept LRCLIB as the lyrics provider. No Genius page scraping was added.
- No spotDL downloader was added. Its metadata-matching concepts are implemented independently.
- YumaPlayer, BitChord and Metrolist source files were not copied into HerMusic. Their GPL-3.0 repositories were reviewed for feature/architecture ideas; this update is an independent implementation.

## Online FLAC source boundary

HerMusic can stream a direct HTTPS FLAC file from a server/provider the user is authorized to access. It does not contain a built-in Qobuz/TIDAL account integration, does not bypass service access controls, and does not make YouTube Music lossless. The quality label is based on the server's declared MIME type or the direct `.flac` path. The source does not yet report bit depth or sample rate unless a future provider exposes reliable metadata.

## Verification status

- Source archives passed ZIP integrity checks.
- Unit tests were added for HTTPS URL validation, FLAC URL parsing, and Spotify matching rules.
- A full Gradle build could not be run in this environment because the Gradle 9.6.0 distribution download failed with `UnknownHostException: services.gradle.org`.
- No Android SDK is configured in this execution environment; APK install and real-device playback remain unverified.

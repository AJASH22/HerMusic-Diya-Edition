# HerMusic – refreshed source update report

Date: 2026-12-08

## Baseline inspected

The latest available HerMusic source archive in the user's Library was `HerMusic-Diya-Complete-Lossless-Upgrade.zip` (6.5 MB extracted). It contains the full Android project, Kotlin source, Gradle configuration, tests, app resources and Taylor Swift artwork. The BitChord and Metrolist archives were reviewed as reference material. YumaPlayer was reviewed from its public repository and architecture decision records.

## Changes made in this update

### Online FLAC playback
- Added a direct HTTPS FLAC URL source for media hosted by the user or a provider they are authorized to access.
- Added a Settings entry and dialog to submit a direct HTTPS FLAC URL with optional title and artist.
- Added URL validation, MIME/path checks, HTTPS redirect-downgrade protection and a bounded HEAD request.
- Added a 42-byte HTTP range read to parse the FLAC STREAMINFO block where the host supports range requests. The player can display sample rate, bit depth and channel count from the file header.
- Routed the URL into the existing Media3 service. No transcoding or YouTube stream upsampling is performed.
- Corrected the Media3 FLAC extension dependency to the published artifact coordinate `androidx.media3:media3-decoder-flac:1.11.1`.

### Spotify metadata matching
- Added exact ISRC priority when an expected ISRC is already available.
- Added album-title confidence, duration tolerance and recording-version compatibility checks.
- Added accent-insensitive normalization and tests for ISRC, version mismatch and duration mismatch.
- Kept Spotify strictly as a metadata/catalogue integration, not an audio source.

### Player
- Added persistent playback-speed controls (0.75×, 1×, 1.25×, 1.5× and 2×) to the full player.
- Preserved the existing Media3 session, queue, shuffle/repeat, waveform, equalizer, liked songs, playlists and recently played flows.

### Lyrics and reference projects
- LRCLIB remains the lyrics provider. No Genius scraping was added.
- spotDL downloader code was not added; metadata-matching concepts were implemented independently.
- No source code from YumaPlayer, BitChord or Metrolist was copied. Their repositories are GPL-3.0; only general feature/architecture ideas were used.

## Important scope limits

- This update does not add a built-in Qobuz, TIDAL or other commercial provider account integration. It supports direct HTTPS FLAC files the user is authorized to access.
- The remote FLAC URL field does not support embedded credentials or custom authorization headers. A host that requires a separate sign-in flow is not supported by this direct-URL adapter.
- Bit depth and sample rate are displayed only if the FLAC STREAMINFO header can be read through an HTTP range request. If not, HerMusic displays the server MIME/path declaration only.
- YouTube Music remains compressed and is never labelled lossless.
- Crossfade/automix, USB-exclusive bit-perfect output, Last.fm/ListenBrainz scrobbling, Spotify playlist playback and YumaPlayer's full provider architecture are not implemented by this update.

## Verification

| Check | Result | Detail |
|---|---|---|
| ZIP integrity | PASS | HerMusic, BitChord and Metrolist input archives passed `testzip()` |
| Pure Kotlin logic checks | PASS | Remote HTTPS URL validation, URL-to-track mapping, FLAC STREAMINFO parsing, Spotify ISRC/version/duration matching |
| AndroidManifest XML | PASS | Parsed successfully |
| Kotlin parser scan of main Compose file | No syntax diagnostics found | This is not a full type-check; Android/Compose symbols were unresolved without the SDK/dependencies |
| Gradle unit tests | BLOCKED | Gradle wrapper could not download Gradle 9.6.0: `UnknownHostException: services.gradle.org` |
| Android APK build | NOT VERIFIED | Same Gradle distribution network block; Android SDK is not configured in this environment |
| Install / playback on phone | NOT RUN | No APK was produced here; no device playback test was possible |

Do not treat this source archive as a verified APK. Run `./gradlew :app:testDebugUnitTest :app:assembleDebug` on the Fedora development machine with network access and Android SDK configured, then test YouTube Music, a known HTTPS FLAC file, local FLAC, speed changes, queue navigation, background playback and lyrics on the phone.

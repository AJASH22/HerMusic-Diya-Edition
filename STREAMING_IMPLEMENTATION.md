# HerMusic online-first and multi-source playback

HerMusic keeps YouTube Music as its existing catalogue/search source and adds a separate direct-URL path for online FLAC files hosted by a server the user owns or is authorized to access. Both sources use the same Media3 playback service and player UI.

## Sources and playback

- YouTube Music search continues to return the existing catalogue results.
- YouTube Music audio is resolved through NewPipeExtractor and the app selects the highest measured-bitrate direct audio stream exposed by the extractor, preferring Opus when measured bitrates tie.
- The player displays the resolved YouTube stream bitrate and codec when provided by the extractor.
- A separate Settings action accepts a direct HTTPS FLAC URL. HerMusic checks the URL's MIME type or `.flac` path and passes that URL directly to Media3 without transcoding.
- Imported local audio remains available through Library → Offline. Imported FLAC is labelled **FLAC · Lossless**; WAV, AIFF and M4A are labelled as encoding/codec-dependent.
- Online FLAC quality labels distinguish server MIME confirmation from a `.flac` path declaration. The direct-URL source parses the FLAC STREAMINFO header when the host supports byte-range reads and shows bit depth, sample rate and channel count. If that header cannot be read, it shows only the source declaration.
- Playback speed can be changed from the full player and is saved locally.
- Spotify matching uses ISRC when an expected identifier exists, plus title, artist, album and duration checks. Recording-version tags such as Live, Remix, Remaster and Taylor's Version must agree before Spotify metadata replaces the selected track's metadata.
- LRCLIB remains the lyrics source for plain and synchronized lyrics. Genius page scraping is not used.

## Audio quality boundary

YouTube Music streams remain compressed. A higher bitrate or Opus codec does not make them FLAC or true lossless audio. HerMusic does not upsample YouTube audio or label it lossless. Direct online FLAC playback requires an actual FLAC file URL and access permission from its host. The quality label is based on the host's declared MIME type or `.flac` URL path; it is not a bit-perfect-output guarantee. The Android device's audio route, effects and hardware may affect final output.

## Unofficial service note

YouTube Music's InnerTube endpoints and YouTube media stream extraction are unofficial and may change or stop working. This app is not affiliated with YouTube or Google. Respect applicable service terms and copyright.

## Reference-project policy

YumaPlayer, BitChord and Metrolist were reviewed for architecture and feature concepts. No source files from those GPL-3.0 projects were copied into this update. spotDL was used only as inspiration for metadata-matching signals; its downloader was not added. LyricsGenius-style Genius scraping was not added.

## Licensing

Keep all NewPipeExtractor license notices and comply with its GPL-3.0-or-later terms when distributing a combined build. Coil and AndroidX Media3 are Apache-2.0. The Media3 FLAC decoder artifact used by this project is `androidx.media3:media3-decoder-flac`. Review all dependency licenses before redistribution.

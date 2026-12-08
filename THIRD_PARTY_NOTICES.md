# Third-party notices

HerMusic's online audio stream resolution uses
[NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor),
distributed under GNU GPL version 3 or later. The dependency is fetched from
JitPack as `com.github.teamnewpipe:NewPipeExtractor:v0.26.5`.

NewPipeExtractor is used only to resolve a media stream associated with a
YouTube Music song result. The catalogue search itself is sent to the unofficial
YouTube Music WEB_REMIX InnerTube endpoint. This is not an official YouTube Music
SDK or API.

Artwork loading uses [Coil](https://github.com/coil-kt/coil), distributed under
Apache License 2.0 (`io.coil-kt:coil-compose:2.7.0`).

Lyrics lookup uses the public LRCLIB service. HerMusic does not bundle lyric
text; results depend on LRCLIB availability and matching quality.

Online services are unofficial and may change or stop working. Use only content
you are authorized to access and play, and follow applicable service terms.
Because NewPipeExtractor is GPL-3.0-or-later, distributing a combined build
requires compliance with the applicable GPL terms, including source-code and
license-notice obligations. Keep upstream copyright and license notices.

- AndroidX Media3 and its `media3-decoder-flac` extension: Apache License 2.0. See the AndroidX Media3 project license.
- The bundled native FLAC decoder is based on libFLAC; retain the upstream Xiph.org BSD 3-Clause and LGPL-2.1 notices shipped with that library.


Reference projects reviewed for feature concepts (no source files copied into this update):
- YumaPlayer — GPL-3.0; reviewed for FLAC source separation, stream URL caching, and quality selection.
- BitChord — GPL-3.0; reviewed for playback controls, source modules, and media-session UX.
- Metrolist — GPL-3.0; reviewed for modular repository boundaries and lyrics/library concepts.
- spotDL — metadata matching concepts only; no downloader code or download workflow included.
- LyricsGenius — no Genius scraping included; LRCLIB remains the lyrics source.


## Monochrome API compatibility

HerMusic contains an independent Kotlin client for the documented Monochrome `tracks.monochrome.st` HTTP API. No Monochrome source code is bundled. The upstream Monochrome project is published under Apache License 2.0; see https://github.com/monochrome-music/monochrome.

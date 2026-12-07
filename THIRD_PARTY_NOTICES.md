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

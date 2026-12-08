# Monochrome source integration

HerMusic now includes an optional Monochrome catalogue source using the public API routes documented by the Monochrome project:

- `GET https://tracks.monochrome.st/search/tracks?q=...&limit=...`
- `GET https://tracks.monochrome.st/track/{trackId}`

The native client is an independent Kotlin implementation of the documented HTTP interface; no Monochrome source files or UI code were copied. The upstream repository is Apache-2.0 licensed.

## App behavior

- Enable or disable Monochrome under Settings → Playback → Music sources.
- Search requests are made sequentially: YouTube Music, Echo Lossless, then Monochrome (when enabled). Provider errors do not remove results from the other sources.
- Monochrome tracks are stored with a `monochrome:` ID prefix so existing YouTube and Echo playback paths remain distinct.
- Before playback, HerMusic requests the direct `/track/{id}` stream with a small byte range and parses the FLAC marker and STREAMINFO block. The app only labels the stream FLAC after this check succeeds.
- The official Monochrome README warns that its streaming API may reject unofficial clients. HerMusic does not spoof the browser Origin or bypass those restrictions; a denied request is shown as a playback error while other providers remain available.

## Verification status

Source integration is complete, but live API access could not be tested in this build environment because outbound DNS/network access was unavailable. Android compilation and device playback also remain unverified here because no Android SDK is configured.

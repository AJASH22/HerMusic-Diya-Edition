# HerMusic online-first playback update

This update makes YouTube Music online search and playback the primary experience.

## Changes

- Removed the device-local audio picker and local-file playback path for now.
- Search queries now show YouTube Music song results as the primary result list.
- Selecting a curated Taylor Swift album takes the user to an online YouTube Music search for that album title.
- Artwork selection now ranks thumbnail variants by dimensions and requests a 544px square rendition from Google-hosted image assets when that variant syntax is available.
- Artwork rendering uses high filter quality in search rows, the mini-player, the full player, and lyrics header.
- Stream resolution chooses the highest measured-bitrate direct audio stream available from NewPipeExtractor, preferring Opus when measured bitrates tie.
- The player displays the resolved stream bitrate and codec when provided by the extractor.
- Existing online search-result queue, shuffle/repeat controls, Media3 playback service, and LRCLIB synced/plain lyrics remain.

## Audio quality limitation

This selects the best direct audio stream exposed by the upstream extractor. It does not create lossless audio. YouTube-delivered audio is compressed, and the available bitrate/codec depends on the source, account/service response, and current extraction support. A displayed bitrate is the extractor's reported stream metadata, not a guarantee of FLAC or studio-master quality. No upscaling or artificial enhancement is applied to audio.

## Artwork limitation

The app requests the largest thumbnail variant exposed by YouTube Music and asks Google-hosted image URLs for a 544px square rendition when supported. This cannot recover detail that is not present in the original source image.

## Unofficial service note

YouTube Music's InnerTube endpoints and YouTube media stream extraction are unofficial and may change or stop working. This app is not affiliated with YouTube or Google. Respect applicable service terms and copyright.

## Licensing

Keep all NewPipeExtractor license notices and comply with its GPL-3.0-or-later terms when distributing a combined build. Coil is Apache-2.0. Review all dependency licenses before redistribution.

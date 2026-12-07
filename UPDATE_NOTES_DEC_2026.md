# HerMusic update notes

This source update is based on the uploaded `HerMusic-Taylor-Home-Update(2).zip` project.

## Implemented in this source update

- Home song rows now render bundled Taylor Swift album artwork instead of text-only rows.
- Home has an always-visible Recently Played section. Tracks are added after the stream resolves and playback starts, and the latest 20 are stored in app preferences on the device.
- Home has quick artist search entries for Olivia Rodrigo, Sabrina Carpenter, and Gracie Abrams.
- Browse by collection now opens local Studio Albums, Official Live Albums, and The 2020s album grids instead of changing the search text to generic terms.
- Playlists now persist individual YouTube Music track metadata as well as legacy album IDs. Search results have a plus action to add a song to a playlist. Playlist detail supports play-all, play from a selected song, remove song, rename, and delete. Existing album-only playlists are retained.
- Queue navigation retains the selected playlist/search queue, ignores stale asynchronous stream resolutions, supports next/previous and shuffle, and advances automatically to the next queue item when a track ends. Repeat-all wraps the queue.

## Not included

- Offline saving of YouTube Music streams is not implemented. The current provider integration resolves online streams and does not provide authorization for permanent offline copies. A future offline feature should import audio files the user owns or use a provider-supported download API.
- Home editorial stream-count labels are unchanged and remain dated snapshots, not live figures.

## Build verification

A local compile could not be run in this environment because the Gradle wrapper attempted to download Gradle 9.6.0 from `services.gradle.org`, and DNS/network access was unavailable. Build on a machine with the wrapper distribution and dependencies available:

```bash
./gradlew clean :app:assembleDebug
```

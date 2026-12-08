# HerMusic full refresh – December 8, 2026

This is an updated source project based on the latest HerMusic archive available in the conversation Library. It preserves the existing HerMusic UI, catalogue artwork, YouTube Music search/playback, Spotify metadata connection, LRCLIB lyrics, local audio import, playlists, liked songs, recently played, waveform, equalizer and Media3 service.

New in this refresh:
- Direct HTTPS FLAC playback from a source the user is authorized to access.
- FLAC STREAMINFO inspection for sample rate, bit depth and channel count when byte-range access is available.
- Spotify matching improvements using ISRC, title, artist, album, duration and recording-version checks.
- Persistent playback-speed controls in the full player.

Reference code from YumaPlayer, BitChord and Metrolist was not copied. spotDL downloader code and Genius scraping were not added. See `FINAL_REPAIR_REPORT.md` for scope, known limitations and verification status.

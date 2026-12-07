# HerMusic player and settings update

- Settings includes an Equalizer action and Now Playing has a direct EQ shortcut.
- The equalizer uses the active Media3 audio-session ID and exposes available bands and Normal/Pop/Rock/Classical/Jazz presets.
- Bass boost and Virtualizer controls are shown only when supported by the device audio-effects provider.
- Autoplay Next and Listening History are persisted settings.
- Listening History off clears Recently Played and prevents new history entries.
- Profile name, appearance, accent, compact cards, cache clearing and local-storage information are available in Settings.
- The playback service uses explicit media/music audio attributes and persists audio-session changes through `Player.Listener`.

See `FINAL_REPAIR_REPORT.md` for the latest complete verification status and limits.

# Player and source defaults update — 8 Dec 2026

- Fresh installs now enable YouTube Music by default and leave Echo and Monochrome disabled until the user turns them on in Settings.
- Search result rows show the source name (YouTube Music, Echo, or Monochrome) while the section subtitle remains neutral.
- Replaced the microphone/Android Visualizer-dependent live waveform with a lightweight built-in waveform timeline styled after the supplied Waveform Music Player reference.
- Removed the live waveform permission prompt, waveform toggle, waveform style selector, and player sticker overlay/customisation strip for a cleaner Now Playing screen.
- Kept the existing seek slider, elapsed/total time, playback controls, lyrics, equalizer, and liked-song action.

Build verification: `./gradlew --offline --no-daemon :app:assembleDebug` could not start because the configured Gradle 9.6.0 distribution is not cached and this environment cannot resolve `services.gradle.org` (UnknownHostException). Source-level review and ZIP integrity checks only; no APK build or device installation is claimed.

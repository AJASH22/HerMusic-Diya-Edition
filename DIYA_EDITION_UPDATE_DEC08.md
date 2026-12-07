# HerMusic – Diya Edition update (December 8, 2026)

## Applied in source
- New installs now default to Light appearance; an existing saved appearance choice is preserved.
- Home's Taylor Swift hero portrait now uses the supplied concert portrait (`taylor_home_portrait.webp`) in that single portrait position.
- Supplied pink glitter Spotify-style logo replaces the launcher icon artwork at all standard Android density buckets.
- Now Playing has a lightweight animated waveform that moves more actively while playback is running.
- Added a player sticker picker; the selected Swiftie sticker appears as an overlay on the album artwork.
- Retained the existing Warm, Dark, AMOLED and Custom appearance options and existing About section credits/quotes/GitHub link.

## Verification limits
- ZIP structure and Android resource references were checked.
- This environment does not have the Android SDK/Gradle network access or a connected Android device, so an Android build and on-device visual/playback test were not run. Build and test on the Fedora machine before treating the APK as verified.

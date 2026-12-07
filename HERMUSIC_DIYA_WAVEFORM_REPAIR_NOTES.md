# HerMusic – Diya Edition + Full Player Waveform Repair

Merged from the Diya Edition Updated Source and Playback Audit/Waveform source.

## Preserved and combined
- Playback-audit source remains the base: streaming/playback service, queue navigation, playlists, Spotify metadata integration, audio-session visualizer, settings and existing screens.
- Diya Edition supplied Taylor Swift home portrait, pink glitter launcher artwork/adaptive launcher resources, and Swiftie player sticker assets are included.
- Light appearance is the default for new installs; a previously saved appearance selection is preserved. Warm, Dark, AMOLED and Custom modes remain.
- Player sticker selector is restored; selected sticker overlays the Now Playing artwork.

## Player visual redesign
- Reworked the live waveform into a soft-glow, rounded spectrum with a playback-position marker and a colour gradient.
- Added three selectable waveform palettes: Blush, Dream and Aurora. The selection is saved locally.
- Added subtle flowing ambient wave ribbons behind the full Now Playing screen; their colours follow the selected waveform palette and player theme.
- The waveform remains driven by Android's audio-session Visualizer capture, not a fabricated progress animation. It only reacts when a valid audio session is available and permission/device support allows it.

## Verification
- ZIP integrity and XML/resource references checked.
- Kotlin delimiter balance and drawable references checked.
- Android Kotlin compilation was attempted offline but Gradle had to download Gradle 9.6.0 and network access was unavailable (`UnknownHostException: services.gradle.org`). Therefore this source is not claimed as build-verified or device-tested. Run `./build_install_android.sh` on Fedora with Android SDK/network and an authorized phone to complete the build/install test.

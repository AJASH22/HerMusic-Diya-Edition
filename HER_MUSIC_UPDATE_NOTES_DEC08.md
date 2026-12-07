# HerMusic update – December 8, 2026

Changes applied to source:
- Added the uploaded Olivia Rodrigo and Sabrina Carpenter images as local artist portrait assets and use them in the Home artist browse row when Spotify profile images are unavailable.
- Removed the confusing daily-stream figure from the Most Played row; it now shows the lifetime total only.
- Added a working Privacy Details dialog in Settings.
- Added a persistent heart toggle to song rows, saving liked track IDs locally on the device.
- Changed the add-to-playlist affordance to a three-dot menu glyph; where the row exposes its add action, it opens the existing Add Song to Playlist flow.

Not yet resolved/verified:
- The Gracie Abrams image upload path was not available in the mounted files, so that local portrait was not added.
- Spotify connection still uses Spotify's own OAuth authorization; Google sign-in can only be used on Spotify's hosted sign-in page if Spotify offers it for the user's account. Google login cannot replace Spotify's authorization for Spotify metadata.
- The playlist import issue needs the exact error/steps to reproduce. Existing app import is for audio files, not importing Spotify playlists.
- No APK build or phone install was run in this environment because Android SDK/ADB are not configured here. Rebuild on the Fedora machine before installing.

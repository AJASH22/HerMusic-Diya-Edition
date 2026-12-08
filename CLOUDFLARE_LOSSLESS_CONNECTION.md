# HerMusic · Cloudflare Lossless Connection

The Echo Lossless Extension is configured as the default online lossless catalogue server for this build.

- Worker URL: `https://lossless-extension.lpr-hermusic-lossless.workers.dev`
- Search endpoint: `/search?q=<song-or-artist>&quality=LOSSLESS`
- Stream resolver: `/stream/<track-id>?quality=LOSSLESS`
- Health endpoint: `/health`

## App behaviour

- The server URL is prefilled automatically when no saved URL exists (or the saved value is blank).
- Lossless catalogue search results are placed before YouTube Music results when available.
- If the lossless server is temporarily unavailable, ordinary YouTube Music search remains available.
- Echo tracks are resolved to a secure HTTPS FLAC stream before Media3 playback.
- The URL is not a password or API secret. Do not put Cloudflare API tokens or `QOBUZ_ID_SECRET` in the Android app.

## Build and install

From the project root on Fedora:

```bash
./gradlew --no-daemon :app:testDebugUnitTest :app:assembleDebug
```

The build must complete successfully before installing the generated APK. The server deployment and Android app build are separate steps.

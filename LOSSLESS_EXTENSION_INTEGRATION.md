# HerMusic + Echo Lossless Extension integration

- HerMusic keeps YouTube Music as a fallback and Spotify as metadata integration.
- Lossless server results are added above YouTube Music results when a server URL is configured.
- Configure the HTTPS Cloudflare Workers URL in Settings → Lossless streaming server.
- The extension is deployed separately from the Android APK. The server's QOBUZ_ID_SECRET is generated locally by `setup_all.sh` and stored as a Cloudflare secret; it is never placed in the APK.
- The extension is GPL-3.0 licensed; its complete LICENSE is retained under `lossless-extension/LICENSE`. Review and comply with GPL-3.0 obligations when redistributing the server source.
- The extension depends on third-party upstream providers whose availability may change. It does not guarantee a subscription-backed official Qobuz/TIDAL API, and it does not implement TIDAL.
- First-time setup requires Node.js 22.12+, npm, Java, Android SDK, Cloudflare account/browser authorization, and an authorized Android device for automatic installation.

Run all setup from the project root with: `./setup_all.sh`

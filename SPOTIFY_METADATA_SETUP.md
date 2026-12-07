# Spotify metadata setup for HerMusic

HerMusic uses the official Spotify Web API for catalogue metadata only. Audio playback remains on the separately configured YouTube Music stream resolver or imported local audio. Spotify metadata does not provide audio playback or offline downloads.

## Connect Spotify

1. Open the Spotify Developer Dashboard: https://developer.spotify.com/dashboard
2. Create a Web API app and copy its **Client ID**.
3. In the app settings, add this Redirect URI: `http://127.0.0.1:4381`
4. In HerMusic, open **Settings → Spotify metadata**.
5. Paste the Client ID and tap **Connect Spotify**.
6. Sign in to Spotify and approve the connection in the browser. Return to HerMusic after the success page appears.

HerMusic uses Authorization Code with PKCE. The APK does not contain a Spotify client secret. Spotify permits dynamically assigned ports for loopback IP redirect URIs; `localhost` is not used.

## What uses Spotify metadata

- Search results: title, artist, album, duration, release date, ISRC and artwork enrichment when a reliable match is found.
- Home artist rows: Spotify artist portraits and catalogue song picks for Taylor Swift, Olivia Rodrigo, Sabrina Carpenter and Gracie Abrams when connected.
- Player and search cards: Spotify attribution/open links when a matched Spotify item exists.
- Saved listening data: the first 12 non-local saved tracks are rechecked against Spotify on app launch; other saved tracks retain cached metadata and are refreshed by the existing source metadata path.

Matching is conservative: a Spotify result is only applied when title and artist agree, with duration used as an additional signal. If there is no safe match or Spotify is unavailable, HerMusic keeps the existing source metadata.

## Why the Mornye `.sflx` package is not loaded directly

The registry's `spotify-web.sflx` is a Mornye JavaScript extension package. HerMusic is a native Kotlin Android app and does not embed the Mornye extension runtime. This project therefore calls Spotify's official Web API directly using PKCE instead of trying to execute an incompatible extension package.

## Build verification

Run from the project root:

```bash
./gradlew clean :app:testDebugUnitTest :app:assembleDebug
```

The source package was structurally checked here. A full Gradle build could not run in the build environment because `services.gradle.org` failed DNS resolution (`UnknownHostException`). Do not treat this ZIP as a verified APK until the command above succeeds and the app is tested on a device.

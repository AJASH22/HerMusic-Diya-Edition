# Build and install HerMusic on Fedora/Linux

This project ZIP contains the Spotify metadata integration as Kotlin source. It does **not** contain a prebuilt APK.

## 1. Requirements

- Android Studio or Android SDK installed, including the SDK Platform required by `compileSdk` in `app/build.gradle.kts` and Android SDK Platform-Tools.
- A working internet connection for the Gradle distribution and Maven/Google dependencies on the first build.
- A Java runtime compatible with the Gradle daemon configuration in `gradle/gradle-daemon-jvm.properties`.
- For phone installation: USB debugging enabled and the phone authorized on the computer.

Set the SDK path if it is not already set (adjust if your SDK is elsewhere):

```bash
export ANDROID_HOME="$HOME/Android/Sdk"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
export PATH="$ANDROID_HOME/platform-tools:$PATH"
```

## 2. Build, run unit tests, and install

From this project directory:

```bash
chmod +x build_install_android.sh
./build_install_android.sh
```

The script runs `clean`, `testDebugUnitTest`, and `assembleDebug`; then it installs and launches the debug APK on every connected, authorized device/emulator. Build output is saved to `build-install.log`.

APK output:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## 3. Enable Spotify metadata in the app

The Spotify integration is compiled into HerMusic, but Spotify catalogue requests require a one-time Spotify Developer Client ID and user authorization. Follow `SPOTIFY_METADATA_SETUP.md` and connect under **Settings → Spotify metadata**. The app does not need or contain a Spotify client secret. Spotify metadata supplies catalogue details and artwork; it does not supply audio playback or offline downloads.

## Important verification note

A successful Gradle build and APK installation verify compilation and installation, not every playback or screen interaction. Test those on the actual phone. If the script stops, share `build-install.log` so the first concrete build error can be fixed.

## One-command lossless setup

The complete lossless integration bundle includes `setup_all.sh`. From the extracted project root run:

```bash
chmod +x setup_all.sh && ./setup_all.sh
```

This installs and tests the Echo Lossless Extension dependencies, requests Cloudflare browser authorization if needed, generates and uploads the server signing secret, deploys the Worker, then runs Android unit tests/build and installs the APK if exactly one authorized device is connected. If multiple devices are connected, it asks which serial to use. After deployment, copy the printed `workers.dev` URL into HerMusic → Settings → Lossless streaming server. The server URL is not a secret; never paste Cloudflare tokens or passwords into the app.

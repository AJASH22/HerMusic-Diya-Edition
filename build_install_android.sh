#!/usr/bin/env bash
set -Eeuo pipefail

PROJECT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
cd "$PROJECT_DIR"

APP_ID="com.ajash.music"
APK="$PROJECT_DIR/app/build/outputs/apk/debug/app-debug.apk"
LOG="$PROJECT_DIR/build-install.log"

# Locate a standard Android SDK installation when ANDROID_HOME is not set.
if [[ -z "${ANDROID_HOME:-}" && -z "${ANDROID_SDK_ROOT:-}" ]]; then
  for candidate in "$HOME/Android/Sdk" "$HOME/Android/sdk" "/opt/android-sdk" "/usr/lib/android-sdk"; do
    if [[ -d "$candidate" ]]; then
      export ANDROID_HOME="$candidate"
      export ANDROID_SDK_ROOT="$candidate"
      break
    fi
  done
fi

if [[ -z "${ANDROID_HOME:-}" && -z "${ANDROID_SDK_ROOT:-}" ]]; then
  echo "ERROR: Android SDK not found. Set ANDROID_HOME to your SDK folder (usually ~/Android/Sdk)." >&2
  exit 2
fi

if [[ -n "${ANDROID_HOME:-}" && -z "${ANDROID_SDK_ROOT:-}" ]]; then
  export ANDROID_SDK_ROOT="$ANDROID_HOME"
elif [[ -n "${ANDROID_SDK_ROOT:-}" && -z "${ANDROID_HOME:-}" ]]; then
  export ANDROID_HOME="$ANDROID_SDK_ROOT"
fi

if ! command -v java >/dev/null 2>&1; then
  echo "ERROR: Java is not installed or is not on PATH." >&2
  exit 2
fi

printf 'Android SDK: %s\n' "$ANDROID_HOME"
printf 'Java: %s\n' "$(java -version 2>&1 | head -n 1)"
printf 'Running clean unit tests and debug APK build...\n'

# Keep a complete log while displaying build output live.
set +e
./gradlew --no-daemon clean :app:testDebugUnitTest :app:assembleDebug 2>&1 | tee "$LOG"
BUILD_STATUS=${PIPESTATUS[0]}
set -e
if [[ $BUILD_STATUS -ne 0 ]]; then
  echo "ERROR: Android build/tests failed. See: $LOG" >&2
  exit "$BUILD_STATUS"
fi

if [[ ! -s "$APK" ]]; then
  echo "ERROR: Gradle reported success but the expected APK is missing: $APK" >&2
  exit 3
fi

echo "BUILD SUCCESS: $APK"
if command -v sha256sum >/dev/null 2>&1; then
  sha256sum "$APK"
fi

ADB="$(command -v adb || true)"
if [[ -z "$ADB" && -x "$ANDROID_HOME/platform-tools/adb" ]]; then
  ADB="$ANDROID_HOME/platform-tools/adb"
fi
if [[ -z "$ADB" ]]; then
  echo "APK is built and ready, but adb is not installed. Install Android SDK Platform-Tools to install it on a phone."
  exit 0
fi

mapfile -t DEVICES < <("$ADB" devices | awk 'NR > 1 && $2 == "device" { print $1 }')
if [[ ${#DEVICES[@]} -eq 0 ]]; then
  echo "APK is built, but no authorized Android device/emulator is connected. Enable USB debugging, connect the phone, accept its prompt, then run this script again."
  exit 0
fi

SERIAL="${DEVICES[0]}"
if [[ ${#DEVICES[@]} -gt 1 ]]; then
  echo "More than one Android device/emulator is connected:"
  for serial in "${DEVICES[@]}"; do echo "  $serial"; done
  read -r -p "Enter the exact device serial to install HerMusic on: " SERIAL
  if [[ ! " ${DEVICES[*]} " =~ " ${SERIAL} " ]]; then
    echo "ERROR: The selected serial is not an authorized connected device." >&2
    exit 4
  fi
fi

echo "Installing on $SERIAL..."
"$ADB" -s "$SERIAL" install -r "$APK"
"$ADB" -s "$SERIAL" shell pm path "$APP_ID" >/dev/null
echo "Launching HerMusic on $SERIAL..."
"$ADB" -s "$SERIAL" shell monkey -p "$APP_ID" 1
echo "INSTALL SUCCESS: $SERIAL"

echo "Completed. Spotify metadata still needs the one-time Client ID + Spotify authorization described in SPOTIFY_METADATA_SETUP.md."

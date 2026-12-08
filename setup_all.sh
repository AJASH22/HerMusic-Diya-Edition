#!/usr/bin/env bash
set -Eeuo pipefail
ROOT="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
EXT="$ROOT/lossless-extension"
APP_ID="com.ajash.music"

need() { command -v "$1" >/dev/null 2>&1 || { echo "Missing prerequisite: $1" >&2; exit 2; }; }
need node; need npm; need java; need openssl
node -e 'const v=process.versions.node.split(".").map(Number); if(v[0]<22 || (v[0]===22 && v[1]<12)){console.error("Node.js 22.12+ is required");process.exit(1)}'

if [[ -z "${ANDROID_HOME:-}" && -z "${ANDROID_SDK_ROOT:-}" ]]; then
  for candidate in "$HOME/Android/Sdk" "$HOME/Android/sdk" "/opt/android-sdk" "/usr/lib/android-sdk"; do
    if [[ -d "$candidate" ]]; then export ANDROID_HOME="$candidate" ANDROID_SDK_ROOT="$candidate"; break; fi
  done
fi
if [[ -z "${ANDROID_HOME:-}" && -z "${ANDROID_SDK_ROOT:-}" ]]; then
  echo "Android SDK not found. Install Android Studio/SDK or set ANDROID_HOME." >&2; exit 2
fi
export ANDROID_HOME="${ANDROID_HOME:-$ANDROID_SDK_ROOT}"
export ANDROID_SDK_ROOT="${ANDROID_SDK_ROOT:-$ANDROID_HOME}"

cd "$EXT"
echo "[1/4] Installing lossless server dependencies..."
npm ci
npm test
npm run build
if ! npx wrangler whoami >/dev/null 2>&1; then
  echo "[2/4] Cloudflare login: approve the browser prompt..."
  npx wrangler login
else
  echo "[2/4] Cloudflare account already authenticated."
fi
SECRET="$(openssl rand -hex 32)"
printf '%s' "$SECRET" | npx wrangler secret put QOBUZ_ID_SECRET
unset SECRET
echo "[3/4] Deploying lossless server..."
DEPLOY_LOG="$ROOT/lossless-deploy.log"
npm run deploy:cf 2>&1 | tee "$DEPLOY_LOG"
SERVER_URL="$(grep -Eo 'https://[A-Za-z0-9.-]+\.workers\.dev' "$DEPLOY_LOG" | tail -n1 || true)"
if [[ -n "$SERVER_URL" ]]; then
  echo
  echo "Lossless server deployed: $SERVER_URL"
  echo "Open HerMusic → Settings → Lossless streaming server and paste this URL:"
  echo "$SERVER_URL"
else
  echo "Copy the workers.dev URL printed above into HerMusic → Settings → Lossless streaming server."
fi

cd "$ROOT"
echo "[4/4] Running Android tests and building HerMusic..."
./gradlew --no-daemon :app:testDebugUnitTest :app:assembleDebug
APK="$ROOT/app/build/outputs/apk/debug/app-debug.apk"
test -s "$APK"
echo "APK ready: $APK"
if command -v adb >/dev/null 2>&1; then
  mapfile -t DEVICES < <(adb devices | awk 'NR>1 && $2=="device" {print $1}')
  if [[ ${#DEVICES[@]} -eq 1 ]]; then
    adb -s "${DEVICES[0]}" install -r "$APK"
    adb -s "${DEVICES[0]}" shell monkey -p "$APP_ID" 1
  elif [[ ${#DEVICES[@]} -gt 1 ]]; then
    printf 'Connected devices:\n'; printf '  %s\n' "${DEVICES[@]}"
    read -r -p 'Enter the exact device serial to install on: ' SERIAL
    [[ " ${DEVICES[*]} " == *" $SERIAL "* ]] || { echo "Invalid device serial" >&2; exit 4; }
    adb -s "$SERIAL" install -r "$APK"
    adb -s "$SERIAL" shell monkey -p "$APP_ID" 1
  else
    echo "No authorized Android device found; APK was built but not installed."
  fi
else
  echo "adb not found; APK was built but not installed."
fi

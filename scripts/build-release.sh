#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
: "${NAH_KEYSTORE:?Set absolute path of original PKCS12 keystore}"
: "${NAH_STORE_PASSWORD:?Set keystore password}"
: "${ANDROID_HOME:?Set Android SDK path}"
export NAH_KEYSTORE NAH_STORE_PASSWORD
gradle --no-daemon :app:assembleRelease
BT="$ANDROID_HOME/build-tools/35.0.0"
python3 scripts/release_manifest.py app/build/outputs/apk/release/app-release.apk release "$BT/aapt" "$BT/apksigner"

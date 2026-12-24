#!/usr/bin/env bash
# Builds build/TaskManager.apk. Tested on Ubuntu 24.04.
set -euo pipefail
cd "$(dirname "$0")"

ANDROID_JAR="${ANDROID_JAR:-/usr/lib/android-sdk/platforms/android-23/android.jar}"
# Without your own key, a local development key is generated (never commit it).
KEYSTORE="${KEYSTORE:-debug.keystore}"
KEYSTORE_PASS="${KEYSTORE_PASS:-android}"
KEY_ALIAS="${KEY_ALIAS:-androiddebugkey}"

rm -rf build && mkdir -p build/classes
javac --release 8 -Xlint:-options -encoding utf-8 -cp "$ANDROID_JAR" -d build/classes app/src/com/mada/tasks/*.java
dalvik-exchange --dex --output=build/classes.dex build/classes
aapt package -f -M app/AndroidManifest.xml -S app/res -A app/assets -I "$ANDROID_JAR" -F build/unsigned.apk
(cd build && zip -qj unsigned.apk classes.dex)
zipalign -f 4 build/unsigned.apk build/aligned.apk

if [ ! -f "$KEYSTORE" ]; then
  keytool -genkeypair -keystore "$KEYSTORE" -storepass "$KEYSTORE_PASS" -keypass "$KEYSTORE_PASS" \
    -alias "$KEY_ALIAS" -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug"
fi
apksigner sign --ks "$KEYSTORE" --ks-key-alias "$KEY_ALIAS" --ks-pass "pass:$KEYSTORE_PASS" \
  --out build/TaskManager.apk build/aligned.apk
apksigner verify build/TaskManager.apk
echo "Built build/TaskManager.apk"

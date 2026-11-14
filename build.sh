#!/bin/bash
# Builds, signs, and (optionally) installs the launcher without Gradle.
# Requires: `brew install --cask android-commandlinetools`, then
#   sdkmanager "platforms;android-30" "build-tools;34.0.0" "platform-tools"
set -e

ANDROID_HOME="${ANDROID_HOME:-/opt/homebrew/share/android-commandlinetools}"
BT="$ANDROID_HOME/build-tools/34.0.0"
PLATFORM="$ANDROID_HOME/platforms/android-30/android.jar"
cd "$(dirname "$0")"

rm -rf build
mkdir -p build/gen build/classes keystore

"$BT/aapt2" compile --dir res -o build/compiled.zip
"$BT/aapt2" link -o build/base.apk --manifest AndroidManifest.xml -I "$PLATFORM" --java build/gen build/compiled.zip

javac -d build/classes -cp "$PLATFORM" --release 17 -parameters \
  $(find build/gen -name "*.java") src/com/cleanyourtv/launcher/MainActivity.java

"$BT/d8" --release --lib "$PLATFORM" --output build $(find build/classes -name "*.class")

cp build/base.apk build/launcher-unsigned.apk
(cd build && zip -j launcher-unsigned.apk classes.dex)
"$BT/zipalign" -f -p 4 build/launcher-unsigned.apk build/launcher-aligned.apk

# Kept outside build/ so `rm -rf build` above never destroys it — a new
# keystore would make the APK unable to update over the one already
# installed on the TV (signatures must match for `adb install -r`).
if [ ! -f keystore/debug.keystore ]; then
  keytool -genkeypair -v -keystore keystore/debug.keystore -storepass android -keypass android \
    -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=CleanYourTV Launcher, OU=Dev, O=Dev, L=Dev, S=Dev, C=US"
fi

"$BT/apksigner" sign --ks keystore/debug.keystore --ks-pass pass:android --key-pass pass:android \
  --out build/launcher-signed.apk build/launcher-aligned.apk

echo "Built: build/launcher-signed.apk"

if [ -n "$1" ]; then
  adb -s "$1" install -r build/launcher-signed.apk
  echo "Installed on $1"
fi

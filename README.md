# cleanyourtv-launcher

Minimal Android TV home-screen launcher built for a SmartTech Apollo Premium 4K
(Android 11, `marina`), as part of debloating it per
[cleanyourtv's PROMPT.md](https://github.com/Gathin23/cleanyourtv/blob/main/PROMPT.md).

Pitch-black background, frosted pill buttons (Inputs / Wi-Fi / Settings) top-right,
greeting + clock + date top-left, and a fixed, non-scrolling grid of apps.

## Apps shown

Edit `GRID_PACKAGES` in `src/com/cleanyourtv/launcher/MainActivity.java` to change
which apps appear, and in what order. Currently: YouTube, Settings, Termux.

## Build

No Gradle — built directly with the Android SDK command-line tools
(`aapt2`, `javac`, `d8`, `zipalign`, `apksigner`):

```
./build.sh                      # build only, output at build/launcher-signed.apk
./build.sh <device-ip>:5555     # build and install over adb
```

Requires the Android SDK command-line tools:

```
brew install --cask android-commandlinetools
sdkmanager "platforms;android-30" "build-tools;34.0.0" "platform-tools"
```

## Installing as the device's Home app

```
adb -s <device> shell pm disable-user --user 0 <stock-launcher-package>
adb -s <device> shell cmd package set-home-activity com.cleanyourtv.launcher/.MainActivity
```

# cleanyourtv-launcher

Minimal Android TV home-screen launcher built for a SmartTech Apollo Premium 4K
(Android 11, `marina`), as part of debloating it per
[cleanyourtv's PROMPT.md](https://github.com/Gathin23/cleanyourtv/blob/main/PROMPT.md).

Pitch-black background, frosted pill buttons (Inputs / Wi-Fi / Settings) top-right,
greeting + clock + date top-left, and a fixed, non-scrolling grid of apps.

## Apps shown

Select from the grid itself: the last tile, "Add apps", opens a full-screen list of
every launcher-eligible app on the device. Checking a row adds it to the grid, in the
order you checked it; unchecking removes it. This is stored on-device (`AppConfig`,
backed by `SharedPreferences`) and survives app updates. On first run, before anything's
been picked, it defaults to `AppConfig.DEFAULT_PACKAGES` (YouTube, Settings, Termux).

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
./install-as-home.sh <device-serial-or-host:port>
```

Builds, installs, auto-detects whatever app is currently Home, disables it, and sets
this launcher as Home instead — one command, specify the target and run it. `<target>`
is anything `adb -s` accepts: a USB serial, a serial from `adb devices` for an
already-`adb connect`ed device, or a bare `host:port` for network adb directly.

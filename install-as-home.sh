#!/bin/bash
# Builds, installs, and sets this launcher as the device's Home app in one step.
# Auto-detects whatever is currently Home, disables it, then switches to us.
#
# Usage: ./install-as-home.sh <target>
#   <target> is anything `adb -s` accepts: a device serial from `adb devices`
#   (USB, or already `adb connect`ed) or a bare host:port for network adb
#   (adb -s host:port works directly, no separate `adb connect` needed).
set -e

TARGET="$1"
PACKAGE="com.cleanyourtv.launcher"
HOME_ACTIVITY="$PACKAGE/.MainActivity"

if [ -z "$TARGET" ]; then
  echo "Usage: ./install-as-home.sh <device-serial-or-host:port>" >&2
  exit 1
fi

cd "$(dirname "$0")"

echo "Building and installing on $TARGET..."
./build.sh "$TARGET"

echo "Detecting current Home app..."
CURRENT_HOME=$(adb -s "$TARGET" shell cmd package resolve-activity --brief \
  -c android.intent.category.HOME -a android.intent.action.MAIN | tail -n1 | tr -d '\r')
CURRENT_PACKAGE="${CURRENT_HOME%%/*}"

if [ -z "$CURRENT_PACKAGE" ] || [ "$CURRENT_PACKAGE" = "No" ]; then
  echo "Couldn't detect the current Home app; leaving it alone. ($CURRENT_HOME)" >&2
elif [ "$CURRENT_PACKAGE" = "$PACKAGE" ]; then
  echo "Already Home; nothing to disable."
else
  echo "Disabling current Home app ($CURRENT_PACKAGE)..."
  adb -s "$TARGET" shell pm disable-user --user 0 "$CURRENT_PACKAGE"
fi

echo "Setting $HOME_ACTIVITY as Home..."
adb -s "$TARGET" shell cmd package set-home-activity "$HOME_ACTIVITY"

echo "Done."

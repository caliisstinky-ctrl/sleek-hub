#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
echo "Sleek Wear setup"
echo "Need: JDK 17 (JAVA_HOME), Android SDK with build-tools 34.0.0 + platform android-34 (ANDROID_SDK)."
echo "Defaults: JAVA_HOME=\$HOME/workspace/jdk/current ANDROID_SDK=\$HOME/workspace/android-sdk"
if [ ! -f assets/fonts/poppins_regular.ttf ]; then
  echo "Missing assets/fonts/poppins_regular.ttf — add Poppins Regular (OFL, see assets/Poppins-OFL.txt) before building."
fi
chmod +x build.sh
echo "Then run ./build.sh"

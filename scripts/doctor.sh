set -euo pipefail

uname -sm
printf 'Android SDK: %s\nGradle home: %s\nAVD home: %s\n' \
    "$ANDROID_HOME" "$GRADLE_USER_HOME" "$ANDROID_AVD_HOME"
java -version
adb version
# The emulator and build tools ship different versions of libc++.
export LD_LIBRARY_PATH="$ANDROID_HOME/emulator/lib64${LD_LIBRARY_PATH:+:$LD_LIBRARY_PATH}"
emulator -version
test -r "$ANDROID_HOME/platforms/android-35/android.jar"
test -x "$ANDROID_HOME/build-tools/35.0.0/aapt2"
test -r "$ANDROID_HOME/system-images/android-35/default/x86_64/system.img"
if [[ -n "${DISPLAY:-}" ]]; then
    printf 'Display: X11/XWayland\n'
else
    printf 'Display: headless\n'
fi

if ! emulator -accel-check; then
    printf 'Hardware acceleration unavailable. Builds can still run; avd-start --software opts into a slower boot.\n' >&2
fi

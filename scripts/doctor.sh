set -euo pipefail

uname -sm
printf 'Android SDK: %s\nGradle home: %s\n' "$ANDROID_HOME" "$GRADLE_USER_HOME"
java -version
adb version
test -r "$ANDROID_HOME/platforms/android-35/android.jar"
test -x "$ANDROID_HOME/build-tools/35.0.0/aapt2"

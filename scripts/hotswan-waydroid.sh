cd "$DEVENV_ROOT" || exit

usage() {
    printf 'Usage: hotswan-waydroid launch | doctor | reload [source ...] | watch\n' >&2
    exit 2
}

mode=${1:-}
case "$mode" in
    launch|doctor|watch) [[ $# == 1 ]] || usage ;;
    reload)
        for source in "${@:2}"; do
            [[ "$source" != -* && -f "$source" ]] || usage
        done
        ;;
    *) usage ;;
esac
shift

unset ADB_SERVER_SOCKET ANDROID_ADB_SERVER_ADDRESS ANDROID_ADB_SERVER_PORT
serial=$(007droid-waydroid check)
export ANDROID_SERIAL="$serial"

app=de.tillr.droid007.hotswan
gradle_property=-PenableHotSwan=true
# Keep the instrumented build's task history separate from the normal APK.
gradle_cache="--project-cache-dir=$DEVENV_ROOT/.gradle/hotswan"
# On Waydroid, run-as can fail to read HotSwan's private port file.
# Without --app, the CLI can find the loopback listener and verify its package.
cli_args=(--device "$serial" --gradle-arg="$gradle_property" --gradle-arg="$gradle_cache" --no-color)

if [[ "$mode" == launch ]]; then
    ./gradlew :app:assembleDebug "$gradle_property" "$gradle_cache"
    adb -s "$serial" install -r app/build-hotswan/outputs/apk/debug/app-debug.apk
    launch=$(timeout 20s adb -s "$serial" shell am start -W -n "$app/dev.droid007.MainActivity")
    printf '%s\n' "$launch"
    grep -Eq '^Status: ok[[:space:]]*$' <<<"$launch"
    mode=doctor
fi

exec hotswan "$mode" "${cli_args[@]}" "$@"

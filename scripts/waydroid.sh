export LC_ALL=C
unset ADB_SERVER_SOCKET ANDROID_ADB_SERVER_ADDRESS ANDROID_ADB_SERVER_PORT

mode=$1
app=de.tillr.droid007
apk="$DEVENV_ROOT/app/build/outputs/apk/debug/app-debug.apk"

fail() {
    printf '%s\n' "$*" >&2
    exit 1
}

if [[ "$mode" == deploy && ! -s "$apk" ]]; then
    fail 'Debug APK is missing. Run build-debug first.'
fi

status=$(timeout 8s waydroid status) || fail 'Could not query local Waydroid.'
printf '%s\n' "$status" >&2
if ! grep -Eq '^Session:[[:space:]]+RUNNING$' <<<"$status"; then
    fail 'Start the local Waydroid session before using ADB.'
fi
if ! grep -Eq '^Container:[[:space:]]+RUNNING$' <<<"$status"; then
    fail 'Waydroid is not running. If frozen, bring the Waydroid UI or project app to the foreground.'
fi

ip=$(awk '/^IP address:/ {print $NF}' <<<"$status")
if [[ ! "$ip" =~ ^([0-9]{1,3}\.){3}[0-9]{1,3}$ ]] ||
    ! ip -o route get "$ip" | grep -Eq '(^|[[:space:]])dev waydroid0([[:space:]]|$)'; then
    fail 'Waydroid did not report an IPv4 address on the local waydroid0 bridge.'
fi
serial="$ip:5555"

device() {
    adb -s "$serial" "$@"
}

cleanup_screenshot() {
    if [[ -n "$shot" ]]; then
        rm -f -- "$shot" || true
    fi
    timeout --kill-after=1s 5s adb -s "$serial" shell rm -f "$remote" >/dev/null 2>&1 || true
}

if [[ "$(timeout 5s adb -s "$serial" get-state 2>/dev/null)" != device ]]; then
    timeout 8s adb connect "$serial" >&2 || true
    timeout 8s adb -s "$serial" wait-for-device ||
        fail "ADB did not authorize $serial in time. Check Android's debugging authorization."
fi
product=$(timeout 5s adb -s "$serial" shell getprop ro.product.device | tr -d '\r')
[[ "$product" == waydroid_* ]] || fail "ADB target $serial did not identify itself as Waydroid."
boot=$(timeout 5s adb -s "$serial" shell getprop sys.boot_completed | tr -d '\r')
[[ "$boot" == 1 ]] || fail "Android on $serial has not finished booting."
printf 'Waydroid ready: %s (%s)\n' "$serial" "$product" >&2

case "$mode" in
    check)
        printf '%s\n' "$serial"
        ;;
    deploy)
        device install -r "$apk"
        launch=$(timeout 20s adb -s "$serial" shell am start -W -n "$app/.MainActivity")
        printf '%s\n' "$launch"
        grep -Eq '^Status: ok[[:space:]]*$' <<<"$launch" || fail 'Could not launch the debug activity.'
        ;;
    shot)
        remote="/data/local/tmp/007droid-shot-$$.xml"
        shot=
        trap cleanup_screenshot EXIT
        timeout 15s adb -s "$serial" shell uiautomator dump "$remote" >&2
        hierarchy=$(timeout 5s adb -s "$serial" exec-out cat "$remote")
        [[ "$hierarchy" == *"package=\"$app\""* ]] ||
            fail '007droid is not visible. Foreground the debug app before taking a screenshot.'

        mkdir -p "$DEVENV_ROOT/screenshots"
        shot=$(mktemp --suffix=.png "$DEVENV_ROOT/screenshots/waydroid-XXXXXX")
        timeout 10s adb -s "$serial" exec-out screencap -p >"$shot"
        [[ "$(od -An -tx1 -N8 "$shot" | tr -d ' \n')" == 89504e470d0a1a0a ]] ||
            fail 'ADB did not return a PNG screenshot.'
        printf '%s\n' "$shot"
        shot=
        ;;
    *)
        fail "Unknown Waydroid operation: $mode"
        ;;
esac

#!/usr/bin/env bash
# Facilitator-only collection of the app's allowlisted debug accessibility trace.
set -euo pipefail

usage() {
    echo "usage: $0 SERIAL start|finish SESSION" >&2
    exit 2
}

serial=${1:-}
command=${2:-}
session=${3:-}
[[ $# == 3 && $serial =~ ^[A-Za-z0-9._:-]+$ && $session =~ ^[A-Za-z0-9_-]+$ ]] || usage
[[ $command == start || $command == finish ]] || usage

app_config=${ANDROID_APP_CONFIG:-"${DEVENV_ROOT:-$PWD}/config/android-app.env"}
[[ -r "$app_config" ]] || {
    printf 'Could not read Android app config: %s\n' "$app_config" >&2
    exit 1
}
# The app config is a trusted local shell env file.
# shellcheck disable=SC1090
source "$app_config"
package=${ANDROID_APP_PACKAGE:-}
[[ $package =~ ^[A-Za-z0-9._]+$ ]] || {
    echo 'Invalid Android app package in config.' >&2
    exit 1
}

android() { adb -s "$serial" "$@"; }
[[ $(android shell getprop ro.product.brand) == waydroid ]] || {
    echo 'Accessibility trace is limited to disposable Waydroid guests.' >&2
    exit 1
}

output=${ANDROID_A11Y_TRACE_OUTPUT_DIR:-"${DEVENV_ROOT:-$PWD}/build/facilitator-a11y"}
dir="$output/$session"
component="$package/dev.droid007.DebugFixtureInitializer"
device_trace="/sdcard/Android/data/$package/files/facilitator-a11y/facilitator-a11y-trace.ndjson"
start_action='dev.droid007.action.START_A11Y_TRACE'
export_action='dev.droid007.action.EXPORT_A11Y_TRACE'
clear_action='dev.droid007.action.CLEAR_A11Y_TRACE'

clear_device_trace() {
    android shell run-as "$package" rm -f "files/debug-screenshot-fixture-result" >/dev/null 2>&1 || return 1
    result=$(android shell am start -W -n "$component" -a "$clear_action" 2>&1) || return 1
    grep -q '^Status: ok' <<<"$result" || return 1
    [[ $(android shell run-as "$package" cat "files/debug-screenshot-fixture-result" 2>/dev/null || true) == initialized ]]
}

if [[ $command == start ]]; then
    mkdir -p "$output"
    chmod 700 "$output"
    mkdir "$dir"
    chmod 700 "$dir"
    start_attempted=0
    cleanup_failed_start() {
        status=$?
        trap - EXIT
        if [[ $status != 0 ]]; then
            if [[ $start_attempted == 0 ]]; then
                rm -f "$dir/device"
            elif clear_device_trace; then
                rm -f "$dir/device"
            else
                echo 'Could not clear trace data after failed start; session marker retained for retry.' >&2
            fi
        fi
        exit "$status"
    }
    trap cleanup_failed_start EXIT
    (umask 077; printf '%s\n' "$serial" > "$dir/device")
    android shell run-as "$package" rm -f "files/debug-screenshot-fixture-result"
    start_attempted=1
    result=$(android shell am start -W -n "$component" -a "$start_action" 2>&1)
    grep -q '^Status: ok' <<<"$result" || {
        printf 'Could not start debug trace action: %s\n' "$result" >&2
        exit 1
    }
    initialized=$(android shell run-as "$package" cat "files/debug-screenshot-fixture-result" 2>/dev/null || true)
    [[ $initialized == initialized ]] || {
        printf 'Trace initialization failed; app result was: %s\n' "${initialized:-missing}" >&2
        exit 1
    }
    trap - EXIT
    echo "Facilitator trace enabled for this fresh session; keep this tool and its output facilitator-only."
    exit 0
fi

[[ -d $dir && -f $dir/device && $(<"$dir/device") == "$serial" ]] || {
    echo 'No matching facilitator session; use a fresh session name and device.' >&2
    exit 1
}
tmp="$dir/trace.ndjson.tmp"
cleanup() {
    status=$?
    trap - EXIT
    if clear_device_trace; then
        rm -f "$dir/device"
    else
        echo 'Could not clear trace data on the device; session marker retained for retry.' >&2
        [[ $status != 0 ]] || status=1
    fi
    rm -f "$tmp"
    exit "$status"
}
trap cleanup EXIT
result=$(android shell am start -W -n "$component" -a "$export_action" 2>&1)
grep -q '^Status: ok' <<<"$result" || {
    printf 'Could not export debug trace: %s\n' "$result" >&2
    exit 1
}
android pull "$device_trace" "$tmp" >/dev/null
chmod 600 "$tmp"
mv "$tmp" "$dir/trace.ndjson"
if [[ -s "$dir/trace.ndjson" ]]; then
    echo "Facilitator trace saved privately at $dir/trace.ndjson"
else
    echo "No app events were captured; empty trace saved privately at $dir/trace.ndjson" >&2
    exit 1
fi

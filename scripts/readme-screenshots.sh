#!/usr/bin/env bash
set -euo pipefail

root=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)
cd "$root"

apk="app/build/outputs/apk/debug/app-debug.apk"
package="de.tillr.droid007"
activity="$package/dev.droid007.MainActivity"
fixture_activity="$package/dev.droid007.DebugFixtureInitializer"

if [[ "${1:-}" != capture ]]; then
    ./gradlew :app:assembleDebug
    bash .agents/skills/android-dev-kit/scripts/waydroid-phone.sh primary bash scripts/readme-screenshots.sh capture
    exit
fi

serial=${ANDROID_SERIAL:-}
if [[ -z "$serial" ]]; then
    if command -v waydroid-check >/dev/null 2>&1; then
        serial=$(waydroid-check)
    else
        mapfile -t devices < <(adb devices | awk 'NR > 1 && $2 == "device" { print $1 }')
        if (( ${#devices[@]} != 1 )); then
            echo "Expected one connected Android device, found ${#devices[@]}. Set ANDROID_SERIAL to select one." >&2
            exit 1
        fi
        serial=${devices[0]}
    fi
fi
[[ -s "$apk" ]] || { echo "Debug APK is missing: $apk" >&2; exit 1; }

device() {
    adb -s "$serial" "$@"
}

remote="/data/local/tmp/007droid-readme-screenshots-$$.xml"
temporary=
cleanup() {
    if [[ -n "$temporary" ]]; then
        rm -f -- "$temporary"
    fi
    device shell rm -f "$remote" >/dev/null 2>&1 || true
}
trap cleanup EXIT

device install -r "$apk"
device shell am force-stop "$package"
device shell run-as "$package" rm -f files/debug-screenshot-fixture-result
device shell am start -W -a dev.droid007.action.INITIALIZE_DEBUG_DEMO -n "$fixture_activity"
fixture_result=$(device shell run-as "$package" cat files/debug-screenshot-fixture-result | tr -d '\r')
if [[ "$fixture_result" != initialized ]]; then
    echo "Screenshot fixture initialization failed; refusing to capture app data." >&2
    exit 1
fi
device shell am start -W -n "$activity"

hierarchy() {
    device shell uiautomator dump "$remote" >/dev/null
    device exec-out cat "$remote" | tr -d '\r'
}

tap_node() {
    local attribute=$1
    local value=$2
    local xml node bounds x1 y1 x2 y2 x y
    xml=$(hierarchy)
    [[ "$xml" == *"package=\"$package\""* ]] || {
        echo "007droid is not visible on $serial." >&2
        exit 1
    }
    node=$(grep -oE '<node[^>]*>' <<<"$xml" | grep -F "$attribute=\"$value\"" | tail -n 1 || true)
    [[ -n "$node" ]] || {
        echo "Could not find UI node $attribute=\"$value\"." >&2
        exit 1
    }
    bounds=$(sed -n 's/.*bounds="\([^"]*\)".*/\1/p' <<<"$node")
    [[ "$bounds" =~ ^\[([0-9]+),([0-9]+)\]\[([0-9]+),([0-9]+)\]$ ]] || {
        echo "Could not read bounds for $attribute=\"$value\": $bounds" >&2
        exit 1
    }
    x1=${BASH_REMATCH[1]}
    y1=${BASH_REMATCH[2]}
    x2=${BASH_REMATCH[3]}
    y2=${BASH_REMATCH[4]}
    x=$(( (x1 + x2) / 2 ))
    y=$(( (y1 + y2) / 2 ))
    device shell input tap "$x" "$y"
    sleep 0.25
}

capture_page() {
    local name=$1
    local destination="docs/screenshots/readme-${name}.png"
    mkdir -p docs/screenshots
    temporary="${destination}.tmp"
    device exec-out screencap -p >"$temporary"
    [[ "$(od -An -tx1 -N8 "$temporary" | tr -d ' \n')" == 89504e470d0a1a0a ]] || {
        echo "ADB did not return a valid PNG for $name." >&2
        exit 1
    }
    mv -- "$temporary" "$destination"
    temporary=
    printf '%s\n' "$destination"
}

tap_node content-desc "Global menu"
tap_node text "Light color scheme"
tap_node text "SSH keys"
capture_page keys
tap_node text "Machines"
capture_page machines
tap_node text "Activity"
capture_page activity

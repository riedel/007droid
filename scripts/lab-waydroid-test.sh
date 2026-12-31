#!/usr/bin/env bash
set -euo pipefail
unset ADB_SERVER_SOCKET ANDROID_ADB_SERVER_ADDRESS ANDROID_ADB_SERVER_PORT

app=de.tillr.droid007.enrollment
serial=$(waydroid-check)
remote="/data/local/tmp/007droid-transport-$$.xml"
mapped=
request_pid=
lab-up
cleanup() {
    if [[ -n "$request_pid" ]]; then
        kill "$request_pid" 2>/dev/null || true
        wait "$request_pid" 2>/dev/null || true
    fi
    adb -s "$serial" shell am force-stop "$app" >/dev/null 2>&1 || true
    adb -s "$serial" shell rm -f "$remote" >/dev/null 2>&1 || true
    if [[ -n "$mapped" ]]; then
        adb -s "$serial" reverse --remove "tcp:$mapped"
    fi
    lab-down
}
trap cleanup EXIT

read -r dir < "$DEVENV_STATE/ssh-lab.path"
read -r workstation target < "$dir/ports"
fingerprint=$(ssh-keygen -lf "$dir/workstation.host.pub" | awk '{print $2}')
target_fingerprint=$(ssh-keygen -lf "$dir/target.host.pub" | awk '{print $2}')
hop_fingerprint=$(ssh-keygen -lf "$dir/workstation.host.pub" | awk '{print $2}')
adb -s "$serial" reverse --no-rebind "tcp:$workstation" "tcp:$workstation"
mapped=$workstation
adb -s "$serial" install -r app/build-enrollment/outputs/apk/debug/app-debug.apk

start_app() {
    local pinned=${1:-$fingerprint}
    adb -s "$serial" shell am force-stop "$app"
    adb -s "$serial" shell am start -W -n "$app/dev.droid007.lab.LabActivity" \
        --ei port "$workstation" --es username "$(id -un)" --es fingerprint "$pinned" \
        --es socket "$dir/android.sock" --es targetHostKey "$(cut -d' ' -f2 "$dir/target.host.pub")" \
        --es hopHostKey "$(cut -d' ' -f2 "$dir/workstation.host.pub")"
}

tree() {
    timeout 15s adb -s "$serial" shell uiautomator dump "$remote" >&2
    timeout 5s adb -s "$serial" exec-out cat "$remote"
}

tap() {
    local node
    node=$(tr '<' '\n' <<< "$1" | grep -F "text=\"$2\"")
    [[ "$node" =~ bounds=\"\[([0-9]+),([0-9]+)\]\[([0-9]+),([0-9]+)\]\" ]]
    adb -s "$serial" shell input tap \
        "$(( (BASH_REMATCH[1] + BASH_REMATCH[3]) / 2 ))" "$(( (BASH_REMATCH[2] + BASH_REMATCH[4]) / 2 ))"
}

start_app SHA256:incorrect-fixture-pin
adb -s "$serial" pull "/sdcard/Android/data/$app/files/transport.pub" "$dir/android-transport.pub"
key=$(< "$dir/android-transport.pub")
[[ "$key" =~ ^ecdsa-sha2-nistp256[[:space:]][A-Za-z0-9+/=]+$ ]]
printf 'restrict,port-forwarding %s\n' "$key" >> "$dir/workstation.authorized"
tap "$(tree)" "Connect lab tunnel"
for i in {1..40}; do
    snapshot=$(tree)
    if grep -Fq 'Lab connection failed' <<< "$snapshot"; then
        break
    fi
    sleep .15
done
grep -Fq 'Lab connection failed' <<< "$snapshot"
[[ ! -S "$dir/android.sock" ]]
printf 'Mismatched workstation host-key pin rejected before mounting a socket.\n'

start_app
adb -s "$serial" pull "/sdcard/Android/data/$app/files/transport.pub" "$dir/android-transport.pub"
key=$(< "$dir/android-transport.pub")
[[ "$key" =~ ^ecdsa-sha2-nistp256[[:space:]][A-Za-z0-9+/=]+$ ]]
printf 'restrict,port-forwarding %s\n' "$key" >> "$dir/workstation.authorized"
tap "$(tree)" "Connect lab tunnel"

for i in {1..60}; do
    [[ ! -S "$dir/android.sock" ]] || break
    sleep .15
done
if [[ ! -S "$dir/android.sock" ]]; then
    tree | grep -oE 'text="[^"]+"'
    tail -10 "$dir/workstation.log"
    adb -s "$serial" logcat -d --pid "$(adb -s "$serial" shell pidof "$app")" -s 007droidLab
    exit 1
fi

[[ "$(stat -c %a "$dir/android.sock")" == 600 ]]
exit_code=0
response=$(SSH_AUTH_SOCK="$dir/android.sock" timeout 8s ssh-add -l 2>&1) || exit_code=$?
printf 'Stock agent client: %s\n' "$response"
[[ "$exit_code" == 1 && "$response" == 'The agent has no identities.' ]]
adb -s "$serial" pull "/sdcard/Android/data/$app/files/signing.pub" "$dir/android-signing.pub"
key=$(< "$dir/android-signing.pub")
[[ "$key" =~ ^ecdsa-sha2-nistp256[[:space:]][A-Za-z0-9+/=]+$ ]]
printf 'restrict %s\n' "$key" >> "$dir/target.authorized"
printf 'restrict %s\n' "$key" >> "$dir/workstation.authorized"
client=(ssh -F "$dir/ssh_config" -o "IdentityAgent=$dir/android.sock" -i "$dir/android-signing.pub")

find_prompt_text() {
    local expected=$1 attempt width height
    for ((attempt = 0; attempt < 3; attempt++)); do
        if grep -Fq "text=\"$expected\"" <<< "$snapshot"; then
            return
        fi
        # The root node spans the app window. Swipe inside the details area, away from the buttons.
        [[ "$snapshot" =~ bounds=\"\[0,0\]\[([0-9]+),([0-9]+)\]\" ]] || break
        width=${BASH_REMATCH[1]} height=${BASH_REMATCH[2]}
        adb -s "$serial" shell input swipe "$((width / 2))" "$((height * 48 / 100))" \
            "$((width * 51 / 100))" "$((height * 18 / 100))" 350
        snapshot=$(tree)
    done
    grep -Fq "text=\"$expected\"" <<< "$snapshot"
}

begin_request() {
    local scenario=$1 attempt
    request_log="$dir/$1.log"
    shift
    timeout 29s "$@" > "$request_log" 2>&1 &
    request_pid=$!
    for (( attempt = 0; attempt < 4; attempt++ )); do
        snapshot=$(tree)
        if grep -Fq 'resource-id="pending_approval_header"' <<< "$snapshot"; then
            find_prompt_text "$(id -un)@Pinned SSH target (lab)"
            find_prompt_text "Host key fingerprint: $target_fingerprint"
            if [[ "$scenario" == forwarded ]]; then
                find_prompt_text "Verified forwarding hop: Pinned SSH hop (lab) · $hop_fingerprint"
            fi
            return
        fi
    done
    printf '%s\n' 'Approval never appeared.' >&2
    cat "$request_log" >&2
    adb -s "$serial" logcat -d --pid "$(adb -s "$serial" shell pidof "$app")" -s 007droidLab AndroidRuntime
    exit 1
}

finish_approved() {
    if ! wait "$request_pid"; then
        cat "$request_log" >&2
        exit 1
    fi
    request_pid=
    grep -Fxq 'G3_TARGET_OK' "$request_log"
}

finish_rejected() {
    local result=0
    wait "$request_pid" || result=$?
    request_pid=
    if [[ "$result" != 255 ]] || ! grep -Fq 'Permission denied (publickey)' "$request_log"; then
        printf 'Expected authentication rejection (status %s):\n' "$result" >&2
        cat "$request_log" >&2
        exit 1
    fi
}

reject_without_prompt() {
    local name=$1 output result=0
    shift
    output=$(timeout 8s "$@" 2>&1) || result=$?
    if [[ "$result" != 255 ]] || ! grep -Fq 'Permission denied (publickey)' <<< "$output"; then
        printf 'Expected authentication rejection for %s: %s\n' "$name" "$output" >&2
        exit 1
    fi
}

assert_no_approval() {
    if grep -Fq 'resource-id="pending_approval_header"' <<< "$1"; then
        printf '%s\n' 'An unexpected approval prompt is visible.' >&2
        exit 1
    fi
}

tap_decision() {
    snapshot=$(tree)
    find_prompt_text "$1"
    tap "$snapshot" "$1"
}

save_approval() {
    mkdir -p screenshots
    local shot
    shot=$(mktemp --suffix=.png "screenshots/lab-$1-XXXXXX")
    adb -s "$serial" exec-out screencap -p > "$shot"
    printf 'Approval screenshot: %s\n' "$shot"
}

begin_request approved "${client[@]}" target check
save_approval direct
tap_decision 'Approve once'
finish_approved
printf 'Direct approval: G3_TARGET_OK\n'

reject_without_prompt unbound "${client[@]}" -o PubkeyAuthentication=unbound target check
reject_without_prompt wrong-host "${client[@]}" workstation check
snapshot=$(tree)
assert_no_approval "$snapshot"
printf 'Unbound authentication and wrong host rejected without a prompt.\n'

begin_request denied "${client[@]}" target check
tap_decision Deny
finish_rejected
printf 'Denial: public-key authentication rejected.\n'

begin_request dropped "${client[@]}" target check
kill "$request_pid"
wait "$request_pid" || true
request_pid=
snapshot=$(tree)
grep -Fq 'text="Request cancelled"' <<< "$snapshot"
assert_no_approval "$snapshot"
printf 'Disconnect: request cancelled and buttons removed.\n'

begin_request expired "${client[@]}" target check
finish_rejected
snapshot=$(tree)
grep -Fq 'text="Request expired"' <<< "$snapshot"
assert_no_approval "$snapshot"
printf 'Timeout: public-key authentication rejected without a signature.\n'

begin_request first-client "${client[@]}" target check
reject_without_prompt concurrent "${client[@]}" target check
tap_decision 'Approve once'
finish_approved
printf 'Concurrent request rejected; the first approval authorized only its original stream.\n'

ssh-keygen -q -t ed25519 -N '' -f "$dir/hop"
printf 'restrict,agent-forwarding %s\n' "$(< "$dir/hop.pub")" >> "$dir/workstation.authorized"
SSH_AUTH_SOCK="$dir/android.sock" begin_request forwarded "${client[@]}" -A -i "$dir/hop" workstation check-forwarded-hop
save_approval forwarded
tap_decision 'Approve once'
finish_approved
printf 'Stock SSH agent forwarding through the workstation: G3_TARGET_OK\n'

start_app
adb -s "$serial" pull "/sdcard/Android/data/$app/files/signing.pub" "$dir/restarted-signing.pub"
if cmp -s "$dir/android-signing.pub" "$dir/restarted-signing.pub"; then
    printf '%s\n' 'The same signing key survived a process restart.' >&2
    exit 1
fi
printf 'Process restart generated a new signing public key.\n'

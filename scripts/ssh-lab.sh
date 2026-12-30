umask 077
export LC_ALL=C
unset SSH_AUTH_SOCK SSH_AGENT_PID

fail() {
    printf '%s\n' "$*" >&2
    exit 1
}

registry="$DEVENV_STATE/ssh-lab.path"

owned_lab() {
    [[ "$1" == "$HOME"/.007droid-lab.?????? && -d "$1" && -O "$1" && ! -L "$1" ]]
}

read_lab() {
    [[ -s "$registry" ]] || fail 'No SSH lab is registered. Run lab-up first.'
    IFS= read -r lab < "$registry"
    owned_lab "$lab" || fail 'SSH lab path is missing or not owned by this user.'
}

supervisor_running() {
    local -a argv=()
    [[ -s "$lab/supervisor.pid" ]] || return 1
    IFS= read -r supervisor < "$lab/supervisor.pid"
    [[ "$supervisor" =~ ^[0-9]+$ && -r "/proc/$supervisor/cmdline" ]] || return 1
    { mapfile -d '' -t argv < "/proc/$supervisor/cmdline"; } 2>/dev/null || return 1
    [[ ${#argv[@]} -ge 3 && "${argv[-2]}" == supervise && "${argv[-1]}" == "$lab" ]]
}

port_after() {
    local port
    for (( port = $1; port < $1 + 20; port++ )); do
        if [[ -z "$(ss -H -ltn "sport = :$port")" ]]; then
            printf '%s\n' "$port"
            return
        fi
    done
    fail 'No free loopback lab port found.'
}

server_config() {
    local role=$1 port=$2 forwarding=$3 agent_forwarding=$4
    # OpenSSH applies remote TCP forwarding's admin ACL to Unix forwards too.
    # Permit the Unix socket, but restrict TCP binds to one reserved loopback port.
    cat <<EOF
Port $port
ListenAddress 127.0.0.1
HostKey "$lab/$role.host"
PidFile "$lab/$role.pid"
AuthorizedKeysFile "$lab/$role.authorized"
AllowUsers $username
UsePAM no
AuthenticationMethods publickey
PasswordAuthentication no
KbdInteractiveAuthentication no
PermitRootLogin no
PermitUserRC no
PermitTTY no
AllowAgentForwarding $agent_forwarding
AllowTcpForwarding $forwarding
AllowStreamLocalForwarding $forwarding
GatewayPorts no
PermitListen 127.0.0.1:1
StreamLocalBindMask 0177
X11Forwarding no
LoginGraceTime 35
ForceCommand "$BASH" "$lab/$role.command" "$(command -v ssh)"
EOF
}

start_server() {
    local role=$1 port=$2 pid attempt
    "$(command -v sshd)" -D -e -f "$lab/$role.config" > "$lab/$role.log" 2>&1 &
    pid=$!
    for (( attempt = 0; attempt < 30; attempt++ )); do
        if grep -Fq "Server listening on 127.0.0.1 port $port" "$lab/$role.log"; then
            return
        fi
        kill -0 "$pid" 2>/dev/null || break
        sleep .1
    done
    cat "$lab/$role.log" >&2
    fail "Could not start the $role lab listener."
}

lab_ssh() {
    timeout 12s ssh -F "$lab/ssh_config" "$@"
}

check_marker() {
    local marker=$1
    shift
    local reply
    reply=$(lab_ssh "$@" check)
    grep -Fxq "$marker" <<< "$reply" || fail "Expected lab response $marker."
    printf '%s\n' "$marker"
}

stop_children() {
    local -a children=()
    mapfile -t children < <(jobs -pr)
    if [[ ${#children[@]} -gt 0 ]]; then
        kill "${children[@]}" 2>/dev/null || true
        wait "${children[@]}" 2>/dev/null || true
    fi
    rm -f -- "$lab/ready"
}

supervise() {
    lab=$1
    owned_lab "$lab" || fail 'Refusing to start outside the private lab directory.'
    trap stop_children EXIT
    trap 'exit 0' TERM INT
    printf '%s\n' "$$" > "$lab/supervisor.pid"
    username=$(id -un)
    local base port_workstation port_target child
    base=$((30000 + BASHPID % 15000))
    port_workstation=$(port_after "$base")
    port_target=$(port_after "$((base + 20))")

    ssh-keygen -q -t ed25519 -N '' -f "$lab/workstation.host"
    ssh-keygen -q -t ed25519 -N '' -f "$lab/target.host"
    ssh-keygen -q -t ed25519 -N '' -f "$lab/transport"
    ssh-keygen -q -t ecdsa -b 256 -N '' -f "$lab/phone-signing"
    cp -- "$lab/phone-signing.pub" "$lab/client-signing.pub"
    printf 'restrict,port-forwarding %s\nrestrict %s\n' "$(< "$lab/transport.pub")" \
        "$(< "$lab/client-signing.pub")" > "$lab/workstation.authorized"
    printf 'restrict %s\n' "$(< "$lab/client-signing.pub")" > "$lab/target.authorized"
    printf 'workstation %s\ntarget %s\n' "$(< "$lab/workstation.host.pub")" \
        "$(< "$lab/target.host.pub")" > "$lab/known_hosts"
    server_config workstation "$port_workstation" remote yes > "$lab/workstation.config"
    server_config target "$port_target" no no > "$lab/target.config"
    printf "printf 'G3_TARGET_OK\\\\n'\n" > "$lab/target.command"
    cat > "$lab/workstation.command" <<'EOF'
if [[ "${SSH_ORIGINAL_COMMAND:-}" == check-forwarded-hop && -S "${SSH_AUTH_SOCK:-}" ]]; then
    lab=${0%/*}
    exec "$1" -F "$lab/ssh_config" -o "IdentityAgent=$SSH_AUTH_SOCK" -i "$lab/android-signing.pub" target check
fi
printf 'G3_WORKSTATION_OK\n'
EOF
    cat > "$lab/ssh_config" <<EOF
Host workstation
    HostName 127.0.0.1
    Port $port_workstation
    HostKeyAlias workstation
Host target
    HostName 127.0.0.1
    Port $port_target
    HostKeyAlias target
Host *
    User $username
    IdentityAgent none
    IdentityFile "$lab/client-signing.pub"
    IdentitiesOnly yes
    UserKnownHostsFile "$lab/known_hosts"
    GlobalKnownHostsFile /dev/null
    StrictHostKeyChecking yes
    BatchMode yes
    ForwardAgent no
    ControlMaster no
    ControlPath none
    ConnectTimeout 3
EOF

    start_server workstation "$port_workstation"
    start_server target "$port_target"
    check_marker G3_TARGET_OK -i "$lab/phone-signing" target
    ssh-agent -D -a "$lab/phone.sock" > "$lab/agent.log" 2>&1 &
    child=$!
    wait_for_socket "$lab/phone.sock" "$child"
    SSH_AUTH_SOCK="$lab/phone.sock" ssh-add -q -t 15m -H "$lab/known_hosts" \
        -h "$username@target" "$lab/phone-signing"
    ssh -v -F "$lab/ssh_config" -NT -i "$lab/transport" -o ExitOnForwardFailure=yes \
        -o ServerAliveInterval=20 -o ServerAliveCountMax=3 \
        -R "$lab/workstation.sock:$lab/phone.sock" workstation > "$lab/tunnel.log" 2>&1 &
    child=$!
    wait_for_socket "$lab/workstation.sock" "$child"
    printf '%s\n' "$port_workstation $port_target" > "$lab/ports"
    touch "$lab/ready"
    wait -n
}

wait_for_socket() {
    local socket=$1 pid=$2 attempt
    for (( attempt = 0; attempt < 40; attempt++ )); do
        [[ ! -S "$socket" ]] || return 0
        kill -0 "$pid" 2>/dev/null || break
        sleep .1
    done
    fail "Lab socket did not appear: ${socket##*/}."
}

lab_up() {
    [[ ! -e "$registry" ]] || fail 'A lab is already registered. Run lab-down first.'
    lab=$(mktemp -d "$HOME/.007droid-lab.XXXXXX")
    if (( ${#lab} > 85 )); then
        rmdir -- "$lab"
        fail 'Home directory path is too long for the lab Unix sockets.'
    fi
    printf '%s\n' "$lab" > "$registry"
    nohup "$0" supervise "$lab" </dev/null > "$lab/supervisor.log" 2>&1 9>&- &
    local child=$! attempt
    for (( attempt = 0; attempt < 160; attempt++ )); do
        if [[ -e "$lab/ready" ]]; then
            printf 'SSH lab ready: %s\n' "$lab"
            return
        fi
        kill -0 "$child" 2>/dev/null || break
        sleep .1
    done
    cat "$lab/supervisor.log" >&2
    [[ ! -s "$lab/workstation.log" ]] || tail -20 "$lab/workstation.log" >&2
    [[ ! -s "$lab/tunnel.log" ]] || cat "$lab/tunnel.log" >&2
    lab_down
    fail 'SSH lab did not reach readiness.'
}

lab_test() {
    read_lab
    if [[ ! -e "$lab/ready" ]] || ! supervisor_running; then
        fail 'The lab stopped. Run lab-down, then lab-up.'
    fi
    local port_workstation port_target port rejection
    read -r port_workstation port_target < "$lab/ports"
    for port in "$port_workstation" "$port_target"; do
        [[ "$(ss -H -ltn "sport = :$port" | awk '{ print $4 }')" == "127.0.0.1:$port" ]] ||
            fail "Lab listener on port $port is not loopback-only."
    done
    [[ "$(stat -c %a "$lab/workstation.sock")" == 600 ]] || fail 'Lab socket is not mode 0600.'
    check_marker G3_TARGET_OK -o "IdentityAgent=$lab/workstation.sock" target
    check_marker G3_WORKSTATION_OK -i "$lab/phone-signing" workstation
    if rejection=$(lab_ssh -v -o "IdentityAgent=$lab/workstation.sock" workstation check 2>&1); then
        fail 'Destination restriction allowed an unauthorized workstation signature.'
    fi
    if ! grep -Eq 'agent refused operation|agent contains no identities' <<< "$rejection" ||
        ! grep -Fq 'Permission denied (publickey)' <<< "$rejection"; then
        fail "Expected a public-key authentication rejection: $rejection"
    fi
    printf 'Destination restriction rejected the reachable workstation (publickey).\n'
}

lab_down() {
    local attempt
    [[ -e "$registry" ]] || return 0
    read_lab
    if supervisor_running; then
        kill "$supervisor"
        for (( attempt = 0; attempt < 60; attempt++ )); do
            supervisor_running || break
            sleep .1
        done
        if supervisor_running; then
            fail 'Lab supervisor did not stop; leaving its runtime directory intact.'
        fi
    fi
    rm -rf -- "$lab"
    rm -f -- "$registry"
    printf 'SSH lab stopped.\n'
}

if [[ "${1:-}" == supervise ]]; then
    supervise "$2"
    exit
fi

mkdir -p "$DEVENV_STATE"
exec 9>"$DEVENV_STATE/ssh-lab.lock"
flock -w 5 9 || fail 'Another SSH lab command is running.'
case "${1:-}" in
    up) lab_up ;;
    test) lab_test ;;
    down) lab_down ;;
    *) fail 'Use lab-up, lab-test, or lab-down.' ;;
esac

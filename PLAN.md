# Android SSH agent implementation plan

**MVP at G4.** A stock SSH client on the Linux development host authenticates to a disposable SSH target through an agent running in Waydroid. The Android app displays the verified host and username in Jetpack Compose and lets the user approve or deny. A temporary P-256 key lives in RAM. The MVP has no secure storage, real phone dependency, automatic reconnect, shim or notification infrastructure.

**Waydroid first.** HotSwan on Waydroid is the visual iteration loop. Disposable user-level processes on Linux supply the SSH and push fixtures. No gate requires Podman, KVM, or an Android Virtual Device (AVD). Test the optional shim, UnifiedPush, and recovery on Waydroid through G7. G8 is the first physical-device gate; only G9 introduces StrongBox.

## Gate discipline

This plan is the source of truth for the Android SSH agent. See the [restart handoff and evidence](DEVELOPMENT.md#restart-handoff). Commands below are proposed unless documented as available in [README.md](README.md). Measure wall time and save short, reproducible evidence for each pass. Pause dependent work on failure. Ask the user to revise scope when a workaround would change a gate. A mock proves only the component it exercises.

| Gate | Smallest observable result | Depends on | Status |
|---|---|---|---|
| G0 | Fresh shell builds a minimal debug APK and runs a JVM test | NixOS host | **Pass:** fresh-checkout test and APK build verified |
| G1 | Project HotSwan workflow updates the running Waydroid app and preserves state | G0 | **Pass:** opt-in reload and watch verified on Waydroid; explicit reload median 5.41 s |
| G2 | Approve, deny and expire synthetic requests in Compose | G1 | **Pass:** JVM transitions and Waydroid UI checks verified |
| G3 | Stock SSH reaches the loopback test target through the test agent socket | G2 | **Pass:** direct and forwarded login, destination rejection, and teardown verified |
| G4 | Waydroid approves a real SSH login using a temporary key | G3 | **Pending final verification and evidence** |
| G5 | Linux shim reports caller context to Waydroid | G4 | Pending |
| G6 | Real UnifiedPush delivery triggers an approval in Waydroid | G5 | Pending |
| G7 | Both modes recover after interruption in Waydroid | G6 | Pending |
| G8 | Physical Android device repeats the Waydroid flows with a disposable key | G7 | Pending |
| G9 | Physical StrongBox key signs after biometric approval | G8 | Pending |

## Current checkpoint · 2026-12-30

G4's approval/signing implementation and main Waydroid acceptance flow have now been exercised, including security-review fixes in `01c6373` and `e658bf9`. The canonical-hop-key and replay-cache-limit fixes are committed and tested; the replay-cache test was strengthened to exercise the production cache directly. Independent review remains pending. G4 remains pending final verification, visual screenshot inspection, and review of the follow-up changes.

**Verified so far:**

- Lab JVM tests and lab debug APK build passed; the test results include 13 JVM tests with zero failures across approval, agent, transport, and Compose runtime tests.
- The normal debug and release build plus JVM tests passed. The normal debug APK has no `INTERNET` permission, and its runtime classpath has no SSHJ, Bouncy Castle, or HotSwan dependencies.
- `scripts/lab-waydroid-test.sh` completed twice in fresh disposable lab runs. Both runs passed direct approval/signing, unbound authentication and wrong-host rejection without a prompt, denial, disconnect cancellation, timeout without signing, concurrent-client isolation, a real stock-SSH forwarded hop, and process-restart key rotation. Both ended with `SSH lab stopped.`
- The G3 `lab-test` regression passed: direct and workstation fixture logins succeeded, and the destination-constrained agent rejected the workstation as a destination.
- Teardown spot-check found no ADB reverse mappings, lab runtime directories, lab listeners, or lab processes.
- The latest forced lab run passed 16 JVM tests with zero failures. `git diff --check` passed before this run. The initial G4 implementation and checkpoint are committed in `5a6c103` and follow-up documentation commits; the security-review fixes are committed in `01c6373` and `e658bf9`, with the production-cache test-quality correction in the current follow-up. Independent reviews of the security fixes and evidence updates remain pending.

**Resume with these steps, in order:**

1. Have a vision-capable reviewer inspect the latest direct and forwarded approval screenshots (`screenshots/lab-direct-S0sKPZ.png` and `screenshots/lab-forwarded-E4PCob.png`) for legibility, verified destination/username/hop labels, and absence of secrets. The screenshots are git-ignored; prior reviewers could not view images, so this check cannot be inferred from screenshot creation or UI hierarchy alone.
2. Obtain an independent subagent review of `01c6373` and each G4 documentation/evidence follow-up per `AGENTS.md`, address actionable findings, and re-review follow-up commits. The implementation and evidence updates are committed.
3. Update G4 to Pass only after screenshot review and commit review are recorded. Then pause for MVP review before beginning G5 or any later gate.

After G4 is verified and reviewed, pause for MVP review before beginning G5 or any later gate.

## G0. Establish the NixOS environment first

1. Inventory CPU architecture, free disk, and the versions of Nix and devenv. Record any host work separately. Do not change NixOS automatically. The build and JVM test must work with Waydroid stopped.
2. Commit devenv.nix, devenv.yaml, devenv.lock, Gradle wrapper with checksum, version catalog and ignore rules. Pin a compatible JDK, Gradle, Android Gradle Plugin, Kotlin Compose compiler and Compose BOM. Use the wrapper as the build authority. Start with one app module, one activity, one text label and a JVM smoke test. Defer native builds.
3. Use devenv’s pinned Android SDK and ADB consistently. Keep the default shell limited to build and platform tools; remove or move the legacy AVD packages and launcher behind an opt-in profile. Document SDK license handling. Keep Gradle caches and artifacts writable outside the Nix store. Defer OpenSSH and other lab tools until G3.
4. `doctor` should report build-tool versions and SDK paths without changing the host. Keep Waydroid readiness in the separate `waydroid-check` command. Keep shell entry cheap; retain the Gradle daemon between edits.

**Pass** from a new checkout in `devenv shell` with `doctor` and `./gradlew :app:testDebugUnitTest :app:assembleDebug`. Confirm a JVM test actually ran; `NO-SOURCE` does not count. Repeat warm, record timings and identify downloads. No IDE, running Android target, or phone required.

## G1. Make the HotSwan and Waydroid loop repeatable

Reuse the running Waydroid session, with headless Weston if needed. Resolve its authorized ADB serial with `waydroid-check`; refuse ambiguous targets. Use `build-debug`, `waydroid-deploy`, and `waydroid-shot` as the existing baseline.

Use the [verified probe recipe](DEVELOPMENT.md#hotswan-smoke-test-on-waydroid) to pin a compatible HotSwan CLI and compiler plugin in an opt-in debug build with a separate application ID. Keep the reloadable `CounterScreen` in a top-level composable. Preserve the normal APK for clean launches and security tests. Install and launch the instrumented build explicitly if `hotswan run` cannot confirm readiness; prove readiness with `hotswan doctor` on the selected serial before attempting reload.

Provide a project entry point for reload that always uses the verified Waydroid serial. Compare explicit `hotswan reload` and `hotswan watch` on literal-only edits and record whether each actually invokes Gradle; do not assume the fast path worked. Measure a structural edit separately. Use the normal build/install path for edits that require it, such as manifest, dependency, native, or signing changes.

**Pass** when the repository workflow produces repeatable live edits without reinstall, process restart, or counter reset. Inspect a before/after PNG pair and semantics; measure five warm runs and report median and slowest versus a warm build/install/launch. Aim for under five seconds median and report if it is missed. Rebuild and launch the normal variant with the final source edit to confirm it renders without HotSwan.

## G2. Build only the approval interaction

Use one state holder, a fake request source and a pure Compose screen. Show idle, pending, approved, denied and expired states. Make verified identity prominent, separate untrusted hints and disable decisions once consumed. Use deterministic fixtures, clock and request IDs. Skip onboarding, persistence and background services.

**Pass** with JVM transition tests and Compose UI tests on Waydroid for double taps, replacement requests, cancellation and rotation. Capture pending and expired states. Inspect a compact viewport with long names, enlarged text and dark mode for clipping, contrast, misleading hints and reachable buttons. Confirm changes with a clean build.

## G3. Provision a disposable user-level SSH lab

Implement `lab-up`, `lab-test`, and `lab-down` in devenv using pinned OpenSSH and unprivileged Linux processes. Start separate workstation and target SSH servers on distinct high ports bound to host loopback. Keep their configs, host keys, authorization files, sockets and process IDs in a private temporary directory. Both servers are test fixtures under the development account, not security isolation boundaries. Use a stock OpenSSH client with explicit lab configuration, no personal SSH config or agent, and disabled password and keyboard-interactive authentication. Restrict the target fixture to a fixed success command. Verify that the chosen OpenSSH build can serve both roles without elevated privileges or replacing a system daemon before building on it.

Use the Linux host as a temporary phone stand-in. Verify a direct SSH command first, then the reverse socket below. Provision the test public key through a fixture script. Use a short-lived isolated stock agent with destination constraints and test-only keys. Execute a fixed command returning a unique success marker. A denied attempt must fail authentication, not merely hit a network error.

### Deployment reference for G3 onward

| Mode | Workstation | Phone | When the phone sleeps |
|---|---|---|---|
| Direct SSH | Existing sshd with remote Unix socket forwarding enabled | Starts and supervises an outbound SSH tunnel | Resume the tunnel manually or through the active supervisor |
| Shim without push | User-level Unix socket listener | Opens a paired authenticated channel | User opens the app to reconnect |
| Shim with push | Same listener with a wake adapter | UnifiedPush by default or optional Firebase Cloud Messaging | Prompt user, reconnect, then fetch the live request |

These are interchangeable ways to reach the same phone agent. Direct SSH requires an available tunnel. A disconnected workstation with no helper cannot initiate a wake-up. The shim can run as an unprivileged user service. Neither mode requires patching ssh or sshd.

### Direct path smoke test

Use the two loopback SSH endpoints and the Linux phone stand-in. Configure the `workstation` and `target` aliases with their respective ports, fixture accounts and pinned host keys in a dedicated config file. Create a private directory with mode 0700 for the workstation socket. Use a short socket path. The phone-side test agent already listens on `SSH_AUTH_SOCK`.

```sh
# The lab provides an absolute private runtime directory and SSH config.
install -d -m 700 "$LAB_DIR/socket"

# On the phone-side prototype, using an independently enrolled transport key
ssh -F "$LAB_DIR/ssh_config" -NT \
  -o ForwardAgent=no -o IdentityAgent=none -o IdentitiesOnly=yes \
  -i "$LAB_DIR/transport" -o StrictHostKeyChecking=yes \
  -o BatchMode=yes -o ExitOnForwardFailure=yes \
  -o ServerAliveInterval=20 -o ServerAliveCountMax=3 \
  -R "$LAB_DIR/socket/agent.sock:${SSH_AUTH_SOCK:?}" workstation

# On the workstation, in a separate shell
export SSH_AUTH_SOCK="$LAB_DIR/socket/agent.sock"
ssh-add -l
ssh -F "$LAB_DIR/ssh_config" -o ControlMaster=no -o ControlPath=none target
```

Replace the example paths and hosts. Pre-enroll the workstation host key on the phone. Check AllowStreamLocalForwarding, DisableForwarding and account restrictions. Configure the target with a lab user. Use a dedicated test destination with a known success response. Isolate other authentication methods so a test cannot pass via a local key. Use a restricted transport credential where the server permits it.

Use Unix socket forwarding rather than ssh -A for this path. The workstation acts as the origin from the agent's perspective. The tunnel authenticates the workstation separately. Enforce access on the phone listener. A raw stock agent is suitable only for this isolated experiment because it exposes management operations.

**G3 pass** when the allowed command works, a non-enrolled host fails authentication, and teardown followed by a fresh lab run passes. Verify listeners are loopback-only and cleanup touches only lab-owned processes and paths. Stop here if the fixtures cannot run unprivileged or stream-local forwarding is unsupported.

## G4. Integrate the Waydroid MVP

First verify an ADB reverse mapping from the selected Waydroid guest to the workstation’s loopback lab port, then prove endpoint reachability from Android. Have the app connect to its own loopback through that mapping and keep the same workstation host pin. Do not assume the mapping works because ADB can take screenshots. Then prove an outbound SSH connection and remote Unix socket listener from the app. Check the chosen library’s remote stream-local forwarding support early. If blocked, agree on a private route or a maintained transport before proceeding; do not expose the lab listeners publicly.

Generate one ephemeral software P-256 key per debug process. Export just the public key for lab enrollment. Inject only disposable transport credentials through a debug-only fixture. Keep the app foregrounded and the tunnel manually started. Implement the shortest complete flow from binding through Compose approval to a real SSH signature. No Keystore API, biometrics or reconnect required here.

### Establish the phone-side trust boundary

Prototype the agent on Linux with a narrow OpenSSH patch for structured confirmation and an external signer. Keep stock binding verification and compare behavior with upstream. Test Android build feasibility early. If native integration is impractical, isolate the agent engine behind the same stream and signer interfaces and document the alternative before expanding scope.

- Maintain one independent agent connection per client, including across multiplexed transports. Preserve message order and reject stale session identifiers.
- Configure a phone-side profile per listener or pairing. Allow only selected keys, pinned host keys and SSH usernames. Start with direct targets. Add explicit forwarding edges after direct tests pass. Do not use caller-supplied hostnames for authorization.
- Return only permitted public keys. Block client-side key management, unrestricted signatures and unknown requests. Require confirmation per use. Bind the decision to the exact pending request and expire on disconnect.
- Display verified destination, username, key fingerprint and declared hops separately from reported caller context. A permitted server can still be used for any operation allowed by that account. Use repository-specific deploy keys for Git scope.

**Pass when** an unsupported client fails closed, an altered session or username is denied, and two simultaneous clients cannot share approvals. Verify a real forwarded hop independently of the raw tunnel.

**MVP exit** requires a successful command after approval, authentication failure on denial, cancellation on disconnect, no signature after timeout and a new public key after process death. Repeat from a fresh lab using stock clients and no HotSwan runtime. Capture the sanitized approval screen and correlated test results.

## G5. Add the optional Linux shim

Run the shim as a user-level process alongside the workstation fixture and test clients. Bind its paired transport port on host loopback. Connect from Waydroid using a separately verified mapping like G4. Keep the SSH tunnel as a separately selectable regression path.

Expose one mode-0600 socket per profile in a private runtime directory and give each profile a separate SSH ControlPath. In the lab, give each test client only its assigned socket path; this tests routing and attribution, not sandbox isolation. Capture SO_PEERCRED at accept time, then best-effort executable, ancestry and cgroup information. Handle disappearing processes and descriptor passing. For forwarded connections label the local forwarder only.

Pair using an out-of-band verified credential. Start with a phone-initiated mutually authenticated TLS connection to a reachable shim over a private network. Use an established multiplexing library with one stream per accepted socket. Bind a versioned, bounded context header to that stream and remove it before handing bytes to the agent. Keep all SSH agent bytes intact. If direct reachability is unavailable, add an optional rendezvous relay carrying end-to-end authenticated encrypted streams.

**Pass when** two clients on different profile sockets yield distinct, sanitized caller labels in Compose. Inspect screenshots with and without context. Verify that disabling context collection preserves authentication, fabricated hints cannot expand rights, and disconnecting one stream leaves other sessions intact. Switching to direct mode must be an explicit user choice if policies differ.

## G6. Exercise UnifiedPush in Waydroid

Keep the G4 software signer alive while closing only the paired channel. Run a real UnifiedPush distributor in Waydroid and a compatible push server as an unprivileged lab process. Verify endpoint reachability from the shim and distributor separately. Use private routing and disposable registration data. A fake adapter is useful for deterministic tests but cannot pass this gate.

Keep a single interface for manual, UnifiedPush and FCM wake adapters. Ship a Google-free build. Register a UnifiedPush endpoint through the chosen distributor. Defer FCM to an optional follow-up outside the gates. For FCM use a trusted sender service with scoped pairing authorization. Keep service-account credentials off workstations. Rotate endpoints on re-registration and revoke them on unpairing.

1. Reuse an active authenticated channel whenever available. For offline clients, coalesce concurrent requests by pairing. Avoid waking the phone for background identity probes where possible. An opt-in cache may advertise only previously enrolled public identities scoped to that profile. Revalidate every signature on the phone.
2. When a sign request follows earlier session bindings while offline, retain the bounded ordered exchange on the same live stream. The simplest first version wakes at the first binding or uncached listing and waits for the phone before replying. Never acknowledge a binding locally without phone verification.
3. Send only an opaque, short-lived wake identifier. Keep keys, targets, caller context, approvals and SSH messages off push infrastructure. Authenticate wake requests, rate-limit, deduplicate and expire them. Treat push as unreliable and potentially observable.
4. Show a generic notification and let the phone establish its outbound connection. Use high-priority FCM only for time-sensitive user-visible notifications. Expect Android to restrict background work. Offer tap-to-connect and manual reconnect.
5. Match the live stream, check pairing and deadline, then authorize normally. Drop cancelled or expired requests. Never persist signing work for later replay. Close the channel after a configurable idle period.

**Pass when** a stock SSH login with the app backgrounded and the paired channel closed triggers a real notification. Tap it, reconnect, inspect the verified destination and approve the original live request. Repeat with denial. Verify duplicate, late, lost or forged hints cannot authorize signing. Test endpoint rotation, simultaneous requests and manual recovery without a distributor. Capture sanitized notification and approval screenshots. Record wake latency, prompts per login and abandoned requests. Do not require FCM, a phone or persistent private keys.

## G7. Test recovery in Waydroid

Run a single supervisor in Waydroid. Detect dead sessions with keepalives. Retry with jittered exponential backoff from 1 to 60 seconds, reset after a stable connection, and respond to network changes. Stop on host-key changes or revoked credentials. Expose connecting, ready, blocked and offline states. Never start overlapping tunnels.

Remote bind cleanup is controlled by sshd. Test whether a stale socket survives abrupt loss. Where permitted, use server-side StreamLocalBindUnlink in a protected directory. Otherwise use a fresh per-session socket path and update SSH_AUTH_SOCK explicitly, or a separately authorized user-owned setup command to switch a stable symlink atomically. Never blindly unlink an existing path. Report when unattended recovery is unavailable.

**Pass when** a permitted login succeeds, a different host fails, network loss cancels a pending operation, and a fresh login succeeds after recovery. Repeat through the shim with push enabled and disabled. Kill the app separately and confirm the old key is gone. Re-enroll a fresh disposable key before retrying. Record any manual recovery needed.

## G8. Move to a physical device

After the Waydroid gates pass, use Android Wireless debugging on a trusted network or use USB. For wireless, pair interactively with `adb pair HOST:PAIR_PORT`, connect with `adb connect HOST:DEBUG_PORT`, then confirm identity using `adb devices -l`. Ports can differ. Keep pairing codes out of logs. For a distant device use a private route or a trusted USB-attached runner. Never expose ADB publicly. Ask before changing device settings or installing on a personal device.

Pin the chosen serial for all scripts. Refuse ambiguous targets. Verify ADB reverse to the runner’s loopback lab port or use a private route if the lab runs elsewhere. Keep a separate debug package without live injection and use the software key first.

Repeat direct SSH, shim-only and UnifiedPush scenarios. Check reboot with re-enrollment, lock screen behavior and background restrictions. Measure battery use and Wi-Fi to cellular handover separately on a route independent of ADB reverse. Record unavailable field tests as pending.

**Pass** when the same approve and deny tests succeed in all three modes on the selected device with the Waydroid setup still available and untouched. Remove only project-owned reverse mappings and disconnect when done.

## G9. Verify hardware signing separately

Keep the Compose UI and replace the test signer with Android Keystore. Start with a Pixel 9 Pro physical device. Generate a fresh EC secp256r1 signing key with SHA-256, StrongBox explicitly requested and per-operation strong biometric authentication. Check KeyInfo.securityLevel. If unavailable, show the limitation and keep that profile disabled. Enroll a separate recovery key before relying on the phone.

Export only the public key in OpenSSH format. Use BiometricPrompt with the actual Signature CryptoObject, then sign the exact SSH payload once. Convert the returned DER ECDSA signature to SSH r and s mpints using maintained encoders. Keep biometric cancellation and malformed results terminal. Test the signature with a stock SSH server.

Run the phone-side SSH transport against an app-private Unix socket or an equivalent in-process stream. Validate remote stream-local forwarding support in the selected SSH implementation. A Termux prototype does not establish that a separate Android app can access Termux sockets. For long-running user-initiated tunnels validate current foreground-service eligibility, notifications, Doze and OEM restrictions. Provide manual start, disconnect and revoke controls.

**Pass when** a physical phone reports StrongBox, approves and denies real logins, and completes the direct path without a shim, Google services or push. Repeat the shim and UnifiedPush login using the hardware signer. Verify cancellation never falls back to the test signer.

## Package and validate

Deliver a reproducible Linux test fixture, Android build instructions, optional NixOS or systemd user service, enrollment and lost-phone runbook, and compatibility matrix. Keep separate recovery credentials. Removing a pairing stops new requests. Removing a lost phone's public key from each destination revokes future authentication. Existing SSH sessions must be terminated separately.

Defer approval caching, Git signing, additional key algorithms and multi-device synchronization until both deployment paths pass. A software approval cache cannot override a hardware requirement for biometric authentication on every signature.

## Development references

- [devenv Android SDK](https://devenv.sh/integrations/android/)
- [Waydroid on NixOS](https://wiki.nixos.org/wiki/Waydroid) and [ADB with Waydroid](https://docs.waydro.id/faq/using-adb-with-waydroid)
- [Compose HotSwan and CLI](https://github.com/skydoves/compose-hotswan)
- [ADB target selection and pairing](https://developer.android.com/tools/adb)

## Primary references

- [OpenSSH destination constraints and forwarding limits](https://www.openssh.org/agent-restrict.html)
- [SSH Unix socket forwarding](https://man.openbsd.org/ssh) and [server configuration](https://man.openbsd.org/sshd_config)
- [Android Keystore and StrongBox](https://developer.android.com/privacy-and-security/keystore) and [biometric authentication](https://developer.android.com/identity/sign-in/biometric-auth)
- [SSH ECDSA encoding, RFC 5656](https://www.rfc-editor.org/rfc/rfc5656)
- [UnifiedPush developer documentation](https://unifiedpush.org/developers/) and [FCM Android priority](https://firebase.google.com/docs/cloud-messaging/android/message-priority)

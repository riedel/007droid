# 007droid

**Your SSH agent, undercover on Android.**

Keep your private SSH keys on your phone. Use them from your laptop, a remote development machine, or a coding sandbox. When a computer asks to sign in, 007droid shows you the destination and lets you approve once or deny.

> The debug APK has a synthetic approval demo. It does not open an SSH connection or create signatures.

## Design mockups

These are proposed screens for 007droid. Select either image to view it at full resolution.

| [SSH sign-in](docs/mockups/ssh-sign-in.png) | [Home](docs/mockups/home.png) |
|:---:|:---:|
| [<img src="docs/mockups/ssh-sign-in.png" width="300" alt="SSH approval with verified destination and reported caller details">](docs/mockups/ssh-sign-in.png) | [<img src="docs/mockups/home.png" width="300" alt="Home with SSH keys, connected workstations and recent activity">](docs/mockups/home.png) |

## Enrollment app

The enrollment build separates SSH keys, trusted machines, and recent activity into three pages. Screenshots use the Light color scheme:

| Keys | Machines | Activity |
|:---:|:---:|:---:|
| <img src="docs/screenshots/readme-enrollment-keys.png" width="220" alt="Keys page in the enrollment app"> | <img src="docs/screenshots/readme-enrollment-machines.png" width="220" alt="Machines page in the enrollment app"> | <img src="docs/screenshots/readme-enrollment-activity.png" width="220" alt="Activity page in the enrollment app"> |

## One phone, several computers

You open a project on a new development machine. You want to pull from Git without leaving a private key behind.

1. **Connect the machine.** Use its existing SSH server to forward a private agent socket, or pair it with the optional 007droid helper.
2. **Work as usual.** Run `git pull` or `ssh`. Your SSH client asks the phone for a signature through `SSH_AUTH_SOCK`.
3. **Check the request on Android.** Do the account and server match what you just started? If your phone shows an unexpected request, tap **Deny**.
4. **Approve once.** For a biometric key, confirm with Android. The computer receives a signature for that SSH authentication. The private key stays on your phone.

The server accepts a standard SSH public key. You can keep using your existing terminal, Git client, or IDE if it supports the configured SSH agent and session binding.

## What the phone can verify

Suppose you ask a coding assistant to fetch a repository. Your phone shows **git@github.com** and the key **Work Git**. Below that, your ThinkPad reports **OpenCode** and **team/robotics**. Those details carry different kinds of evidence:

| What you see | What it tells you |
|---|---|
| Verified destination | The server proved possession of a host key you enrolled on the phone. The displayed name comes from that enrollment. |
| SSH username and key | The phone checked which account and key the authentication request uses. |
| Workstation | Which paired connection or configured tunnel delivered the request. |
| Application and repository | Context supplied by the optional helper. A compromised workstation can misreport it. |

**Approve once covers one SSH authentication.** An authenticated connection can carry multiple commands. A Git server may allow both reads and writes with the same key. If a sandbox should only fetch one repository, give it a read-only deploy key scoped to that repository.

## Choose how to connect

| | Direct SSH | Optional Linux helper |
|---|---|---|
| Best for | A machine where you cannot install software | A regular workstation or coding sandbox |
| What you need | An SSH server that permits remote Unix socket forwarding and a separate way for the phone to log in | A user-level helper paired with your phone |
| When the phone is idle | Keep the tunnel active or reconnect from Android | UnifiedPush can alert you when a request is waiting |
| Caller details | Tunnel identity | Additional application and sandbox context when available |

Both modes use the same Android approval screen. You can run the helper without push. With UnifiedPush, the notification carries an opaque wake-up signal. The phone retrieves the request over the authenticated connection. No Google account is required for this path.

If the connection drops during approval, the request expires. Reconnect and start a fresh sign-in.

## Keep control of your keys

- **Choose where a key works.** Limit it to enrolled server keys and SSH usernames. Requests that cannot prove the required destination are rejected.
- **Use hardware-backed signing.** On supported phones, generate a non-exportable ECDSA P-256 key in Android StrongBox and require biometric confirmation for each signature. If StrongBox is unavailable, the hardware profile stays disabled.
- **Prepare for a lost phone.** Register a separate recovery key before relying on 007droid. Keep it somewhere safe. A non-exportable key cannot be copied to a replacement phone.
- **Retire a workstation or phone.** Revoke a workstation pairing on Android. If you lose the phone, use your recovery access to remove its public keys from each server and Git account. Close existing sessions separately.

## Development status

- The [implementation plan](PLAN.md) specifies the trust boundaries and gates. G4 is the first real SSH login with a disposable software key; StrongBox is deferred to G9.
- G0–G4B passed. The regular debug APK remains synthetic/offline; enrollment is a separate opt-in debug APK. G5 is the next pending gate.
- Waydroid is the development target through G7; the first physical-device tests are G8. The Linux lab will use unprivileged loopback processes. Podman, KVM, and an AVD are not required.
- For a fresh session, start with [AGENTS.md](AGENTS.md) and the [restart handoff](DEVELOPMENT.md#restart-handoff).

## Alpha releases

Pushing a `v*` tag builds the opt-in enrollment APK, publishes it as a GitHub prerelease, and creates a GitHub artifact attestation for the APK. The APK is a debug-signed user-test build, not a production release; install it only for testing and do not rely on test-device keys. The same workflow captures the three README screenshots on a clean Android emulator and opens a pull request with any screenshot changes for review. See [the release workflow](.github/workflows/alpha-release.yml).

After downloading an APK and its `.sha256` file from a release, verify the checksum with `sha256sum -c 007droid-enrollment-v<TAG>.apk.sha256` and the provenance with `gh attestation verify 007droid-enrollment-v<TAG>.apk -R riedel/007droid`.

The project is licensed under the [MIT License](LICENSE). Contributors make no claim of copyright in portions generated solely by AI to the extent those portions are not protected by copyright; this does not change the license for human-authored contributions or the terms for third-party materials.

## Development environment

Run these commands from the repository root on x86_64 Linux with Nix and devenv. The pinned `android-nixpkgs` SDK avoids the default backend’s 32-bit Nix build dependency. The shell puts `adb`, `aapt`, and the other pinned build tools on `PATH`. Nix supplies the license files with the read-only SDK; to add components, update `devenv.nix` rather than running `sdkmanager` against the store. Gradle writes to `.gradle-user-home/` in the checkout.

```sh
devenv --no-tui shell -- doctor
devenv --no-tui shell -- ./gradlew :app:testDebugUnitTest :app:assembleDebug
```

The normal debug pins are JDK 17, Gradle 9.3.1, Android Gradle Plugin 9.1.1, Compose compiler 2.3.21, Compose BOM 2025.05.00, and Android API 36 with build tools 36.0.0. Gradle plugin and library versions live in `gradle/libs.versions.toml`. For an APK without tests, run `devenv shell -- build-debug`; it writes `app/build/outputs/apk/debug/app-debug.apk`. Neither command needs a running Android target. The legacy emulator and system image are available via `devenv --profile avd shell -- avd-start` and aren't part of the Waydroid workflow.

### Waydroid and HotSwan

The opt-in profile supplies the pinned Waydroid CLI and a headless Weston compositor. Entering the profile does not start either one. Follow the [NixOS Waydroid setup](https://wiki.nixos.org/wiki/Waydroid#Installation) to enable `virtualisation.waydroid.enable`, initialize a vanilla image, and start `waydroid-container.service` on the host. On a VM without a usable GPU, Waydroid itself also needs [software rendering](https://docs.waydro.id/faq/get-waydroid-to-work-through-a-vm). Weston’s Pixman renderer covers only the host compositor.

Run Weston in one terminal and leave it running:

```sh
devenv --profile waydroid shell -- waydroid-display
```

In another terminal on the same user D-Bus session, run this from the same checkout so it uses that Wayland socket:

```sh
devenv --profile waydroid shell -- waydroid session start
```

If Waydroid is already running, reuse that session. Once Android is ready, build, install, and capture the app from a separate shell:

```sh
devenv --profile waydroid shell
waydroid-check
build-debug
waydroid-deploy
waydroid-shot
```

For a native phone-sized screenshot of the foreground debug app, run this inside that shell:

```sh
bash scripts/waydroid-phone.sh primary waydroid-shot
```

`primary` uses 1080 × 2400 at 440 dpi. `short`, `large` and `largest` use 1080 × 2100 at 480 dpi with 1×, 1.5× and 2× text respectively. The wrapper temporarily changes the entire guest display for the duration of the command. It requires a guest without display overrides or an explicit font scale, then restores and checks those settings on exit. Use it exclusively, with permission, and avoid interrupting ADB.

`waydroid-check` requires authorized ADB and a booted guest. `waydroid-shot` prints a local PNG path under `screenshots/`. If you started a disposable session for this loop, stop it with `waydroid session stop` before closing Weston.

To regenerate the enrollment screenshots used in this README, with the primary phone profile and the Light color scheme:

```sh
devenv --no-tui --profile waydroid shell -- bash scripts/readme-screenshots.sh
```

The script builds and installs the enrollment APK, selects Light in the app’s overflow menu, and captures Keys, Machines, and Activity to `docs/screenshots/readme-enrollment-{keys,machines,activity}.png`. It uses `scripts/waydroid-phone.sh primary`, which restores and verifies the guest display settings afterward. The script does not reset enrollment data.

For live Compose edits, reuse the running guest from the opt-in HotSwan shell:

```sh
devenv --profile hotswan shell
hotswan-waydroid launch
# Edit Compose code, then:
hotswan-waydroid reload app/src/main/java/dev/droid007/approval/ApprovalScreen.kt
# Or start this before making edits:
hotswan-waydroid watch
```

`launch` builds and installs `dev.droid007.hotswan`, then checks readiness. The wrapper keeps HotSwan's artifacts and Gradle task history separate from the normal build. All commands resolve the local Waydroid serial again; `watch` keeps the serial verified at startup. Keep state outside the composable being edited so a structural reload can replace the screen without resetting it. Use `launch` again for changes that need a reinstall, such as a new resource or manifest change. Normal `build-debug` and `waydroid-deploy` still use `dev.droid007` without HotSwan.

### Waydroid keyboard and speech

For the optional Mobium MCP server, build the patched v0.2.0 binary from the repository root with Go 1.25+ and Git:

```sh
nix develop 'https://nixomatic.com/?p=go,git' --accept-flake-config --command bash scripts/build-mobium-waydroid.sh
```

Or build with Docker:

```sh
docker run --rm -v nix-store:/nix -v "$PWD:/workspace" -w /workspace nixos/nix nix \
  --extra-experimental-features 'nix-command flakes' develop 'https://nixomatic.com/?p=go,git' \
  --accept-flake-config --command bash scripts/build-mobium-waydroid.sh
```

Use `./build/mobium mcp --device SERIAL` with the serial from `waydroid-check`. Focus an editable field before `app_keyboard`. For `app_speech`:

1. Open eSpeak once to initialize the voices. Select eSpeak as Android's speech engine. Use TalkBack with package `com.google.android.marvin.talkback`.
2. On a disposable test screen, set TalkBack → Advanced settings → Developer settings → Log output level to **VERBOSE**. Android logs spoken text. Keep secrets off screen and restore **ERROR** immediately after testing.
3. Use `app_accessibility` with `screen_reader` set to `on`. Finish the tutorial and dismiss any permission prompt before opening the test app. Use `app_speech` to read focus, or `listen: "start"` and `listen: "stop"` around an action.
4. On Waydroid, `walk: true` and `target` use Tab because the headless guest cannot see Mobium's USB keyboard. Use a fresh `app_map` reference such as `{"target":"@e5"}` for a Compose button whose text is on a child. Tab covers keyboard-focusable controls and can skip headings and static text. Check swipe order separately; semantics tests plus the recorded keyboard/speech walkthrough cover basic accessibility soundness. End the Mobium session to restore the initial screen reader state.

### Disposable SSH lab

```sh
devenv --profile lab shell
lab-up
lab-test
lab-down
```

The lab uses two loopback SSH listeners and a temporary destination-constrained agent. `lab-test` confirms the forwarded login and checks that the same key cannot authenticate to the workstation through the agent. The lab runs under your own UID, so it is a protocol fixture rather than a sandbox. `lab-up` prints its private runtime directory; `lab-down` stops the lab and removes that directory. Your normal SSH configuration and agent are not used.

### G4B enrollment build: server A socket to server B

The normal debug APK remains offline and synthetic. There is now one opt-in live-capable debug APK for enrollment and disposable lab regressions; the old `enableSshLab` property is a compatibility alias, not a second APK. Build it with:

```sh
devenv --no-tui shell -- ./gradlew -PenableEnrollment=true :app:assembleDebug
```

The APK is `app/build-enrollment/outputs/apk/debug/app-debug.apk` (`dev.droid007.enrollment`). Install it with `adb install -r` and launch **007droid Enrollment**. This build requires network access. The Android target (for example Waydroid) must be able to SSH to server A; no physical device is required for G4B, which completes on Waydroid before G8. The fixture-only `LabActivity` is not a launcher and requires Android's `DUMP` permission; the normal APK has no network access.

The fixed bottom bar separates **Keys**, **Machines**, and **Activity**. Import and export are global actions in the top-right three-dot menu. **Export config** writes version-1 JSON with labels, endpoints, host pins, and allowlists. Password protection uses PBKDF2-HMAC-SHA256 and AES-256-GCM. **Import config** asks you to verify every host fingerprint, creates fresh Android Keystore keys, restores software keys only from a password-protected bundle, and remaps allowlists. Keystore aliases and private keys never leave the device. Software private keys are encrypted at rest with an Android Keystore wrapping key; password-protected export is an explicit choice.

The mounted socket can sign host-bound SSH requests with the selected enrolled key. Adding a key with `ssh-add` over that socket requires an on-phone confirmation that identifies the uploading workstation, key fingerprint, and configured destination. An accepted key is stored as an exportable software key, is not hardware-backed, and is **not** added to any workstation allowlist; select it on Home and reconnect before use. The Home add-key form also offers a locally generated exportable software key. Keystore-generated keys remain non-exportable.

1. **Prepare server A.** Pick the account that will run SSH from A to B. Create a private parent directory for the configured socket, owned by that account with mode `0700`. Permit remote Unix-socket forwarding for this account (`AllowStreamLocalForwarding remote`). Configure a transport-only public key from the app in that account’s `authorized_keys` with `restrict,port-forwarding`. `StreamLocalBindUnlink yes` can support recovery after an abrupt phone exit only when the configured socket is reserved in that private directory; otherwise remove a stale socket only after confirming the old tunnel is gone. 007droid never unlinks a path.
2. **Add the workstation on Home.** Enter A’s `hostname:port`, SSH account, exact absolute socket path on A, and the trusted OpenSSH host public key. Compare the displayed SHA-256 fingerprint with a trusted source and check the confirmation box. Copy the separate transport public key to A. Select the destination signing key allowed for this socket, then connect.
3. **Enroll the signing key.** On Home, add a key for B using its SSH username and trusted destination host public key. Verify the shown SHA-256 fingerprint and install the generated public key on B’s account (use a restrictive `authorized_keys` entry such as `restrict`). By default, signing keys use Android Keystore and are non-exportable; explicitly opted-in software keys are exportable only through a password-protected bundle. Transport keys remain separate Android Keystore entries. The enrollment MVP currently allows exactly one signing key per connected workstation.
4. **Use the mounted socket from A.** In a shell on A, set `SSH_AUTH_SOCK` to the exact path entered in 007droid and run `ssh user@server-b`. Configure that stock SSH client with strict `known_hosts` checking for B. 007droid verifies A’s SSH host key for the tunnel and verifies B’s host-bound SSH session and username before showing **Approve once**. Disconnect on Home when finished.

This flow has been exercised against two disposable OpenSSH servers, including importing their public configuration into the enrollment app, authorizing its newly generated public keys, mounting the socket, and approving a successful stock SSH login. It is not production-ready pairing guidance: use a disposable authorized endpoint first, keep A’s socket directory private, and review the trust boundaries in [G4B](PLAN.md#g4b-enroll-real-ssh-keys-and-workstations-from-home). Never paste private keys into the app or logs.

`scripts/lab-waydroid-test.sh` still exercises the historical direct/forwarded fixture scenarios, but installs the same combined enrollment APK. The ordinary debug APK remains the only non-network demo build.

### Bootstrap devenv without installing it globally

If `devenv` is already available, use it directly. Otherwise use a Nixomatic shell with the devenv CLI; the project’s `devenv.lock` still controls the project packages. `doctor` was verified with the host CLI (2.5.0) and the Nixomatic CLI (2.4.0):

```sh
nix --extra-experimental-features 'nix-command flakes' \
  develop 'https://nixomatic.com/?p=devenv' --accept-flake-config \
  --command -- devenv shell
```

Without a host Nix install, run the same shell in Docker:

```sh
docker run -v nix-store:/nix -v "$PWD:/workspace" -w /workspace --rm -it nixos/nix nix \
  --extra-experimental-features 'nix-command flakes' \
  develop 'https://nixomatic.com/?p=devenv' --accept-flake-config \
  --command -- devenv shell
```

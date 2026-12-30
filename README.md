# 007droid

**Your SSH agent, undercover on Android.**

Keep your private SSH keys on your phone. Use them from your laptop, a remote development machine, or a coding sandbox. When a computer asks to sign in, 007droid shows you the destination and lets you approve once or deny.

> The debug APK has a synthetic approval demo. It does not open an SSH connection or create signatures.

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
- G0–G3 passed: the fresh-checkout JVM/APK build, the Waydroid HotSwan loop, the synthetic approval interaction, and the host-only SSH lab. The Android app does not yet sign SSH requests.
- Waydroid is the development target through G7; the first physical-device tests are G8. The Linux lab will use unprivileged loopback processes. Podman, KVM, and an AVD are not required.
- For a fresh session, start with [AGENTS.md](AGENTS.md) and the [restart handoff](DEVELOPMENT.md#restart-handoff).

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

`waydroid-check` requires authorized ADB and a booted guest. `waydroid-shot` prints a local PNG path under `screenshots/`. If you started a disposable session for this loop, stop it with `waydroid session stop` before closing Weston.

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

### Disposable SSH lab

```sh
devenv --profile lab shell
lab-up
lab-test
lab-down
```

The lab uses two loopback SSH listeners and a temporary destination-constrained agent. `lab-test` confirms the forwarded login and checks that the same key cannot authenticate to the workstation through the agent. The lab runs under your own UID, so it is a protocol fixture rather than a sandbox. `lab-up` prints its private runtime directory; `lab-down` stops the lab and removes that directory. Your normal SSH configuration and agent are not used.

### Bootstrap devenv without installing it globally

If `devenv` is already available, use it directly. Otherwise use a Nixomatic shell with the devenv CLI; the project’s `devenv.lock` still controls the project packages. `doctor` was verified with the host CLI (2.5.0) and the Nixomatic CLI (2.4.0):

```sh
nix --extra-experimental-features 'nix-command flakes' \
  develop 'https://nixomatic.com/?p=devenv' --accept-flake-config \
  --command -- devenv shell
```

# Development log

## Restart handoff

The current product is **an Android SSH agent with per-request approval**. The regular debug APK has a synthetic approval screen with no Internet permission. The opt-in HotSwan APK is for UI iteration. The phone-side SSH agent, helper, push, and hardware signer are not implemented.

Development is **Waydroid first**: finish the shell and HotSwan loop, then exercise the product and recovery in Waydroid before touching a physical device at G8. The future SSH lab uses disposable unprivileged processes on Linux, not a container engine. Podman, KVM, and an AVD are not acceptance requirements.

### Gate audit · 2026-12-30

| Gate | Reusable evidence | Still open |
|---|---|---|
| G0 | **PASS.** Fresh checkout built the APK and ran one JVM test with zero failures. The catalog is in use, and legacy emulator packages are opt-in. See the acceptance evidence below. | None. |
| G1 | **PASS.** Project HotSwan launch, reload, and watch worked on Waydroid. Reloads retained state, and the normal APK rendered independently. | Explicit reload median was 5.41 s against the 5 s goal. |
| G2 | **PASS.** JVM transition tests and the synthetic approval UI passed on Waydroid, including a real activity rotation. | None. |
| G3 | **PASS.** Pinned OpenSSH served both fixtures unprivileged; direct and forwarded logins, destination rejection, and teardown passed twice. | None. |
| G4 | **PASS.** Final-code direct and forwarded approval, denial, cancellation, timeout, isolation, process key rotation, normal-build isolation, teardown, screenshot review, and independent code reviews completed. | Pause for MVP review before G5. |
| G5–G9 | None. | Pending. |

### Resume here

1. **Pause for MVP review after G4.** All G4 evidence and independent reviews are complete. Do not start G5 or later work until the user completes MVP review.
2. After MVP review, resume at G5 only if approved. Keep Waydroid as the test target through G7; G8 introduces a physical device with the software signer first.

## 2026-12-30 · G0 · JVM smoke test

- **PASS** for the JVM sub-gate on `c2669ad` plus the test and catalog changes: `devenv --no-tui shell -- ./gradlew :app:testDebugUnitTest --tests 'dev.droid007.ComposeRuntimeSmokeTest'` took about 17 s with the existing Gradle cache and no reported downloads. The XML reported one test, zero failures or errors. It exercises the Compose state primitive used by the counter on the host JVM.

## 2026-12-30 · G0 · fresh-checkout acceptance

- **PASS** on `c2669ad` with the JVM/catalog and shell changes overlaid in a fresh local clone. `devenv --no-tui shell -- doctor` passed in 7 s (JDK 17.0.21.1, ADB 37.0.4). `devenv --no-tui shell -- ./gradlew :app:testDebugUnitTest :app:assembleDebug` took 145 s with an empty project Gradle cache, including the Gradle wrapper download, and 2 s warm. No device commands were used. Cold: 41 executed tasks, one test with zero failures/errors, and a 9,315,115-byte APK. Warm: 41 up-to-date tasks. The Nix store was already populated; Gradle's unstripped `libandroidx.graphics.path.so` warning was nonfatal.
- **PASS** for the shell split: the default SDK contains the Android SDK license file and excludes the emulator; `avd-start` is absent. `devenv --no-tui --profile avd shell` exposes `avd-start`, `emulator`, `avdmanager`, and the Android 35 image; no AVD boot was attempted. The README Nixomatic bootstrap also ran `doctor`.

- **PASS** after the G1 pin changes (Gradle 9.3.1, AGP 9.1.1, Compose compiler 2.3.21, SDK/build tools 36): the same fresh-clone commands on `20542fd` plus the pins took 17 s for `doctor`, 188 s cold, and 4 s warm; one JVM test passed and the APK was 9,365,216 bytes.

## 2026-12-30 · G1 · project HotSwan loop

- **PASS** for launch and readiness on `3b57456` plus the G1 changes: `devenv --no-tui --profile hotswan shell -- hotswan-waydroid launch` built and launched the separate `dev.droid007.hotswan` debug APK. The running guest denied `run-as` access to the private port file, so the wrapper lets the CLI discover the loopback listener without `--app`. The CLI then verified the package and matching 2.4.3 app/plugin versions.
- The first structural title edit reset the counter. Moving the state to `MainActivity` and the editable screen to `CounterScreen.kt` fixed it. On the retry, the structural edit took 21.03 s. Five warm literal edits with `hotswan-waydroid reload app/src/main/java/dev/droid007/CounterScreen.kt` took 6.55, 5.43, 4.80, 5.41, and 4.90 s (median 5.41 s, slowest 6.55 s), against 6.50 s for a warm build/install/launch. The explicit reload median missed the 5 s goal. The PID, APK installation timestamp, and `Count: 1` stayed unchanged. Inspected before/after PNGs and HotSwan's literal-edit zoom; the title pixels changed as expected.
- **PASS** for `hotswan-waydroid watch`: changing only the spacing literal in `CounterScreen.kt` took 4.82 s from save through confirmation. Pixels changed while `Count: 1`, the PID, and the APK timestamp were retained. Both explicit reload and watch invoked the Gradle task `:app:hotReloadDebug`; neither skipped Gradle in these runs.
- **PASS** for the normal variant: the JVM test and APK build passed after the screen split. Normal `debugRuntimeClasspath` had no HotSwan dependency. From the `waydroid` profile, `doctor`, `build-debug`, `aapt dump permissions app/build/outputs/apk/debug/app-debug.apk`, `waydroid-deploy`, and `waydroid-shot` verified package `dev.droid007` without Internet permission and rendered the normal title and counter (`screenshots/waydroid-cbaHVf.png`, inspected). The pinned `aapt` now runs directly from `PATH`.
- **PASS** for APK coexistence after `87ad1e8`: switching build modes initially removed the normal APK. The HotSwan wrapper now uses `app/build-hotswan/` and its own Gradle project cache. `build-debug` → `hotswan-waydroid launch` → `build-debug` → `hotswan-waydroid watch` preserved both APKs byte-for-byte across the other mode's operations. Watch reapplied the spacing edit in 4.89 s while preserving process and counter state. `aapt dump permissions` confirmed the two package IDs, and `waydroid-deploy` launched the existing normal APK afterward.

## 2026-12-30 · G2 · synthetic approval

- **PASS** on `06759e1` plus G2: `devenv --no-tui shell -- ./gradlew :app:clean :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:assembleRelease`; seven JVM tests, zero failures. Repeated the test and APK tasks successfully after the final layout adjustments.
- **PASS** on the API 33 guest: `waydroid-check`, serial-scoped `adb install -r` for the debug and test APKs, then `adb -s "$serial" shell am instrument -w -r -e class dev.droid007.approval.ApprovalScreenTest dev.droid007.test/androidx.test.runner.AndroidJUnitRunner` reported `OK (5 tests)`. Tests cover double tap, cancellation, replacing a request, actual orientation change, and dark mode at 320 dp × 420 dp with 1.5× text. The replacement test exposed reuse of a stale accessibility action; keying the decision controls to the request ID keeps the old callback bound to its old request.
- **PASS** visually: inspected pending and expired screens (`screenshots/waydroid-mcHD9g.png`, `screenshots/waydroid-eIqNvd.png`) and compact dark screenshots with both verified identity and reported caller scrolled into view. Long labels wrap and both decisions remain reachable. The debug fixture expires in 20 s; hierarchy checks confirmed both actions disappeared on expiry.

## 2026-12-30 · G3 · host-only SSH lab

- **PASS** on `02c5ea9` plus the lab profile. `devenv --no-tui --profile lab shell` provides pinned OpenSSH 10.6p2. Two cycles of `lab-up`, `lab-test`, and `lab-down` ran as UID 1000. Each cycle proved a direct target command, a target command through the reverse Unix socket, positive control using the same private key against the workstation, and authentication rejection against the reachable workstation through the constrained agent. `ss` showed both listeners on loopback; the forwarded socket was mode 0600. Both teardown checks found neither listener nor the lab runtime directory.
- OpenSSH strict-mode checks reject an `authorized_keys` parent under `/tmp`; the lab uses a private directory under `$HOME`. This OpenSSH version also applies its remote TCP forwarding ACL to Unix socket requests, so the workstation fixture uses `AllowTcpForwarding remote` with `PermitListen 127.0.0.1:1` and `GatewayPorts no`. This leaves a reserved loopback port as the only permitted TCP bind target. The regular shell emitted a harmless noninteractive startup warning; the tests require exact success-marker lines and distinguish authentication rejection from a connection failure.

## 2026-12-30 · G4 · guest-to-lab reachability

- **PASS** on `3ad0574` for the network prerequisite. In `devenv --no-tui --profile lab --profile waydroid shell`, started the lab and used the serial from `waydroid-check` to run `adb -s "$serial" reverse --no-rebind "tcp:$workstation" "tcp:$workstation"`. `adb -s "$serial" shell "sleep 3 | toybox nc -w 4 127.0.0.1 $workstation | head -n 1"` returned `SSH-2.0-OpenSSH_10.6` from the workstation. The first probe with closed standard input produced no banner; keeping netcat's input open reproduced a successful read. Removed only that mapping and tore down the lab. This proves reachability from the guest shell, not authenticated app transport or signing.

## 2026-12-30 · G4 · app transport sub-gate

- **PASS** on `0155747` plus the transport variant. Built via `devenv --no-tui shell -- ./gradlew --project-cache-dir=.gradle/ssh-lab :app:assembleDebug -PenableSshLab=true`. Installed `app/build-ssh-lab/outputs/apk/debug/app-debug.apk` on the verified guest. Started `dev.droid007.lab/dev.droid007.lab.LabActivity` with the mapped `port`, lab `username`, pinned workstation SHA-256 `fingerprint`, and `$lab/android.sock` as `socket`. Pulled the public transport key from the lab APK's external files, authorized only that disposable public key on the workstation, and tapped **Connect lab tunnel**. The private key never left the app. The socket was mode 0600; `SSH_AUTH_SOCK="$lab/android.sock" ssh-add -l` reached the app and printed `The agent has no identities.` Removed only the test reverse mapping and tore down the lab afterward.
- The lab APK uses SSHJ 0.41.2 for SSH plus a narrow OpenSSH `streamlocal-forward` adapter. The Waydroid API 33 platform `BC` provider lacked X25519; using the full Bouncy Castle 1.84 provider in the separate lab process resolved the failure without changing the host, device configuration, or normal APK. This proves authenticated transport and frame delivery, not approval or a signature. Use this verified stream to test the agent interface before considering an Android-native OpenSSH port.

## 2026-12-30 · G4 · approval/signing and final checks

- Revision under final verification: `7c1ceab` and its review/evidence follow-ups. The lab-only agent and test APK remain isolated from the normal variant. Independent review findings against the G4 implementation and follow-ups were addressed; final follow-up reviews reported no actionable findings.
- **PASS** for the main end-to-end lab flow, twice, using fresh disposable lab directories and the stock OpenSSH client via `scripts/lab-waydroid-test.sh`. Both runs verified an approved direct host-bound signature and fixed target command; unbound authentication and the wrong host failed without a prompt; denial failed public-key authentication; disconnect cancelled the live request; timeout failed without signing; a second simultaneous client could not borrow the first client's approval; a real SSH agent-forwarded hop was verified and displayed; and restarting the app process generated a different signing public key. Both logs ended with `SSH lab stopped.` The G3 `lab-test` regression also passed after the fixture changes.
- **PASS** normal variant checks: `devenv --no-tui shell -- ./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease` completed successfully in 47 s. The debug manifest reports only the app's `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`; it has no `INTERNET` permission. `:app:dependencies --configuration debugRuntimeClasspath` contains no SSHJ, Bouncy Castle, or HotSwan matches. The release build also completed successfully. Gradle's non-fatal inability to strip `libandroidx.graphics.path.so` was reported for debug and release.
- **PASS** teardown spot-check after the runs: the verified Waydroid serial was `192.168.240.112:5555`; `adb -s "$serial" reverse --list` returned no mappings. No `$HOME/.007droid-lab.*` runtime directories or listeners on the two lab ports remained, and no lab script/sshd process remained. The test script's cleanup removed only its own mapping and stopped its lab. No unrelated ADB mappings or processes were changed.
- **PASS** security review fixes: `01c6373` binds the approval fingerprint to the pinned destination host key and shows the pinned hop fingerprint; `e658bf9` validates target and hop host-key blobs canonically; `5285d83` extracts and tests the production replay cache; `7c1ceab` uses a distinct byte pattern for the fresh-at-capacity check; and `2734b46` corrected a collision in that test vector. Independent reviewers found and helped close these issues; reviews of the final cache/test and documentation follow-ups returned no actionable findings.
- **PASS** final verification: the forced lab JVM suite and debug APK build passed (16 JVM tests, zero failures). `devenv --no-tui shell -- ./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease` passed; the normal APK still has no `INTERNET` permission and no SSHJ, Bouncy Castle, or HotSwan runtime dependency. The full `scripts/lab-waydroid-test.sh` passed twice against the final implementation, covering direct and forwarded approval, unbound/wrong-host rejection, denial, disconnect cancellation, timeout without signing, concurrent isolation, and process key rotation. It asserts target and hop fingerprints in the UI hierarchy.
- **PASS** latest visual review: inspected `screenshots/lab-direct-FoCiuQ.png` and `screenshots/lab-forwarded-9aXShd.png`. Both show the destination, username, destination-key fingerprint, and reachable Deny/Approve once buttons. The forwarded view also shows the pinned-hop label and fingerprint, legible and on-screen. No private credential or apparent secret is exposed. Screenshots are git-ignored.
- No timing was recorded for the final Waydroid runs; this is a reporting limitation, not a failed acceptance result. The regular build command was timed at 47 s. Evidence/review updates are committed through `07d6042`; the screenshot review is recorded and independent reviews are complete. **G4 is Pass. Pause for MVP review before G5.**

## Carried-over environment evidence

These are component-level results from the earlier development session, not passes for the new plan’s gates.

## 2026-12-30 · G0 · initial environment

- Revision: the initial G0 commit containing this entry; no prior gate record.
- Host: x86_64 NixOS 26.05 KVM guest, Nix 2.34.9, devenv 2.5.0, 38 GiB RAM and 24 GiB free before setup. No display, `/dev/kvm`, or guest VMX/SVM flags. No host configuration was changed.
- The default devenv Android backend failed before shell entry: its Android build-tools derivation needed an i686 `ncurses` build, and the VM could not execute the 32-bit Bash builder. Switched to the pinned `android-nixpkgs` backend.
- `devenv --no-tui update` generated the lockfile. The wrapper JAR matched Gradle’s published SHA-256; Bash and Nix syntax checks passed.
- `devenv --no-tui shell -- ./gradlew :app:assembleDebug` first succeeded in 131 s (including dependency downloads). APK: `app/build/outputs/apk/debug/app-debug.apk`.
- Emulator setup needed its own `libc++` ahead of the SDK build-tools libraries. The default 10 GiB userdata partition exceeded available disk after SDK setup, so the project AVD uses 2 GiB.
- `devenv --no-tui shell -- doctor` passed in 0.5 s (JDK 17.0.21.1, ADB 37.0.4, emulator 37.4.5.0). `emulator -accel-check` reported missing VMX/SVM. In fresh shells, the warm debug build took 2.1 s and `./gradlew :app:assembleDebug --rerun-tasks` took 10.1 s.
- The Nixomatic bootstrap in `README.md` also ran `doctor` successfully (devenv 2.4.0, 12.7 s). `aapt dump permissions` confirmed the debug APK has no network permission.
- **Historical AVD probe, out of scope:** `avd-start --headless --software` brought up ADB on `emulator-5560` but timed out after 600 s without `sys.boot_completed=1`. This result does not block the Waydroid-first plan.

### G0 · Waydroid feasibility

- **PASS** for prerequisites: `unshare --user --map-root-user --mount --propagation private` let the probe mount BinderFS and see `binder-control`. Weston 16.0.0 started with `--backend=headless --renderer=pixman`. The VM has a Bochs display adapter and no DRM render node, so test Waydroid with software rendering.
- **BLOCKED** for APK launch: in the transient `https://nixomatic.com/?p=waydroid,weston` shell, Waydroid 1.6.3 reported “Waydroid is not initialized” for `status` and `session start`. No NixOS Waydroid service or Android images were present. Enabling the NixOS module and initializing its Android image requires authorization for host changes.
- **PASS** for devenv packaging: `devenv --profile waydroid shell` supplied Waydroid 1.6.3 and Weston 15.0.1. `waydroid-display` created the private Wayland socket in 100 ms and is absent from the default shell. `waydroid session start` still reported “Waydroid is not initialized” despite exit status 0; Android did not boot.
- **BLOCKED** for screenshot after host setup: Waydroid is now running, and `waydroid adb connect` reached `192.168.240.112:5555`, but `adb devices -l` reported `unauthorized`. The running headless Weston session also denied output capture. No screenshot was saved.
- **PASS** for the Waydroid smoke test after host ADB key provisioning: `adb -s 192.168.240.112:5555 get-state` returned `device`; `am start -W` opened `dev.droid007/.MainActivity` in 994 ms. Captured the app with `exec-out screencap -p` (`screenshots/waydroid-counter-xrbNKq.png`), then tapped Increment and verified `Count: 1` with UI Automator.

## HotSwan smoke test on Waydroid

- On 2026-12-30, tested revision `f017eb6` in a temporary project copy with a separate application ID (`dev.droid007.hotswan`), HotSwan CLI/compiler plugin 2.4.3, Kotlin 2.3.21, AGP 9.1.1, Gradle 9.3.1, and SDK/build tools 36. Waydroid was API 33. These pins are for the probe; the checkout still uses its original build pins.
- Reviewed `hotswan setup` before applying. `setup --apply` rolled back after a Kotlin plugin classpath error; applying HotSwan directly in the app module built successfully. `hotswan run` timed out while checking the server; explicit APK install/activity launch followed by `hotswan doctor --device 192.168.240.112:5555` worked.
- With the original inline activity body, HotSwan reported `NOT_RELOADABLE` for `MainActivity.onCreate`; the title changed but the counter reset. Moving the UI into a top-level `CounterScreen` composable in the probe let `hotswan reload app/src/main/java/dev/droid007/MainActivity.kt --device 192.168.240.112:5555` apply all three title edits, including reverting to `007droid`.
- **PASS** for the probe: every reload changed pixels and kept `Count: 1`, the same process, and the same APK update timestamp. CLI wall times: 5.71 s, 5.29 s, 5.44 s (median 5.44 s, slowest 5.71 s); build/install/launch baseline for the probe was 8.85 s. Inspected `screenshots/hotswan-waydroid-compare.png` and `screenshots/hotswan-waydroid-zoom.png`. Removed the probe APK and verified the normal APK still showed the counter.
- The temporary probe was superseded by the project workflow verified at G1 above.

### G1 · Repeatable Waydroid debug loop

- Tested workflow committed as `0ca1d4f`. `build-debug` uses the normal pinned toolchain. The `waydroid` profile verifies the live local guest before using its ADB serial. The OpenCode skills linked from `AGENTS.md` cover the build, target setup, and visual review.
- **PASS**: `devenv --no-tui shell -- build-debug` built the debug APK in 22.3 s. `devenv --no-tui --profile waydroid shell -- waydroid-check` verified `192.168.240.112:5555` in 12.8 s. `devenv --no-tui --profile waydroid shell -- waydroid-deploy` installed and opened `dev.droid007/.MainActivity` in 1.5 s. `devenv --no-tui --profile waydroid shell -- waydroid-shot` captured the rendered counter in 2.8 s; inspected `screenshots/waydroid-SMnV4y.png` locally. The default shell does not expose the Waydroid commands. The Waydroid profile assumes a provisioned host and authorized ADB.

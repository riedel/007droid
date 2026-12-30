# Development log

## Restart handoff

The current product is **an Android SSH agent with per-request approval**. [PLAN.md](PLAN.md) replaces the earlier disk-unlock plan. The only app code in the checkout is the Compose counter, `dev.droid007/.MainActivity`; it has no network permission. The SSH agent, approval UI, test lab, helper, push, and hardware signer are not implemented. The uploaded README mentioned two product mockups; neither image was supplied. The images already under `screenshots/` show the counter or the HotSwan probe.

Development is **Waydroid first**: finish the shell and HotSwan loop, then exercise the product and recovery in Waydroid before touching a physical device at G8. The future SSH lab uses disposable unprivileged processes on Linux, not a container engine. Podman, KVM, and an AVD are not acceptance requirements.

### Gate audit · 2026-12-30

| Gate | Reusable evidence | Still open |
|---|---|---|
| G0 | `devenv --no-tui shell -- doctor` verified the SDK/toolchain (JDK 17.0.21.1, ADB 37.0.4). In another shell, `./gradlew :app:testDebugUnitTest :app:assembleDebug` succeeded in 2 s with no downloads noted. | Gradle reported `testDebugUnitTest NO-SOURCE`; no JVM test ran. The version catalog, split of legacy AVD tooling from the default shell, and fresh-checkout cold/warm acceptance remain open. |
| G1 | The live `waydroid-check` passed again. The repository build/deploy/screenshot loop works. Three state-preserving, pixel-verified HotSwan edits passed in a temporary build. | Integrate the opt-in HotSwan configuration and serial-scoped reload command in the repository. Measure five warm edits, check CLI versus watch for literal-only edits, and verify a clean normal build with the final edit. |
| G2–G9 | None. | Pending. |

### Resume here

1. **Close G0.** Add a real JVM smoke test and finish the shell and version catalog specified in the plan. Run the combined JVM/APK command in a fresh checkout and repeat warm. The checked-in `devenv.lock` pins the Android environment; record deliberate toolchain changes separately when integrating HotSwan at G1.
2. **Reuse the current UI loop.** On this x86_64 NixOS guest, the host owner already enabled Waydroid, started headless Weston, and authorized the host's ADB public key. From a `devenv --profile waydroid shell`, use `build-debug`, `waydroid-check`, `waydroid-deploy`, and `waydroid-shot`; see [README.md](README.md#waydroid-and-hotswan) and the skills linked from [AGENTS.md](AGENTS.md). `192.168.240.112:5555` was the observed serial, not a pin. Reuse the running session and resolve the serial afresh. A frozen container can be brought to the foreground. An `unauthorized` transport still needs approval, even if `waydroid adb connect` says it connected. For this headless guest the host owner added only the public key to the guest's `/data/misc/adb/adb_keys` using privileged `waydroid shell`; noninteractive `sudo` was unavailable. Capture over authorized ADB, not Weston's protected output-capture interface.
3. **Make the successful HotSwan probe repeatable at G1.** Keep reload in an opt-in debug package. The probe needed a top-level `CounterScreen`, direct plugin application in the app module, and manual install/launch followed by `hotswan doctor` when `hotswan run` timed out. Three reloads took 5.29–5.71 s versus 8.85 s for build/install/launch; whether `watch` takes the literal-only fast path remains to be verified. The exact pins and evidence are below. Keep the normal app build free of live injection.
4. **Use host processes for G3 onward.** Put workstation, target, and later shim/push fixtures on distinct loopback ports with disposable keys and private runtime paths. Guest-to-host lab reachability via ADB reverse is **not yet verified**. ADB status and screenshots only prove the UI loop. Keep Waydroid as the test target until G7 passes; G8 introduces a physical device with the software signer first.
5. **Restart from the committed workflow.** `f017eb6` is the initial environment commit and `0ca1d4f` adds the verified Waydroid commands. The skills and plan are versioned with this handoff. Screenshots are ignored and `/tmp/opencode` logs are transient; the outcomes and reproduction details are recorded here. Free disk was about 2.2 GiB at the audit, worth rechecking before pulling another toolchain.

## 2026-12-30 · G0 · JVM smoke test

- **PASS** for the JVM sub-gate on `c2669ad` plus the test and catalog changes: `devenv --no-tui shell -- ./gradlew :app:testDebugUnitTest --tests 'dev.droid007.ComposeRuntimeSmokeTest'` took about 17 s with the existing Gradle cache and no reported downloads. The XML reported one test, zero failures or errors. It exercises the Compose state primitive used by the counter on the host JVM.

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
- **PENDING**: integrating the compatible toolchain and reload workflow into the project.

### G1 · Repeatable Waydroid debug loop

- Tested workflow committed as `0ca1d4f`. `build-debug` uses the normal pinned toolchain. The `waydroid` profile verifies the live local guest before using its ADB serial. The OpenCode skills linked from `AGENTS.md` cover the build, target setup, and visual review.
- **PASS**: `devenv --no-tui shell -- build-debug` built the debug APK in 22.3 s. `devenv --no-tui --profile waydroid shell -- waydroid-check` verified `192.168.240.112:5555` in 12.8 s. `devenv --no-tui --profile waydroid shell -- waydroid-deploy` installed and opened `dev.droid007/.MainActivity` in 1.5 s. `devenv --no-tui --profile waydroid shell -- waydroid-shot` captured the rendered counter in 2.8 s; inspected `screenshots/waydroid-SMnV4y.png` locally. The default shell does not expose the Waydroid commands. The Waydroid profile assumes a provisioned host and authorized ADB.

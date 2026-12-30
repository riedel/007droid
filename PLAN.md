# Android approval for NixOS LUKS unlock

Start with a visible edit on an emulator. The first useful MVP ends at G3 when a notification opens a request and the user can send a disposable test value over SSH to a local fixture. No stored secrets, real disks, broker or attestation in that MVP.

The eventual target is a Proxmox SEV-SNP guest without a TPM. An Android phone verifies the guest before releasing a dedicated LUKS unlock secret. Treat the hypervisor, network and notification service as untrusted in that design. The early SSH demo assumes a trusted local development host.

## Working agreement

Start at G0. All gates are pending. Work on one gate at a time. Record the command, observed result, evidence and any limitation before advancing. A failed gate stays open. Agree changes to acceptance criteria with the user. Commands named below are proposed project scripts to implement as needed. Keep the first loop runnable independently of all later tooling.

## G0 · Reproducible development shell

- Inspect the repository and NixOS host first. Identify CPU architecture, accessible /dev/kvm, available RAM and disk, display or headless operation, Nix and devenv versions. If developing inside another VM, check nested acceleration with emulator -accel-check.
- Commit devenv.nix, devenv.yaml, devenv.lock and the Gradle wrapper with its distribution checksum. Use the devenv Android module. Pin one compatible JDK, Android Gradle plugin, Kotlin and Compose compiler plugin, Compose BOM, SDK platform, build tools and one matching emulator image. Prefer API 35 on x86_64 KVM for the first AVD if supported. Check licenses with the user where needed.
- Implement doctor and avd-start in devenv. Keep the SDK read-only and AVD data, Gradle cache and emulator state writable outside the Nix store. Ignore local state, screenshots and .hotswan/. Avoid mixing system and shell adb binaries. Keep Studio optional.
- Create one Kotlin app module with one Compose activity, a label and a counter button. No network permissions yet. Start one dedicated AVD, wait for adb and sys.boot_completed=1 with a bounded timeout. Select its serial explicitly. Avoid starting services on every shell entry.

**Pass** when a fresh devenv shell can run doctor, build with ./gradlew :app:assembleDebug, boot the AVD and display the activity. Document the exact commands and versions. Repeat from a second shell without manual IDE setup. Podman and physical devices are optional here.

## G1 · Fast visual feedback before feature work

1. Implement run-debug, shot and ui-check. Build incrementally, install the APK with adb -s "$ANDROID_SERIAL" install -r and launch the explicit activity. Save a baseline PNG using adb -s "$ANDROID_SERIAL" exec-out screencap -p. Keep the emulator and Gradle daemon warm.
2. Pin the [HotSwan CLI and plugin](https://hotswan.dev/blog/compose-hotswan-cli) compatibly. Review the dry run of hotswan setup before applying changes. Use hotswan run, hotswan doctor and hotswan reload on the isolated emulator. Try hotswan watch for manual work. Verify device selection before any install. Keep instrumentation out of device security tests and release builds.
3. Increment the counter, edit visible copy, reload and inspect compare.png and zoom.png under .hotswan/runs/. Compare hotswan ui tree with the actual pixels. Record whether state survived. Revert the edit and repeat. Rebuild normally for changes to dependencies, manifests or unsupported code.
4. Time three warm changes from save to verified pixels. Record median, slowest and baseline reinstall time. Aim for under five seconds median as a working target. If HotSwan fails, try Android Studio Live Edit or incremental reinstall. Ask whether the observed fallback is fast enough if the target is missed.

**Pass** when three edits are visible and verified, the counter is operable, a normal rebuild reproduces the final screen and the loop is documented. Save one sanitized before/after pair. Do not spend a sprint tuning the emulator.

## G2 · Local notification and decision

Build one screen with a trusted local fixture name, expiry, masked test input, Approve and Deny. A debug-only button creates a synthetic request and posts a local Android notification. Handle notification channel setup and Android 13+ permission refusal. Tapping the notification opens the request by opaque ID. Require explicit approval inside the app. No secret in intents, notifications, saved state or logs.

Use a small state model with pending, sending, accepted, denied, expired and failed states. Replace SSH with an in-memory fake. Expire requests on process loss. Disable duplicate submits. Distinguish an acknowledgement from actual disk unlock.

**Pass** when unit tests cover expiry, denial, duplicate taps and stale IDs. On the emulator, open the notification from the background, approve once, deny another and test permission refusal. Inspect screenshots of pending, denied and accepted states using dummy data. No network calls.

## G3 · Local SSH fixture and first MVP

- Add rootless Podman to devenv tooling. Check podman info reports rootless operation and verify subordinate UID/GID mappings and NixOS helper wrappers. Host configuration belongs in a documented optional NixOS snippet. Ask before changing it. Never fall back to privileged containers.
- Provide fixture-up, fixture-test and fixture-down. Start a disposable OpenSSH container from a pinned image on 127.0.0.1:2222. Generate temporary host and client keys outside the repo in a private runtime directory. Pin the host public key from fixture creation. Restrict the test account to a forced command, no PTY or forwarding. Clean up keys, container and port mappings on exit.
- Use adb -s "$ANDROID_SERIAL" reverse tcp:12222 tcp:2222. Connect from the app to 127.0.0.1:12222. Confirm reachability and host pin independently. Use a maintained Android-compatible SSH library with strict host verification and timeouts. Provision disposable fixture credentials through debug-only tooling. Never ship them in the APK.
- Replace the fake with a single SSH operation. Send a request ID and one bounded dummy value on stdin. The fixture checks the ID, expiry and expected disposable value, consumes the request once and returns a fixed acknowledgement. Do not echo input. Keep input in memory only and clear it after submission or cancellation. No Keystore work yet.

**Pass** when the G2 notification flow reaches the fixture exactly once. Prove denial sends nothing, a changed host key fails before sending, wrong input fails, replay fails and a dropped connection yields an honest unknown result without retry. Verify teardown and repeat from a clean fixture. Demonstrate the MVP and review the next priority with the user.

## G4 · Remote ADB and physical Keystore

First repeat G3 on an explicitly selected authorized phone with dummy values. Prefer paired Android wireless debugging on a trusted network or a protected tunnel. Distinguish a remote device from a remote adb server. With a remote server, reverse forwarding terminates there. Arrange a protected path back to the fixture and test it separately. Never expose an unauthenticated adb listener.

Use a separate non-instrumented test variant. Generate an Android Keystore AES-GCM wrapping key requiring per-use strong biometric authentication. Use BiometricPrompt with CryptoObject. Store only a wrapped random test secret and its IV in app-private storage excluded from backup. Inspect KeyInfo security level on the physical phone and record TEE, StrongBox or software. Do not silently downgrade. Keep the raw unlock secret transient after unwrapping.

**Pass** when successful authentication permits one operation and cancellation, invalidation and missing keys fail closed. Verify restart, re-enrollment and lack of plaintext persistence. Test destructive enrollment changes only on a designated test phone with consent. Record evidence without capturing personal screens. An emulator cannot certify hardware backing.

## G5 · Real request delivery and disposable NixOS boot

Split into two independent checks. Keep using test values.

1. Choose a reachable return path with the user. Start with self-hosted ntfy as a wake-up signal if suitable. Resolve an opaque ID against a locally registered endpoint. Never take host, key or command from notification content. Test background delivery, offline expiry, duplicates and spoofed notifications. Require user action every time.
2. Boot a disposable QEMU NixOS VM with a throwaway LUKS volume and a systemd initrd. Use a restricted SSH helper that selects only the expected active cryptsetup request through the systemd password agent interface. Preserve local rescue. Distinguish answer submission from verified boot completion. Do not experiment on the user's root disk.

**Pass** when a genuine boot request reaches the phone, denial leaves the volume locked, approval boots the VM and local recovery works during network failure. Record boot evidence. This proves integration only. Static initrd SSH keys cannot establish trust against the hypervisor.

## G6 · SNP feasibility and attested release

**G6a, feasibility.** Inspect the actual Proxmox launch configuration and /dev/sev-guest availability. Establish independently what the launch measurement covers. For disk boot, document how trusted firmware enforces the kernel, initrd, command line and verifier configuration. Investigate measured direct boot if needed. Derive expected measurements from trusted build inputs. If only firmware is covered and later code is unconstrained, stop. A guest-provided hash alone is insufficient.

**G6b, verification.** Evaluate google/go-sev-guest behind a narrow Android binding using offline test vectors. Verify AMD certificate chain, signature, minimum TCB, guest policy including debug disabled, expected measurement and freshness. Bind a phone nonce and the guest-generated ephemeral session public key to REPORT_DATA using a reviewed protocol. Require proof of possession on the same connection. Never release to a separate static SSH endpoint. Decide how to distinguish approved instances from clones and handle rollback, host migration, update enrollment and revocation.

**G6c, release.** Verify evidence before biometric approval. Release only over the verified session. Disable all debug shortcuts. Test stale evidence, substituted session keys, wrong images, unacceptable TCB and bad chains. Each must prevent secret release. Test a valid boot on disposable SNP infrastructure.

**Pass** only after reviewing the threat model, verified boot coverage, negative tests and recovery with the user. Keep a separate offline recovery key. Production enrollment is a separate decision.

## References for implementation

- [devenv options](https://devenv.sh/reference/options/) and [Android Compose iteration](https://developer.android.com/develop/ui/compose/tooling/iterative-development)
- [ADB](https://developer.android.com/tools/adb), [Android Keystore](https://developer.android.com/privacy-and-security/keystore) and [rootless Podman](https://docs.podman.io/en/latest/markdown/podman.1.html)
- [systemd password agents](https://systemd.io/PASSWORD_AGENTS/) and [NixOS remote disk unlocking](https://wiki.nixos.org/wiki/Remote_disk_unlocking)
- [Linux SNP guest API](https://www.kernel.org/doc/html/latest/virt/coco/sev-guest.html), [go-sev-guest](https://github.com/google/go-sev-guest) and [sev-snp-measure](https://github.com/virtee/sev-snp-measure)

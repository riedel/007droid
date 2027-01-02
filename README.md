# 007droid

**Your SSH agent, undercover on Android.**

Keep your private SSH keys on your phone. Use them from your laptop, a remote development machine, or a coding sandbox. When a computer asks to sign in, 007droid shows you the destination and lets you approve once or deny.

## Screenshots

The app separates SSH keys, trusted machines, and recent activity into three pages. Screenshots use the Light color scheme:

| Keys | Machines | Activity |
|:---:|:---:|:---:|
| <img src="docs/screenshots/readme-keys.png" width="220" alt="SSH keys page"> | <img src="docs/screenshots/readme-machines.png" width="220" alt="Machines page"> | <img src="docs/screenshots/readme-activity.png" width="220" alt="Activity page"> |

## One phone, several computers

You open a project on a new development machine. You want to pull from Git without leaving a private key behind.

1. **Connect the machine.** Use its existing SSH server to forward a private agent socket.
2. **Work as usual.** Run `git pull` or `ssh`. Your SSH client asks the phone for a signature through `SSH_AUTH_SOCK`.
3. **Check the request on Android.** Do the account and server match what you just started? If your phone shows an unexpected request, tap **Deny**.
4. **Approve once.** The computer receives a signature for that SSH authentication; the private key is not sent to the server.

The server accepts a standard SSH public key. You can keep using your existing terminal, Git client, or IDE if it supports the configured SSH agent and session binding.

## What 007droid checks—and what it does not

| What you see | What it tells you |
|---|---|
| Destination | The SSH session proved possession of the destination host key. Configured key bindings constrain that host key and, unless blank, the SSH username. The configured host name is a label, not DNS verification. |
| SSH username and key | The phone checks the account and selected key used by the signing request. |
| Workstation connection | The enrolled host-key pin authenticates the SSH server endpoint carrying the request; it does not prove which physical machine, app, repository, or command is on the other end. |

SSH has separate algorithms for **key exchange**, **host authentication**, and
**user signatures**. With the bundled provider, the current SSH transport offers
`mlkem768x25519-sha256` first and retains classical key-exchange options for
interoperability; the server's negotiation determines what is actually used.
This hybrid key exchange does not make the server host key or the app's signing
key post-quantum. Host authentication and user signatures use separate
algorithms from transport key exchange.

Destination and workstation host-key pins can use Ed25519, ECDSA P-256/P-384/
P-521, or RSA keys with SSH's SHA-2 signature algorithms. RSA host-key pins
are accepted regardless of modulus size for interoperability; smaller RSA
keys may not provide adequate cryptographic strength. NIST's RSA size guidance
describes signature strength and is not enforced as a host-pin parsing rule.
This exception applies only to remote host-key pins; newly generated RSA
user-signing keys should remain at least 2048 bits.
Each pin remains
bound to the exact public-key blob and must be confirmed by comparing its
fingerprint with a trusted source; discovery alone does not establish trust.
The app's NIST transition summary is dated December 30, 2026. NIST marks P-256
and Ed25519 deprecated now and schedules new use to be
disallowed after December 31, 2027. RSA and curves P-384 and larger are
scheduled to become deprecated after December 31, 2028; quantum-vulnerable
public-key algorithms are planned to be generally disallowed after December
31, 2032. The app shows these dates beside signing-key and host-key flows and
links to NIST's live, changeable timeline:
<https://csrc.nist.gov/projects/crypto-transitions/timelines>. SSH
interoperability support is not a NIST endorsement.

An SSH key with no destination bindings can sign for any live host-bound destination; it does not require a previously enrolled destination pin. **Approve once covers one signing request, not one shell command or Git operation.** After login, the server may permit many operations. Use server-side least privilege—for example, a read-only deploy key for a sandbox that should only fetch.

007droid is a signing gate, not a command sandbox or a network proxy. It cannot verify your intended application, repository, or command, and a compromised workstation can ask for signatures or misrepresent its intent. Do not approve an unexpected request.

The current app supports direct SSH socket forwarding through an enrolled workstation. The optional [Linux context helper](https://github.com/riedel/007droid/issues/4) and [UnifiedPush wake-up](https://github.com/riedel/007droid/issues/5) are open issues, not implemented features. App/repository context and push wake-ups are not available today; any future helper-supplied context must not be treated as destination proof.

**Key types have different protections:**

- **Locally generated Android Keystore keys** are non-exportable through the app. The current app does not request per-signature biometric authentication or guarantee StrongBox isolation; see the open [StrongBox signing issue](https://github.com/riedel/007droid/issues/8).
- **Software keys** are wrapped at rest with Android Keystore and can be exported only through an explicitly password-protected configuration. They are not hardware-backed.

A compromised phone or Android system can undermine either protection.

If the connection drops during approval, the controller cancels the pending decision. Reconnect and start a fresh sign-in. Model tests cover request expiry and replacement, but there is no end-to-end live-tunnel-loss test.

Protocol/model tests cover host-bound destination and username checks, one-signature behavior, approval expiry, and acceptance/rejection of the pinned SSH endpoint key. Android-backed tests cover Keystore non-exportability and encrypted software-key export; CI assembles those tests but does not run them. There is no live workstation handshake/tunnel test or physical StrongBox test. See the [architecture map’s test evidence and limits](docs/architecture.md#invariants-and-evidence).

## Keep control of your keys

- **Choose where a key works.** Add destination host-key and username bindings. Leaving bindings empty permits any live host-bound destination.
- **Understand key storage.** Android Keystore keys are non-exportable through the app; software-key export requires a password-protected bundle. StrongBox-backed, biometric-per-signature signing is not yet implemented.
- **Prepare for a lost phone.** Register a separate recovery key before relying on 007droid. Keep it somewhere safe. A non-exportable key cannot be copied to a replacement phone.
- **Retire a workstation or phone.** Revoke a workstation pairing on Android. If you lose the phone, use your recovery access to remove its public keys from each server and Git account. Close existing sessions separately.

## Development status

The feature roadmap is tracked in [GitHub issues](https://github.com/riedel/007droid/issues?q=is%3Aissue+is%3Aopen+label%3Aenhancement). The issue descriptions contain short acceptance checklists; their first comments retain implementation detail. For source ownership, trust boundaries, and representative runtime flows, see the [architecture map](docs/architecture.md). For local build and test instructions, see [Development environment](#development-environment).

## Alpha releases

Pushing a `v*` tag builds and publishes one debug-signed 007droid APK as a GitHub prerelease, and creates a GitHub artifact attestation. It is a user-test build, not a production release; install it only for testing and do not rely on test-device keys. The workflow initializes disposable debug-only screenshot profiles in a clean Android emulator and opens a pull request with any screenshot changes for review. No demo credentials are bundled in the APK or release artifact. See [the release workflow](.github/workflows/alpha-release.yml).

After downloading an APK and its `.sha256` file from a release, verify the checksum with `sha256sum -c 007droid-v<TAG>.apk.sha256` and the provenance with `gh attestation verify 007droid-v<TAG>.apk -R riedel/007droid`.

The project is licensed under the [MIT License](LICENSE). Contributors make no claim of copyright in portions generated solely by AI to the extent those portions are not protected by copyright; this does not change the license for human-authored contributions or the terms for third-party materials.

The app's global menu includes an offline **Third-party licences** screen. Its full license texts and dependency metadata are generated from each Android variant's resolved runtime dependencies and packaged into that variant's APK. CI checks the debug and release APK assets and fails if a dependency has no declared license or bundled license text. This generated inventory does not replace review of dependency-specific copyright notices or assets not managed by Gradle.

## Development environment

The shared Android environment and portable agent skills are pinned as the [`devenv-android` submodule](https://github.com/riedel/devenv-android) at `.agents/skills/android-dev-kit`. **After a fresh clone, pull it before using the build/deploy commands**:

```sh
git clone --recurse-submodules https://github.com/riedel/007droid.git
# For an existing clone:
git submodule update --init --recursive
```

Run commands from the repository root on x86_64 Linux with Nix and devenv. The consumer's `devenv.yaml` and `devenv.lock` pin the SDK/toolchain inputs. The shell puts `adb`, `aapt`, and other pinned tools on `PATH`; Gradle writes to `.gradle-user-home/` in the checkout. App-specific package, launcher activity, build task, and APK path live in `config/android-app.env`; the reusable module and scripts live in the submodule.

Entering the devenv shell installs the configured pre-commit hook. Kotlin changes are checked with Spotless/ktlint before commit; apply fixes with `devenv --no-tui shell -- ./gradlew spotlessApply`.

```sh
devenv --no-tui shell -- doctor
devenv --no-tui shell -- ./gradlew :app:testDebugUnitTest :app:assembleDebug
```

The normal debug pins are JDK 17, Gradle 9.3.1, Android Gradle Plugin 9.1.1, Compose compiler 2.3.21, Compose BOM 2025.05.00, and Android API 36 with build tools 36.0.0. Gradle plugin and library versions live in `gradle/libs.versions.toml`. For an APK without tests, run `devenv shell -- build-debug`; it writes `app/build/outputs/apk/debug/app-debug.apk`. Neither command needs a running Android target. The legacy emulator and system image are available via `devenv --profile avd shell -- avd-start` and aren't part of the Waydroid workflow.

### Generated KDoc reference

For the higher-level architecture map, see [architecture docs](docs/architecture.md).
The compact generated references are grouped by package:
[application](.agents/skills/007droid-architecture/references/kdoc/app.md),
[approval](.agents/skills/007droid-architecture/references/kdoc/approval.md),
and [lab](.agents/skills/007droid-architecture/references/kdoc/lab.md). After
changing source KDoc or Dokka settings, regenerate the tracked files from the
repository root:

```sh
devenv --no-tui shell -- ./gradlew :app:compactDokkaPublication
```

CI runs the same task and checks that the committed references are current. Dokka's raw per-symbol output stays under ignored `app/build/`; it is not committed.

If `~/.android/007droid-debug.keystore` exists, Gradle uses it for debug signing; otherwise, Gradle uses the Android Gradle Plugin's default debug keystore, whose location follows Android user-home configuration. For stable app updates across worktrees, create `~/.android/007droid-debug.keystore` once. This is a local debug-only signing key and must not be committed:

```sh
install -d -m 700 "$HOME/.android"
(
  umask 077
  keytool -genkeypair -noprompt -storetype JKS \
    -keystore "$HOME/.android/007droid-debug.keystore" \
    -storepass android -alias AndroidDebugKey -keypass android \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Android Debug,O=Android,C=US"
)
```

If you already have a debug build installed and want to keep updating it, copy the exact debug keystore that signed that build to `~/.android/007droid-debug.keystore` before building; do not generate a different key for that install. Find the keystore used by the original checkout rather than assuming it is under `$ANDROID_USER_HOME`. Android rejects an update signed with a different key. Alternatively, uninstall the existing app before switching keys, but uninstalling removes the app's local data.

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
bash .agents/skills/android-dev-kit/scripts/waydroid-phone.sh primary waydroid-shot
```

`primary` uses 1080 × 2400 at 440 dpi. `short`, `large` and `largest` use 1080 × 2100 at 480 dpi with 1×, 1.5× and 2× text respectively. The wrapper temporarily changes the entire guest display for the duration of the command. It requires a guest without display overrides or an explicit font scale, then restores and checks those settings on exit. Use it exclusively, with permission, and avoid interrupting ADB.

`waydroid-check` requires authorized ADB and a booted guest. `waydroid-shot` prints a local PNG path under `screenshots/`. If you started a disposable session for this loop, stop it with `waydroid session stop` before closing Weston.

The shared Waydroid workflow reads app-specific package, launcher activity, display name, and APK path from `config/android-app.env`. Override individual values with `ANDROID_APP_*` environment variables, or set `ANDROID_APP_CONFIG` to another trusted env file.

To regenerate the screenshots used in this README, with the primary phone profile and Light color scheme:

```sh
devenv --no-tui --profile waydroid shell -- bash scripts/readme-screenshots.sh
```

The script builds and installs the regular debug APK, initializes synthetic software-key profiles through a debug-only action, selects Light in the app’s overflow menu, and captures Keys, Machines, and Activity to `docs/screenshots/readme-{keys,machines,activity}.png`. Demo credentials are generated for each run and never enter source control or the release APK. It uses the submodule's `waydroid-phone.sh primary`, which restores and verifies the guest display settings afterward.

For live Compose edits, reuse the running guest from the opt-in HotSwan shell:

```sh
devenv --profile hotswan shell
hotswan-waydroid launch
# Edit Compose code, then:
hotswan-waydroid reload app/src/main/java/dev/droid007/approval/ApprovalScreen.kt
# Or start this before making edits:
hotswan-waydroid watch
```

`launch` builds and installs `de.tillr.droid007.hotswan`, then checks readiness. The wrapper keeps HotSwan's artifacts and Gradle task history separate from the normal build. All commands resolve the local Waydroid serial again; `watch` keeps the serial verified at startup. Keep state outside the composable being edited so a structural reload can replace the screen without resetting it. Use `launch` again for changes that need a reinstall, such as a new resource or manifest change. Normal `build-debug` and `waydroid-deploy` still use `de.tillr.droid007` without HotSwan.

### Waydroid keyboard and speech

For the project-owned facilitator trace and future-run checklist, use the
[`007droid-a11y-review` skill](.agents/skills/007droid-a11y-review/SKILL.md).
The debug-only trace requires a separate participant workspace with a strict
one-command tool allowlist; do not rely on prompt instructions for isolation.
Human audible TalkBack validation remains a separate check.

For the optional Mobium MCP server, build the patched v0.2.0 binary from the repository root with Go 1.25+ and Git:

The standalone build shell is generated by [nixomatic](https://nixomatic.com/?p=go,git).
Use either Nix directly or the Docker form below; both commands are kept here so
future runs can reproduce the same tool environment.

```sh
nix develop 'https://nixomatic.com/?p=go,git' --accept-flake-config --command bash .agents/skills/android-dev-kit/scripts/build-mobium-waydroid.sh
```

Or build with Docker:

```sh
docker run --rm -v nix-store:/nix -v "$PWD:/workspace" -w /workspace nixos/nix nix \
  --extra-experimental-features 'nix-command flakes' develop 'https://nixomatic.com/?p=go,git' \
  --accept-flake-config --command bash .agents/skills/android-dev-kit/scripts/build-mobium-waydroid.sh
```

Use `./build/mobium mcp --device SERIAL` with the serial from `waydroid-check`. Focus an editable field before `app_keyboard`. For `app_speech`:

1. Open eSpeak once to initialize the voices. Select eSpeak as Android's speech engine. Use TalkBack with package `com.google.android.marvin.talkback`.
2. On a disposable test screen, set TalkBack → Advanced settings → Developer settings → Log output level to **VERBOSE**, confirm the warning, and verify **VERBOSE** is displayed. Until the confirmation is accepted, the recorder may capture no speech fragments. Android logs spoken text. Keep secrets off screen and restore **ERROR** immediately after testing.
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

### Disposable SSH lab: server A socket to server B

The debug APK is the same app used for ordinary enrollment and disposable lab regressions. Build it locally with:

```sh
devenv --no-tui shell -- ./gradlew :app:assembleDebug
```

The normal debug APK is `app/build/outputs/apk/debug/app-debug.apk`; its app-specific deployment settings are in `config/android-app.env`. This build requires network access. The Android target (for example Waydroid) must be able to SSH to server A. The fixture-only `LabActivity` and screenshot-profile initializer are debug-only; the lab activity is not a launcher and requires Android's `DUMP` permission.

The fixed bottom bar separates **Keys**, **Machines**, and **Activity**. Import and export are global actions in the top-right three-dot menu. **Export config** writes version-1 JSON with labels, endpoints, host pins, and allowlists. Password protection uses PBKDF2-HMAC-SHA256 and AES-256-GCM. **Import config** asks you to verify every host fingerprint, creates fresh Android Keystore keys, restores software keys only from a password-protected bundle, and remaps allowlists. Keystore aliases and private keys never leave the device. Software private keys are encrypted at rest with an Android Keystore wrapping key; password-protected export is an explicit choice.

The mounted socket can sign host-bound SSH requests with the selected enrolled key. Adding a key with `ssh-add` over that socket requires an on-phone confirmation that identifies the uploading workstation, key fingerprint, and configured destination. An accepted key is stored as an exportable software key, is not hardware-backed, and is **not** added to any workstation allowlist; select it on Home and reconnect before use. The Home add-key form also offers a locally generated exportable software key. Keystore-generated keys remain non-exportable.

1. **Prepare server A.** Pick the account that will run SSH from A to B. Create a private parent directory for the configured socket, owned by that account with mode `0700`. Permit remote Unix-socket forwarding for this account (`AllowStreamLocalForwarding remote`). Configure a transport-only public key from the app in that account’s `authorized_keys` with `restrict,port-forwarding`. `StreamLocalBindUnlink yes` can support recovery after an abrupt phone exit only when the configured socket is reserved in that private directory; otherwise remove a stale socket only after confirming the old tunnel is gone. 007droid never unlinks a path.
2. **Add the workstation on Home.** Enter A’s `hostname:port`, SSH account, exact absolute socket path on A, and the trusted OpenSSH host public key. Compare the displayed SHA-256 fingerprint with a trusted source and check the confirmation box. Copy the separate transport public key to A. Select the destination signing key allowed for this socket, then connect.
3. **Enroll the signing key.** On Home, add a key for B using its SSH username and trusted destination host public key. Verify the shown SHA-256 fingerprint and install the generated public key on B’s account (use a restrictive `authorized_keys` entry such as `restrict`). By default, signing keys use Android Keystore and are non-exportable; explicitly opted-in software keys are exportable only through a password-protected bundle. Transport keys remain separate Android Keystore entries. Each connected workstation currently allows one signing key.
4. **Use the mounted socket from A.** In a shell on A, set `SSH_AUTH_SOCK` to the exact path entered in 007droid and run `ssh user@server-b`. Configure that stock SSH client with strict `known_hosts` checking for B. 007droid verifies A’s SSH host key for the tunnel and verifies B’s host-bound SSH session and username before showing **Approve once**. Disconnect on Home when finished.

This flow has been exercised against two disposable OpenSSH servers, including importing their public configuration, authorizing newly generated public keys, mounting the socket, and approving a successful stock SSH login. It is not production-ready pairing guidance: use a disposable authorized endpoint first and keep A’s socket directory private. Never paste private keys into logs.

`scripts/lab-waydroid-test.sh` exercises direct and forwarded fixture scenarios using the same debug APK. Use disposable endpoints; this app has network access.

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

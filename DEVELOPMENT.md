# Development log

## 2026-12-30 · G0 · initial environment

- Revision: the initial G0 commit containing this entry; no prior gate record.
- Host: x86_64 NixOS 26.05 KVM guest, Nix 2.34.9, devenv 2.5.0, 38 GiB RAM and 24 GiB free before setup. No display, `/dev/kvm`, or guest VMX/SVM flags. No host configuration was changed.
- The default devenv Android backend failed before shell entry: its Android build-tools derivation needed an i686 `ncurses` build, and the VM could not execute the 32-bit Bash builder. Switched to the pinned `android-nixpkgs` backend.
- `devenv --no-tui update` generated the lockfile. The wrapper JAR matched Gradle’s published SHA-256; Bash and Nix syntax checks passed.
- `devenv --no-tui shell -- ./gradlew :app:assembleDebug` first succeeded in 131 s (including dependency downloads). APK: `app/build/outputs/apk/debug/app-debug.apk`.
- Emulator setup needed its own `libc++` ahead of the SDK build-tools libraries. The default 10 GiB userdata partition exceeded available disk after SDK setup, so the project AVD uses 2 GiB.
- `devenv --no-tui shell -- doctor` passed in 0.5 s (JDK 17.0.21.1, ADB 37.0.4, emulator 37.4.5.0). `emulator -accel-check` reported missing VMX/SVM. A fresh shell rebuilt the debug target in 2.1 s with warm caches.
- The Nixomatic bootstrap in `README.md` also ran `doctor` successfully (devenv 2.4.0, 12.7 s). `aapt dump permissions` confirmed the debug APK has no network permission.
- **PENDING**: application launch on the project AVD.

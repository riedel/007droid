# 007droid

The current milestone is G0: build and run a minimal Android Compose app from a pinned NixOS development shell. See [PLAN.md](PLAN.md) for the gates and [DEVELOPMENT.md](DEVELOPMENT.md) for verification results.

## Development environment

Run these commands from the repository root on x86_64 Linux with Nix and devenv. The devenv Android module uses the pinned `android-nixpkgs` backend, which avoids the default backend’s 32-bit Nix build dependency. The SDK is read-only in the Nix store. Gradle and the emulator write to `.gradle-user-home/` and `.android/` in the checkout.

```sh
devenv shell
doctor
./gradlew :app:assembleDebug
unset ADB_SERVER_SOCKET ANDROID_ADB_SERVER_ADDRESS ANDROID_ADB_SERVER_PORT
ANDROID_SERIAL="$(avd-start)" && export ANDROID_SERIAL
adb devices -l
adb -s "$ANDROID_SERIAL" install -r app/build/outputs/apk/debug/app-debug.apk
adb -s "$ANDROID_SERIAL" shell am start -W -n dev.droid007/.MainActivity
```

Continue to ADB only after `avd-start` succeeds. It starts or reuses the project AVD on `emulator-5560`, checks its name, and waits for Android to finish booting. Use `--headless` to suppress the window (also automatic without an X11/XWayland display). The default path needs accessible `/dev/kvm`; `--software` opts into slow software emulation. Stop this AVD with `adb -s "$ANDROID_SERIAL" emu kill`. Run all ADB commands inside the same development environment.

The pins are JDK 17, Gradle 8.11.1, Android Gradle Plugin 8.10.1, Kotlin and its Compose compiler plugin 2.1.21, Compose BOM 2025.05.00, and Android API 35 with build tools 35.0.0 and one default x86_64 image. The lockfile pins the SDK package set, including ADB and emulator revisions. Repeat `doctor` and the Gradle build from a new shell to check shell setup.

### Bootstrap devenv without installing it globally

If `devenv` is already available, use it directly. Otherwise use a Nixomatic shell with the devenv CLI; the project’s `devenv.lock` still controls the project packages. `doctor` was verified with the host CLI (2.5.0) and the Nixomatic CLI (2.4.0):

```sh
nix --extra-experimental-features 'nix-command flakes' \
  develop 'https://nixomatic.com/?p=devenv' --accept-flake-config \
  --command -- devenv shell
```

For build-only use without host Nix, enter the same CLI environment in a container, then follow the shell steps through `assembleDebug`. The container command does not pass through a display or `/dev/kvm`.

```sh
docker run -it --rm -v nix-store:/nix -v "$PWD:/workspace" -w /workspace nixos/nix \
  nix --extra-experimental-features 'nix-command flakes' \
  develop 'https://nixomatic.com/?p=devenv' --accept-flake-config \
  --command -- devenv shell
```

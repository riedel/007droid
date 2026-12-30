---
name: android-compile
description: Build the normal 007droid debug APK with the pinned Android SDK and Gradle wrapper.
---

From the repository root:

```sh
devenv shell -- build-debug
```

- The APK is `app/build/outputs/apk/debug/app-debug.apk`. Waydroid and hardware acceleration are unnecessary for this step.
- The shell supplies JDK 17, the read-only SDK, and the Nix-patched `aapt2`. Use the project wrapper and keep `.gradle-user-home/` and the Gradle daemon warm. Do not start with `clean` when diagnosing an incremental build.
- To check that tasks really run again, use `devenv shell -- build-debug --rerun-tasks`.
- This builds the normal debug APK. The HotSwan versions and top-level composable tested separately are recorded in `DEVELOPMENT.md`; do not assume reload is enabled in the project build.

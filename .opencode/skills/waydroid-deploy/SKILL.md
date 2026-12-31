---
name: waydroid-deploy
description: Check that the local Waydroid Android guest is alive and authorized, then install and launch the 007droid debug APK.
---

From the repository root:

```sh
devenv --profile waydroid shell -- waydroid-check
devenv shell -- build-debug
devenv --profile waydroid shell -- waydroid-deploy
```

- `waydroid-check` requires a running session and container, checks that the current IP is routed through `waydroid0`, verifies the ADB target identifies as Waydroid and waits for authorized ADB within a deadline. It only reports success once `sys.boot_completed` is `1`. Its stdout is the verified serial; status is on stderr. Use that serial with `adb -s "$serial"` for any follow-up.
- The profile supplies user-side tools. For an unconfigured host, follow the Waydroid section in `README.md`; get approval before changing host settings. Reuse an existing Wayland/Waydroid session. If the container is frozen, foreground Waydroid or its project app and retry the check. If ADB is unauthorized, use Android's approval prompt or ask the host owner to provision the ADB public key. Keep authentication enabled.
- `waydroid-deploy` installs the existing debug APK with `install -r` and launches `de.tillr.droid007/.MainActivity`. It keeps app data and does not compile. Build first after a source edit. Check the rendered UI separately with `waydroid-screenshot`.

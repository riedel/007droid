---
name: waydroid-screenshot
description: Capture and directly inspect a local screenshot of 007droid on the authorized Waydroid guest.
---

From the repository root, with the normal debug app already deployed and visible:

```sh
devenv --profile waydroid shell -- waydroid-shot
```

- The command checks Waydroid and requires 007droid in the rendered UI hierarchy before capturing. It uses `adb exec-out screencap -p`, which works with headless Weston, and prints an ignored local PNG path under `screenshots/`.
- For UI changes, start from the same deterministic dummy state each time. Capture before and after, view the images directly, and check clipping, contrast, keyboard overlap, and clear action placement. Check larger text before closing the UI gate. For a HotSwan probe, inspect `compare.png`, `zoom.png`, and semantics, then recheck the normal APK.
- Keep screenshots and diagnostics local unless the user approves sharing. Do not capture automatically on physical devices or display real secrets. If you cannot inspect the image, report that gap rather than claiming visual verification.

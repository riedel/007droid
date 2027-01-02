# 007droid development

## Resume development

- Start with the current product code, this file, and the [README](README.md) for build instructions. Record concise verification notes with the relevant code or PR; track future work in the GitHub feature issues.
- Reproduce unexpected results with a bounded check and look for upstream workarounds. If none fits, record the blocker and stop dependent work. Ask before changing major scope, trust boundaries, host settings, or pairing a device.
- Commit verified gates or independently verifiable sub-gates with focused Conventional Commits. Have a separate subagent review each commit’s diff and message; fix actionable findings and re-review follow-ups.
- Keep the README’s user-facing security claims current and understandable: distinguish implemented controls from assumptions, untrusted context, and protections that are not provided. Mirror security contracts in the architecture map and relevant source KDoc, then link each enforceable claim to downstream tests. If coverage is absent, disclose that gap rather than implying test-backed assurance. Before starting the planned proxy, update the README and architecture map to explain which attack vectors and surfaces it covers, which remain out of scope, and what the user must still trust. Verify claims against implementation and evidence; label open issues as planned, not shipped.

## Subagents and waiting

- Choose subagents when they materially help: for independent work that can run in parallel, a bounded task that benefits from clear isolated context, or an explicitly required independent review. Avoid no-op agents for status checks, waiting, or repeating information already available in the current session.
- Be token-aware rather than assuming delegation is cheaper. For related work, continuing in the primary session may be cheaper because its context is already cached. For an independent task, giving a subagent a short, focused brief may be cheaper than carrying a large unrelated context. Choose based on the task’s actual context and parallelism needs.
- For background work, use the harness’s built-in completion notifications and session continuation/follow-up features. Do not spawn agents just to wait or poll; continue non-overlapping work when useful, then act on the completion result.

## Pull requests

- Load the [github-pr skill](.agents/skills/android-dev-kit/skills/github-pr/SKILL.md) when working on a PR or resuming from a Paseo change-request update. After opening a PR, start the skill’s event-driven watch. Use incoming updates to trigger a fresh GitHub check of the PR head, CI, and unresolved review threads.
- During a review loop, request Copilot only after Android checks pass on the current PR head. Preserve the requested review effort (for example, Lite). Reply to each actionable inline finding after pushing its fix; resolve the thread once the fix is verified. Record environment-blocked verification separately from what passed and link the follow-up issue if one exists.

## Build and verify

- The only Gradle module is `:app`. `de.tillr.droid007/.MainActivity` retains approval state across recreation and renders the app. Synthetic screenshot-profile initialization is available only through a debug-only action; the demo never signs or opens an SSH connection. Never commit fixture private keys.
- From the root, run `devenv --no-tui shell -- doctor` and `devenv --no-tui shell -- build-debug`. Use the shared [devenv-android submodule](.agents/skills/android-dev-kit/README.md): it supplies the read-only SDK and Nix-patched `aapt2`, generates `local.properties`, and keeps Gradle’s writable cache in `.gradle-user-home/`. Initialize it with `git submodule update --init --recursive`; keep `devenv.lock` in sync when changing Nix inputs. The [build skill](.agents/skills/android-dev-kit/skills/android-compile/SKILL.md) covers the normal APK at `app/build/outputs/apk/debug/app-debug.apk`.
- Before pushing a CI fix, reproduce the failing step or validate the proposed change locally when feasible (using the same command, inputs, and a representative target). Do not use successive PRs as the first test loop; if the hosted environment is required and local reproduction is not possible, state that limitation and run the narrowest useful local check before opening the PR.
- G0 uses `devenv --no-tui shell -- ./gradlew :app:testDebugUnitTest :app:assembleDebug` from a fresh checkout, then repeats warm. No Android target is needed; `NO-SOURCE` does not count as a JVM test pass. Once tests exist, filter with `:app:testDebugUnitTest --tests 'fully.qualified.TestClass.method'`. Use JVM tests for decisions, Compose tests for UI actions, and protocol evidence for network and security gates.
- In `devenv --profile waydroid shell`, run `waydroid-check`, `build-debug`, `waydroid-deploy`, then `waydroid-shot`. Reuse the running guest and use the serial printed by `waydroid-check` for every device-directed ADB or reload command. Deploy installs the existing APK and preserves data. Inspect the PNG directly. See the [deploy](.agents/skills/android-dev-kit/skills/waydroid-deploy/SKILL.md) and [screenshot](.agents/skills/android-dev-kit/skills/waydroid-screenshot/SKILL.md) skills.
- Reuse warm Waydroid for local verification. The opt-in `avd` profile is outside the normal workflow. For live edits, `devenv --profile hotswan shell` exposes `hotswan-waydroid launch`, `reload`, and `watch` for the separate `de.tillr.droid007.hotswan` package. Keep state outside the reloadable composable.

## SSH lab and approval

- Run lab services as unprivileged Linux processes on loopback, with disposable keys. ADB readiness does not prove guest-to-host lab reachability. Keep private keys out of logs, screenshots, Git, and the Nix store.
- Verify destination and username on Android; helper-supplied caller context is only a hint. Bind approval to one live request. Push can wake the app but cannot authorize signing; cancellation, expiry, or disconnect ends the request. Keep independent recovery access and never silently downgrade a hardware-backed profile.

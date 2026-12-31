# 007droid development

## Resume a gate

- Read [PLAN.md](PLAN.md) for acceptance criteria and the [restart handoff](DEVELOPMENT.md#restart-handoff) for evidence. Start at the first unverified gate. Record revision, commands, results, and limitations in `DEVELOPMENT.md` as PASS, BLOCKED, or PENDING; reopen invalidated gates. Pause for MVP review after G4 and before real enrollment.
- Reproduce unexpected results with a bounded check and look for upstream workarounds. If none fits, record the blocker and stop dependent work. Ask before changing major scope, trust boundaries, host settings, or pairing a device.
- Commit verified gates or independently verifiable sub-gates with focused Conventional Commits. Have a separate subagent review each commit’s diff and message; fix actionable findings and re-review follow-ups.

## Subagents and waiting

- Choose subagents when they materially help: for independent work that can run in parallel, a bounded task that benefits from clear isolated context, or an explicitly required independent review. Avoid no-op agents for status checks, waiting, or repeating information already available in the current session.
- Be token-aware rather than assuming delegation is cheaper. For related work, continuing in the primary session may be cheaper because its context is already cached. For an independent task, giving a subagent a short, focused brief may be cheaper than carrying a large unrelated context. Choose based on the task’s actual context and parallelism needs.
- For background work, use the harness’s built-in completion notifications and session continuation/follow-up features. Do not spawn agents just to wait or poll; continue non-overlapping work when useful, then act on the completion result.

## Build and verify

- The only Gradle module is `:app`. `de.tillr.droid007/.MainActivity` retains `ApprovalModel` across recreation and renders `ApprovalScreen`; synthetic request controls are in `app/src/debug/`. The demo never signs or opens an SSH connection.
- From the root, run `devenv --no-tui shell -- doctor` and `devenv --no-tui shell -- build-debug`. Use the wrapper in the pinned shell: it supplies the read-only SDK and Nix-patched `aapt2`, generates `local.properties`, and keeps Gradle’s writable cache in `.gradle-user-home/`. Keep `devenv.lock` in sync when changing Nix inputs. The [build skill](.opencode/skills/android-compile/SKILL.md) covers the normal APK at `app/build/outputs/apk/debug/app-debug.apk`.
- Before pushing a CI fix, reproduce the failing step or validate the proposed change locally when feasible (using the same command, inputs, and a representative target). Do not use successive PRs as the first test loop; if the hosted environment is required and local reproduction is not possible, state that limitation and run the narrowest useful local check before opening the PR.
- G0 uses `devenv --no-tui shell -- ./gradlew :app:testDebugUnitTest :app:assembleDebug` from a fresh checkout, then repeats warm. No Android target is needed; `NO-SOURCE` does not count as a JVM test pass. Once tests exist, filter with `:app:testDebugUnitTest --tests 'fully.qualified.TestClass.method'`. Use JVM tests for decisions, Compose tests for UI actions, and protocol evidence for network and security gates.
- In `devenv --profile waydroid shell`, run `waydroid-check`, `build-debug`, `waydroid-deploy`, then `waydroid-shot`. Reuse the running guest and use the serial printed by `waydroid-check` for every device-directed ADB or reload command. Deploy installs the existing APK and preserves data. Inspect the PNG directly. See the [deploy](.opencode/skills/waydroid-deploy/SKILL.md) and [screenshot](.opencode/skills/waydroid-screenshot/SKILL.md) skills.
- Use warm Waydroid through G7; a physical device first enters at G8. The opt-in `avd` profile is outside the gates. For live edits, `devenv --profile hotswan shell` exposes `hotswan-waydroid launch`, `reload`, and `watch` for the separate `de.tillr.droid007.hotswan` package. Keep state outside the reloadable composable.

## SSH lab and approval

- From G3, run lab services as unprivileged Linux processes on loopback, with disposable keys and separate fixture and production builds. ADB readiness does not prove guest-to-host lab reachability. Keep private keys out of logs, screenshots, Git, and the Nix store.
- Verify destination and username on Android; helper-supplied caller context is only a hint. Bind approval to one live request. Push can wake the app but cannot authorize signing; cancellation, expiry, or disconnect ends the request. Keep independent recovery access and never silently downgrade a hardware-backed profile.

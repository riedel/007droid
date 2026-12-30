# Development instructions

Read `PLAN.md` first. Start with G0 unless the repository contains reproducible evidence for a later gate. The first deliverable is a working NixOS development loop. Keep the first change small enough to diagnose in one sitting.

## How to work

1. Inspect existing files, local changes, host constraints and the latest gate record. Preserve user work. State the active gate and the single result you intend to verify.
2. Reproduce the last known working command inside devenv. Implement only the smallest missing piece. Prefer project scripts and pinned tools. Keep setup idempotent and avoid global installations.
3. Run the cheapest relevant check first. Use JVM tests for decisions, Compose tests for user actions and an emulator for system behavior. Add Podman only at G3. A screenshot cannot prove a network or security property.
4. Record results in a short section of the project development log. Include gate, revision, commands, observed outcomes, timings where relevant, sanitized evidence paths and remaining limitations. Mark PASS, BLOCKED or PENDING. Never report an unrun test as passed.
5. Advance after a verified pass. Pause at the MVP review and before production enrollment. Reopen a gate if a change invalidates its evidence.

## Visual iteration

Keep one emulator warm. Confirm the selected serial with adb devices -l. When multiple targets exist, fail closed unless every tool can be scoped to the intended one. Never let a reload tool discover a personal phone by accident.

For each visible change, reproduce a deterministic state with fake data, capture it, change one thing, reload and inspect the resulting image directly. Use HotSwan compare.png, zoom.png and the semantics tree when available. Otherwise use the project shot script and compare the two PNGs. Check clipping, contrast, keyboard overlap, action placement and whether the target and outcome are unambiguous. Check larger text before closing the UI gate. Recheck with a normal APK after instrumentation changes.

If images cannot be viewed, report that gap and request visual review when it affects acceptance. Never upload screenshots, diagnostics or automatic issue reports without approval. Disable automatic capture on real devices. Keep sensitive screens protected.

## When blocked

Try a bounded diagnostic and one reversible alternative. Ask early if a decision affects scope, time, security or acceptance. Explain the observation, what it prevents, the recommended option and the tradeoff. Continue independent checks within the gate. Update `PLAN.md` when the user changes a goal or gate.

Examples of decisions worth asking about include missing nested KVM, a HotSwan incompatibility that makes the loop slow, unavailable rootless mappings, unclear remote adb routing, missing hardware-backed authentication and an SNP launch that leaves the initrd unverified. For example, “KVM is unavailable in this VM. Should I target a remote accelerated emulator or use a slower local AVD while you enable nesting?”

## Boundaries

- Use disposable inputs until the user explicitly authorizes real enrollment. Never request a real password in chat. Keep secrets out of command arguments, logs, screenshots, notifications, source control and the Nix store.
- Keep fixture and production code in separate build variants. Never disable host verification, bypass biometric checks or silently replace SNP verification with SSH trust.
- Bind fixtures to loopback. Never use rootful Podman as a workaround. Ask before changing host settings, pairing a new phone or touching real disks. Clean up only resources created for this project.
- Treat a push as a prompt to inspect a request. Never approve from the notification itself. Expiry, cancellation, failed verification and ambiguous delivery must never trigger automatic release or retry.
- Keep the user's recovery route intact. If a security assumption changes, stop dependent work and clarify the gate.

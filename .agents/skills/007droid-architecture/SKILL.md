---
name: 007droid-architecture
description: Navigate 007droid architecture, source contracts, trust boundaries, and tests. Use when changing or reviewing Android enrollment, SSH transport, agent signing, approval, key storage, configuration, or debug-only flows.
---

# 007droid architecture reference

1. Start with the [architecture map](../../../docs/architecture.md) for
   component ownership, source-set boundaries, runtime flows, and evidence
   limits.
2. For a symbol's current contract, open its page from the generated
   [KDoc index](references/kdoc/index.md). The Markdown is generated from
   Kotlin source by Dokka; source KDoc remains canonical.
3. Use the architecture map's linked test files to inspect what is actually
   asserted. Do not infer a stronger guarantee than the implementation and
   test evidence support. Debug previews can use fixture values.
4. Dokka documents the `release` variant: `main` sources (including the
   configured `enrollment` and `lab` directories) plus release replacements.
   It does not document the debug implementation. For debug-only behavior,
   inspect `app/src/debug` and `app/src/labDebug` directly; the architecture
   map records the debug/release split.

## Task routes

| Task | Start with | Evidence |
|---|---|---|
| Approval lifetime or stale actions | `ApprovalModel` and `EnrollmentController` KDoc | `app/src/test/java/dev/droid007/approval/ApprovalModelTest.kt`; `app/src/androidTest/java/dev/droid007/approval/ApprovalScreenTest.kt` |
| SSH agent binding or signing | `LabAgent` KDoc, then private `serve` in `app/src/enrollment/java/dev/droid007/lab/EnrollmentController.kt` | `app/src/labTest/java/dev/droid007/lab/LabAgentTest.kt` |
| Workstation transport or socket forwarding | `LabTransport` KDoc | `app/src/labTest/java/dev/droid007/lab/LabTransportTest.kt` |
| Config bundle import/export | `EnrollmentConfigCodec` and `EnrollmentStore` KDoc | `app/src/enrollmentAndroidTest/java/dev/droid007/lab/EnrollmentConfigTest.kt`; `app/src/enrollmentAndroidTest/java/dev/droid007/lab/EnrollmentStoreTest.kt` |
| Debug fixtures or facilitator trace | Architecture source-set table and the debug source itself | Do not treat release no-op documentation as evidence for debug behavior. |

## Regenerate the KDoc reference

From the repository root, run:

```sh
devenv --no-tui shell -- ./gradlew :app:dokkaGeneratePublicationMarkdown
```

The output is written to
`.agents/skills/007droid-architecture/references/kdoc/`. Dokka's GFM renderer
is experimental and pinned to the same version as the Dokka Gradle plugin in
`gradle/libs.versions.toml`. Inherited members are suppressed to avoid GFM's
cross-enum property-link collisions and keep pages focused on declared
contracts; follow source and supertypes when inherited behavior matters.
Review generated output when changing Dokka or Android Gradle Plugin versions;
do not edit generated pages by hand.

## Comprehension check

- For stale approval after replacement, the source owner is `ApprovalModel`,
  the UI handoff is in `MainActivity`/`ApprovalScreen`, and JVM evidence is
  `ApprovalModelTest.replacingARequestInvalidatesItsDecisionCancellationAndTimer`.
- For an unrestricted SSH key, the protocol owner is `LabAgent`; find
  `LabAgentTest.emptyDestinationBindingsAreUnrestrictedButShowLiveFingerprintAndUsername`
  and distinguish that case from a key with configured destination bindings.

If these routes do not answer a change safely, follow the callers and tests
before editing, then update the source contract nearest the enforcement point.

# Architecture map

This is a map of the implemented app, not a feature roadmap. Start here to find
the owner of a behavior; use KDoc at the linked types and functions for its
current contract. File paths below follow the Android source sets configured in
[`app/build.gradle.kts`](../app/build.gradle.kts).

## System boundary

007droid runs on the phone and exposes its enrolled signing keys through an SSH
agent socket mounted on a workstation. For the implemented direct-SSH path, the
phone opens an authenticated SSH connection to the workstation and requests
remote Unix-socket forwarding. An SSH client on that workstation uses the
mounted socket to request signatures from the phone.

The phone can verify the configured SSH endpoint's enrolled host key, the
destination server's host-bound SSH session, the SSH username, and the selected
signing key. The endpoint pin authenticates the SSH server endpoint; it does
not prove which physical workstation or client software is on the other end.
Workstation-supplied caller context is not destination proof. An approval
authorizes one signing request, not one shell command or one Git operation.

The configured destination host string is a display label; proof comes from the
host key and username in the host-bound request, not DNS. Empty destination
bindings intentionally allow any live host-bound destination. 007droid is not a
command sandbox or general network proxy and does not verify application,
repository, or command intent.

The optional Linux context helper and push wake-up described in the README are
not implemented in the current app source. In particular, a push signal cannot
approve a request.

## Component map

| Responsibility | Owner | Boundary |
|---|---|---|
| Compose app entry point, screen routing, and request timeout display | [`MainActivity`](../app/src/main/java/dev/droid007/MainActivity.kt) | Hosts UI; the `EnrollmentController` ViewModel owns app state across activity recreation. |
| Enrollment, active connection, request coordination, and UI-facing state | [`EnrollmentController`](../app/src/enrollment/java/dev/droid007/lab/EnrollmentController.kt) | Coordinates storage, transport, agent requests, and user decisions. |
| Key/workstation profiles, wrapped software keys, Android Keystore aliases, and public-key files | [`EnrollmentStore`](../app/src/enrollment/java/dev/droid007/lab/EnrollmentStore.kt) | Owns persistence and key lifecycle; hardware-backed private keys stay in Android Keystore. |
| Versioned config encoding, validation, previews, and optional encryption | [`EnrollmentConfigCodec`](../app/src/enrollment/java/dev/droid007/lab/EnrollmentConfig.kt) | Converts a bundle to validated profiles; `EnrollmentStore.importConfig` installs them only after validation. |
| Pinned workstation SSH transport and OpenSSH remote socket channels | [`LabTransport`](../app/src/enrollment/java/dev/droid007/lab/LabTransport.kt) | Verifies the saved SSH endpoint host-key pin before authenticating and mounting the configured socket; the pin authenticates the endpoint, not the physical machine. |
| SSH-agent frame parsing, host/session binding, destination checks, and signing | [`LabAgent`](../app/src/enrollment/java/dev/droid007/lab/LabAgent.kt) | Converts a validated request to a protocol reply or an approval prompt; signing is separate and follows approval. |
| One pending prompt, request IDs, terminal decisions, and deadline checks | [`ApprovalModel`](../app/src/main/java/dev/droid007/approval/ApprovalModel.kt) | Replacing a prompt invalidates its old ID; terminal decisions cannot be reused. |
| Enrollment and approval rendering | [`EnrollmentScreen`](../app/src/enrollment/java/dev/droid007/lab/EnrollmentScreen.kt), [`ApprovalScreen`](../app/src/main/java/dev/droid007/approval/ApprovalScreen.kt) | UI callbacks return decisions to the controller/model; UI text is not the source of destination verification. |

The main dependency path is `MainActivity` → `EnrollmentController` →
`EnrollmentStore` (profiles and keys) and `LabTransport` (SSH tunnel). The
controller serves forwarded channels through `LabAgent`; a validated approval
request flows through `ApprovalModel` to `ApprovalScreen`. The user's decision
returns to the controller, which completes the waiting request, signs with
`LabAgent` on approval, or returns a failure reply on denial or timeout.
Disconnect cancels the waiter and closes the tunnel.

`LabTransport` uses SSHJ's default security profile for SSH key exchange and
host-key authentication. SSHJ 0.50.0 offers `mlkem768x25519-sha256` first when
the configured provider supports ML-KEM, while retaining classical key-exchange
options for interoperability. The server chooses from the mutually supported
algorithms, so this client offer is not evidence that a live session negotiated
hybrid key exchange. Key exchange is distinct from the host key checked against
an enrolled pin and the user's key used to sign an authentication request.

Host-key discovery and pin parsing support Ed25519, ECDSA P-256/P-384/P-521,
and RSA keys used with SSH SHA-2 signatures. RSA host-key pins are accepted
regardless of modulus size for interoperability; this does not imply smaller
keys provide adequate cryptographic strength. NIST's RSA size guidance is not
enforced by host-pin parsing. This exception applies only to remote host-key
pins; newly generated RSA user-signing keys should remain at least 2048 bits.
A stored binding retains the
canonical host-key blob, and importing or displaying it derives the fingerprint
from that blob. Discovery is not authentication: the user still confirms the
fingerprint independently before saving a newly discovered key. Session-bound
agent requests also verify the host signature using the key's matching SSH
signature algorithm; RSA/SHA-1 signatures are not accepted.

The enrollment UI also displays NIST's current public-key transition summary
beside app signing keys and host-key pin flows. The reviewed date, role-specific
summary, and live NIST timeline URL are centralized in
`NistCryptoGuidance.kt`; these are informational UI claims, not algorithm
enforcement or an automatic policy feed. The app does not fetch policy data at
runtime, so maintainers must update the snapshot when NIST changes its timeline.

### Source-set boundaries

The project has one Gradle module, `:app`. The source directory names alone do
not describe what is shipped:

| Source set | Configured sources | Role |
|---|---|---|
| `main` | `src/main`, plus `src/enrollment` and `src/lab` | App UI, enrollment, and direct SSH transport. |
| `debug` | `src/debug` and `src/labDebug` | Sample approval UI, fixture initialization, trace writer, and debug lab activity. |
| `release` | `src/release` | No-op replacements for debug-only demo and facilitator trace APIs. |
| `testDebug` | `src/test` and `src/labTest` | JVM/unit protocol and approval-state checks. |
| `androidTest` | `src/androidTest` and `src/enrollmentAndroidTest` | Device/emulator Compose and Android-backed store/config checks. |

The alpha-release workflow builds the **debug** variant for user testing. It is
not a production release; debug-only code is present in that artifact.

## Runtime scenarios

### One SSH authentication

1. The user selects an enrolled workstation. `EnrollmentController.connect`
   requires exactly one enrolled signing key and builds a transport endpoint
   and destination target from stored profiles.
2. `LabTransport.connect` verifies the workstation's saved SSH host-key pin,
   authenticates with its separate transport credential, then requests remote
   forwarding for the configured Unix socket.
3. The workstation's SSH client sends an agent request through that socket.
   `LabAgent` accepts only supported frames, validates the host-bound
   destination session, selected signing key, and any configured
   host/username bindings, then produces a `Confirm` action. An intentionally
   unrestricted profile accepts a live host-bound destination without a
   pre-enrolled destination pin. Caller metadata is not used as destination
   proof.
4. `EnrollmentController` creates one pending approval with a unique request
   ID and a deadline. `MainActivity` renders the verified identity and timeout.
5. Denial, timeout, disconnect, or a stale request ID returns no signature.
   Approval completes only that live request; `LabAgent.sign` signs its exact
   host-bound payload.

The observable contract is covered in part by
[`ApprovalModelTest`](../app/src/test/java/dev/droid007/approval/ApprovalModelTest.kt),
[`LabAgentTest`](../app/src/labTest/java/dev/droid007/lab/LabAgentTest.kt), and
[`LabTransportTest`](../app/src/labTest/java/dev/droid007/lab/LabTransportTest.kt).
These tests exercise model/protocol behavior; they are not a live workstation
or end-to-end network test. `LabTransportTest` checks that the enrolled SSH
endpoint pin accepts the matching key and rejects a different key, plus
forwarded-socket frame parsing; it does not exercise a live handshake.

### Connection loss while approval is open

Disconnect clears the active connection state, completes any outstanding
approval or remote-key-import decision as denied, cancels the connection job,
and closes the tunnel. A request that expires or is replaced is also
unapprovable by its old ID. The SSH client must reconnect and issue a new
authentication request.

The request lifecycle is exercised by
`ApprovalModelTest.replacingARequestInvalidatesItsDecisionCancellationAndTimer`,
`ApprovalModelTest.decisionAtDeadlineExpiresWithoutWaitingForTheTimer`, and
`ApprovalModelTest.timerCannotExpireEarly`. Android UI recreation behavior is
covered separately by `ApprovalScreenTest`; neither test set claims human
audibility or a physical-device hardware-backed signing pass.

### Configuration import

`EnrollmentConfigCodec.decode` parses and validates the whole versioned bundle
before `EnrollmentStore.importConfig` installs profiles. Plain JSON does not
include software private material. A passphrase-encrypted bundle can include
software private keys; imported material is checked against its public key and
then wrapped for local storage. Android Keystore private keys are not exported.
When an imported key has no software private material,
`EnrollmentStore.importConfig` generates a new local Keystore key.

Relevant evidence is in
[`EnrollmentConfigTest`](../app/src/enrollmentAndroidTest/java/dev/droid007/lab/EnrollmentConfigTest.kt)
and [`EnrollmentStoreTest`](../app/src/enrollmentAndroidTest/java/dev/droid007/lab/EnrollmentStoreTest.kt),
including encrypted software-key round trips, rejected malformed bindings,
and persistence/deletion of Keystore profiles. These tests do not assert fresh
Keystore-key generation when an imported key lacks software private material.

## Invariants and evidence

| Invariant | Enforced by | Evidence/status |
|---|---|---|
| A signature requires a host-bound request using the selected key and satisfying any configured destination/username bindings. Empty bindings accept any live host-bound destination, not an arbitrary unbound request. | `LabAgent.bind` / `signRequest` / `resolveDestination` | `LabAgentTest.destinationBindingsMatchPinnedHostKeyAndOptionalUsername`, `emptyDestinationBindingsAreUnrestrictedButShowLiveFingerprintAndUsername`, `rejectsAlteredUsernameSessionDestinationAndUnboundAuthentication`, and `signsTheExactHostBoundPayloadOnlyOnce`. |
| Approval is scoped to one live request ID and deadline; signing consumes one accepted request. | `ApprovalModel`; controller decision coordination; `LabAgent.sign` | `ApprovalModelTest` covers replacement, terminal decisions, and deadline behavior; `LabAgentTest.signsTheExactHostBoundPayloadOnlyOnce` verifies one signature. There is no end-to-end UI-approval-to-SSH-signing test. |
| Losing a connection denies pending decisions; reconnection needs a new request. | `EnrollmentController.disconnect` and `confirm` | Code path is implemented; model and protocol tests cover adjacent lifecycle rules, but do not simulate a live tunnel loss end-to-end. |
| Workstation transport and destination signing identities are distinct; workstation connection uses the saved host-key pin. | `EnrollmentStore` profiles and `LabTransport.connect` | `LabTransportTest.workstationHostKeyPinAcceptsOnlyTheMatchingKey` checks the same verifier used by `connect`; no live SSH handshake or workstation deployment test exists. |
| Destination and workstation pins bind the exact parsed public-key blob; discovering a key does not trust it. | `EnrollmentStore.parseHostKey` / `parseStoredHostKey`, confirmation UI, and `LabTransport` verifier | `LabTransportTest.p384HostKeyIsAdvertisedAndPinVerifierMatchesExactFingerprint` checks the configured P-384 algorithm offer and exact-match pin verification; `LabAgentTest.p256AndP521HostboundSessionSignaturesMatchExactDestinationPins` checks P-256/P-521 host-bound signatures; `LabAgentTest.p384HostboundSessionSignatureMatchesExactDestinationPin` checks P-384 host-bound session verification; `LabAgentTest.rsaHostboundSessionAcceptsSmallerKeysButRequiresSha2Signature` accepts RSA-1024 `rsa-sha2-256` and `rsa-sha2-512` host-bound signatures for pinned and unrestricted destinations and rejects RSA/SHA-1; `EnrollmentStoreTest.supportedHostKeyPinsPersistAndRoundTripThroughConfiguration` checks parsing, storage, and config round-trips for all supported host-key types, including RSA-1024/2048/4096. No live first-use handshake is claimed. |
| SSHJ's default transport profile prefers hybrid ML-KEM/X25519 when the configured provider supports it, with classical key-exchange options retained. | `LabTransport`'s default `SSHClient` configuration | `LabTransportCompatibilityTest.bundledProviderSupportsHybridKeyExchangeAndDefaultConfigPrefersIt` checks Android provider support and the offered algorithm order; it does not prove a live server negotiated hybrid key exchange. Host-key verification and user signing algorithms are separate. |
| Android Keystore signing keys are non-exportable through the app and do not require per-signature user authentication. | `EnrollmentStore.generateKeystoreKey` and export paths | `EnrollmentStoreTest.keystoreProfilesPersistAndDeletionRevokesAndRemovesAliases` checks both absent encoded private-key bytes and `KeyInfo.isUserAuthenticationRequired == false`. StrongBox selection and physical hardware behavior are not guaranteed. |
| Software private material is portable only in a password-protected bundle and is wrapped at rest with Android Keystore. | `EnrollmentConfigCodec` / `EnrollmentStore` | `EnrollmentConfigTest.softwarePrivateMaterialCanOnlyTravelInsideAnEncryptedBundle` and `EnrollmentStoreTest.exportableSoftwareKeyIsWrappedAndOnlyPortableInPasswordProtectedConfig`. |
| Caller context cannot replace host-key/session verification. | `LabAgent` and `VerifiedIdentity` construction | Protocol tests cover destination binding. No optional helper context path is implemented here. |
| Release trace calls are inert; trace event types cannot carry arbitrary UI text. | Release `FacilitatorA11yTraceFactory`; `FacilitatorA11yTrace` enum API | Source/build boundary and API shape are explicit; human audible accessibility validation is separate. |

When changing one of these areas, update the source contract nearest its
enforcement point and the relevant test. Update this map only when component
ownership, trust boundaries, or a representative runtime flow changes.

The CI workflow assembles Android instrumented tests but does not execute them
without a connected target. Test names above identify assertions present in the
suite, not proof of hardware-backed behavior or live workstation deployment.

# dev.droid007.lab

Generated from release-source KDoc; Kotlin standard-library links and repeated member tables are omitted.

## AddWorkstationDialog

@[Composable](https://developer.android.com/reference/kotlin/androidx/compose/runtime/Composable.html)
internal fun AddWorkstationDialog(onDismiss: () -> Unit, onSave: (String, String, String, String, String) -> Unit, onExternalLinkFailure: () -> Unit = {}, discoverHostKey: suspend (String, Int) -> String = { host, port ->
        HostKeyDiscovery.discover(host, port)
    })
Collects workstation details and treats a discovered host key as untrusted until independently confirmed.
Dismissing the form cancels any in-flight discovery.

## AgentAction

internal sealed interface AgentAction
### Inheritors
| |
|---|
| Reply |
| Confirm |
| AddIdentity |
### Types
| Name | Summary |
|---|---|
| AddIdentity | data class AddIdentity(val pair: [KeyPair](https://developer.android.com/reference/kotlin/java/security/KeyPair.html), val comment: String, val destinationHostKey: ByteArray) : AgentAction<br>A validated remote ssh-add request scoped to the currently bound destination host key. |
| Confirm | data class Confirm(val payload: ByteArray, val forwarded: Boolean, val identity: VerifiedIdentity) : AgentAction<br>A validated host-bound authentication request awaiting explicit approval. |
| Reply | data class Reply(val payload: ByteArray) : AgentAction<br>A protocol reply that does not require user approval or signing. |

### AddIdentity

data class AddIdentity(val pair: [KeyPair](https://developer.android.com/reference/kotlin/java/security/KeyPair.html), val comment: String, val destinationHostKey: ByteArray) : AgentAction
A validated remote ssh-add request scoped to the currently bound destination host key.

#### AddIdentity constructor

constructor(pair: [KeyPair](https://developer.android.com/reference/kotlin/java/security/KeyPair.html), comment: String, destinationHostKey: ByteArray)

#### comment

val comment: String

#### destinationHostKey

val destinationHostKey: ByteArray

#### pair

val pair: [KeyPair](https://developer.android.com/reference/kotlin/java/security/KeyPair.html)

### Confirm

data class Confirm(val payload: ByteArray, val forwarded: Boolean, val identity: VerifiedIdentity) : AgentAction
A validated host-bound authentication request awaiting explicit approval.

#### Confirm constructor

constructor(payload: ByteArray, forwarded: Boolean, identity: VerifiedIdentity)

#### forwarded

val forwarded: Boolean

#### identity

val identity: VerifiedIdentity

#### payload

val payload: ByteArray

### Reply

data class Reply(val payload: ByteArray) : AgentAction
A protocol reply that does not require user approval or signing.

#### Reply constructor

constructor(payload: ByteArray)

#### payload

val payload: ByteArray

## ConfigKey

internal data class ConfigKey(val id: String, val name: String, val host: String, val username: String, val hostKey: String, val publicKey: String = "", val privateKeyPkcs8: String? = null, val origin: String = KeyOrigin.LOCAL.name, val hostBindings: List<KeyDestinationBinding>? = null)
Portable key metadata; hostBindings is null only for legacy single-destination data, while an empty list deliberately means the key is unrestricted.

### ConfigKey constructor

constructor(id: String, name: String, host: String, username: String, hostKey: String, publicKey: String = "", privateKeyPkcs8: String? = null, origin: String = KeyOrigin.LOCAL.name, hostBindings: List<KeyDestinationBinding>? = null)

### hostBindings

val hostBindings: List<KeyDestinationBinding>?

### hostKey

val hostKey: String

### host

val host: String

### id

val id: String

### name

val name: String

### origin

val origin: String

### privateKeyPkcs8

val privateKeyPkcs8: String?

### publicKey

val publicKey: String

### username

val username: String

## ConfigProfilePreview

internal data class ConfigProfilePreview(val name: String, val host: String, val username: String, val fingerprint: String, val type: String)
Non-secret details shown for review before a configuration is imported.

### ConfigProfilePreview constructor

constructor(name: String, host: String, username: String, fingerprint: String, type: String)

### fingerprint

val fingerprint: String

### host

val host: String

### name

val name: String

### type

val type: String

### username

val username: String

## ConfigWorkstation

internal data class ConfigWorkstation(val id: String, val name: String, val host: String, val port: Int, val username: String, val socket: String, val hostKey: String, val allowedKeyIds: Set<String>)
Workstation connection metadata, with signing-key references expressed as config IDs.

### ConfigWorkstation constructor

constructor(id: String, name: String, host: String, port: Int, username: String, socket: String, hostKey: String, allowedKeyIds: Set<String>)

### allowedKeyIds

val allowedKeyIds: Set<String>

### hostKey

val hostKey: String

### host

val host: String

### id

val id: String

### name

val name: String

### port

val port: Int

### socket

val socket: String

### username

val username: String

## DialogExplanation

@[Composable](https://developer.android.com/reference/kotlin/androidx/compose/runtime/Composable.html)
internal fun DialogExplanation(text: String)

## EnrolledKey

internal data class EnrolledKey(val id: String, val name: String, val host: String, val username: String, val hostKey: String, val alias: String?, val publicLine: String, val storage: KeyStorage = KeyStorage.KEYSTORE, val origin: KeyOrigin = KeyOrigin.LOCAL, val wrappedPrivateKey: String? = null, val wrapIv: String? = null, val hostBindings: List<KeyDestinationBinding> = listOf(KeyDestinationBinding(host, username, hostKey)))
A signing identity plus its local key-storage reference and verified destination bindings. An empty hostBindings list intentionally permits any verified destination.

### EnrolledKey constructor

constructor(id: String, name: String, host: String, username: String, hostKey: String, alias: String?, publicLine: String, storage: KeyStorage = KeyStorage.KEYSTORE, origin: KeyOrigin = KeyOrigin.LOCAL, wrappedPrivateKey: String? = null, wrapIv: String? = null, hostBindings: List<KeyDestinationBinding> = listOf(KeyDestinationBinding(host, username, hostKey)))

### alias

val alias: String?

### hostBindings

val hostBindings: List<KeyDestinationBinding>

### hostKey

val hostKey: String

### host

val host: String

### id

val id: String

### name

val name: String

### origin

val origin: KeyOrigin

### publicLine

val publicLine: String

### storage

val storage: KeyStorage

### username

val username: String

### wrapIv

val wrapIv: String?

### wrappedPrivateKey

val wrappedPrivateKey: String?

## EnrolledWorkstation

internal data class EnrolledWorkstation(val id: String, val name: String, val host: String, val port: Int, val username: String, val socket: String, val hostKey: String, val alias: String, val publicLine: String, val allowedKeyIds: Set<String>)
A pinned SSH transport profile; its key is separate from the signing keys it allows.

### EnrolledWorkstation constructor

constructor(id: String, name: String, host: String, port: Int, username: String, socket: String, hostKey: String, alias: String, publicLine: String, allowedKeyIds: Set<String>)

### alias

val alias: String

### allowedKeyIds

val allowedKeyIds: Set<String>

### hostKey

val hostKey: String

### host

val host: String

### id

val id: String

### name

val name: String

### port

val port: Int

### publicLine

val publicLine: String

### socket

val socket: String

### username

val username: String

## EnrollmentActivityEvent

internal data class EnrollmentActivityEvent(val timestampMillis: Long, val message: String)

### EnrollmentActivityEvent constructor

constructor(timestampMillis: Long, message: String)

### message

val message: String

### timestampMillis

val timestampMillis: Long

## EnrollmentConfigCodec

internal object EnrollmentConfigCodec
Plaintext JSON contains only public configuration; encrypted bundles may also carry software private keys. Android Keystore private keys remain device-bound and are never included in the bundle.
Import/export examples: `EnrollmentConfigTest.plainJsonRoundTripsOnlyConfigurationMetadata`, `EnrollmentConfigTest.softwarePrivateMaterialCanOnlyTravelInsideAnEncryptedBundle`.

### decode

fun decode(bytes: ByteArray, passphrase: CharArray? = null): EnrollmentConfig
Decodes and validates an enrollment bundle before any profiles are installed.

### encode

fun encode(config: EnrollmentConfig, passphrase: CharArray? = null): ByteArray
Encodes metadata as JSON; software private keys require passphrase-protected encryption.

### previews

fun previews(config: EnrollmentConfig): List<ConfigProfilePreview>
Builds review rows and derives displayed host-key fingerprints from their pins.

### requiresPassword

fun requiresPassword(bytes: ByteArray): Boolean
Checks the supported envelope header and reports whether decoding needs a passphrase.

## EnrollmentConfig

internal data class EnrollmentConfig(val keys: List<ConfigKey>, val workstations: List<ConfigWorkstation>)
The key and workstation profiles carried by an enrollment bundle.

### EnrollmentConfig constructor

constructor(keys: List<ConfigKey>, workstations: List<ConfigWorkstation>)

### keys

val keys: List<ConfigKey>

### workstations

val workstations: List<ConfigWorkstation>

## EnrollmentController

internal class EnrollmentController(application: [Application](https://developer.android.com/reference/kotlin/android/app/Application.html)) : [AndroidViewModel](https://developer.android.com/reference/kotlin/androidx/lifecycle/AndroidViewModel.html)
Owns enrollment UI state and gates agent requests on live user decisions.

### EnrollmentController constructor

constructor(application: [Application](https://developer.android.com/reference/kotlin/android/app/Application.html))

### activityLog

var activityLog: List<EnrollmentActivityEvent>

### addKey

fun addKey(name: String, host: String, username: String, hostKey: String, exportable: Boolean = false): EnrolledKey

### addUnboundKey

fun addUnboundKey(name: String, exportable: Boolean = false): EnrolledKey

### addWorkstation

fun addWorkstation(name: String, endpoint: String, username: String, socket: String, hostKey: String)

### approvals

val approvals: ApprovalModel

### cleanupPending

var cleanupPending: Boolean

### connect

fun connect(id: String)

### connectedWorkstationId

var connectedWorkstationId: String?

### connectingWorkstationId

var connectingWorkstationId: String?

### decideRemoteKeyImport

fun decideRemoteKeyImport(id: Long, accept: Boolean)

### decide

fun decide(id: Long, approve: Boolean)
Completes only the currently pending approval whose request ID matches id.

### disconnect

fun disconnect()

### exportConfig

fun exportConfig(passphrase: CharArray? = null, includeSoftwarePrivateKeys: Boolean = passphrase != null): ByteArray

### hasSoftwareKeys

val hasSoftwareKeys: Boolean

### importConfig

fun importConfig(bytes: ByteArray, passphrase: CharArray? = null)

### initializeDebugScreenshotProfiles

fun initializeDebugScreenshotProfiles()
Debug-only: initializes disposable screenshot profiles. Throws if called from a non-debuggable build.

### keyForPendingRequest

fun keyForPendingRequest(keyName: String?): EnrolledKey?

### keys

var keys: List<EnrolledKey>

### pendingRemoteKeyImport

var pendingRemoteKeyImport: PendingRemoteKeyImport?

### previewConfig

fun previewConfig(bytes: ByteArray, passphrase: CharArray? = null): List<ConfigProfilePreview>

### removeKey

fun removeKey(keyId: String)

### removeWorkstation

fun removeWorkstation(id: String)

### retryKeyCleanup

fun retryKeyCleanup()

### setNotice

fun setNotice(message: String)

### status

var status: String

### updateAllowed

fun updateAllowed(workstationId: String, keyId: String, allowed: Boolean)

### updateKeyBindings

fun updateKeyBindings(keyId: String, bindings: List<KeyDestinationBinding>)

### workstations

var workstations: List<EnrolledWorkstation>

## EnrollmentHome

@[Composable](https://developer.android.com/reference/kotlin/androidx/compose/runtime/Composable.html)
internal fun EnrollmentHome(controller: EnrollmentController, themeMode: AppThemeMode, onThemeModeChange: (AppThemeMode) -> Unit, facilitatorA11yTrace: FacilitatorA11yTrace)
Renders enrollment state and delegates durable key/workstation changes to controller.
Configuration imports are previewed and require an explicit fingerprint confirmation before application.

## EnrollmentStore

internal class EnrollmentStore(context: [Context](https://developer.android.com/reference/kotlin/android/content/Context.html), preferencesName: String = "enrollment-v1")
Public profiles are persisted with Keystore aliases or Keystore-wrapped software private keys.
### Types
| Name | Summary |
|---|---|
| Companion | object Companion |

### Companion

object Companion

#### decodeHostKey

fun decodeHostKey(encoded: String): ByteArray

#### parseHostKey

fun parseHostKey(line: String): ParsedHostKey
Parses a supported OpenSSH host key and derives its SHA-256 fingerprint.
Parsing does not establish trust. The caller must independently verify the fingerprint before saving the returned key as a destination binding or workstation pin.

#### parseStoredHostKey

fun parseStoredHostKey(encoded: String): ParsedHostKey
Parses a stored OpenSSH key blob and derives the same fingerprint used by parseHostKey.

#### publicKeyLine

fun publicKeyLine(key: [PublicKey](https://developer.android.com/reference/kotlin/java/security/PublicKey.html)): String

### EnrollmentStore constructor

constructor(context: [Context](https://developer.android.com/reference/kotlin/android/content/Context.html), preferencesName: String = "enrollment-v1")

### activityLog

var activityLog: List<EnrollmentActivityEvent>

### createExportableKey

fun createExportableKey(name: String, host: String, username: String, pin: ParsedHostKey, pair: [KeyPair](https://developer.android.com/reference/kotlin/java/security/KeyPair.html) = generateSoftwareKey(), origin: KeyOrigin = KeyOrigin.LOCAL): EnrolledKey
Creates software signing material and stores it wrapped by an Android Keystore key.
fun createExportableKey(name: String, hostBindings: List<KeyDestinationBinding>, pair: [KeyPair](https://developer.android.com/reference/kotlin/java/security/KeyPair.html) = generateSoftwareKey(), origin: KeyOrigin = KeyOrigin.LOCAL): EnrolledKey

### createKey

fun createKey(name: String, host: String, username: String, pin: ParsedHostKey): EnrolledKey
Creates a non-exportable signing key in Android Keystore for the supplied destinations. This path does not request per-signature user authentication or StrongBox.
fun createKey(name: String, hostBindings: List<KeyDestinationBinding>): EnrolledKey

### createRemoteAddedKey

fun createRemoteAddedKey(name: String, target: VerifiedIdentity, targetHostKey: ByteArray, pair: [KeyPair](https://developer.android.com/reference/kotlin/java/security/KeyPair.html)): EnrolledKey
fun createRemoteAddedKey(name: String, hostBindings: List<KeyDestinationBinding>, pair: [KeyPair](https://developer.android.com/reference/kotlin/java/security/KeyPair.html)): EnrolledKey

### createWorkstation

fun createWorkstation(name: String, host: String, port: Int, username: String, socket: String, pin: ParsedHostKey): EnrolledWorkstation

### exportConfig

fun exportConfig(passphrase: CharArray? = null, includeSoftwarePrivateKeys: Boolean = passphrase != null): ByteArray
Exports profile metadata, optionally including software private keys in an encrypted bundle.

### hasPendingCleanup

val hasPendingCleanup: Boolean

### hasSoftwareKeys

val hasSoftwareKeys: Boolean

### hasUnavailableKeyProfiles

val hasUnavailableKeyProfiles: Boolean

### importConfig

fun importConfig(bytes: ByteArray, passphrase: CharArray? = null)
Validates the full bundle before adding profiles; imported Keystore identities get fresh keys.

### initializeDebugScreenshotProfiles

fun initializeDebugScreenshotProfiles()
Debug-only: generates disposable screenshot profiles as an encrypted config, then imports them locally. Throws if called from a non-debuggable build.

### keyPair

fun keyPair(alias: String): [KeyPair](https://developer.android.com/reference/kotlin/java/security/KeyPair.html)
fun keyPair(key: EnrolledKey): [KeyPair](https://developer.android.com/reference/kotlin/java/security/KeyPair.html)

### keys

var keys: List<EnrolledKey>

### recordActivity

@Synchronized
fun recordActivity(message: String)

### removeKey

fun removeKey(id: String): Boolean
Removes the profile and permissions immediately; returns whether alias cleanup completed.

### removeWorkstation

fun removeWorkstation(id: String): Boolean
Removes the workstation profile; returns whether its transport-key alias cleanup completed.

### retryAliasCleanup

fun retryAliasCleanup(): Boolean

### setAllowedKeys

fun setAllowedKeys(workstationId: String, ids: Set<String>)

### setKeyBindings

fun setKeyBindings(keyId: String, bindings: List<KeyDestinationBinding>)

### workstations

var workstations: List<EnrolledWorkstation>

## ExternalLinkErrorDialog

@[Composable](https://developer.android.com/reference/kotlin/androidx/compose/runtime/Composable.html)
internal fun ExternalLinkErrorDialog(error: String?, onDismiss: () -> Unit)

## FacilitatorA11yTraceFactory

internal object FacilitatorA11yTraceFactory
Release builds never write facilitator diagnostics, even if a marker file is present.

### create

fun create(context: [Context](https://developer.android.com/reference/kotlin/android/content/Context.html)): FacilitatorA11yTrace
Returns a no-op implementation so release builds never persist facilitator diagnostics.

## FacilitatorA11yTrace

internal interface FacilitatorA11yTrace
Allowlisted diagnostics for facilitator-led accessibility sessions.
The API intentionally accepts enums rather than UI text, item identifiers, or state objects.

### record

abstract fun record(screen: TraceScreen, event: TraceEvent, focus: TraceFocus? = null)
Records one allowlisted interaction without accepting user-controlled labels or identifiers.
Implementations may discard the event; callers must not depend on tracing for UI behavior.

## HostKeyDiscovery

internal object HostKeyDiscovery
Fetches a supported SSH host key without authenticating or trusting it for a session.
Discovery offers the app's supported Ed25519, ECDSA P-256/P-384/P-521, and RSA/SHA-2 host-key algorithms. The returned key must still be verified out of band and explicitly confirmed by the user before it is saved as a pin.

### discover

suspend fun discover(host: String, port: Int): String

## KeyDestinationBinding

internal data class KeyDestinationBinding(val host: String, val username: String, val hostKey: String)
A user-configured destination label plus the host-key pin and optional username constraint checked during agent use. Blank host or username values are wildcards; the host label is display text, not DNS verification.

### KeyDestinationBinding constructor

constructor(host: String, username: String, hostKey: String)

### hostKey

val hostKey: String

### host

val host: String

### username

val username: String

## KeyOrigin

internal enum class KeyOrigin : Enum<KeyOrigin>
### Entries
| | |
|---|---|
| LOCAL | LOCAL |
| REMOTE_SSH_ADD | REMOTE_SSH_ADD |
| CONFIG_IMPORT | CONFIG_IMPORT |

## KeyStorage

internal enum class KeyStorage : Enum<KeyStorage>
### Entries
| | |
|---|---|
| KEYSTORE | KEYSTORE |
| SOFTWARE | SOFTWARE |

## LabAgent

internal class LabAgent(signer: [KeyPair](https://developer.android.com/reference/kotlin/java/security/KeyPair.html), target: LabTarget, reserveSession: (ByteArray) -> Boolean, keystoreBacked: Boolean = false)
One connection to a pinned target, with at most one explicitly enrolled forwarding hop. Each signature requires a host-bound request for the selected key. Configured destination bindings check the host-key pin and any nonblank username; empty bindings accept any live host-bound destination and surface its fingerprint and username for approval. Session-bind host signatures must match the pinned key type; RSA host keys use SHA-2 signatures, not the legacy SHA-1 {@code ssh-rsa} signature. The agent layer handles SSH-agent frames only; it does not inspect command, repository, or application intent.
Protocol/security examples: `LabAgentTest.rejectsAlteredUsernameSessionDestinationAndUnboundAuthentication`, `LabAgentTest.signsTheExactHostBoundPayloadOnlyOnce`, `LabAgentTest.destinationBindingsMatchPinnedHostKeyAndOptionalUsername`, `LabAgentTest.emptyDestinationBindingsAreUnrestrictedButShowLiveFingerprintAndUsername`, `LabAgentTest.failsClosedOnUnknownKeyManagementAndMalformedFrames`.

### LabAgent constructor

constructor(signer: [KeyPair](https://developer.android.com/reference/kotlin/java/security/KeyPair.html), target: LabTarget, reserveSession: (ByteArray) -> Boolean, keystoreBacked: Boolean = false)

### accept

fun accept(frame: ByteArray): AgentAction
Parses one SSH-agent request frame and fails closed on malformed or unsupported messages.

### sign

fun sign(request: AgentAction.Confirm): ByteArray
Encodes a signature for the confirmation payload using the configured signer.

## LabDestination

internal data class LabDestination(val host: String, val username: String, val hostKey: ByteArray)
A host-key-pinned destination; hostKey is the complete serialized SSH public-key blob.

### LabDestination constructor

constructor(host: String, username: String, hostKey: ByteArray)

### hostKey

val hostKey: ByteArray

### host

val host: String

### username

val username: String

## LabEndpoint

internal data class LabEndpoint(val host: String, val port: Int, val username: String, val fingerprint: String, val socket: String)
Connection parameters for one configured SSH endpoint, including its host-key pin and Unix socket. The pin authenticates the SSH endpoint, not the physical workstation.

### LabEndpoint constructor

constructor(host: String, port: Int, username: String, fingerprint: String, socket: String)

### fingerprint

val fingerprint: String

### host

val host: String

### port

val port: Int

### socket

val socket: String

### username

val username: String

## LabTarget

internal data class LabTarget(val keyName: String, val hostBindings: List<KeyDestinationBinding>, val destinations: List<LabDestination>, val hopKey: ByteArray?, val hopFingerprint: String?)
Destination bindings and the optional single forwarding-hop host key authorized for an agent connection. Empty destination bindings intentionally allow any live host-bound destination.

### LabTarget constructor

constructor(keyName: String, hostBindings: List<KeyDestinationBinding>, destinations: List<LabDestination>, hopKey: ByteArray?, hopFingerprint: String?)
constructor(identity: VerifiedIdentity, hostKey: ByteArray, hopKey: ByteArray?, hopFingerprint: String?)

### bindingsForLiveHost

fun bindingsForLiveHost(hostKey: ByteArray): List<KeyDestinationBinding>
Returns only bindings pinned to hostKey, or creates a live-host pin for an unrestricted profile.

### destinations

val destinations: List<LabDestination>

### hopFingerprint

val hopFingerprint: String?

### hopKey

val hopKey: ByteArray?

### hostBindings

val hostBindings: List<KeyDestinationBinding>

### hostKey

val hostKey: ByteArray

### identity

val identity: VerifiedIdentity

### keyName

val keyName: String

## LabTransport

internal class LabTransport : [Closeable](https://developer.android.com/reference/kotlin/java/io/Closeable.html)
SSHJ handles transport, authentication and channel flow control; only the OpenSSH socket extension is added here.
The default SSHJ profile offers hybrid ML-KEM/X25519 first when the configured provider supports it and retains classical key-exchange options for interoperability. The peer selects the negotiated algorithm; this does not change the endpoint host-key pin or the app's SSH-agent signing-key algorithm.

### LabTransport constructor

constructor()

### close

open override fun close()

### connect

fun connect(endpoint: LabEndpoint, credential: [KeyPair](https://developer.android.com/reference/kotlin/java/security/KeyPair.html), keystoreBackedCredential: Boolean = false, accept: (AbstractForwardedChannel) -> Unit)
Authenticates to the pinned endpoint and requests forwarding for its socket.
The supplied callback receives each accepted forwarded channel; callers own the resulting channel lifecycle.

## NistCryptoGuidanceNotice

@[Composable](https://developer.android.com/reference/kotlin/androidx/compose/runtime/Composable.html)
internal fun NistCryptoGuidanceNotice(text: String, onExternalLinkFailure: () -> Unit)

## NistCryptoGuidance

internal object NistCryptoGuidance
UI-only snapshot of NIST's public-key transition timeline.
Keep the review date, source, and summaries together so policy updates are easy to apply. This snapshot is informational; the linked NIST page is authoritative and can change independently.

### HOST_KEYS constructor

const val HOST_KEYS: String

### LAST_REVIEWED constructor

const val LAST_REVIEWED: String

### SIGNING_KEYS constructor

const val SIGNING_KEYS: String

### TIMELINE_URL constructor

const val TIMELINE_URL: String

## ParsedHostKey

internal data class ParsedHostKey(val blob: ByteArray, val fingerprint: String)

### ParsedHostKey constructor

constructor(blob: ByteArray, fingerprint: String)

### blob

val blob: ByteArray

### fingerprint

val fingerprint: String

## PendingRemoteKeyImport

internal data class PendingRemoteKeyImport(val id: Long, val comment: String, val fingerprint: String, val destination: VerifiedIdentity, val workstationName: String)
Details requiring explicit user approval before a remote ssh-add identity is stored.

### PendingRemoteKeyImport constructor

constructor(id: Long, comment: String, fingerprint: String, destination: VerifiedIdentity, workstationName: String)

### comment

val comment: String

### destination

val destination: VerifiedIdentity

### fingerprint

val fingerprint: String

### id

val id: Long

### workstationName

val workstationName: String

## RemoteKeyImportPrompt

@[Composable](https://developer.android.com/reference/kotlin/androidx/compose/runtime/Composable.html)
internal fun RemoteKeyImportPrompt(request: PendingRemoteKeyImport, decide: (Long, Boolean) -> Unit)
Presents a pending remote key upload and submits the user's decision for that request.

## SessionReplayCache

internal class SessionReplayCache(capacity: Int = 256)
Process-lifetime replay protection with a bounded, fail-closed memory budget.

### SessionReplayCache constructor

constructor(capacity: Int = 256)

### reserve

@Synchronized
fun reserve(session: ByteArray): Boolean

## ThirdPartyLicenseNotice

internal data class ThirdPartyLicenseNotice(val coordinate: String, val project: String, val version: String?, val projectUrl: String?, val developers: List<String>, val licenses: List<ThirdPartyLicenseText>)

### ThirdPartyLicenseNotice constructor

constructor(coordinate: String, project: String, version: String?, projectUrl: String?, developers: List<String>, licenses: List<ThirdPartyLicenseText>)

### coordinate

val coordinate: String

### developers

val developers: List<String>

### licenses

val licenses: List<ThirdPartyLicenseText>

### projectUrl

val projectUrl: String?

### project

val project: String

### version

val version: String?

## ThirdPartyLicenseText

internal data class ThirdPartyLicenseText(val name: String, val url: String?, val text: String)

### ThirdPartyLicenseText constructor

constructor(name: String, url: String?, text: String)

### name

val name: String

### text

val text: String

### url

val url: String?

## ThirdPartyLicensesDialog

@[Composable](https://developer.android.com/reference/kotlin/androidx/compose/runtime/Composable.html)
internal fun ThirdPartyLicensesDialog(onDismiss: () -> Unit)

## TraceEvent

internal enum class TraceEvent : Enum<TraceEvent> 
Allowlisted interaction categories; these values are serialized as diagnostic tokens.
### Entries
| | |
|---|---|
| SCREEN_SHOWN | SCREEN_SHOWN |
| FOCUS_ENTERED | FOCUS_ENTERED |
| KEY_ACTIONS_EXPANDED | KEY_ACTIONS_EXPANDED |
| KEY_ACTIONS_COLLAPSED | KEY_ACTIONS_COLLAPSED |
| KEY_ACTION_ACTIVATED | KEY_ACTION_ACTIVATED |
| KEY_TAB | KEY_TAB |
| KEY_ENTER | KEY_ENTER |
| KEY_BACK | KEY_BACK |
| DIALOG_SHOWN | DIALOG_SHOWN |
| DIALOG_DISMISSED | DIALOG_DISMISSED |
| DELETE_CONFIRMED | DELETE_CONFIRMED |

## TraceFocus

internal enum class TraceFocus : Enum<TraceFocus> 
Allowlisted focus targets; these values intentionally identify categories, not individual items.
### Entries
| | |
|---|---|
| KEY_ROW | KEY_ROW |
| GLOBAL_MENU | GLOBAL_MENU |
| ADD_ACTION | ADD_ACTION |
| TAB_KEYS | TAB_KEYS |
| TAB_MACHINES | TAB_MACHINES |
| TAB_ACTIVITY | TAB_ACTIVITY |
| KEY_COPY | KEY_COPY |
| KEY_BINDINGS | KEY_BINDINGS |
| KEY_DELETE | KEY_DELETE |
| DELETE_CONFIRM | DELETE_CONFIRM |
| DELETE_CANCEL | DELETE_CANCEL |

## TraceScreen

internal enum class TraceScreen : Enum<TraceScreen> 
Stable screen categories used by facilitator accessibility diagnostics.
### Entries
| | |
|---|---|
| KEYS | KEYS |
| MACHINES | MACHINES |
| ACTIVITY | ACTIVITY |
| KEY_DELETE_DIALOG | KEY_DELETE_DIALOG |

## agentFailure

internal val agentFailure: ByteArray

## agentSocketPath

internal fun EnrolledWorkstation.agentSocketPath(): String
Uses the configured socket, or derives the OpenSSH agent-directory path when omitted.

## documentationUri

internal fun documentationUri(): [Uri](https://developer.android.com/reference/kotlin/android/net/Uri.html)

## feedbackIssueUri

internal fun feedbackIssueUri(versionName: String): [Uri](https://developer.android.com/reference/kotlin/android/net/Uri.html)

## hostKeyDiscoveryConfig

internal fun hostKeyDiscoveryConfig(): DefaultConfig

## initializeLabCryptoProvider

internal fun initializeLabCryptoProvider()

## isExpectedSocketOpen

internal fun isExpectedSocketOpen(packet: Buffer<*>, expectedPath: String): Boolean
The open packet's remaining fields are the socket path and OpenSSH's reserved string, which must be empty.

## launchExternalUri

internal fun launchExternalUri(context: [Context](https://developer.android.com/reference/kotlin/android/content/Context.html), uri: [Uri](https://developer.android.com/reference/kotlin/android/net/Uri.html), onFailure: () -> Unit)

## loadThirdPartyLicenseNotices

internal fun loadThirdPartyLicenseNotices(context: [Context](https://developer.android.com/reference/kotlin/android/content/Context.html)): List<ThirdPartyLicenseNotice>

## openExternalUri

internal fun openExternalUri(context: [Context](https://developer.android.com/reference/kotlin/android/content/Context.html), uri: [Uri](https://developer.android.com/reference/kotlin/android/net/Uri.html))

## parseSshEndpoint

internal fun parseSshEndpoint(value: String): Pair<String, Int>
Parses `host[:port]` and bracketed IPv6 endpoints; unbracketed IPv6 is treated as a host.
Uses port 22 when no port is supplied.

## pinnedHostKeyVerifier

internal fun pinnedHostKeyVerifier(fingerprint: String): HostKeyVerifier
Builds the fingerprint verifier used for an enrolled SSH endpoint.

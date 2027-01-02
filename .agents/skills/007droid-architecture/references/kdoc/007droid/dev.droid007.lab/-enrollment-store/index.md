//[007droid](../../../index.md)/[dev.droid007.lab](../index.md)/[EnrollmentStore](index.md)

# EnrollmentStore

[release]\
internal class [EnrollmentStore](index.md)(context: [Context](https://developer.android.com/reference/kotlin/android/content/Context.html), preferencesName: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html) = &quot;enrollment-v1&quot;)

Public profiles are persisted with Keystore aliases or Keystore-wrapped software private keys.

## Constructors

| | |
|---|---|
| [EnrollmentStore](-enrollment-store.md) | [release]<br>constructor(context: [Context](https://developer.android.com/reference/kotlin/android/content/Context.html), preferencesName: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html) = &quot;enrollment-v1&quot;) |

## Types

| Name | Summary |
|---|---|
| [Companion](-companion/index.md) | [release]<br>object [Companion](-companion/index.md) |

## Properties

| Name | Summary |
|---|---|
| [activityLog](activity-log.md) | [release]<br>var [activityLog](activity-log.md): [List](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.collections/-list/index.html)&lt;[EnrollmentActivityEvent](../-enrollment-activity-event/index.md)&gt; |
| [hasPendingCleanup](has-pending-cleanup.md) | [release]<br>val [hasPendingCleanup](has-pending-cleanup.md): [Boolean](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-boolean/index.html) |
| [hasSoftwareKeys](has-software-keys.md) | [release]<br>val [hasSoftwareKeys](has-software-keys.md): [Boolean](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-boolean/index.html) |
| [hasUnavailableKeyProfiles](has-unavailable-key-profiles.md) | [release]<br>val [hasUnavailableKeyProfiles](has-unavailable-key-profiles.md): [Boolean](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-boolean/index.html) |
| [keys](keys.md) | [release]<br>var [keys](keys.md): [List](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.collections/-list/index.html)&lt;[EnrolledKey](../-enrolled-key/index.md)&gt; |
| [workstations](workstations.md) | [release]<br>var [workstations](workstations.md): [List](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.collections/-list/index.html)&lt;[EnrolledWorkstation](../-enrolled-workstation/index.md)&gt; |

## Functions

| Name | Summary |
|---|---|
| [createExportableKey](create-exportable-key.md) | [release]<br>fun [createExportableKey](create-exportable-key.md)(name: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), hostBindings: [List](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.collections/-list/index.html)&lt;[KeyDestinationBinding](../-key-destination-binding/index.md)&gt;, pair: [KeyPair](https://developer.android.com/reference/kotlin/java/security/KeyPair.html) = generateSoftwareKey(), origin: [KeyOrigin](../-key-origin/index.md) = KeyOrigin.LOCAL): [EnrolledKey](../-enrolled-key/index.md)<br>[release]<br>fun [createExportableKey](create-exportable-key.md)(name: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), host: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), username: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), pin: [ParsedHostKey](../-parsed-host-key/index.md), pair: [KeyPair](https://developer.android.com/reference/kotlin/java/security/KeyPair.html) = generateSoftwareKey(), origin: [KeyOrigin](../-key-origin/index.md) = KeyOrigin.LOCAL): [EnrolledKey](../-enrolled-key/index.md)<br>Creates software signing material and stores it wrapped by an Android Keystore key. |
| [createKey](create-key.md) | [release]<br>fun [createKey](create-key.md)(name: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), hostBindings: [List](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.collections/-list/index.html)&lt;[KeyDestinationBinding](../-key-destination-binding/index.md)&gt;): [EnrolledKey](../-enrolled-key/index.md)<br>[release]<br>fun [createKey](create-key.md)(name: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), host: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), username: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), pin: [ParsedHostKey](../-parsed-host-key/index.md)): [EnrolledKey](../-enrolled-key/index.md)<br>Creates a non-exportable signing key in Android Keystore for the supplied destinations. |
| [createRemoteAddedKey](create-remote-added-key.md) | [release]<br>fun [createRemoteAddedKey](create-remote-added-key.md)(name: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), hostBindings: [List](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.collections/-list/index.html)&lt;[KeyDestinationBinding](../-key-destination-binding/index.md)&gt;, pair: [KeyPair](https://developer.android.com/reference/kotlin/java/security/KeyPair.html)): [EnrolledKey](../-enrolled-key/index.md)<br>fun [createRemoteAddedKey](create-remote-added-key.md)(name: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), target: [VerifiedIdentity](../../dev.droid007.approval/-verified-identity/index.md), targetHostKey: [ByteArray](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-byte-array/index.html), pair: [KeyPair](https://developer.android.com/reference/kotlin/java/security/KeyPair.html)): [EnrolledKey](../-enrolled-key/index.md) |
| [createWorkstation](create-workstation.md) | [release]<br>fun [createWorkstation](create-workstation.md)(name: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), host: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), port: [Int](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-int/index.html), username: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), socket: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), pin: [ParsedHostKey](../-parsed-host-key/index.md)): [EnrolledWorkstation](../-enrolled-workstation/index.md) |
| [exportConfig](export-config.md) | [release]<br>fun [exportConfig](export-config.md)(passphrase: [CharArray](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-char-array/index.html)? = null, includeSoftwarePrivateKeys: [Boolean](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-boolean/index.html) = passphrase != null): [ByteArray](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-byte-array/index.html)<br>Exports profile metadata, optionally including software private keys in an encrypted bundle. |
| [importConfig](import-config.md) | [release]<br>fun [importConfig](import-config.md)(bytes: [ByteArray](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-byte-array/index.html), passphrase: [CharArray](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-char-array/index.html)? = null)<br>Validates the full bundle before adding profiles; imported Keystore identities get fresh keys. |
| [initializeDebugScreenshotProfiles](initialize-debug-screenshot-profiles.md) | [release]<br>fun [initializeDebugScreenshotProfiles](initialize-debug-screenshot-profiles.md)()<br>Generates disposable screenshot profiles as an encrypted config, then imports them locally. |
| [keyPair](key-pair.md) | [release]<br>fun [keyPair](key-pair.md)(key: [EnrolledKey](../-enrolled-key/index.md)): [KeyPair](https://developer.android.com/reference/kotlin/java/security/KeyPair.html)<br>fun [keyPair](key-pair.md)(alias: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)): [KeyPair](https://developer.android.com/reference/kotlin/java/security/KeyPair.html) |
| [recordActivity](record-activity.md) | [release]<br>@[Synchronized](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.jvm/-synchronized/index.html)<br>fun [recordActivity](record-activity.md)(message: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)) |
| [removeKey](remove-key.md) | [release]<br>fun [removeKey](remove-key.md)(id: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)): [Boolean](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-boolean/index.html)<br>Removes the profile and permissions immediately; returns whether alias cleanup completed. |
| [removeWorkstation](remove-workstation.md) | [release]<br>fun [removeWorkstation](remove-workstation.md)(id: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)): [Boolean](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-boolean/index.html)<br>Removes the workstation profile; returns whether its transport-key alias cleanup completed. |
| [retryAliasCleanup](retry-alias-cleanup.md) | [release]<br>fun [retryAliasCleanup](retry-alias-cleanup.md)(): [Boolean](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-boolean/index.html) |
| [setAllowedKeys](set-allowed-keys.md) | [release]<br>fun [setAllowedKeys](set-allowed-keys.md)(workstationId: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), ids: [Set](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.collections/-set/index.html)&lt;[String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)&gt;) |
| [setKeyBindings](set-key-bindings.md) | [release]<br>fun [setKeyBindings](set-key-bindings.md)(keyId: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), bindings: [List](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.collections/-list/index.html)&lt;[KeyDestinationBinding](../-key-destination-binding/index.md)&gt;) |
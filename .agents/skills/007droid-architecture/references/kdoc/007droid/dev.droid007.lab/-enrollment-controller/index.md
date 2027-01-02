//[007droid](../../../index.md)/[dev.droid007.lab](../index.md)/[EnrollmentController](index.md)

# EnrollmentController

[release]\
internal class [EnrollmentController](index.md)(application: [Application](https://developer.android.com/reference/kotlin/android/app/Application.html)) : [AndroidViewModel](https://developer.android.com/reference/kotlin/androidx/lifecycle/AndroidViewModel.html)

Owns enrollment UI state and gates agent requests on live user decisions.

## Constructors

| | |
|---|---|
| [EnrollmentController](-enrollment-controller.md) | [release]<br>constructor(application: [Application](https://developer.android.com/reference/kotlin/android/app/Application.html)) |

## Properties

| Name | Summary |
|---|---|
| [activityLog](activity-log.md) | [release]<br>var [activityLog](activity-log.md): [List](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.collections/-list/index.html)&lt;[EnrollmentActivityEvent](../-enrollment-activity-event/index.md)&gt; |
| [approvals](approvals.md) | [release]<br>val [approvals](approvals.md): [ApprovalModel](../../dev.droid007.approval/-approval-model/index.md) |
| [cleanupPending](cleanup-pending.md) | [release]<br>var [cleanupPending](cleanup-pending.md): [Boolean](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-boolean/index.html) |
| [connectedWorkstationId](connected-workstation-id.md) | [release]<br>var [connectedWorkstationId](connected-workstation-id.md): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)? |
| [connectingWorkstationId](connecting-workstation-id.md) | [release]<br>var [connectingWorkstationId](connecting-workstation-id.md): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)? |
| [hasSoftwareKeys](has-software-keys.md) | [release]<br>val [hasSoftwareKeys](has-software-keys.md): [Boolean](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-boolean/index.html) |
| [keys](keys.md) | [release]<br>var [keys](keys.md): [List](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.collections/-list/index.html)&lt;[EnrolledKey](../-enrolled-key/index.md)&gt; |
| [pendingRemoteKeyImport](pending-remote-key-import.md) | [release]<br>var [pendingRemoteKeyImport](pending-remote-key-import.md): [PendingRemoteKeyImport](../-pending-remote-key-import/index.md)? |
| [status](status.md) | [release]<br>var [status](status.md): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html) |
| [workstations](workstations.md) | [release]<br>var [workstations](workstations.md): [List](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.collections/-list/index.html)&lt;[EnrolledWorkstation](../-enrolled-workstation/index.md)&gt; |

## Functions

| Name | Summary |
|---|---|
| [addCloseable](../../dev.droid007.approval/-approval-model/index.md#383812252%2FFunctions%2F-865142711) | [release]<br>open fun [addCloseable](../../dev.droid007.approval/-approval-model/index.md#383812252%2FFunctions%2F-865142711)(closeable: [AutoCloseable](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-auto-closeable/index.html))<br>fun [addCloseable](../../dev.droid007.approval/-approval-model/index.md#1722490497%2FFunctions%2F-865142711)(key: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), closeable: [AutoCloseable](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-auto-closeable/index.html)) |
| [addKey](add-key.md) | [release]<br>fun [addKey](add-key.md)(name: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), host: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), username: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), hostKey: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), exportable: [Boolean](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-boolean/index.html) = false): [EnrolledKey](../-enrolled-key/index.md) |
| [addUnboundKey](add-unbound-key.md) | [release]<br>fun [addUnboundKey](add-unbound-key.md)(name: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), exportable: [Boolean](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-boolean/index.html) = false): [EnrolledKey](../-enrolled-key/index.md) |
| [addWorkstation](add-workstation.md) | [release]<br>fun [addWorkstation](add-workstation.md)(name: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), endpoint: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), username: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), socket: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), hostKey: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)) |
| [clear](../../dev.droid007.approval/-approval-model/index.md#-1936886459%2FFunctions%2F-865142711) | [release]<br>@[MainThread](https://developer.android.com/reference/kotlin/androidx/annotation/MainThread.html)<br>internal fun [clear](../../dev.droid007.approval/-approval-model/index.md#-1936886459%2FFunctions%2F-865142711)() |
| [connect](connect.md) | [release]<br>fun [connect](connect.md)(id: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)) |
| [decide](decide.md) | [release]<br>fun [decide](decide.md)(id: [Long](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-long/index.html), approve: [Boolean](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-boolean/index.html))<br>Completes only the currently pending approval whose request ID matches [id](decide.md). |
| [decideRemoteKeyImport](decide-remote-key-import.md) | [release]<br>fun [decideRemoteKeyImport](decide-remote-key-import.md)(id: [Long](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-long/index.html), accept: [Boolean](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-boolean/index.html)) |
| [disconnect](disconnect.md) | [release]<br>fun [disconnect](disconnect.md)() |
| [exportConfig](export-config.md) | [release]<br>fun [exportConfig](export-config.md)(passphrase: [CharArray](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-char-array/index.html)? = null, includeSoftwarePrivateKeys: [Boolean](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-boolean/index.html) = passphrase != null): [ByteArray](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-byte-array/index.html) |
| [getApplication](index.md#1696759283%2FFunctions%2F-865142711) | [release]<br>open fun &lt;[T](index.md#1696759283%2FFunctions%2F-865142711) : [Application](https://developer.android.com/reference/kotlin/android/app/Application.html)&gt; [getApplication](index.md#1696759283%2FFunctions%2F-865142711)(): [T](index.md#1696759283%2FFunctions%2F-865142711) |
| [getCloseable](../../dev.droid007.approval/-approval-model/index.md#1102255800%2FFunctions%2F-865142711) | [release]<br>fun &lt;[T](../../dev.droid007.approval/-approval-model/index.md#1102255800%2FFunctions%2F-865142711) : [AutoCloseable](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-auto-closeable/index.html)&gt; [getCloseable](../../dev.droid007.approval/-approval-model/index.md#1102255800%2FFunctions%2F-865142711)(key: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)): [T](../../dev.droid007.approval/-approval-model/index.md#1102255800%2FFunctions%2F-865142711)? |
| [importConfig](import-config.md) | [release]<br>fun [importConfig](import-config.md)(bytes: [ByteArray](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-byte-array/index.html), passphrase: [CharArray](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-char-array/index.html)? = null) |
| [initializeDebugScreenshotProfiles](initialize-debug-screenshot-profiles.md) | [release]<br>fun [initializeDebugScreenshotProfiles](initialize-debug-screenshot-profiles.md)() |
| [keyForPendingRequest](key-for-pending-request.md) | [release]<br>fun [keyForPendingRequest](key-for-pending-request.md)(keyName: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)?): [EnrolledKey](../-enrolled-key/index.md)? |
| [previewConfig](preview-config.md) | [release]<br>fun [previewConfig](preview-config.md)(bytes: [ByteArray](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-byte-array/index.html), passphrase: [CharArray](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-char-array/index.html)? = null): [List](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.collections/-list/index.html)&lt;[ConfigProfilePreview](../-config-profile-preview/index.md)&gt; |
| [removeKey](remove-key.md) | [release]<br>fun [removeKey](remove-key.md)(keyId: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)) |
| [removeWorkstation](remove-workstation.md) | [release]<br>fun [removeWorkstation](remove-workstation.md)(id: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)) |
| [retryKeyCleanup](retry-key-cleanup.md) | [release]<br>fun [retryKeyCleanup](retry-key-cleanup.md)() |
| [setNotice](set-notice.md) | [release]<br>fun [setNotice](set-notice.md)(message: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)) |
| [updateAllowed](update-allowed.md) | [release]<br>fun [updateAllowed](update-allowed.md)(workstationId: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), keyId: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), allowed: [Boolean](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-boolean/index.html)) |
| [updateKeyBindings](update-key-bindings.md) | [release]<br>fun [updateKeyBindings](update-key-bindings.md)(keyId: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), bindings: [List](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.collections/-list/index.html)&lt;[KeyDestinationBinding](../-key-destination-binding/index.md)&gt;) |
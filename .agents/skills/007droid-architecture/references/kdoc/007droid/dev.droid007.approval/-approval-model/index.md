//[007droid](../../../index.md)/[dev.droid007.approval](../index.md)/[ApprovalModel](index.md)

# ApprovalModel

[release]\
internal class [ApprovalModel](index.md)(nowMillis: () -&gt; [Long](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-long/index.html)) : [ViewModel](https://developer.android.com/reference/kotlin/androidx/lifecycle/ViewModel.html)

Main-thread state for a single live request. Nothing survives process death.

Lifecycle examples: `ApprovalModelTest.replacingARequestInvalidatesItsDecisionCancellationAndTimer`, `ApprovalModelTest.decisionAtDeadlineExpiresWithoutWaitingForTheTimer`.

## Constructors

| | |
|---|---|
| [ApprovalModel](-approval-model.md) | [release]<br>constructor(nowMillis: () -&gt; [Long](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-long/index.html)) |

## Properties

| Name | Summary |
|---|---|
| [lastKeyName](last-key-name.md) | [release]<br>var [lastKeyName](last-key-name.md): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)? |
| [state](state.md) | [release]<br>var [state](state.md): [ApprovalState](../-approval-state/index.md) |

## Functions

| Name | Summary |
|---|---|
| [addCloseable](index.md#383812252%2FFunctions%2F-865142711) | [release]<br>open fun [addCloseable](index.md#383812252%2FFunctions%2F-865142711)(closeable: [AutoCloseable](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-auto-closeable/index.html))<br>fun [addCloseable](index.md#1722490497%2FFunctions%2F-865142711)(key: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), closeable: [AutoCloseable](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-auto-closeable/index.html)) |
| [cancel](cancel.md) | [release]<br>fun [cancel](cancel.md)(id: [Long](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-long/index.html))<br>Cancels only the matching live request. |
| [clear](index.md#-1936886459%2FFunctions%2F-865142711) | [release]<br>@[MainThread](https://developer.android.com/reference/kotlin/androidx/annotation/MainThread.html)<br>internal fun [clear](index.md#-1936886459%2FFunctions%2F-865142711)() |
| [decide](decide.md) | [release]<br>fun [decide](decide.md)(id: [Long](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-long/index.html), approve: [Boolean](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-boolean/index.html))<br>Finishes only the matching live request; a request at its deadline expires instead. |
| [expire](expire.md) | [release]<br>fun [expire](expire.md)(id: [Long](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-long/index.html))<br>Expires the matching request only once its deadline has elapsed. |
| [expireAfterTimeout](expire-after-timeout.md) | [release]<br>fun [expireAfterTimeout](expire-after-timeout.md)(id: [Long](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-long/index.html))<br>Ends a pending request when the caller's timeout fired, even if monotonic clocks disagree slightly. |
| [getCloseable](index.md#1102255800%2FFunctions%2F-865142711) | [release]<br>fun &lt;[T](index.md#1102255800%2FFunctions%2F-865142711) : [AutoCloseable](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-auto-closeable/index.html)&gt; [getCloseable](index.md#1102255800%2FFunctions%2F-865142711)(key: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)): [T](index.md#1102255800%2FFunctions%2F-865142711)? |
| [receive](receive.md) | [release]<br>fun [receive](receive.md)(identity: [VerifiedIdentity](../-verified-identity/index.md), reportedCaller: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)?, lifetimeMillis: [Long](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-long/index.html)): [Long](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-long/index.html)<br>Replaces any pending prompt and returns the ID required to decide or expire this request. |
| [remainingMillis](remaining-millis.md) | [release]<br>fun [remainingMillis](remaining-millis.md)(request: [ApprovalRequest](../-approval-request/index.md)): [Long](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-long/index.html)<br>Returns the non-negative time remaining according to this model's clock. |
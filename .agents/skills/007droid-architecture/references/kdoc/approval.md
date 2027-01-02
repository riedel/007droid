# dev.droid007.approval

Generated from release-source KDoc; Kotlin standard-library links and repeated member tables are omitted.

## AppThemeMode

internal enum class AppThemeMode : Enum<AppThemeMode>
### Entries
| | |
|---|---|
| SYSTEM | SYSTEM |
| LIGHT | LIGHT |
| DARK | DARK |
| AMOLED | AMOLED |

### label

val label: String

## ApprovalDemo

@[Composable](https://developer.android.com/reference/kotlin/androidx/compose/runtime/Composable.html)
internal fun ApprovalDemo(model: ApprovalModel)

## ApprovalModel

internal class ApprovalModel(nowMillis: () -> Long) : [ViewModel](https://developer.android.com/reference/kotlin/androidx/lifecycle/ViewModel.html)
Main-thread state for a single live request. Nothing survives process death.
Lifecycle examples: `ApprovalModelTest.replacingARequestInvalidatesItsDecisionCancellationAndTimer`, `ApprovalModelTest.decisionAtDeadlineExpiresWithoutWaitingForTheTimer`.

### ApprovalModel constructor

constructor(nowMillis: () -> Long)

### cancel

fun cancel(id: Long)
Cancels only the matching live request.

### decide

fun decide(id: Long, approve: Boolean)
Finishes only the matching live request; a request at its deadline expires instead.

### expireAfterTimeout

fun expireAfterTimeout(id: Long)
Ends a pending request when the caller's timeout fired, even if monotonic clocks disagree slightly.

### expire

fun expire(id: Long)
Expires the matching request only once its deadline has elapsed.

### lastKeyName

var lastKeyName: String?

### receive

fun receive(identity: VerifiedIdentity, reportedCaller: String?, lifetimeMillis: Long): Long
Replaces any pending prompt and returns the ID required to decide or expire this request.

### remainingMillis

fun remainingMillis(request: ApprovalRequest): Long
Returns the non-negative time remaining according to this model's clock.

### state

var state: ApprovalState

## ApprovalRequest

internal data class ApprovalRequest(val id: Long, val identity: VerifiedIdentity, val reportedCaller: String?, val deadlineMillis: Long)
A uniquely identified approval prompt with an absolute deadline in the model's clock domain.

### ApprovalRequest constructor

constructor(id: Long, identity: VerifiedIdentity, reportedCaller: String?, deadlineMillis: Long)

### deadlineMillis

val deadlineMillis: Long

### id

val id: Long

### identity

val identity: VerifiedIdentity

### reportedCaller

val reportedCaller: String?

## ApprovalResult

internal enum class ApprovalResult : Enum<ApprovalResult>
### Entries
| | |
|---|---|
| Approved | Approved |
| Denied | Denied |
| Expired | Expired |
| Cancelled | Cancelled |

## ApprovalScreen

@[Composable](https://developer.android.com/reference/kotlin/androidx/compose/runtime/Composable.html)
internal fun ApprovalScreen(state: ApprovalState, onDecision: (id: Long, approve: Boolean) -> Unit, notice: String? = null, lastKeyName: String? = null, pendingKeyAction: (() -> Unit)? = null, demo: @[Composable](https://developer.android.com/reference/kotlin/androidx/compose/runtime/Composable.html)() -> Unit = {})
Renders the active prompt or home state; callbacks carry the request ID to reject stale actions.

## ApprovalState

internal sealed interface ApprovalState
UI-facing state for the current request; replacing a pending request invalidates its old ID.
### Inheritors
| |
|---|
| Idle |
| Pending |
| Finished |
### Types
| Name | Summary |
|---|---|
| Finished | data class Finished(val result: ApprovalResult) : ApprovalState |
| Idle | data object Idle : ApprovalState |
| Pending | data class Pending(val request: ApprovalRequest) : ApprovalState |

### Finished

data class Finished(val result: ApprovalResult) : ApprovalState

#### Finished constructor

constructor(result: ApprovalResult)

#### result

val result: ApprovalResult

### Idle

data object Idle : ApprovalState

### Pending

data class Pending(val request: ApprovalRequest) : ApprovalState

#### Pending constructor

constructor(request: ApprovalRequest)

#### request

val request: ApprovalRequest

## ApprovalTheme

@[Composable](https://developer.android.com/reference/kotlin/androidx/compose/runtime/Composable.html)
internal fun ApprovalTheme(themeMode: AppThemeMode? = null, onThemeModeChange: ((AppThemeMode) -> Unit)? = null, content: @[Composable](https://developer.android.com/reference/kotlin/androidx/compose/runtime/Composable.html)() -> Unit)

## CardTitle

@[Composable](https://developer.android.com/reference/kotlin/androidx/compose/runtime/Composable.html)
internal fun CardTitle(mark: Mark, label: String, tint: [Color](https://developer.android.com/reference/kotlin/androidx/compose/ui/graphics/Color.html))

## Glyph

@[Composable](https://developer.android.com/reference/kotlin/androidx/compose/runtime/Composable.html)
internal fun Glyph(mark: Mark, tint: [Color](https://developer.android.com/reference/kotlin/androidx/compose/ui/graphics/Color.html) = LocalContentColor.current, size: [Dp](https://developer.android.com/reference/kotlin/androidx/compose/ui/unit/Dp.html) = 24.dp)

## Mark

internal enum class Mark : Enum<Mark> 
Decorative silhouettes on a 24-unit grid. Their adjacent labels carry the meaning.
### Entries
| | |
|---|---|
| Brand | Brand |
| Verified | Verified |
| Add | Add |
| Key | Key |
| Laptop | Laptop |
| Clock | Clock |
| Info | Info |
| Next | Next |
| Check | Check |
| Close | Close |
| Moon | Moon |
| Sun | Sun |

### path

val path: [Path](https://developer.android.com/reference/kotlin/androidx/compose/ui/graphics/Path.html)

## Panel

@[Composable](https://developer.android.com/reference/kotlin/androidx/compose/runtime/Composable.html)
internal fun Panel(content: @[Composable](https://developer.android.com/reference/kotlin/androidx/compose/runtime/Composable.html)[ColumnScope](https://developer.android.com/reference/kotlin/androidx/compose/foundation/layout/ColumnScope.html).() -> Unit)

## VerifiedIdentity

internal data class VerifiedIdentity(val host: String, val username: String, val fingerprint: String, val hop: String? = null, val keyName: String? = null)
Destination and key labels displayed for an approval.
Production agent requests populate destination fields from host-bound SSH verification; debug previews may supply local sample values.

### VerifiedIdentity constructor

constructor(host: String, username: String, fingerprint: String, hop: String? = null, keyName: String? = null)

### fingerprint

val fingerprint: String

### hop

val hop: String?

### host

val host: String

### keyName

val keyName: String?

### username

val username: String

## approvalDemoNotice

internal val approvalDemoNotice: String? = null

//[007droid](../../../index.md)/[dev.droid007.approval](../index.md)/[ApprovalState](index.md)

# ApprovalState

internal sealed interface [ApprovalState](index.md)

UI-facing state for the current request; replacing a pending request invalidates its old ID.

#### Inheritors

| |
|---|
| [Idle](-idle/index.md) |
| [Pending](-pending/index.md) |
| [Finished](-finished/index.md) |

## Types

| Name | Summary |
|---|---|
| [Finished](-finished/index.md) | [release]<br>data class [Finished](-finished/index.md)(val result: [ApprovalResult](../-approval-result/index.md)) : [ApprovalState](index.md) |
| [Idle](-idle/index.md) | [release]<br>data object [Idle](-idle/index.md) : [ApprovalState](index.md) |
| [Pending](-pending/index.md) | [release]<br>data class [Pending](-pending/index.md)(val request: [ApprovalRequest](../-approval-request/index.md)) : [ApprovalState](index.md) |
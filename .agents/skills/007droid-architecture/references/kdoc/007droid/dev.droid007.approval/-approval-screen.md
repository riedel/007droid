//[007droid](../../index.md)/[dev.droid007.approval](index.md)/[ApprovalScreen](-approval-screen.md)

# ApprovalScreen

[release]\

@[Composable](https://developer.android.com/reference/kotlin/androidx/compose/runtime/Composable.html)

internal fun [ApprovalScreen](-approval-screen.md)(state: [ApprovalState](-approval-state/index.md), onDecision: (id: [Long](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-long/index.html), approve: [Boolean](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-boolean/index.html)) -&gt; [Unit](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-unit/index.html), notice: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)? = null, lastKeyName: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)? = null, pendingKeyAction: () -&gt; [Unit](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-unit/index.html)? = null, demo: @[Composable](https://developer.android.com/reference/kotlin/androidx/compose/runtime/Composable.html)() -&gt; [Unit](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-unit/index.html) = {})

Renders the active prompt or home state; callbacks carry the request ID to reject stale actions.
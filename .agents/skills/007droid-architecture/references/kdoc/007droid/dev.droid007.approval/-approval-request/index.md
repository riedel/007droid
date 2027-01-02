//[007droid](../../../index.md)/[dev.droid007.approval](../index.md)/[ApprovalRequest](index.md)

# ApprovalRequest

[release]\
internal data class [ApprovalRequest](index.md)(val id: [Long](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-long/index.html), val identity: [VerifiedIdentity](../-verified-identity/index.md), val reportedCaller: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)?, val deadlineMillis: [Long](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-long/index.html))

A uniquely identified approval prompt with an absolute deadline in the model's clock domain.

## Constructors

| | |
|---|---|
| [ApprovalRequest](-approval-request.md) | [release]<br>constructor(id: [Long](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-long/index.html), identity: [VerifiedIdentity](../-verified-identity/index.md), reportedCaller: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)?, deadlineMillis: [Long](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-long/index.html)) |

## Properties

| Name | Summary |
|---|---|
| [deadlineMillis](deadline-millis.md) | [release]<br>val [deadlineMillis](deadline-millis.md): [Long](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-long/index.html) |
| [id](id.md) | [release]<br>val [id](id.md): [Long](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-long/index.html) |
| [identity](identity.md) | [release]<br>val [identity](identity.md): [VerifiedIdentity](../-verified-identity/index.md) |
| [reportedCaller](reported-caller.md) | [release]<br>val [reportedCaller](reported-caller.md): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)? |
//[007droid](../../../../index.md)/[dev.droid007.lab](../../index.md)/[AgentAction](../index.md)/[Confirm](index.md)

# Confirm

[release]\
data class [Confirm](index.md)(val payload: [ByteArray](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-byte-array/index.html), val forwarded: [Boolean](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-boolean/index.html), val identity: [VerifiedIdentity](../../../dev.droid007.approval/-verified-identity/index.md)) : [AgentAction](../index.md)

A validated host-bound authentication request awaiting explicit approval.

## Constructors

| | |
|---|---|
| [Confirm](-confirm.md) | [release]<br>constructor(payload: [ByteArray](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-byte-array/index.html), forwarded: [Boolean](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-boolean/index.html), identity: [VerifiedIdentity](../../../dev.droid007.approval/-verified-identity/index.md)) |

## Properties

| Name | Summary |
|---|---|
| [forwarded](forwarded.md) | [release]<br>val [forwarded](forwarded.md): [Boolean](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-boolean/index.html) |
| [identity](identity.md) | [release]<br>val [identity](identity.md): [VerifiedIdentity](../../../dev.droid007.approval/-verified-identity/index.md) |
| [payload](payload.md) | [release]<br>val [payload](payload.md): [ByteArray](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-byte-array/index.html) |
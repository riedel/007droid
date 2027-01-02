//[007droid](../../../index.md)/[dev.droid007.lab](../index.md)/[AgentAction](index.md)

# AgentAction

internal sealed interface [AgentAction](index.md)

#### Inheritors

| |
|---|
| [Reply](-reply/index.md) |
| [Confirm](-confirm/index.md) |
| [AddIdentity](-add-identity/index.md) |

## Types

| Name | Summary |
|---|---|
| [AddIdentity](-add-identity/index.md) | [release]<br>data class [AddIdentity](-add-identity/index.md)(val pair: [KeyPair](https://developer.android.com/reference/kotlin/java/security/KeyPair.html), val comment: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), val destinationHostKey: [ByteArray](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-byte-array/index.html)) : [AgentAction](index.md)<br>A validated remote ssh-add request scoped to the currently bound destination host key. |
| [Confirm](-confirm/index.md) | [release]<br>data class [Confirm](-confirm/index.md)(val payload: [ByteArray](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-byte-array/index.html), val forwarded: [Boolean](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-boolean/index.html), val identity: [VerifiedIdentity](../../dev.droid007.approval/-verified-identity/index.md)) : [AgentAction](index.md)<br>A validated host-bound authentication request awaiting explicit approval. |
| [Reply](-reply/index.md) | [release]<br>data class [Reply](-reply/index.md)(val payload: [ByteArray](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-byte-array/index.html)) : [AgentAction](index.md)<br>A protocol reply that does not require user approval or signing. |
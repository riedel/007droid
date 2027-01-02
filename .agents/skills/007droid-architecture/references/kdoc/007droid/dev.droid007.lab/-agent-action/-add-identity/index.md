//[007droid](../../../../index.md)/[dev.droid007.lab](../../index.md)/[AgentAction](../index.md)/[AddIdentity](index.md)

# AddIdentity

[release]\
data class [AddIdentity](index.md)(val pair: [KeyPair](https://developer.android.com/reference/kotlin/java/security/KeyPair.html), val comment: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), val destinationHostKey: [ByteArray](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-byte-array/index.html)) : [AgentAction](../index.md)

A validated remote ssh-add request scoped to the currently bound destination host key.

## Constructors

| | |
|---|---|
| [AddIdentity](-add-identity.md) | [release]<br>constructor(pair: [KeyPair](https://developer.android.com/reference/kotlin/java/security/KeyPair.html), comment: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), destinationHostKey: [ByteArray](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-byte-array/index.html)) |

## Properties

| Name | Summary |
|---|---|
| [comment](comment.md) | [release]<br>val [comment](comment.md): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html) |
| [destinationHostKey](destination-host-key.md) | [release]<br>val [destinationHostKey](destination-host-key.md): [ByteArray](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-byte-array/index.html) |
| [pair](pair.md) | [release]<br>val [pair](pair.md): [KeyPair](https://developer.android.com/reference/kotlin/java/security/KeyPair.html) |
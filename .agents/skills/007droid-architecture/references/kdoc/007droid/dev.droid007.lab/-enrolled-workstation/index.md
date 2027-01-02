//[007droid](../../../index.md)/[dev.droid007.lab](../index.md)/[EnrolledWorkstation](index.md)

# EnrolledWorkstation

[release]\
internal data class [EnrolledWorkstation](index.md)(val id: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), val name: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), val host: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), val port: [Int](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-int/index.html), val username: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), val socket: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), val hostKey: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), val alias: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), val publicLine: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), val allowedKeyIds: [Set](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.collections/-set/index.html)&lt;[String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)&gt;)

A pinned SSH transport profile; its key is separate from the signing keys it allows.

## Constructors

| | |
|---|---|
| [EnrolledWorkstation](-enrolled-workstation.md) | [release]<br>constructor(id: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), name: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), host: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), port: [Int](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-int/index.html), username: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), socket: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), hostKey: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), alias: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), publicLine: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), allowedKeyIds: [Set](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.collections/-set/index.html)&lt;[String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)&gt;) |

## Properties

| Name | Summary |
|---|---|
| [alias](alias.md) | [release]<br>val [alias](alias.md): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html) |
| [allowedKeyIds](allowed-key-ids.md) | [release]<br>val [allowedKeyIds](allowed-key-ids.md): [Set](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.collections/-set/index.html)&lt;[String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)&gt; |
| [host](host.md) | [release]<br>val [host](host.md): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html) |
| [hostKey](host-key.md) | [release]<br>val [hostKey](host-key.md): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html) |
| [id](id.md) | [release]<br>val [id](id.md): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html) |
| [name](name.md) | [release]<br>val [name](name.md): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html) |
| [port](port.md) | [release]<br>val [port](port.md): [Int](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-int/index.html) |
| [publicLine](public-line.md) | [release]<br>val [publicLine](public-line.md): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html) |
| [socket](socket.md) | [release]<br>val [socket](socket.md): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html) |
| [username](username.md) | [release]<br>val [username](username.md): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html) |

## Functions

| Name | Summary |
|---|---|
| [agentSocketPath](../agent-socket-path.md) | [release]<br>internal fun [EnrolledWorkstation](index.md).[agentSocketPath](../agent-socket-path.md)(): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)<br>Uses the configured socket, or derives the OpenSSH agent-directory path when omitted. |
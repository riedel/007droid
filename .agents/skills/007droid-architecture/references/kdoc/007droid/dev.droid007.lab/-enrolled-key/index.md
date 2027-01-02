//[007droid](../../../index.md)/[dev.droid007.lab](../index.md)/[EnrolledKey](index.md)

# EnrolledKey

[release]\
internal data class [EnrolledKey](index.md)(val id: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), val name: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), val host: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), val username: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), val hostKey: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), val alias: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)?, val publicLine: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), val storage: [KeyStorage](../-key-storage/index.md) = KeyStorage.KEYSTORE, val origin: [KeyOrigin](../-key-origin/index.md) = KeyOrigin.LOCAL, val wrappedPrivateKey: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)? = null, val wrapIv: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)? = null, val hostBindings: [List](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.collections/-list/index.html)&lt;[KeyDestinationBinding](../-key-destination-binding/index.md)&gt; = listOf(KeyDestinationBinding(host, username, hostKey)))

A signing identity plus its local key-storage reference and verified destination bindings. An empty [hostBindings](host-bindings.md) list intentionally permits any verified destination.

## Constructors

| | |
|---|---|
| [EnrolledKey](-enrolled-key.md) | [release]<br>constructor(id: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), name: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), host: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), username: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), hostKey: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), alias: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)?, publicLine: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), storage: [KeyStorage](../-key-storage/index.md) = KeyStorage.KEYSTORE, origin: [KeyOrigin](../-key-origin/index.md) = KeyOrigin.LOCAL, wrappedPrivateKey: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)? = null, wrapIv: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)? = null, hostBindings: [List](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.collections/-list/index.html)&lt;[KeyDestinationBinding](../-key-destination-binding/index.md)&gt; = listOf(KeyDestinationBinding(host, username, hostKey))) |

## Properties

| Name | Summary |
|---|---|
| [alias](alias.md) | [release]<br>val [alias](alias.md): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)? |
| [host](host.md) | [release]<br>val [host](host.md): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html) |
| [hostBindings](host-bindings.md) | [release]<br>val [hostBindings](host-bindings.md): [List](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.collections/-list/index.html)&lt;[KeyDestinationBinding](../-key-destination-binding/index.md)&gt; |
| [hostKey](host-key.md) | [release]<br>val [hostKey](host-key.md): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html) |
| [id](id.md) | [release]<br>val [id](id.md): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html) |
| [name](name.md) | [release]<br>val [name](name.md): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html) |
| [origin](origin.md) | [release]<br>val [origin](origin.md): [KeyOrigin](../-key-origin/index.md) |
| [publicLine](public-line.md) | [release]<br>val [publicLine](public-line.md): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html) |
| [storage](storage.md) | [release]<br>val [storage](storage.md): [KeyStorage](../-key-storage/index.md) |
| [username](username.md) | [release]<br>val [username](username.md): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html) |
| [wrapIv](wrap-iv.md) | [release]<br>val [wrapIv](wrap-iv.md): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)? |
| [wrappedPrivateKey](wrapped-private-key.md) | [release]<br>val [wrappedPrivateKey](wrapped-private-key.md): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)? |
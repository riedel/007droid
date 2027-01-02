//[007droid](../../../index.md)/[dev.droid007.lab](../index.md)/[ConfigKey](index.md)

# ConfigKey

[release]\
internal data class [ConfigKey](index.md)(val id: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), val name: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), val host: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), val username: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), val hostKey: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), val publicKey: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html) = &quot;&quot;, val privateKeyPkcs8: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)? = null, val origin: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html) = KeyOrigin.LOCAL.name, val hostBindings: [List](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.collections/-list/index.html)&lt;[KeyDestinationBinding](../-key-destination-binding/index.md)&gt;? = null)

Portable key metadata; [hostBindings](host-bindings.md) is null only for legacy single-destination data, while an empty list deliberately means the key is unrestricted.

## Constructors

| | |
|---|---|
| [ConfigKey](-config-key.md) | [release]<br>constructor(id: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), name: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), host: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), username: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), hostKey: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), publicKey: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html) = &quot;&quot;, privateKeyPkcs8: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)? = null, origin: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html) = KeyOrigin.LOCAL.name, hostBindings: [List](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.collections/-list/index.html)&lt;[KeyDestinationBinding](../-key-destination-binding/index.md)&gt;? = null) |

## Properties

| Name | Summary |
|---|---|
| [host](host.md) | [release]<br>val [host](host.md): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html) |
| [hostBindings](host-bindings.md) | [release]<br>val [hostBindings](host-bindings.md): [List](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.collections/-list/index.html)&lt;[KeyDestinationBinding](../-key-destination-binding/index.md)&gt;? |
| [hostKey](host-key.md) | [release]<br>val [hostKey](host-key.md): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html) |
| [id](id.md) | [release]<br>val [id](id.md): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html) |
| [name](name.md) | [release]<br>val [name](name.md): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html) |
| [origin](origin.md) | [release]<br>val [origin](origin.md): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html) |
| [privateKeyPkcs8](private-key-pkcs8.md) | [release]<br>val [privateKeyPkcs8](private-key-pkcs8.md): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)? |
| [publicKey](public-key.md) | [release]<br>val [publicKey](public-key.md): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html) |
| [username](username.md) | [release]<br>val [username](username.md): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html) |
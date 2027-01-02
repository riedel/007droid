//[007droid](../../../index.md)/[dev.droid007.approval](../index.md)/[VerifiedIdentity](index.md)

# VerifiedIdentity

[release]\
internal data class [VerifiedIdentity](index.md)(val host: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), val username: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), val fingerprint: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), val hop: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)? = null, val keyName: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)? = null)

Destination and key identity verified by the connection flow, not caller-reported context.

## Constructors

| | |
|---|---|
| [VerifiedIdentity](-verified-identity.md) | [release]<br>constructor(host: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), username: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), fingerprint: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), hop: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)? = null, keyName: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)? = null) |

## Properties

| Name | Summary |
|---|---|
| [fingerprint](fingerprint.md) | [release]<br>val [fingerprint](fingerprint.md): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html) |
| [hop](hop.md) | [release]<br>val [hop](hop.md): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)? |
| [host](host.md) | [release]<br>val [host](host.md): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html) |
| [keyName](key-name.md) | [release]<br>val [keyName](key-name.md): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)? |
| [username](username.md) | [release]<br>val [username](username.md): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html) |
//[007droid](../../../index.md)/[dev.droid007.lab](../index.md)/[LabTarget](index.md)

# LabTarget

[release]\
internal data class [LabTarget](index.md)(val keyName: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), val hostBindings: [List](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.collections/-list/index.html)&lt;[KeyDestinationBinding](../-key-destination-binding/index.md)&gt;, val destinations: [List](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.collections/-list/index.html)&lt;[LabDestination](../-lab-destination/index.md)&gt;, val hopKey: [ByteArray](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-byte-array/index.html)?, val hopFingerprint: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)?)

Destination bindings and the optional single forwarding-hop host key authorized for an agent connection.

## Constructors

| | |
|---|---|
| [LabTarget](-lab-target.md) | [release]<br>constructor(keyName: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), hostBindings: [List](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.collections/-list/index.html)&lt;[KeyDestinationBinding](../-key-destination-binding/index.md)&gt;, destinations: [List](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.collections/-list/index.html)&lt;[LabDestination](../-lab-destination/index.md)&gt;, hopKey: [ByteArray](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-byte-array/index.html)?, hopFingerprint: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)?)constructor(identity: [VerifiedIdentity](../../dev.droid007.approval/-verified-identity/index.md), hostKey: [ByteArray](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-byte-array/index.html), hopKey: [ByteArray](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-byte-array/index.html)?, hopFingerprint: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)?) |

## Properties

| Name | Summary |
|---|---|
| [destinations](destinations.md) | [release]<br>val [destinations](destinations.md): [List](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.collections/-list/index.html)&lt;[LabDestination](../-lab-destination/index.md)&gt; |
| [hopFingerprint](hop-fingerprint.md) | [release]<br>val [hopFingerprint](hop-fingerprint.md): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)? |
| [hopKey](hop-key.md) | [release]<br>val [hopKey](hop-key.md): [ByteArray](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-byte-array/index.html)? |
| [hostBindings](host-bindings.md) | [release]<br>val [hostBindings](host-bindings.md): [List](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.collections/-list/index.html)&lt;[KeyDestinationBinding](../-key-destination-binding/index.md)&gt; |
| [hostKey](host-key.md) | [release]<br>val [hostKey](host-key.md): [ByteArray](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-byte-array/index.html) |
| [identity](identity.md) | [release]<br>val [identity](identity.md): [VerifiedIdentity](../../dev.droid007.approval/-verified-identity/index.md) |
| [keyName](key-name.md) | [release]<br>val [keyName](key-name.md): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html) |

## Functions

| Name | Summary |
|---|---|
| [bindingsForLiveHost](bindings-for-live-host.md) | [release]<br>fun [bindingsForLiveHost](bindings-for-live-host.md)(hostKey: [ByteArray](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-byte-array/index.html)): [List](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.collections/-list/index.html)&lt;[KeyDestinationBinding](../-key-destination-binding/index.md)&gt;<br>Returns only bindings pinned to [hostKey](bindings-for-live-host.md), or creates a live-host pin for an unrestricted profile. |
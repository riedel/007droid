//[007droid](../../../index.md)/[dev.droid007.lab](../index.md)/[LabTransport](index.md)

# LabTransport

[release]\
internal class [LabTransport](index.md) : [Closeable](https://developer.android.com/reference/kotlin/java/io/Closeable.html)

SSHJ handles transport, authentication and channel flow control; only the OpenSSH socket extension is added here.

## Constructors

| | |
|---|---|
| [LabTransport](-lab-transport.md) | [release]<br>constructor() |

## Functions

| Name | Summary |
|---|---|
| [close](close.md) | [release]<br>open override fun [close](close.md)() |
| [connect](connect.md) | [release]<br>fun [connect](connect.md)(endpoint: [LabEndpoint](../-lab-endpoint/index.md), credential: [KeyPair](https://developer.android.com/reference/kotlin/java/security/KeyPair.html), keystoreBackedCredential: [Boolean](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-boolean/index.html) = false, accept: (AbstractForwardedChannel) -&gt; [Unit](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-unit/index.html))<br>Authenticates to the pinned endpoint and requests forwarding for its socket. |
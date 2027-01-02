//[007droid](../../../index.md)/[dev.droid007.lab](../index.md)/[LabTransport](index.md)/[connect](connect.md)

# connect

[release]\
fun [connect](connect.md)(endpoint: [LabEndpoint](../-lab-endpoint/index.md), credential: [KeyPair](https://developer.android.com/reference/kotlin/java/security/KeyPair.html), keystoreBackedCredential: [Boolean](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-boolean/index.html) = false, accept: (AbstractForwardedChannel) -&gt; [Unit](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-unit/index.html))

Authenticates to the pinned endpoint and requests forwarding for its socket.

The supplied callback receives each accepted forwarded channel; callers own the resulting channel lifecycle.
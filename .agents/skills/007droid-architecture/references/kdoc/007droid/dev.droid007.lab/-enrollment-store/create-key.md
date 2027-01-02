//[007droid](../../../index.md)/[dev.droid007.lab](../index.md)/[EnrollmentStore](index.md)/[createKey](create-key.md)

# createKey

[release]\
fun [createKey](create-key.md)(name: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), host: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), username: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), pin: [ParsedHostKey](../-parsed-host-key/index.md)): [EnrolledKey](../-enrolled-key/index.md)

Creates a non-exportable signing key in Android Keystore for the supplied destinations.

[release]\
fun [createKey](create-key.md)(name: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), hostBindings: [List](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.collections/-list/index.html)&lt;[KeyDestinationBinding](../-key-destination-binding/index.md)&gt;): [EnrolledKey](../-enrolled-key/index.md)
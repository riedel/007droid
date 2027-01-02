//[007droid](../../../index.md)/[dev.droid007.lab](../index.md)/[EnrollmentStore](index.md)/[createExportableKey](create-exportable-key.md)

# createExportableKey

[release]\
fun [createExportableKey](create-exportable-key.md)(name: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), host: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), username: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), pin: [ParsedHostKey](../-parsed-host-key/index.md), pair: [KeyPair](https://developer.android.com/reference/kotlin/java/security/KeyPair.html) = generateSoftwareKey(), origin: [KeyOrigin](../-key-origin/index.md) = KeyOrigin.LOCAL): [EnrolledKey](../-enrolled-key/index.md)

Creates software signing material and stores it wrapped by an Android Keystore key.

[release]\
fun [createExportableKey](create-exportable-key.md)(name: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), hostBindings: [List](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.collections/-list/index.html)&lt;[KeyDestinationBinding](../-key-destination-binding/index.md)&gt;, pair: [KeyPair](https://developer.android.com/reference/kotlin/java/security/KeyPair.html) = generateSoftwareKey(), origin: [KeyOrigin](../-key-origin/index.md) = KeyOrigin.LOCAL): [EnrolledKey](../-enrolled-key/index.md)
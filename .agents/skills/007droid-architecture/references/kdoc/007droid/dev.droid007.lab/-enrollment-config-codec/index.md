//[007droid](../../../index.md)/[dev.droid007.lab](../index.md)/[EnrollmentConfigCodec](index.md)

# EnrollmentConfigCodec

[release]\
internal object [EnrollmentConfigCodec](index.md)

Plaintext JSON contains only public configuration; encrypted bundles may also carry software private keys. Android Keystore private keys remain device-bound and are never included in the bundle.

Import/export examples: `EnrollmentConfigTest.plainJsonRoundTripsOnlyConfigurationMetadata`, `EnrollmentConfigTest.softwarePrivateMaterialCanOnlyTravelInsideAnEncryptedBundle`.

## Functions

| Name | Summary |
|---|---|
| [decode](decode.md) | [release]<br>fun [decode](decode.md)(bytes: [ByteArray](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-byte-array/index.html), passphrase: [CharArray](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-char-array/index.html)? = null): [EnrollmentConfig](../-enrollment-config/index.md)<br>Decodes and validates an enrollment bundle before any profiles are installed. |
| [encode](encode.md) | [release]<br>fun [encode](encode.md)(config: [EnrollmentConfig](../-enrollment-config/index.md), passphrase: [CharArray](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-char-array/index.html)? = null): [ByteArray](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-byte-array/index.html)<br>Encodes metadata as JSON; software private keys require passphrase-protected encryption. |
| [previews](previews.md) | [release]<br>fun [previews](previews.md)(config: [EnrollmentConfig](../-enrollment-config/index.md)): [List](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.collections/-list/index.html)&lt;[ConfigProfilePreview](../-config-profile-preview/index.md)&gt;<br>Builds review rows and derives displayed host-key fingerprints from their pins. |
| [requiresPassword](requires-password.md) | [release]<br>fun [requiresPassword](requires-password.md)(bytes: [ByteArray](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-byte-array/index.html)): [Boolean](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-boolean/index.html)<br>Checks the supported envelope header and reports whether decoding needs a passphrase. |
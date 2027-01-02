//[007droid](../../index.md)/[dev.droid007.lab](index.md)/[isExpectedSocketOpen](is-expected-socket-open.md)

# isExpectedSocketOpen

[release]\
internal fun [isExpectedSocketOpen](is-expected-socket-open.md)(packet: Buffer&lt;*&gt;, expectedPath: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)): [Boolean](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-boolean/index.html)

The open packet's remaining fields are the socket path and OpenSSH's reserved string, which must be empty.
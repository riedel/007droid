//[007droid](../../index.md)/[dev.droid007.lab](index.md)/[parseSshEndpoint](parse-ssh-endpoint.md)

# parseSshEndpoint

[release]\
internal fun [parseSshEndpoint](parse-ssh-endpoint.md)(value: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)): [Pair](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-pair/index.html)&lt;[String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), [Int](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-int/index.html)&gt;

Parses `host[:port]` and bracketed IPv6 endpoints; unbracketed IPv6 is treated as a host.

Uses port 22 when no port is supplied.
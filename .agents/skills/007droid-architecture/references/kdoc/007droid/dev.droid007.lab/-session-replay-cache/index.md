//[007droid](../../../index.md)/[dev.droid007.lab](../index.md)/[SessionReplayCache](index.md)

# SessionReplayCache

[release]\
internal class [SessionReplayCache](index.md)(capacity: [Int](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-int/index.html) = 256)

Process-lifetime replay protection with a bounded, fail-closed memory budget.

## Constructors

| | |
|---|---|
| [SessionReplayCache](-session-replay-cache.md) | [release]<br>constructor(capacity: [Int](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-int/index.html) = 256) |

## Functions

| Name | Summary |
|---|---|
| [reserve](reserve.md) | [release]<br>@[Synchronized](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.jvm/-synchronized/index.html)<br>fun [reserve](reserve.md)(session: [ByteArray](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-byte-array/index.html)): [Boolean](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-boolean/index.html) |
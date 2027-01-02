//[007droid](../../../index.md)/[dev.droid007.lab](../index.md)/[PendingRemoteKeyImport](index.md)

# PendingRemoteKeyImport

[release]\
internal data class [PendingRemoteKeyImport](index.md)(val id: [Long](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-long/index.html), val comment: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), val fingerprint: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), val destination: [VerifiedIdentity](../../dev.droid007.approval/-verified-identity/index.md), val workstationName: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html))

Details requiring explicit user approval before a remote ssh-add identity is stored.

## Constructors

| | |
|---|---|
| [PendingRemoteKeyImport](-pending-remote-key-import.md) | [release]<br>constructor(id: [Long](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-long/index.html), comment: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), fingerprint: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), destination: [VerifiedIdentity](../../dev.droid007.approval/-verified-identity/index.md), workstationName: [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)) |

## Properties

| Name | Summary |
|---|---|
| [comment](comment.md) | [release]<br>val [comment](comment.md): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html) |
| [destination](destination.md) | [release]<br>val [destination](destination.md): [VerifiedIdentity](../../dev.droid007.approval/-verified-identity/index.md) |
| [fingerprint](fingerprint.md) | [release]<br>val [fingerprint](fingerprint.md): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html) |
| [id](id.md) | [release]<br>val [id](id.md): [Long](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-long/index.html) |
| [workstationName](workstation-name.md) | [release]<br>val [workstationName](workstation-name.md): [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html) |
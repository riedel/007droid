//[007droid](../../../index.md)/[dev.droid007.lab](../index.md)/[LabAgent](index.md)

# LabAgent

[release]\
internal class [LabAgent](index.md)(signer: [KeyPair](https://developer.android.com/reference/kotlin/java/security/KeyPair.html), target: [LabTarget](../-lab-target/index.md), reserveSession: ([ByteArray](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-byte-array/index.html)) -&gt; [Boolean](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-boolean/index.html), keystoreBacked: [Boolean](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-boolean/index.html) = false)

One connection to a pinned target, with at most one explicitly enrolled forwarding hop.

Protocol/security examples: `LabAgentTest.rejectsAlteredUsernameSessionDestinationAndUnboundAuthentication`, `LabAgentTest.failsClosedOnUnknownKeyManagementAndMalformedFrames`.

## Constructors

| | |
|---|---|
| [LabAgent](-lab-agent.md) | [release]<br>constructor(signer: [KeyPair](https://developer.android.com/reference/kotlin/java/security/KeyPair.html), target: [LabTarget](../-lab-target/index.md), reserveSession: ([ByteArray](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-byte-array/index.html)) -&gt; [Boolean](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-boolean/index.html), keystoreBacked: [Boolean](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-boolean/index.html) = false) |

## Functions

| Name | Summary |
|---|---|
| [accept](accept.md) | [release]<br>fun [accept](accept.md)(frame: [ByteArray](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-byte-array/index.html)): [AgentAction](../-agent-action/index.md)<br>Parses one SSH-agent request frame and fails closed on malformed or unsupported messages. |
| [sign](sign.md) | [release]<br>fun [sign](sign.md)(request: [AgentAction.Confirm](../-agent-action/-confirm/index.md)): [ByteArray](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-byte-array/index.html)<br>Encodes a signature for the confirmation payload using the configured signer. |
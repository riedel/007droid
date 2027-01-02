package dev.droid007.lab

import com.hierynomus.sshj.signature.SignatureEdDSA
import dev.droid007.approval.VerifiedIdentity
import net.schmizz.sshj.common.Buffer
import net.schmizz.sshj.common.KeyType
import net.schmizz.sshj.common.SecurityUtils
import net.schmizz.sshj.signature.SignatureECDSA
import net.schmizz.sshj.signature.SignatureRSA
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.interfaces.ECPrivateKey
import java.security.interfaces.ECPublicKey
import java.security.spec.ECGenParameterSpec

class LabAgentTest {
    private val host = hostKey()
    private val hop = hostKey()
    private val signer =
        KeyPairGenerator
            .getInstance("EC")
            .apply {
                initialize(ECGenParameterSpec("secp256r1"))
            }.generateKeyPair()
    private val session = ByteArray(32) { 1 }
    private val forwardingSession = ByteArray(32) { 2 }
    private val target = LabTarget(VerifiedIdentity("target", "qa", "fixture"), blob(host), blob(hop), "hop-fixture")
    private val agent = LabAgent(signer, target, reserveSession = { true })

    @Test
    fun signsTheExactHostBoundPayloadOnlyOnce() {
        assertReply(6, agent.accept(bind(host, session)))
        val request = signRequest()
        val approved = agent.accept(request) as AgentAction.Confirm
        val response = Buffer.PlainBuffer(agent.sign(approved))
        assertEquals(14, response.readByte().toInt())
        val verifier = SignatureECDSA.Factory256().create()
        verifier.initVerify(signer.public)
        verifier.update(approved.payload)
        assertTrue(verifier.verify(response.readStringAsBytes()))
        assertEquals(0, response.available())
        assertReply(5, agent.accept(request))
    }

    @Test
    fun rejectsAlteredUsernameSessionDestinationAndUnboundAuthentication() {
        assertReply(5, agent.accept(signRequest()))
        assertReply(6, agent.accept(bind(host, session)))
        assertReply(5, agent.accept(signRequest(username = "other")))
        assertReply(5, agent.accept(signRequest(sessionId = forwardingSession)))
        assertReply(5, agent.accept(signRequest(hostBlob = blob(hop))))
        assertReply(5, agent.accept(signRequest(method = "publickey")))
        assertTrue(agent.accept(signRequest()) is AgentAction.Confirm)
    }

    @Test
    fun destinationBindingsMatchPinnedHostKeyAndOptionalUsername() {
        val boundHost = hostKey()
        val boundBlob = blob(boundHost)
        val boundTarget =
            LabTarget(
                keyName = "Shared key",
                hostBindings =
                    listOf(
                        KeyDestinationBinding(
                            "git.example",
                            "git",
                            java.util.Base64
                                .getEncoder()
                                .encodeToString(boundBlob),
                        ),
                    ),
                destinations = listOf(LabDestination("git.example", "git", boundBlob)),
                hopKey = null,
                hopFingerprint = null,
            )
        val boundAgent = LabAgent(signer, boundTarget, reserveSession = { true })
        assertReply(6, boundAgent.accept(bind(boundHost, session)))

        val approved = boundAgent.accept(signRequest(username = "git", hostBlob = boundBlob)) as AgentAction.Confirm
        assertEquals("git.example", approved.identity.host)
        assertEquals("git", approved.identity.username)
        assertEquals("Shared key", approved.identity.keyName)

        val deniedAgent = LabAgent(signer, boundTarget, reserveSession = { true })
        assertReply(6, deniedAgent.accept(bind(boundHost, forwardingSession)))
        assertReply(5, deniedAgent.accept(signRequest(username = "other", sessionId = forwardingSession, hostBlob = boundBlob)))
        val wrongHostAgent = LabAgent(signer, boundTarget, reserveSession = { true })
        assertReply(28, wrongHostAgent.accept(bind(host, ByteArray(32) { 4 })))

        val wildcardTarget =
            LabTarget(
                "Wildcard",
                listOf(
                    KeyDestinationBinding(
                        "",
                        "",
                        java.util.Base64
                            .getEncoder()
                            .encodeToString(boundBlob),
                    ),
                ),
                listOf(LabDestination("", "", boundBlob)),
                null,
                null,
            )
        val wildcardAgent = LabAgent(signer, wildcardTarget, reserveSession = { true })
        val wildcardSession = ByteArray(32) { 3 }
        assertReply(6, wildcardAgent.accept(bind(boundHost, wildcardSession)))
        val wildcardApproval =
            wildcardAgent.accept(
                signRequest(username = "deploy", sessionId = wildcardSession, hostBlob = boundBlob),
            ) as AgentAction.Confirm
        assertEquals("Any host", wildcardApproval.identity.host)
        assertEquals("deploy", wildcardApproval.identity.username)
    }

    @Test
    fun p384HostboundSessionSignatureMatchesExactDestinationPin() {
        initializeLabCryptoProvider()
        val generator =
            KeyPairGenerator.getInstance("EC", "BC").apply {
                initialize(ECGenParameterSpec("secp384r1"))
            }
        val boundHost = generator.generateKeyPair()
        val wrongHost = generator.generateKeyPair()
        val boundBlob = blob(boundHost)
        val boundTarget =
            LabTarget(
                keyName = "P-384-bound key",
                hostBindings =
                    listOf(
                        KeyDestinationBinding(
                            "git.example",
                            "git",
                            java.util.Base64
                                .getEncoder()
                                .encodeToString(boundBlob),
                        ),
                    ),
                destinations = listOf(LabDestination("git.example", "git", boundBlob)),
                hopKey = null,
                hopFingerprint = null,
            )

        val boundAgent = LabAgent(signer, boundTarget, reserveSession = { true })
        assertReply(6, boundAgent.accept(bind(boundHost, session)))
        val approved = boundAgent.accept(signRequest(username = "git", hostBlob = boundBlob)) as AgentAction.Confirm
        assertEquals("git.example", approved.identity.host)

        val wrongAgent = LabAgent(signer, boundTarget, reserveSession = { true })
        assertReply(28, wrongAgent.accept(bind(wrongHost, forwardingSession)))
    }

    @Test
    fun p256AndP521HostboundSessionSignaturesMatchExactDestinationPins() {
        initializeLabCryptoProvider()
        listOf("P-256" to "secp256r1", "P-521" to "secp521r1").forEachIndexed { index, (name, curve) ->
            val hostGenerator =
                KeyPairGenerator.getInstance("EC", "BC").apply {
                    initialize(ECGenParameterSpec(curve))
                }
            val boundHost = hostGenerator.generateKeyPair()
            val boundBlob = blob(boundHost)
            val target =
                LabTarget(
                    keyName = "$name-bound key",
                    hostBindings =
                        listOf(
                            KeyDestinationBinding(
                                "git.example",
                                "git",
                                java.util.Base64
                                    .getEncoder()
                                    .encodeToString(boundBlob),
                            ),
                        ),
                    destinations = listOf(LabDestination("git.example", "git", boundBlob)),
                    hopKey = null,
                    hopFingerprint = null,
                )
            val boundAgent = LabAgent(signer, target, reserveSession = { true })
            val sessionId = ByteArray(32) { (index + 10).toByte() }

            assertReply(6, boundAgent.accept(bind(boundHost, sessionId)))
            val approved =
                boundAgent.accept(
                    signRequest(username = "git", sessionId = sessionId, hostBlob = boundBlob),
                ) as AgentAction.Confirm
            assertEquals("git.example", approved.identity.host)
        }
    }

    @Test
    fun rsaHostboundSessionAcceptsSmallerKeysButRequiresSha2Signature() {
        val rsaHost =
            KeyPairGenerator
                .getInstance("RSA")
                .apply {
                    initialize(1024)
                }.generateKeyPair()
        val rsaBlob = blob(rsaHost)
        val rsaTarget =
            LabTarget(
                keyName = "RSA-bound key",
                hostBindings =
                    listOf(
                        KeyDestinationBinding(
                            "git.example",
                            "git",
                            java.util.Base64
                                .getEncoder()
                                .encodeToString(rsaBlob),
                        ),
                    ),
                destinations = listOf(LabDestination("git.example", "git", rsaBlob)),
                hopKey = null,
                hopFingerprint = null,
            )
        val rsaAgent = LabAgent(signer, rsaTarget, reserveSession = { true })
        assertReply(6, rsaAgent.accept(bind(rsaHost, session)))
        assertTrue(rsaAgent.accept(signRequest(username = "git", hostBlob = rsaBlob)) is AgentAction.Confirm)

        val unrestrictedAgent =
            LabAgent(
                signer,
                LabTarget("Unrestricted RSA-bound key", emptyList(), emptyList(), null, null),
                reserveSession = { true },
            )
        assertReply(6, unrestrictedAgent.accept(bind(rsaHost, session)))
        assertTrue(unrestrictedAgent.accept(signRequest(username = "git", hostBlob = rsaBlob)) is AgentAction.Confirm)

        val rsaSha512Agent = LabAgent(signer, rsaTarget, reserveSession = { true })
        assertReply(
            6,
            rsaSha512Agent.accept(bind(rsaHost, session, rsaSignatureAlgorithm = "rsa-sha2-512")),
        )
        assertTrue(rsaSha512Agent.accept(signRequest(username = "git", hostBlob = rsaBlob)) is AgentAction.Confirm)

        val unrestrictedRsaSha512Agent =
            LabAgent(
                signer,
                LabTarget("Unrestricted RSA-bound key", emptyList(), emptyList(), null, null),
                reserveSession = { true },
            )
        assertReply(
            6,
            unrestrictedRsaSha512Agent.accept(bind(rsaHost, session, rsaSignatureAlgorithm = "rsa-sha2-512")),
        )
        assertTrue(
            unrestrictedRsaSha512Agent.accept(signRequest(username = "git", hostBlob = rsaBlob)) is AgentAction.Confirm,
        )

        val legacyRsaAgent = LabAgent(signer, rsaTarget, reserveSession = { true })
        assertReply(28, legacyRsaAgent.accept(bindRsaSha1(rsaHost, forwardingSession)))
    }

    @Test
    fun emptyDestinationBindingsAreUnrestrictedButShowLiveFingerprintAndUsername() {
        val anyTarget = LabTarget("Unbound key", emptyList(), emptyList(), null, null)
        val anyAgent = LabAgent(signer, anyTarget, reserveSession = { true })
        assertReply(6, anyAgent.accept(bind(host, session)))

        val approved = anyAgent.accept(signRequest(username = "builder")) as AgentAction.Confirm
        assertEquals("Any destination (unrestricted)", approved.identity.host)
        assertEquals("builder", approved.identity.username)
        assertEquals("Unbound key", approved.identity.keyName)
        assertEquals(
            hostFingerprint(target.hostKey) {
                java.util.Base64
                    .getEncoder()
                    .withoutPadding()
                    .encodeToString(it)
            },
            approved.identity.fingerprint,
        )
    }

    @Test
    fun unrestrictedBindRejectsNonCanonicalHostKeyBlob() {
        val anyAgent = LabAgent(signer, LabTarget("Unbound key", emptyList(), emptyList(), null, null), reserveSession = { true })
        val liveHost = hostKey()
        assertReply(28, anyAgent.accept(bind(liveHost, session, hostBlob = blob(liveHost) + byteArrayOf(0))))
    }

    @Test
    fun blankRemoteSocketUsesAUniqueOpenSshAgentDirectoryPath() {
        val workstation =
            EnrolledWorkstation(
                "1234567890123456",
                "Build host",
                "machine.example",
                22,
                "alice",
                "",
                "pin",
                "alias",
                "public",
                emptySet(),
            )
        assertEquals(
            "/home/alice/.ssh/agent/007droid-123456789012.sock",
            workstation.agentSocketPath(),
        )
        assertEquals("/custom/agent.sock", workstation.copy(socket = "/custom/agent.sock").agentSocketPath())
    }

    @Test
    fun refusesAKeyThatIsNotTheEnrolledSigner() {
        assertReply(6, agent.accept(bind(host, session)))
        val unselectedSigner =
            KeyPairGenerator
                .getInstance("EC")
                .apply {
                    initialize(ECGenParameterSpec("secp256r1"))
                }.generateKeyPair()
        assertReply(5, agent.accept(signRequest(signerBlob = blob(unselectedSigner))))
    }

    @Test
    fun acceptsOnlyValidUnconstrainedP256RemoteSshAddRequests() {
        assertReply(5, agent.accept(addIdentityRequest()))
        assertReply(6, agent.accept(bind(host, session)))

        val added = agent.accept(addIdentityRequest()) as AgentAction.AddIdentity
        assertArrayEquals(blob(signer), blob(added.pair))
        assertEquals("fixture remote key", added.comment)
        assertEquals(
            hostFingerprint(target.hostKey) {
                java.util.Base64
                    .getEncoder()
                    .withoutPadding()
                    .encodeToString(it)
            },
            hostFingerprint(added.destinationHostKey) {
                java.util.Base64
                    .getEncoder()
                    .withoutPadding()
                    .encodeToString(it)
            },
        )
        assertReply(5, agent.accept(byteArrayOf(25)))
    }

    @Test
    fun sshAddCarriesTheLiveFingerprintForAnUnrestrictedProfile() {
        val anyAgent = LabAgent(signer, LabTarget("Unbound key", emptyList(), emptyList(), null, null), reserveSession = { true })
        val liveHost = hostKey()
        val liveHostBlob = blob(liveHost)
        assertReply(6, anyAgent.accept(bind(liveHost, session)))

        val added = anyAgent.accept(addIdentityRequest()) as AgentAction.AddIdentity
        assertEquals(
            hostFingerprint(liveHostBlob) {
                java.util.Base64
                    .getEncoder()
                    .withoutPadding()
                    .encodeToString(it)
            },
            hostFingerprint(added.destinationHostKey) {
                java.util.Base64
                    .getEncoder()
                    .withoutPadding()
                    .encodeToString(it)
            },
        )
    }

    @Test
    fun importedRemoteKeyRetainsOnlyBindingsForLiveHostKey() {
        val otherHost = hostKey()
        val bindings =
            listOf(
                KeyDestinationBinding(
                    "alpha.example",
                    "alice",
                    java.util.Base64
                        .getEncoder()
                        .encodeToString(blob(host)),
                ),
                KeyDestinationBinding(
                    "alias.example",
                    "carol",
                    java.util.Base64
                        .getEncoder()
                        .encodeToString(blob(host)),
                ),
                KeyDestinationBinding(
                    "beta.example",
                    "bob",
                    java.util.Base64
                        .getEncoder()
                        .encodeToString(blob(otherHost)),
                ),
            )
        val multiTarget = LabTarget("multi", bindings, emptyList(), null, null)

        assertEquals(bindings.take(2), multiTarget.bindingsForLiveHost(blob(host)))
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            multiTarget.bindingsForLiveHost(blob(hostKey()))
        }
    }

    @Test
    fun unrestrictedRemoteKeyImportPinsTheLiveHostKey() {
        val unrestricted = LabTarget("any", emptyList(), emptyList(), null, null)
        val liveHostBlob = blob(host)

        assertEquals(
            listOf(
                KeyDestinationBinding(
                    "",
                    "",
                    java.util.Base64
                        .getEncoder()
                        .encodeToString(liveHostBlob),
                ),
            ),
            unrestricted.bindingsForLiveHost(liveHostBlob),
        )
    }

    private fun addIdentityRequest(comment: String = "fixture remote key"): ByteArray {
        val public = signer.public as ECPublicKey
        val private = signer.private as ECPrivateKey
        val point = byteArrayOf(4) + fixed(public.w.affineX) + fixed(public.w.affineY)
        return Buffer
            .PlainBuffer()
            .putByte(17)
            .putString("ecdsa-sha2-nistp256")
            .putString("nistp256")
            .putString(point)
            .putMPInt(private.s)
            .putString(comment)
            .compactData
    }

    @Test
    fun checksBindSignatureAndAllowsOnlyTheEnrolledHop() {
        assertReply(28, agent.accept(bind(host, session, signedBy = hop)))
        assertReply(28, agent.accept(bind(host, forwardingSession, forwarding = true)))
        assertReply(6, agent.accept(bind(hop, forwardingSession, forwarding = true)))
        assertReply(28, agent.accept(bind(hop, session, forwarding = true)))
        assertReply(28, agent.accept(bind(host, forwardingSession)))
        assertReply(6, agent.accept(bind(host, session)))
        assertTrue((agent.accept(signRequest()) as AgentAction.Confirm).forwarded)
    }

    @Test
    fun rejectsReplayedSessionsAcrossAgentConnections() {
        val seen = mutableSetOf<String>()
        val reserve = { id: ByteArray -> seen.add(id.joinToString(",")) }
        val first = LabAgent(signer, target, reserve)
        val second = LabAgent(signer, target, reserve)

        assertReply(6, first.accept(bind(hop, forwardingSession, forwarding = true)))
        assertReply(28, second.accept(bind(hop, forwardingSession, forwarding = true)))
        assertReply(6, first.accept(bind(host, session)))
        assertReply(28, second.accept(bind(host, session)))
        val freshSession = ByteArray(32) { 3 }
        assertReply(6, second.accept(bind(hop, freshSession, forwarding = true)))
        val freshTargetSession = ByteArray(32) { 4 }
        assertReply(6, second.accept(bind(host, freshTargetSession)))
    }

    @Test
    fun approvalFingerprintUsesPinnedHostKey() {
        val expectedHash =
            java.security.MessageDigest
                .getInstance("SHA-256")
                .digest(target.hostKey)
        val fingerprint =
            hostFingerprint(target.hostKey) {
                assertArrayEquals(expectedHash, it)
                java.util.Base64
                    .getEncoder()
                    .withoutPadding()
                    .encodeToString(it)
            }
        assertEquals(
            "SHA256:" +
                java.util.Base64
                    .getEncoder()
                    .withoutPadding()
                    .encodeToString(expectedHash),
            fingerprint,
        )
    }

    @Test
    fun replayCacheRejectsDuplicateAndFailsClosedAtCapacity() {
        val cache = SessionReplayCache()
        val first = ByteArray(32) { 10 }
        assertTrue(cache.reserve(first))
        assertTrue(!cache.reserve(first))
        repeat(255) { index -> assertTrue(cache.reserve(ByteArray(32) { (index + 11).toByte() })) }
        val freshAtCapacity = ByteArray(32) { it.toByte() }
        assertTrue(!cache.reserve(freshAtCapacity))
    }

    @Test
    fun targetAndHopKeysMustBeCanonicalOpenSshBlobs() {
        val nonCanonicalTarget = target.hostKey + byteArrayOf(0)
        val nonCanonicalHop = target.hopKey!! + byteArrayOf(0)
        assertTrue(
            LabConnection().target(
                "qa",
                java.util.Base64
                    .getEncoder()
                    .encodeToString(nonCanonicalTarget),
                null,
            ) == null,
        )
        assertTrue(
            LabConnection().target(
                "qa",
                java.util.Base64
                    .getEncoder()
                    .encodeToString(target.hostKey),
                java.util.Base64
                    .getEncoder()
                    .encodeToString(nonCanonicalHop),
            ) == null,
        )
    }

    @Test
    fun failsClosedOnUnknownKeyManagementAndMalformedFrames() {
        assertReply(5, agent.accept(byteArrayOf(17)))
        assertReply(5, agent.accept(byteArrayOf(19)))
        assertReply(5, agent.accept(byteArrayOf()))
        assertReply(5, agent.accept(byteArrayOf(11, 0)))
        assertReply(5, agent.accept(byteArrayOf(27, 0)))
    }

    private fun signRequest(
        username: String = "qa",
        sessionId: ByteArray = session,
        hostBlob: ByteArray = target.hostKey,
        method: String = "publickey-hostbound-v00@openssh.com",
        signerBlob: ByteArray = blob(signer),
    ): ByteArray {
        val payload =
            Buffer
                .PlainBuffer()
                .putString(sessionId)
                .putByte(50)
                .putString(username)
                .putString("ssh-connection")
                .putString(method)
                .putBoolean(true)
                .putString("ecdsa-sha2-nistp256")
                .putString(signerBlob)
                .putString(hostBlob)
        return Buffer
            .PlainBuffer()
            .putByte(13)
            .putString(signerBlob)
            .putString(payload.compactData)
            .putUInt32(0)
            .compactData
    }

    private fun bind(
        key: KeyPair,
        id: ByteArray,
        forwarding: Boolean = false,
        signedBy: KeyPair = key,
        hostBlob: ByteArray = blob(key),
        rsaSignatureAlgorithm: String = "rsa-sha2-256",
    ): ByteArray {
        val signature =
            when (KeyType.fromKey(signedBy.public)) {
                KeyType.ED25519 -> {
                    SignatureEdDSA.Factory().create()
                }

                KeyType.ECDSA256 -> {
                    SignatureECDSA.Factory256().create()
                }

                KeyType.ECDSA384 -> {
                    SignatureECDSA.Factory384().create()
                }

                KeyType.ECDSA521 -> {
                    SignatureECDSA.Factory521().create()
                }

                KeyType.RSA -> {
                    when (rsaSignatureAlgorithm) {
                        "rsa-sha2-256" -> SignatureRSA.FactoryRSASHA256().create()
                        "rsa-sha2-512" -> SignatureRSA.FactoryRSASHA512().create()
                        else -> error("Unsupported test RSA host signature algorithm.")
                    }
                }

                else -> {
                    error("Unsupported test host key type.")
                }
            }
        signature.initSign(signedBy.private)
        signature.update(id)
        return Buffer
            .PlainBuffer()
            .putByte(27)
            .putString("session-bind@openssh.com")
            .putString(hostBlob)
            .putString(id)
            .putSignature(signature.signatureName, signature.encode(signature.sign()))
            .putBoolean(forwarding)
            .compactData
    }

    private fun bindRsaSha1(
        key: KeyPair,
        id: ByteArray,
    ): ByteArray {
        val signature = SignatureRSA.FactorySSHRSA().create()
        signature.initSign(key.private)
        signature.update(id)
        return Buffer
            .PlainBuffer()
            .putByte(27)
            .putString("session-bind@openssh.com")
            .putString(blob(key))
            .putString(id)
            .putSignature("ssh-rsa", signature.encode(signature.sign()))
            .putBoolean(false)
            .compactData
    }

    private fun assertReply(
        code: Byte,
        action: AgentAction,
    ) {
        assertArrayEquals(byteArrayOf(code), (action as AgentAction.Reply).payload)
    }

    private fun blob(key: KeyPair): ByteArray = Buffer.PlainBuffer().putPublicKey(key.public).compactData

    private fun fixed(value: java.math.BigInteger): ByteArray {
        val raw = value.toByteArray().let { if (it.size > 32) it.copyOfRange(it.size - 32, it.size) else it }
        return ByteArray(32 - raw.size) + raw
    }

    private fun hostKey(): KeyPair {
        check(SecurityUtils.isBouncyCastleRegistered())
        return KeyPairGenerator.getInstance("Ed25519", "BC").generateKeyPair()
    }
}

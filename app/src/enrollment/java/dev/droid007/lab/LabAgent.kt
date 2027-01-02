package dev.droid007.lab

import com.hierynomus.sshj.signature.SignatureEdDSA
import dev.droid007.approval.VerifiedIdentity
import net.schmizz.sshj.common.Buffer
import net.schmizz.sshj.common.KeyType
import net.schmizz.sshj.signature.SignatureECDSA
import net.schmizz.sshj.signature.SignatureRSA
import org.bouncycastle.util.encoders.Base64
import java.math.BigInteger
import java.security.AlgorithmParameters
import java.security.KeyFactory
import java.security.KeyPair
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.security.spec.ECParameterSpec
import java.security.spec.ECPoint
import java.security.spec.ECPrivateKeySpec
import java.security.spec.ECPublicKeySpec

/** A host-key-pinned destination; [hostKey] is the complete serialized SSH public-key blob. */
internal data class LabDestination(
    val host: String,
    val username: String,
    val hostKey: ByteArray,
)

/**
 * Destination bindings and the optional single forwarding-hop host key authorized for an agent
 * connection. Empty destination bindings intentionally allow any live host-bound destination.
 */
internal data class LabTarget(
    val keyName: String,
    val hostBindings: List<KeyDestinationBinding>,
    val destinations: List<LabDestination>,
    val hopKey: ByteArray?,
    val hopFingerprint: String?,
) {
    val identity: VerifiedIdentity
        get() =
            when {
                destinations.isEmpty() -> {
                    VerifiedIdentity("Any destination (unrestricted)", "", "", keyName = keyName)
                }

                destinations.size == 1 -> {
                    destinations.single().let { destination ->
                        VerifiedIdentity(
                            destination.host.ifBlank { "Any host" },
                            destination.username.ifBlank { "Any username" },
                            labFingerprint(destination.hostKey),
                            keyName = keyName,
                        )
                    }
                }

                else -> {
                    val fingerprints = destinations.map { labFingerprint(it.hostKey) }.distinct()
                    val labels = destinations.map { it.host.ifBlank { "Any host" } }.distinct().sorted()
                    VerifiedIdentity(
                        "Configured destinations: ${labels.joinToString(" / ")}",
                        "Varies by binding",
                        fingerprints.singleOrNull().orEmpty(),
                        keyName = keyName,
                    )
                }
            }
    val hostKey: ByteArray get() = destinations.firstOrNull()?.hostKey ?: byteArrayOf()

    /** Returns only bindings pinned to [hostKey], or creates a live-host pin for an unrestricted profile. */
    fun bindingsForLiveHost(hostKey: ByteArray): List<KeyDestinationBinding> =
        if (hostBindings.isEmpty()) {
            listOf(KeyDestinationBinding("", "", Base64.toBase64String(hostKey)))
        } else {
            hostBindings
                .filter { Base64.decode(it.hostKey).contentEquals(hostKey) }
                .also { require(it.isNotEmpty()) { "The live host key is not enrolled for this profile." } }
        }

    constructor(identity: VerifiedIdentity, hostKey: ByteArray, hopKey: ByteArray?, hopFingerprint: String?) :
        this(
            identity.keyName.orEmpty(),
            listOf(
                KeyDestinationBinding(
                    identity.host,
                    identity.username,
                    Base64.toBase64String(hostKey),
                ),
            ),
            listOf(LabDestination(identity.host, identity.username, hostKey)),
            hopKey,
            hopFingerprint,
        )
}

/** Process-lifetime replay protection with a bounded, fail-closed memory budget. */
internal class SessionReplayCache(
    private val capacity: Int = 256,
) {
    private val sessions = mutableSetOf<List<Byte>>()

    @Synchronized
    fun reserve(session: ByteArray): Boolean = sessions.size < capacity && sessions.add(session.toList())
}

internal val agentFailure = byteArrayOf(5)

internal sealed interface AgentAction {
    /** A protocol reply that does not require user approval or signing. */
    data class Reply(
        val payload: ByteArray,
    ) : AgentAction

    /** A validated host-bound authentication request awaiting explicit approval. */
    data class Confirm(
        val payload: ByteArray,
        val forwarded: Boolean,
        val identity: VerifiedIdentity,
    ) : AgentAction

    /** A validated remote ssh-add request scoped to the currently bound destination host key. */
    data class AddIdentity(
        val pair: KeyPair,
        val comment: String,
        val destinationHostKey: ByteArray,
    ) : AgentAction
}

/**
 * One connection to a pinned target, with at most one explicitly enrolled forwarding hop.
 * Each signature requires a host-bound request for the selected key. Configured destination
 * bindings check the host-key pin and any nonblank username; empty bindings accept any live
 * host-bound destination and surface its fingerprint and username for approval.
 * Session-bind host signatures must match the pinned key type; RSA host keys use SHA-2 signatures,
 * not the legacy SHA-1 {@code ssh-rsa} signature.
 * The agent layer handles SSH-agent frames only; it does not inspect command, repository, or
 * application intent.
 *
 * Protocol/security examples: `LabAgentTest.rejectsAlteredUsernameSessionDestinationAndUnboundAuthentication`,
 * `LabAgentTest.signsTheExactHostBoundPayloadOnlyOnce`,
 * `LabAgentTest.destinationBindingsMatchPinnedHostKeyAndOptionalUsername`,
 * `LabAgentTest.emptyDestinationBindingsAreUnrestrictedButShowLiveFingerprintAndUsername`,
 * `LabAgentTest.failsClosedOnUnknownKeyManagementAndMalformedFrames`.
 */
internal class LabAgent(
    private val signer: KeyPair,
    private val target: LabTarget,
    private val reserveSession: (ByteArray) -> Boolean,
    private val keystoreBacked: Boolean = false,
) {
    private val signerBlob = Buffer.PlainBuffer().putPublicKey(signer.public).compactData
    private var boundSession: ByteArray? = null
    private var hopSession: ByteArray? = null
    private var boundHostKey: ByteArray? = null
    private var requestedSignature = false

    /** Parses one SSH-agent request frame and fails closed on malformed or unsupported messages. */
    fun accept(frame: ByteArray): AgentAction =
        try {
            val message = Buffer.PlainBuffer(frame)
            when (message.readByte().toInt()) {
                11 -> AgentAction.Reply(identities(message))
                13 -> signRequest(message)
                27 -> AgentAction.Reply(bind(message))
                17 -> addIdentity(message)
                else -> AgentAction.Reply(agentFailure)
            }
        } catch (_: Buffer.BufferException) {
            AgentAction.Reply(agentFailure)
        }

    private fun addIdentity(message: Buffer.PlainBuffer): AgentAction =
        runCatching {
            val destinationHostKey = checkNotNull(boundHostKey) { "SSH agent session is not bound to a destination." }
            require(message.readString() == P256 && message.readString() == "nistp256") {
                "Only ECDSA P-256 remote key additions are supported."
            }
            val point = message.readStringAsBytes()
            val scalar = message.readMPInt()
            val comment = message.readString()
            require(
                message.available() == 0 && point.size == 65 && point[0] == 4.toByte() &&
                    scalar.signum() > 0 && comment.length <= 256,
            ) { "Invalid ssh-add identity." }
            val parameters =
                AlgorithmParameters
                    .getInstance("EC")
                    .apply {
                        init(ECGenParameterSpec("secp256r1"))
                    }.getParameterSpec(ECParameterSpec::class.java)
            require(scalar < parameters.order) { "Invalid ECDSA private scalar." }
            val public =
                KeyFactory.getInstance("EC").generatePublic(
                    ECPublicKeySpec(
                        ECPoint(
                            BigInteger(1, point.copyOfRange(1, 33)),
                            BigInteger(1, point.copyOfRange(33, 65)),
                        ),
                        parameters,
                    ),
                )
            val private = KeyFactory.getInstance("EC").generatePrivate(ECPrivateKeySpec(scalar, parameters))
            check(KeyType.fromKey(public) == KeyType.ECDSA256 && matches(public, private))
            AgentAction.AddIdentity(KeyPair(public, private), comment, destinationHostKey)
        }.getOrElse { AgentAction.Reply(agentFailure) }

    private fun matches(
        public: java.security.PublicKey,
        private: java.security.PrivateKey,
    ): Boolean =
        runCatching {
            val challenge = "007droid remote ssh-add check".toByteArray(Charsets.UTF_8)
            Signature.getInstance("SHA256withECDSA").run {
                initSign(private)
                update(challenge)
                val proof = sign()
                initVerify(public)
                update(challenge)
                verify(proof)
            }
        }.getOrDefault(false)

    /** Encodes a signature for the confirmation payload using the configured signer. */
    fun sign(request: AgentAction.Confirm): ByteArray {
        val encoded =
            if (keystoreBacked) {
                Signature.getInstance("SHA256withECDSA", "AndroidKeyStoreBCWorkaround").run {
                    initSign(signer.private)
                    update(request.payload)
                    SignatureECDSA("SHA256withECDSA", P256).encode(sign())
                }
            } else {
                SignatureECDSA.Factory256().create().run {
                    initSign(signer.private)
                    update(request.payload)
                    encode(sign())
                }
            }
        return Buffer
            .PlainBuffer()
            .putByte(14)
            .putSignature(P256, encoded)
            .compactData
    }

    private fun identities(message: Buffer.PlainBuffer): ByteArray {
        if (message.available() != 0) return agentFailure
        val reply = Buffer.PlainBuffer().putByte(12)
        if (boundSession == null || requestedSignature) return reply.putUInt32(0).compactData
        return reply
            .putUInt32(1)
            .putString(signerBlob)
            .putString("007droid disposable P-256 key")
            .compactData
    }

    private fun bind(message: Buffer.PlainBuffer): ByteArray {
        val refused = byteArrayOf(28)
        if (boundSession != null || message.readString() != "session-bind@openssh.com") return refused
        val host = message.readStringAsBytes()
        val session = message.readStringAsBytes()
        val signature = message.readStringAsBytes()
        val forwarding = message.readBoolean()
        if (message.available() != 0 || session.size !in 16..64) return refused
        if (forwarding) {
            val hop = target.hopKey ?: return refused
            if (hopSession != null || !host.contentEquals(hop) ||
                !verifyHostSignature(host, session, signature) || !reserveSession(session)
            ) {
                return refused
            }
            hopSession = session
        } else {
            if ((target.destinations.isNotEmpty() && target.destinations.none { host.contentEquals(it.hostKey) }) ||
                hopSession?.contentEquals(session) == true ||
                !verifyHostSignature(host, session, signature) || !reserveSession(session)
            ) {
                return refused
            }
            boundSession = session
            boundHostKey = host
        }
        return byteArrayOf(6)
    }

    private fun signRequest(message: Buffer.PlainBuffer): AgentAction {
        val refused = AgentAction.Reply(agentFailure)
        val session = boundSession ?: return refused
        if (requestedSignature || !message.readStringAsBytes().contentEquals(signerBlob)) return refused
        val payload = message.readStringAsBytes()
        if (message.readUInt32() != 0L || message.available() != 0) return refused
        val auth = Buffer.PlainBuffer(payload)
        val authSession = auth.readStringAsBytes()
        val messageType = auth.readByte().toInt()
        val username = auth.readString()
        val service = auth.readString()
        val method = auth.readString()
        val hasSignature = auth.readBoolean()
        val algorithm = auth.readString()
        val authKey = auth.readStringAsBytes()
        val hostKey = auth.readStringAsBytes()
        if (!authSession.contentEquals(session) || messageType != 50 ||
            service != "ssh-connection" || method != "publickey-hostbound-v00@openssh.com" || !hasSignature ||
            algorithm != P256 || !authKey.contentEquals(signerBlob) ||
            !hostKey.contentEquals(boundHostKey) || auth.available() != 0
        ) {
            return refused
        }
        val identity = resolveDestination(username, hostKey) ?: return refused
        requestedSignature = true
        return AgentAction.Confirm(payload, forwarded = hopSession != null, identity = identity)
    }

    private fun resolveDestination(
        username: String,
        hostKey: ByteArray,
    ): VerifiedIdentity? {
        val matches =
            target.destinations.filter { destination ->
                (destination.username.isBlank() || destination.username == username) &&
                    destination.hostKey.contentEquals(hostKey)
            }
        if (matches.isEmpty()) {
            if (target.destinations.isNotEmpty()) return null
            return VerifiedIdentity("Any destination (unrestricted)", username, labFingerprint(hostKey), keyName = target.keyName)
        }
        val labels = matches.map { it.host.ifBlank { "Any host" } }.distinct().sorted()
        return VerifiedIdentity(
            labels.joinToString(" / "),
            username,
            labFingerprint(hostKey),
            keyName = target.keyName,
        )
    }

    private fun verifyHostSignature(
        host: ByteArray,
        session: ByteArray,
        signature: ByteArray,
    ): Boolean =
        runCatching {
            val hostBuffer = Buffer.PlainBuffer(host)
            val key = hostBuffer.readPublicKey()
            check(hostBuffer.available() == 0)
            check(
                Buffer
                    .PlainBuffer()
                    .putPublicKey(key)
                    .compactData
                    .contentEquals(host),
            )
            val signatureType = Buffer.PlainBuffer(signature).readString()
            val verifier =
                when (KeyType.fromKey(key)) {
                    KeyType.ED25519 -> {
                        SignatureEdDSA.Factory().create().takeIf { signatureType == it.signatureName }
                    }

                    KeyType.ECDSA256 -> {
                        SignatureECDSA.Factory256().create().takeIf { signatureType == it.signatureName }
                    }

                    KeyType.ECDSA384 -> {
                        SignatureECDSA.Factory384().create().takeIf { signatureType == it.signatureName }
                    }

                    KeyType.ECDSA521 -> {
                        SignatureECDSA.Factory521().create().takeIf { signatureType == it.signatureName }
                    }

                    KeyType.RSA -> {
                        when (signatureType) {
                            "rsa-sha2-256" -> SignatureRSA.FactoryRSASHA256().create()
                            "rsa-sha2-512" -> SignatureRSA.FactoryRSASHA512().create()
                            else -> null
                        }
                    }

                    else -> {
                        null
                    }
                }
            checkNotNull(verifier) { "Unsupported host key or signature algorithm." }
            verifier.run {
                initVerify(key)
                update(session)
                verify(signature)
            }
        }.getOrDefault(false)
}

private fun labFingerprint(hostKey: ByteArray): String =
    "SHA256:" +
        Base64
            .toBase64String(
                java.security.MessageDigest
                    .getInstance("SHA-256")
                    .digest(hostKey),
            ).trimEnd('=')

private const val P256 = "ecdsa-sha2-nistp256"

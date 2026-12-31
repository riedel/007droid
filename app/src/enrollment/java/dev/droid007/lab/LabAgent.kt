package dev.droid007.lab

import com.hierynomus.sshj.signature.SignatureEdDSA
import dev.droid007.approval.VerifiedIdentity
import net.schmizz.sshj.common.Buffer
import net.schmizz.sshj.common.KeyType
import net.schmizz.sshj.signature.SignatureECDSA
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

internal data class LabTarget(
    val identity: VerifiedIdentity,
    val hostKey: ByteArray,
    val hopKey: ByteArray?,
    val hopFingerprint: String?,
)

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
    data class Reply(
        val payload: ByteArray,
    ) : AgentAction

    data class Confirm(
        val payload: ByteArray,
        val forwarded: Boolean,
    ) : AgentAction

    data class AddIdentity(
        val pair: KeyPair,
        val comment: String,
    ) : AgentAction
}

/** One connection to a pinned target, with at most one explicitly enrolled forwarding hop. */
internal class LabAgent(
    private val signer: KeyPair,
    private val target: LabTarget,
    private val reserveSession: (ByteArray) -> Boolean,
    private val keystoreBacked: Boolean = false,
) {
    private val signerBlob = Buffer.PlainBuffer().putPublicKey(signer.public).compactData
    private var boundSession: ByteArray? = null
    private var hopSession: ByteArray? = null
    private var requestedSignature = false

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
            AgentAction.AddIdentity(KeyPair(public, private), comment)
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
            if (!host.contentEquals(target.hostKey) || hopSession?.contentEquals(session) == true ||
                !verifyHostSignature(host, session, signature) || !reserveSession(session)
            ) {
                return refused
            }
            boundSession = session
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
        if (!auth.readStringAsBytes().contentEquals(session) || auth.readByte().toInt() != 50 ||
            auth.readString() != target.identity.username || auth.readString() != "ssh-connection" ||
            auth.readString() != "publickey-hostbound-v00@openssh.com" || !auth.readBoolean() ||
            auth.readString() != P256 || !auth.readStringAsBytes().contentEquals(signerBlob) ||
            !auth.readStringAsBytes().contentEquals(target.hostKey) || auth.available() != 0
        ) {
            return refused
        }
        requestedSignature = true
        return AgentAction.Confirm(payload, forwarded = hopSession != null)
    }

    private fun verifyHostSignature(
        host: ByteArray,
        session: ByteArray,
        signature: ByteArray,
    ): Boolean =
        runCatching {
            val key = Buffer.PlainBuffer(host).readPublicKey()
            check(KeyType.fromKey(key) == KeyType.ED25519)
            SignatureEdDSA.Factory().create().run {
                initVerify(key)
                update(session)
                verify(signature)
            }
        }.getOrDefault(false)
}

private const val P256 = "ecdsa-sha2-nistp256"

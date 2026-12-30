package dev.droid007.lab

import com.hierynomus.sshj.signature.SignatureEdDSA
import dev.droid007.approval.VerifiedIdentity
import java.security.KeyPair
import net.schmizz.sshj.common.Buffer
import net.schmizz.sshj.common.KeyType
import net.schmizz.sshj.signature.SignatureECDSA

internal data class LabTarget(
    val identity: VerifiedIdentity,
    val hostKey: ByteArray,
    val hopKey: ByteArray?,
    val hopFingerprint: String?,
)

/** Process-lifetime replay protection with a bounded, fail-closed memory budget. */
internal class SessionReplayCache(private val capacity: Int = 256) {
    private val sessions = mutableSetOf<List<Byte>>()

    @Synchronized
    fun reserve(session: ByteArray): Boolean =
        sessions.size < capacity && sessions.add(session.toList())
}

internal val agentFailure = byteArrayOf(5)

internal sealed interface AgentAction {
    data class Reply(val payload: ByteArray) : AgentAction
    data class Confirm(val payload: ByteArray, val forwarded: Boolean) : AgentAction
}

/** One connection to a pinned lab target, with at most one explicitly enrolled forwarding hop. */
internal class LabAgent(
    private val signer: KeyPair,
    private val target: LabTarget,
    private val reserveSession: (ByteArray) -> Boolean,
) {
    private val signerBlob = Buffer.PlainBuffer().putPublicKey(signer.public).compactData
    private var boundSession: ByteArray? = null
    private var hopSession: ByteArray? = null
    private var requestedSignature = false

    fun accept(frame: ByteArray): AgentAction {
        return try {
            val message = Buffer.PlainBuffer(frame)
            when (message.readByte().toInt()) {
                11 -> AgentAction.Reply(identities(message))
                13 -> signRequest(message)
                27 -> AgentAction.Reply(bind(message))
                else -> AgentAction.Reply(agentFailure)
            }
        } catch (_: Buffer.BufferException) {
            AgentAction.Reply(agentFailure)
        }
    }

    fun sign(request: AgentAction.Confirm): ByteArray {
        val signature = SignatureECDSA.Factory256().create()
        signature.initSign(signer.private)
        signature.update(request.payload)
        return Buffer.PlainBuffer().putByte(14).putSignature(P256, signature.encode(signature.sign())).compactData
    }

    private fun identities(message: Buffer.PlainBuffer): ByteArray {
        if (message.available() != 0) return agentFailure
        val reply = Buffer.PlainBuffer().putByte(12)
        if (boundSession == null || requestedSignature) return reply.putUInt32(0).compactData
        return reply.putUInt32(1).putString(signerBlob).putString("007droid disposable P-256 key").compactData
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
            ) return refused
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
        ) return refused
        requestedSignature = true
        return AgentAction.Confirm(payload, forwarded = hopSession != null)
    }

    private fun verifyHostSignature(host: ByteArray, session: ByteArray, signature: ByteArray): Boolean =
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

package dev.droid007.lab

import android.os.Bundle
import android.os.SystemClock
import android.util.Base64
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.droid007.approval.ApprovalModel
import dev.droid007.approval.ApprovalResult
import dev.droid007.approval.ApprovalScreen
import dev.droid007.approval.ApprovalState
import dev.droid007.approval.ApprovalTheme
import dev.droid007.approval.CardTitle
import dev.droid007.approval.Mark
import dev.droid007.approval.Panel
import dev.droid007.approval.VerifiedIdentity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import net.schmizz.sshj.common.Buffer
import net.schmizz.sshj.common.KeyType
import net.schmizz.sshj.connection.channel.forwarded.AbstractForwardedChannel
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.PublicKey
import java.security.spec.ECGenParameterSpec
import java.util.concurrent.atomic.AtomicBoolean

class LabActivity : ComponentActivity() {
    private val lab by viewModels<LabConnection>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        actionBar?.hide()
        enableEdgeToEdge()
        val endpoint =
            LabEndpoint(
                intent.getStringExtra("host") ?: "127.0.0.1",
                intent.getIntExtra("port", 0),
                intent.getStringExtra("username").orEmpty(),
                intent.getStringExtra("fingerprint").orEmpty(),
                intent.getStringExtra("socket").orEmpty(),
            )
        val target =
            lab.target(
                endpoint.username,
                intent.getStringExtra("targetHostKey"),
                intent.getStringExtra("hopHostKey"),
            )
        val output = checkNotNull(getExternalFilesDir(null))
        output.resolve("transport.pub").writeText(publicKeyLine(LabKeys.credential.public) + "\n")
        output.resolve("signing.pub").writeText(publicKeyLine(LabKeys.signer.public) + "\n")
        setContent {
            ApprovalTheme {
                Surface {
                    ApprovalScreen(lab.approvals.state, lab::decide, "Disposable SSH lab", lab.approvals.lastKeyName) {
                        Panel {
                            CardTitle(Mark.Key, "Temporary lab key", MaterialTheme.colorScheme.primary)
                            Text(target?.identity?.let { "${it.username}@${it.host}" } ?: "No pinned destination")
                        }
                        Panel {
                            CardTitle(Mark.Laptop, "Lab workstation", MaterialTheme.colorScheme.primary)
                            Text(lab.status)
                            Button(
                                onClick = { if (target != null) lab.connect(endpoint, target) },
                                enabled =
                                    target != null && endpoint.port in 1024..65535 &&
                                        endpoint.username.isNotEmpty() && endpoint.fingerprint.startsWith("SHA256:") &&
                                        endpoint.socket.endsWith("/android.sock") && !lab.started,
                            ) {
                                Text("Connect lab tunnel")
                            }
                        }
                    }
                }
            }
        }
    }
}

private object LabKeys {
    val credential = newKey()
    val signer = newKey()
    private val replayCache = SessionReplayCache()

    @Synchronized
    fun reserveSession(session: ByteArray): Boolean = replayCache.reserve(session)

    private fun newKey() =
        KeyPairGenerator
            .getInstance("EC")
            .apply {
                initialize(ECGenParameterSpec("secp256r1"))
            }.generateKeyPair()
}

private fun publicKeyLine(key: PublicKey): String = "${KeyType.fromKey(key)} ${Base64.encodeToString(publicKeyBlob(key), Base64.NO_WRAP)}"

private fun publicKeyBlob(key: PublicKey): ByteArray = Buffer.PlainBuffer().putPublicKey(key).compactData

private const val APPROVAL_MILLIS = 20_000L

internal class LabConnection : ViewModel() {
    val approvals = ApprovalModel(SystemClock::elapsedRealtime)
    private val channels = Semaphore(8)

    private data class Decision(
        val requestId: Long,
        val answer: CompletableDeferred<Boolean>,
    )

    private var decision: Decision? = null

    var status by mutableStateOf("Waiting for lab enrollment")
        private set
    var started by mutableStateOf(false)
        private set
    private var transport: LabTransport? = null

    /**
     * Builds a destination identity only from canonical SSH host-key blobs supplied by the lab.
     *
     * Invalid, oversized, or non-canonical keys are rejected rather than treated as a pin.
     */
    fun target(
        username: String,
        hostKey: String?,
        hopKey: String?,
    ): LabTarget? {
        val blob = decodeKey(hostKey) ?: return null
        val hop = if (hopKey == null) null else decodeKey(hopKey) ?: return null
        initializeLabCryptoProvider()
        if (!isCanonicalHostKey(blob) || (hop != null && !isCanonicalHostKey(hop))) return null
        val fingerprint =
            hostFingerprint(blob) { hash ->
                Base64.encodeToString(hash, Base64.NO_WRAP or Base64.NO_PADDING)
            }
        val identity = VerifiedIdentity("Pinned SSH target (lab)", username, fingerprint, keyName = "Temporary lab key")
        val hopFingerprint =
            hop?.let {
                hostFingerprint(it) { hash -> Base64.encodeToString(hash, Base64.NO_WRAP or Base64.NO_PADDING) }
            }
        return LabTarget(identity, blob, hop, hopFingerprint)
    }

    private fun decodeKey(key: String?): ByteArray? =
        key?.takeIf { it.length <= 512 }?.let { runCatching { Base64.decode(it, Base64.DEFAULT) }.getOrNull() }

    private fun isCanonicalHostKey(blob: ByteArray): Boolean {
        val publicKey = runCatching { Buffer.PlainBuffer(blob).readPublicKey() }.getOrNull() ?: return false
        return publicKeyBlob(publicKey).contentEquals(blob)
    }

    /** Prevents a second concurrent tunnel start; a failed connection can be retried. */
    fun connect(
        endpoint: LabEndpoint,
        target: LabTarget,
    ) {
        if (started) return
        started = true
        status = "Connecting"
        val tunnel = LabTransport()
        transport = tunnel
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    tunnel.connect(endpoint, LabKeys.credential) { channel ->
                        viewModelScope.launch(Dispatchers.IO) { serve(channel, target) }
                    }
                }
                status = "Remote Unix socket is ready"
            } catch (failure: Exception) {
                withContext(NonCancellable + Dispatchers.IO) { runCatching { tunnel.close() } }
                if (failure is CancellationException) throw failure
                Log.w("007droidLab", "Transport connection failed", failure)
                status = "Lab connection failed: ${failure.javaClass.simpleName}"
                started = false
            }
        }
    }

    /** Applies a decision only to the currently live request with the matching id. */
    fun decide(
        id: Long,
        approve: Boolean,
    ) {
        val active = decision ?: return
        if (active.requestId != id || active.answer.isCompleted) return
        approvals.decide(id, approve)
        val result = (approvals.state as? ApprovalState.Finished)?.result
        active.answer.complete(result == ApprovalResult.Approved)
    }

    override fun onCleared() {
        val tunnel = transport ?: return
        Thread { runCatching { tunnel.close() } }.start()
    }

    /** Requests one approval and returns false on timeout, disconnect, or when another decision is active. */
    private suspend fun confirm(
        identity: VerifiedIdentity,
        frames: Channel<ByteArray>,
    ): Boolean {
        var acquired: Decision? = null
        return try {
            val active =
                withContext(Dispatchers.Main.immediate) {
                    if (decision != null) return@withContext null
                    Decision(
                        approvals.receive(identity, reportedCaller = null, lifetimeMillis = APPROVAL_MILLIS),
                        CompletableDeferred(),
                    ).also {
                        acquired = it
                        decision = it
                    }
                } ?: return false
            val approved =
                withTimeoutOrNull(APPROVAL_MILLIS) {
                    select {
                        frames.onReceiveCatching { false }
                        active.answer.onAwait { it }
                    }
                }
            if (approved == null) {
                withContext(Dispatchers.Main.immediate) { approvals.expireAfterTimeout(active.requestId) }
            }
            approved == true
        } finally {
            acquired?.let { active ->
                withContext(NonCancellable + Dispatchers.Main.immediate) {
                    approvals.cancel(active.requestId)
                    decision = null
                }
            }
        }
    }

    private suspend fun serve(
        channel: AbstractForwardedChannel,
        target: LabTarget,
    ) {
        try {
            channel.use {
                if (!channels.tryAcquire()) return
                try {
                    exchange(channel, target)
                } finally {
                    channels.release()
                }
            }
        } catch (_: IOException) {
            // The local SSH client can disconnect at any point in an authentication.
        }
    }

    private suspend fun exchange(
        channel: AbstractForwardedChannel,
        target: LabTarget,
    ) = coroutineScope {
        val agent = LabAgent(LabKeys.signer, target, LabKeys::reserveSession)
        val frames = Channel<ByteArray>(capacity = 1)
        val disconnected = AtomicBoolean()
        val reader =
            launch {
                val input = DataInputStream(channel.inputStream)
                try {
                    while (true) {
                        val size = input.readInt()
                        if (size !in 1..16_384) break
                        val frame = ByteArray(size)
                        input.readFully(frame)
                        frames.send(frame)
                    }
                } catch (_: IOException) {
                    // EOF must wake a pending approval immediately.
                } finally {
                    disconnected.set(true)
                    frames.close()
                }
            }
        val output = DataOutputStream(channel.outputStream)
        try {
            for (frame in frames) {
                val action = agent.accept(frame)
                val response =
                    when (action) {
                        is AgentAction.Reply -> {
                            action.payload
                        }

                        is AgentAction.Confirm -> {
                            val hop = if (action.forwarded) "Pinned SSH hop (lab) · ${target.hopFingerprint}" else null
                            if (confirm(target.identity.copy(hop = hop), frames) && !disconnected.get()) {
                                agent.sign(action)
                            } else {
                                agentFailure
                            }
                        }

                        is AgentAction.AddIdentity -> {
                            agentFailure
                        }
                    }
                if (disconnected.get()) break
                output.writeInt(response.size)
                output.write(response)
                output.flush()
                if (action is AgentAction.Confirm) break
            }
        } finally {
            reader.cancel()
            channel.close()
        }
    }
}

internal fun hostFingerprint(
    hostKeyBlob: ByteArray,
    encodeBase64: (ByteArray) -> String,
): String {
    val hash = MessageDigest.getInstance("SHA-256").digest(hostKeyBlob)
    return "SHA256:" + encodeBase64(hash)
}

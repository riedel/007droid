package dev.droid007.lab

import android.app.Application
import android.os.SystemClock
import android.util.Base64
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.droid007.approval.ApprovalModel
import dev.droid007.approval.ApprovalResult
import dev.droid007.approval.ApprovalState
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
import net.schmizz.sshj.connection.channel.forwarded.AbstractForwardedChannel
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.security.KeyPair
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

private const val ENROLLMENT_APPROVAL_MILLIS = 30_000L
private const val REMOTE_KEY_ADD_MILLIS = 60_000L

/**
 * Parses `host[:port]` and bracketed IPv6 endpoints; unbracketed IPv6 is treated as a host.
 *
 * Uses port 22 when no port is supplied.
 */
internal fun parseSshEndpoint(value: String): Pair<String, Int> {
    val input = value.trim()
    require(input.isNotEmpty()) { "Enter a workstation hostname or IP address." }
    val parsed =
        if (input.startsWith("[")) {
            val close = input.indexOf(']')
            require(close > 1) { "Use [IPv6-address]:port for an IPv6 address with a port." }
            val host = input.substring(1, close)
            val suffix = input.substring(close + 1)
            require(suffix.isEmpty() || suffix.startsWith(":")) { "Invalid host:port value." }
            host to (suffix.removePrefix(":").takeIf(String::isNotEmpty)?.toInt() ?: 22)
        } else {
            val first = input.indexOf(':')
            val last = input.lastIndexOf(':')
            if (first >= 0 && first == last) {
                input.substring(0, first) to input.substring(first + 1).toInt()
            } else {
                input to 22
            }
        }
    require(parsed.first.isNotBlank() && parsed.second in 1..65535) { "Invalid SSH endpoint or port." }
    return parsed
}

/** Details requiring explicit user approval before a remote ssh-add identity is stored. */
internal data class PendingRemoteKeyImport(
    val id: Long,
    val comment: String,
    val fingerprint: String,
    val destination: VerifiedIdentity,
    val workstationName: String,
)

/** Owns enrollment UI state and gates agent requests on live user decisions. */
internal class EnrollmentController(
    application: Application,
) : AndroidViewModel(application) {
    val approvals = ApprovalModel(SystemClock::elapsedRealtime)
    private val store = EnrollmentStore(application)
    private val channels = Semaphore(8)
    private val replayCache = SessionReplayCache()

    private data class Decision(
        val requestId: Long,
        val answer: CompletableDeferred<Boolean>,
    )

    private data class KeyImportDecision(
        val requestId: Long,
        val answer: CompletableDeferred<Boolean>,
    )

    private val nextKeyImportId = AtomicLong()
    private var decision: Decision? = null
    private var keyImportDecision: KeyImportDecision? = null
    private var connectionJob: kotlinx.coroutines.Job? = null
    private var transport: LabTransport? = null

    var keys by mutableStateOf(store.keys)
        private set
    var workstations by mutableStateOf(store.workstations)
        private set
    var activityLog by mutableStateOf(store.activityLog)
        private set
    var status by mutableStateOf(
        if (store.hasUnavailableKeyProfiles) {
            "One or more saved keys could not be opened. Their workstation permissions were cleared; remove or re-enroll those keys."
        } else {
            "Add a workstation to begin."
        },
    )
        private set
    var connectedWorkstationId by mutableStateOf<String?>(null)
        private set
    var connectingWorkstationId by mutableStateOf<String?>(null)
        private set
    var cleanupPending by mutableStateOf(store.hasPendingCleanup)
        private set
    var pendingRemoteKeyImport by mutableStateOf<PendingRemoteKeyImport?>(null)
        private set

    fun addKey(
        name: String,
        host: String,
        username: String,
        hostKey: String,
        exportable: Boolean = false,
    ): EnrolledKey {
        val pin = EnrollmentStore.parseHostKey(hostKey)
        val created =
            if (exportable) {
                store.createExportableKey(name, host, username, pin)
            } else {
                store.createKey(name, host, username, pin)
            }
        keys = store.keys
        workstations = store.workstations
        updateStatus("Key added. Install its public key on ${host.trim()} as ${username.trim()}.")
        return created
    }

    fun addUnboundKey(
        name: String,
        exportable: Boolean = false,
    ): EnrolledKey {
        val key =
            if (exportable) {
                store.createExportableKey(name, emptyList())
            } else {
                store.createKey(name, emptyList())
            }
        keys = store.keys
        workstations = store.workstations
        updateStatus("Unbound key added. It can sign for any verified destination.")
        return key
    }

    fun updateKeyBindings(
        keyId: String,
        bindings: List<KeyDestinationBinding>,
    ) {
        val active =
            workstations.firstOrNull {
                (it.id == connectedWorkstationId || it.id == connectingWorkstationId) && keyId in it.allowedKeyIds
            }
        if (active != null) disconnect()
        store.setKeyBindings(keyId, bindings)
        keys = store.keys
        workstations = store.workstations
        updateStatus(
            if (bindings.isEmpty()) {
                "Destination restrictions cleared. This key is unrestricted."
            } else {
                "Destination bindings updated for ${keys.firstOrNull { it.id == keyId }?.name ?: "key"}."
            },
        )
    }

    fun addWorkstation(
        name: String,
        endpoint: String,
        username: String,
        socket: String,
        hostKey: String,
    ) {
        val (host, port) = parseEndpoint(endpoint)
        val pin = EnrollmentStore.parseHostKey(hostKey)
        store.createWorkstation(name, host, port, username, socket, pin)
        workstations = store.workstations
        updateStatus("Workstation added. Install its transport public key in the ${username.trim()} account on $host.")
    }

    fun previewConfig(
        bytes: ByteArray,
        passphrase: CharArray? = null,
    ): List<ConfigProfilePreview> = EnrollmentConfigCodec.previews(EnrollmentConfigCodec.decode(bytes, passphrase))

    fun importConfig(
        bytes: ByteArray,
        passphrase: CharArray? = null,
    ) {
        store.importConfig(bytes, passphrase)
        keys = store.keys
        workstations = store.workstations
        updateStatus(
            "Configuration imported. Keystore keys were freshly generated; software keys were restored only from the encrypted bundle. Verify pins and install public keys.",
        )
    }

    /**
     * Debug-only: initializes disposable screenshot profiles. Throws if called from a non-debuggable
     * build.
     */
    fun initializeDebugScreenshotProfiles() {
        store.initializeDebugScreenshotProfiles()
        keys = store.keys
        workstations = store.workstations
        updateStatus("Synthetic screenshot profiles loaded. No workstation is connected.")
    }

    val hasSoftwareKeys: Boolean get() = store.hasSoftwareKeys

    fun exportConfig(
        passphrase: CharArray? = null,
        includeSoftwarePrivateKeys: Boolean = passphrase != null,
    ): ByteArray = store.exportConfig(passphrase, includeSoftwarePrivateKeys)

    fun setNotice(message: String) {
        updateStatus(message)
    }

    fun keyForPendingRequest(keyName: String?): EnrolledKey? {
        val active =
            workstations.firstOrNull { it.id == connectedWorkstationId || it.id == connectingWorkstationId }
                ?: return null
        val selected = active.allowedKeyIds.singleOrNull() ?: return null
        return keys.firstOrNull { it.id == selected && it.name == keyName }
    }

    fun decideRemoteKeyImport(
        id: Long,
        accept: Boolean,
    ) {
        val active = keyImportDecision ?: return
        if (active.requestId == id && !active.answer.isCompleted) active.answer.complete(accept)
    }

    fun updateAllowed(
        workstationId: String,
        keyId: String,
        allowed: Boolean,
    ) {
        val current = workstations.firstOrNull { it.id == workstationId } ?: return
        val ids = if (allowed) current.allowedKeyIds + keyId else current.allowedKeyIds - keyId
        if (ids != current.allowedKeyIds &&
            (connectedWorkstationId == workstationId || connectingWorkstationId == workstationId)
        ) {
            disconnect()
        }
        store.setAllowedKeys(workstationId, ids)
        workstations = store.workstations
        val workstationName = current.name
        val keyName = keys.firstOrNull { it.id == keyId }?.name ?: "selected key"
        updateStatus(
            if (allowed) {
                "$keyName allowed on $workstationName."
            } else {
                "$keyName removed from $workstationName's allowlist."
            },
        )
    }

    fun removeKey(keyId: String) {
        val active = workstations.firstOrNull { it.id == connectedWorkstationId || it.id == connectingWorkstationId }
        if (active?.allowedKeyIds?.contains(keyId) == true) disconnect()
        val pending = (approvals.state as? ApprovalState.Pending)?.request
        if (active?.allowedKeyIds?.contains(keyId) == true &&
            pending?.identity?.keyName == keys.firstOrNull { it.id == keyId }?.name
        ) {
            decision?.answer?.complete(false)
        }
        val cleaned = store.removeKey(keyId)
        keys = store.keys
        workstations = store.workstations
        cleanupPending = !cleaned
        updateStatus(
            if (cleaned) {
                "Key deleted from this device. Remove its public key from destination accounts separately."
            } else {
                "Key disabled and removed from the allowlist. Keystore cleanup needs a retry."
            },
        )
    }

    fun removeWorkstation(id: String) {
        if (connectedWorkstationId == id || connectingWorkstationId == id) disconnect()
        val cleaned = store.removeWorkstation(id)
        workstations = store.workstations
        cleanupPending = !cleaned
        updateStatus(if (cleaned) "Workstation removed." else "Workstation removed; transport-key cleanup needs a retry.")
    }

    fun retryKeyCleanup() {
        cleanupPending = !store.retryAliasCleanup()
        updateStatus(
            if (cleanupPending) {
                "Keystore cleanup still failed; the key remains disabled."
            } else {
                "Keystore cleanup complete."
            },
        )
    }

    fun connect(id: String) {
        if (connectedWorkstationId != null || connectingWorkstationId != null) {
            updateStatus("Disconnect the active workstation first.")
            return
        }
        val workstation = workstations.firstOrNull { it.id == id } ?: return
        if (workstation.allowedKeyIds.size != 1) {
            updateStatus("Select exactly one enrolled signing key before connecting.")
            return
        }
        val key = keys.firstOrNull { it.id == workstation.allowedKeyIds.single() }
        if (key == null) {
            updateStatus("The selected signing key is missing. Remove it from this workstation and select an enrolled key.")
            return
        }
        val endpoint =
            LabEndpoint(
                workstation.host,
                workstation.port,
                workstation.username,
                fingerprint(EnrollmentStore.decodeHostKey(workstation.hostKey)),
                workstation.agentSocketPath(),
            )
        val target =
            LabTarget(
                keyName = key.name,
                hostBindings = key.hostBindings,
                destinations =
                    key.hostBindings.map { binding ->
                        LabDestination(binding.host, binding.username, EnrollmentStore.decodeHostKey(binding.hostKey))
                    },
                hopKey = null,
                hopFingerprint = null,
            )
        val tunnel = LabTransport()
        transport = tunnel
        connectingWorkstationId = id
        updateStatus("Verifying ${workstation.host}:${workstation.port} and mounting ${workstation.agentSocketPath()}…")
        val signer = store.keyPair(key)
        val keystoreBacked = key.storage == KeyStorage.KEYSTORE
        connectionJob =
            viewModelScope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        tunnel.connect(
                            endpoint,
                            store.keyPair(workstation.alias),
                            keystoreBackedCredential = true,
                        ) { channel ->
                            viewModelScope.launch(Dispatchers.IO) {
                                serve(channel, workstation, target, signer, keystoreBacked)
                            }
                        }
                    }
                    connectingWorkstationId = null
                    connectedWorkstationId = id
                    updateStatus("Connected. Remote socket mounted at ${workstation.agentSocketPath()}.")
                } catch (failure: Exception) {
                    withContext(NonCancellable + Dispatchers.IO) { runCatching { tunnel.close() } }
                    if (failure is CancellationException) throw failure
                    Log.w("007droidEnrollment", "SSH connection failed", failure)
                    updateStatus(
                        when {
                            failure.message?.contains("Host key", ignoreCase = true) == true -> {
                                "Blocked: workstation host key did not match the saved pin."
                            }

                            failure.message?.contains("streamlocal-forward", ignoreCase = true) == true -> {
                                "Server A refused the remote socket mount. Check AllowStreamLocalForwarding remote and whether this reserved socket path is already occupied. The app will not unlink it."
                            }

                            else -> {
                                "Connection failed (${failure.javaClass.simpleName}). Check the endpoint, account, transport key, and remote socket policy."
                            }
                        },
                    )
                    if (transport === tunnel) {
                        transport = null
                        connectedWorkstationId = null
                        connectingWorkstationId = null
                    }
                }
            }
    }

    fun disconnect() {
        val tunnel = transport ?: return
        transport = null
        connectedWorkstationId = null
        connectingWorkstationId = null
        decision?.answer?.complete(false)
        keyImportDecision?.answer?.complete(false)
        connectionJob?.cancel()
        connectionJob = null
        viewModelScope.launch(Dispatchers.IO) { runCatching { tunnel.close() } }
        updateStatus("Disconnected. The remote socket is no longer available.")
    }

    /** Completes only the currently pending approval whose request ID matches [id]. */
    fun decide(
        id: Long,
        approve: Boolean,
    ) {
        val active = decision ?: return
        if (active.requestId != id || active.answer.isCompleted) return
        approvals.decide(id, approve)
        active.answer.complete((approvals.state as? ApprovalState.Finished)?.result == ApprovalResult.Approved)
    }

    private fun updateStatus(message: String) {
        if (status == message) return
        status = message
        store.recordActivity(message)
        activityLog = store.activityLog
    }

    override fun onCleared() {
        decision?.answer?.complete(false)
        keyImportDecision?.answer?.complete(false)
        connectionJob?.cancel()
        transport?.let { tunnel -> Thread { runCatching { tunnel.close() } }.start() }
    }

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
                        approvals.receive(identity, reportedCaller = null, lifetimeMillis = ENROLLMENT_APPROVAL_MILLIS),
                        CompletableDeferred(),
                    ).also {
                        acquired = it
                        decision = it
                    }
                } ?: return false
            withTimeoutOrNull(ENROLLMENT_APPROVAL_MILLIS) {
                select {
                    frames.onReceiveCatching { false }
                    active.answer.onAwait { it }
                }
            } == true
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
        workstation: EnrolledWorkstation,
        target: LabTarget,
        signer: KeyPair,
        keystoreBacked: Boolean,
    ) {
        try {
            channel.use {
                if (!channels.tryAcquire()) return
                try {
                    exchange(channel, workstation, target, signer, keystoreBacked)
                } finally {
                    channels.release()
                }
            }
        } catch (_: IOException) {
            // A client may close while an approval is pending.
        }
    }

    private suspend fun exchange(
        channel: AbstractForwardedChannel,
        workstation: EnrolledWorkstation,
        target: LabTarget,
        signer: KeyPair,
        keystoreBacked: Boolean,
    ) = coroutineScope {
        val agent = LabAgent(signer, target, replayCache::reserve, keystoreBacked)
        val frames = Channel<ByteArray>(capacity = 1)
        val disconnected = AtomicBoolean()
        val reader =
            launch {
                val input = DataInputStream(channel.inputStream)
                try {
                    while (true) {
                        val size = input.readInt()
                        if (size !in 1..16_384) break
                        frames.send(ByteArray(size).also(input::readFully))
                    }
                } catch (_: IOException) {
                    // EOF must wake an approval immediately.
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
                            runCatching {
                                if (confirm(action.identity, frames) && !disconnected.get()) agent.sign(action) else agentFailure
                            }.getOrElse { failure ->
                                Log.e("007droidEnrollment", "Keystore signing failed closed", failure)
                                agentFailure
                            }
                        }

                        is AgentAction.AddIdentity -> {
                            if (receiveRemoteKey(
                                    action,
                                    target,
                                    workstation,
                                    frames,
                                    disconnected,
                                )
                            ) {
                                byteArrayOf(6)
                            } else {
                                agentFailure
                            }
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

    private suspend fun receiveRemoteKey(
        action: AgentAction.AddIdentity,
        target: LabTarget,
        workstation: EnrolledWorkstation,
        frames: Channel<ByteArray>,
        disconnected: AtomicBoolean,
    ): Boolean {
        val blob =
            net.schmizz.sshj.common.Buffer
                .PlainBuffer()
                .putPublicKey(action.pair.public)
                .compactData
        val publicLine = EnrollmentStore.publicKeyLine(action.pair.public)
        if (keys.any { it.publicLine == publicLine }) return false
        val fingerprint = fingerprint(blob)
        val requestId = nextKeyImportId.incrementAndGet()
        val answer = CompletableDeferred<Boolean>()
        val pending =
            PendingRemoteKeyImport(
                requestId,
                action.comment.ifBlank { "Remote key ${fingerprint.takeLast(8)}" },
                fingerprint,
                target.identity.copy(fingerprint = fingerprint(action.destinationHostKey)),
                workstation.name,
            )
        val installed =
            withContext(Dispatchers.Main.immediate) {
                if (pendingRemoteKeyImport != null || keyImportDecision != null) {
                    false
                } else {
                    keyImportDecision = KeyImportDecision(requestId, answer)
                    pendingRemoteKeyImport = pending
                    true
                }
            }
        if (!installed) return false
        val accepted =
            try {
                withTimeoutOrNull(REMOTE_KEY_ADD_MILLIS) {
                    select {
                        frames.onReceiveCatching { false }
                        answer.onAwait { it }
                    }
                } == true
            } finally {
                withContext(NonCancellable + Dispatchers.Main.immediate) {
                    pendingRemoteKeyImport = null
                    if (keyImportDecision?.requestId == requestId) keyImportDecision = null
                }
            }
        if (!accepted || disconnected.get()) return false
        return withContext(Dispatchers.IO) {
            runCatching {
                if (disconnected.get()) return@withContext false
                val cleanName =
                    action.comment
                        .filterNot(Char::isISOControl)
                        .trim()
                        .take(120)
                        .ifBlank { "Remote key ${fingerprint.takeLast(8)}" }
                store.createRemoteAddedKey(
                    cleanName,
                    target.bindingsForLiveHost(action.destinationHostKey),
                    action.pair,
                )
                withContext(Dispatchers.Main.immediate) {
                    keys = store.keys
                    updateStatus(
                        "Remote software key saved. It is not allowed on any workstation yet; select it on Home, then disconnect and reconnect.",
                    )
                }
                true
            }.getOrElse { failure ->
                Log.e("007droidEnrollment", "Remote ssh-add key rejected", failure)
                withContext(Dispatchers.Main.immediate) {
                    updateStatus("Remote key was not saved: ${failure.message ?: "invalid key"}")
                }
                false
            }
        }
    }

    private fun parseEndpoint(value: String): Pair<String, Int> = parseSshEndpoint(value)

    private fun fingerprint(blob: ByteArray): String =
        "SHA256:" +
            Base64.encodeToString(
                MessageDigest.getInstance("SHA-256").digest(blob),
                Base64.NO_WRAP or Base64.NO_PADDING,
            )
}

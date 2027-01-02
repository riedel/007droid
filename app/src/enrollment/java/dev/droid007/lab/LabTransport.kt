package dev.droid007.lab

import com.hierynomus.sshj.key.KeyAlgorithms
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.InternalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.withContext
import net.schmizz.sshj.DefaultConfig
import net.schmizz.sshj.SSHClient
import net.schmizz.sshj.common.Buffer
import net.schmizz.sshj.common.SSHPacket
import net.schmizz.sshj.common.SecurityUtils
import net.schmizz.sshj.connection.Connection
import net.schmizz.sshj.connection.channel.OpenFailException
import net.schmizz.sshj.connection.channel.forwarded.AbstractForwardedChannel
import net.schmizz.sshj.connection.channel.forwarded.ForwardedChannelOpener
import net.schmizz.sshj.transport.verification.FingerprintVerifier
import net.schmizz.sshj.transport.verification.HostKeyVerifier
import org.bouncycastle.jce.provider.BouncyCastleProvider
import java.io.Closeable
import java.security.KeyPair
import java.security.Security
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Connection parameters for one configured SSH endpoint, including its host-key pin and Unix
 * socket. The pin authenticates the SSH endpoint, not the physical workstation.
 */
internal data class LabEndpoint(
    val host: String,
    val port: Int,
    val username: String,
    val fingerprint: String,
    val socket: String,
)

/**
 * SSHJ handles transport, authentication and channel flow control; only the OpenSSH socket extension is added here.
 *
 * The default SSHJ profile offers hybrid ML-KEM/X25519 first when the configured provider supports it and retains
 * classical key-exchange options for interoperability. The peer selects the negotiated algorithm; this does not
 * change the endpoint host-key pin or the app's SSH-agent signing-key algorithm.
 */
internal class LabTransport : Closeable {
    private val ssh =
        lazy {
            initializeLabCryptoProvider()
            SSHClient()
        }
    private val client by ssh

    /**
     * Authenticates to the pinned endpoint and requests forwarding for its socket.
     *
     * The supplied callback receives each accepted forwarded channel; callers own the resulting channel lifecycle.
     */
    fun connect(
        endpoint: LabEndpoint,
        credential: KeyPair,
        keystoreBackedCredential: Boolean = false,
        accept: (AbstractForwardedChannel) -> Unit,
    ) {
        client.connectTimeout = 5_000
        client.timeout = 5_000
        client.addHostKeyVerifier(pinnedHostKeyVerifier(endpoint.fingerprint))
        client.connect(endpoint.host, endpoint.port)
        val provider = SecurityUtils.getSecurityProvider()
        try {
            if (keystoreBackedCredential) {
                SecurityUtils.setSecurityProvider("AndroidKeyStoreBCWorkaround")
            }
            client.authPublickey(endpoint.username, client.loadKeys(credential))
        } finally {
            if (keystoreBackedCredential) SecurityUtils.setSecurityProvider(provider)
        }
        val connection = client.connection
        connection.attach(SocketChannels(connection, endpoint.socket, accept))
        connection
            .sendGlobalRequest(
                "streamlocal-forward@openssh.com",
                true,
                Buffer.PlainBuffer().putString(endpoint.socket).compactData,
            ).retrieve(5_000, TimeUnit.MILLISECONDS)
        client.timeout = 0
    }

    override fun close() {
        if (ssh.isInitialized()) client.close()
    }
}

/** Builds the fingerprint verifier used for an enrolled SSH endpoint. */
internal fun pinnedHostKeyVerifier(fingerprint: String): HostKeyVerifier = FingerprintVerifier.getInstance(fingerprint)

/**
 * Fetches a supported SSH host key without authenticating or trusting it for a session.
 *
 * Discovery offers the app's supported Ed25519, ECDSA P-256/P-384/P-521, and RSA/SHA-2 host-key
 * algorithms. The returned key must still be verified out of band and explicitly confirmed by the
 * user before it is saved as a pin.
 */
internal object HostKeyDiscovery {
    @OptIn(InternalCoroutinesApi::class)
    suspend fun discover(
        host: String,
        port: Int,
    ): String =
        withContext(Dispatchers.IO) {
            require(host.isNotBlank()) { "Enter a destination hostname first." }
            require(port in 1..65535) { "SSH port must be between 1 and 65535." }
            initializeLabCryptoProvider()
            var discovered: java.security.PublicKey? = null
            val config = hostKeyDiscoveryConfig()
            val probe = SSHClient(config)
            val cancellationRequested = AtomicBoolean(false)
            val cancellationHandle =
                currentCoroutineContext()[Job]?.invokeOnCompletion(
                    onCancelling = true,
                    invokeImmediately = true,
                ) { cause ->
                    if (cause is CancellationException) {
                        cancellationRequested.set(true)
                        runCatching { probe.close() }
                    }
                }
            try {
                probe.connectTimeout = 5_000
                probe.timeout = 5_000
                probe.addHostKeyVerifier(
                    object : HostKeyVerifier {
                        override fun findExistingAlgorithms(
                            hostname: String,
                            port: Int,
                        ): MutableList<String>? = null

                        override fun verify(
                            hostname: String,
                            port: Int,
                            key: java.security.PublicKey,
                        ): Boolean {
                            discovered = key
                            return true
                        }
                    },
                )
                probe.connect(host.trim(), port)
                EnrollmentStore.publicKeyLine(
                    checkNotNull(discovered) { "The server did not present a host key." },
                )
            } catch (failure: Exception) {
                if (cancellationRequested.get() || currentCoroutineContext()[Job]?.isCancelled == true) {
                    throw CancellationException("Host-key discovery was cancelled").also {
                        it.initCause(failure)
                    }
                }
                throw failure
            } finally {
                cancellationHandle?.dispose()
                probe.close()
            }
        }
}

internal fun hostKeyDiscoveryConfig(): DefaultConfig =
    DefaultConfig().apply {
        setKeyAlgorithms(
            listOf(
                KeyAlgorithms.EdDSA25519(),
                KeyAlgorithms.ECDSASHANistp384(),
                KeyAlgorithms.ECDSASHANistp521(),
                KeyAlgorithms.ECDSASHANistp256(),
                KeyAlgorithms.RSASHA512(),
                KeyAlgorithms.RSASHA256(),
            ),
        )
    }

// API 33's platform provider named BC does not supply X25519. Keep the bundled provider installed.
private val labProvider = BouncyCastleProvider()
private val labProviderLock = Any()

internal fun initializeLabCryptoProvider() {
    synchronized(labProviderLock) {
        if (Security.getProvider(labProvider.name) !== labProvider) {
            Security.removeProvider(labProvider.name)
            check(Security.addProvider(labProvider) != -1)
        }
        SecurityUtils.setSecurityProvider(labProvider.name)
    }
}

private const val SOCKET_CHANNEL = "forwarded-streamlocal@openssh.com"

private class SocketChannels(
    private val connection: Connection,
    private val expectedPath: String,
    private val accept: (AbstractForwardedChannel) -> Unit,
) : ForwardedChannelOpener {
    override fun getChannelType(): String = SOCKET_CHANNEL

    override fun handleOpen(packet: SSHPacket) {
        val recipient = packet.readUInt32AsInt()
        val window = packet.readUInt32()
        val packetSize = packet.readUInt32()
        if (!isExpectedSocketOpen(packet, expectedPath)) {
            connection.sendOpenFailure(recipient, OpenFailException.Reason.ADMINISTRATIVELY_PROHIBITED, "Unknown socket")
            return
        }
        val channel = object : AbstractForwardedChannel(connection, SOCKET_CHANNEL, recipient, window, packetSize, "", 0) {}
        channel.confirm()
        accept(channel)
    }
}

/** The open packet's remaining fields are the socket path and OpenSSH's reserved string, which must be empty. */
internal fun isExpectedSocketOpen(
    packet: Buffer<*>,
    expectedPath: String,
): Boolean =
    try {
        val path = packet.readString()
        val reserved = packet.readString()
        path == expectedPath && reserved.isEmpty() && packet.available() == 0
    } catch (_: Buffer.BufferException) {
        false
    }

package dev.droid007.lab

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import dev.droid007.approval.VerifiedIdentity
import net.schmizz.sshj.common.Buffer
import net.schmizz.sshj.common.KeyType
import org.json.JSONArray
import org.json.JSONObject
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.PublicKey
import java.security.interfaces.ECPrivateKey
import java.security.interfaces.ECPublicKey
import java.security.interfaces.RSAPublicKey
import java.security.spec.ECFieldFp
import java.security.spec.ECGenParameterSpec
import java.security.spec.ECPoint
import java.security.spec.PKCS8EncodedKeySpec
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.spec.GCMParameterSpec

/**
 * A signing identity plus its local key-storage reference and verified destination bindings.
 * An empty [hostBindings] list intentionally permits any verified destination.
 */
internal data class EnrolledKey(
    val id: String,
    val name: String,
    val host: String,
    val username: String,
    val hostKey: String,
    val alias: String?,
    val publicLine: String,
    val storage: KeyStorage = KeyStorage.KEYSTORE,
    val origin: KeyOrigin = KeyOrigin.LOCAL,
    val wrappedPrivateKey: String? = null,
    val wrapIv: String? = null,
    val hostBindings: List<KeyDestinationBinding> = listOf(KeyDestinationBinding(host, username, hostKey)),
)

/**
 * A user-configured destination label plus the host-key pin and optional username constraint
 * checked during agent use. Blank host or username values are wildcards; the host label is display
 * text, not DNS verification.
 */
internal data class KeyDestinationBinding(
    val host: String,
    val username: String,
    val hostKey: String,
)

internal enum class KeyStorage { KEYSTORE, SOFTWARE }

internal enum class KeyOrigin { LOCAL, REMOTE_SSH_ADD, CONFIG_IMPORT }

/** A pinned SSH transport profile; its key is separate from the signing keys it allows. */
internal data class EnrolledWorkstation(
    val id: String,
    val name: String,
    val host: String,
    val port: Int,
    val username: String,
    val socket: String,
    val hostKey: String,
    val alias: String,
    val publicLine: String,
    val allowedKeyIds: Set<String>,
)

/** Uses the configured socket, or derives the OpenSSH agent-directory path when omitted. */
internal fun EnrolledWorkstation.agentSocketPath(): String {
    if (socket.isNotBlank()) return socket
    val safeUser = defaultAgentHomeSegment(username)
    return "/home/$safeUser/.ssh/agent/007droid-${id.take(12)}.sock"
}

private fun defaultAgentHomeSegment(username: String): String =
    username
        .replace(Regex("[^A-Za-z0-9._-]"), "_")
        .take(40)
        .takeUnless { it == "." || it == ".." }
        .orEmpty()
        .ifBlank { "user" }

internal data class ParsedHostKey(
    val blob: ByteArray,
    val fingerprint: String,
)

internal data class EnrollmentActivityEvent(
    val timestampMillis: Long,
    val message: String,
)

/** Public profiles are persisted with Keystore aliases or Keystore-wrapped software private keys. */
internal class EnrollmentStore(
    context: Context,
    preferencesName: String = "enrollment-v1",
) {
    private val appContext = context.applicationContext
    private val preferences = context.getSharedPreferences(preferencesName, Context.MODE_PRIVATE)
    private var cleanupAliases = preferences.getStringSet("cleanupAliases", emptySet()).orEmpty().toMutableSet()
    var keys: List<EnrolledKey> = readKeys()
        private set
    var workstations: List<EnrolledWorkstation> = readWorkstations()
        private set
    var activityLog: List<EnrollmentActivityEvent> = readActivityLog()
        private set
    private val unavailableKeyIds: Set<String> = readStoredKeyIds() - keys.map { it.id }.toSet()
    private val unavailableKeyRecords: List<Any?> = readUnavailableKeyRecords()
    val hasUnavailableKeyProfiles: Boolean get() = unavailableKeyIds.isNotEmpty()
    val hasPendingCleanup: Boolean get() = cleanupAliases.isNotEmpty()

    @Synchronized
    fun recordActivity(message: String) {
        activityLog = (listOf(EnrollmentActivityEvent(System.currentTimeMillis(), message)) + activityLog).take(100)
        preferences
            .edit()
            .putString(
                "activity",
                JSONArray()
                    .apply {
                        activityLog.forEach { event ->
                            put(JSONObject().put("timestampMillis", event.timestampMillis).put("message", event.message))
                        }
                    }.toString(),
            ).commit()
    }

    init {
        if (unavailableKeyIds.isNotEmpty()) {
            workstations =
                workstations.map { workstation ->
                    workstation.copy(allowedKeyIds = workstation.allowedKeyIds - unavailableKeyIds)
                }
            unavailableKeyIds.forEach { removePublicFile("signing-$it.pub") }
            persist()
        }
        retryAliasCleanup()
        writePublicFiles()
    }

    /**
     * Creates a non-exportable signing key in Android Keystore for the supplied destinations.
     * This path does not request per-signature user authentication or StrongBox.
     */
    fun createKey(
        name: String,
        host: String,
        username: String,
        pin: ParsedHostKey,
    ): EnrolledKey = createKey(name, listOf(KeyDestinationBinding(host.trim(), username.trim(), encode(pin.blob))))

    fun createKey(
        name: String,
        hostBindings: List<KeyDestinationBinding>,
    ): EnrolledKey {
        validateKeyBindings(name, hostBindings)
        val id =
            java.util.UUID
                .randomUUID()
                .toString()
        val alias = "007droid.sign.$id"
        val pair = generateKeystoreKey(alias)
        val created =
            EnrolledKey(
                id,
                name.trim(),
                hostBindings.firstOrNull()?.host.orEmpty(),
                hostBindings.firstOrNull()?.username.orEmpty(),
                hostBindings.firstOrNull()?.hostKey.orEmpty(),
                alias,
                publicKeyLine(pair.public),
                hostBindings = hostBindings,
            )
        keys = keys + created
        persist()
        writePublicFiles()
        return created
    }

    /** Creates software signing material and stores it wrapped by an Android Keystore key. */
    fun createExportableKey(
        name: String,
        host: String,
        username: String,
        pin: ParsedHostKey,
        pair: KeyPair = generateSoftwareKey(),
        origin: KeyOrigin = KeyOrigin.LOCAL,
    ): EnrolledKey =
        createExportableKey(
            name,
            listOf(KeyDestinationBinding(host.trim(), username.trim(), encode(pin.blob))),
            pair,
            origin,
        )

    fun createExportableKey(
        name: String,
        hostBindings: List<KeyDestinationBinding>,
        pair: KeyPair = generateSoftwareKey(),
        origin: KeyOrigin = KeyOrigin.LOCAL,
    ): EnrolledKey {
        validateKeyBindings(name, hostBindings)
        require(KeyType.fromKey(pair.public) == KeyType.ECDSA256) {
            "Exportable software keys currently support ECDSA P-256 only."
        }
        val id =
            java.util.UUID
                .randomUUID()
                .toString()
        val (iv, wrapped) = wrapPrivateKey(pair.private.encoded ?: error("Software private key has no encoding."))
        val created =
            EnrolledKey(
                id,
                name.trim(),
                hostBindings.firstOrNull()?.host.orEmpty(),
                hostBindings.firstOrNull()?.username.orEmpty(),
                hostBindings.firstOrNull()?.hostKey.orEmpty(),
                null,
                publicKeyLine(pair.public),
                KeyStorage.SOFTWARE,
                origin,
                encode(wrapped),
                encode(iv),
                hostBindings,
            )
        keys = keys + created
        persist()
        writePublicFiles()
        return created
    }

    /**
     * Debug-only: generates disposable screenshot profiles as an encrypted config, then imports them
     * locally. Throws if called from a non-debuggable build.
     */
    fun initializeDebugScreenshotProfiles() {
        require(appContext.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0) {
            "Screenshot profiles can only be initialized in a debuggable build."
        }
        if (preferences.getBoolean("debugScreenshotFixture", false)) {
            require(hasOnlyDebugScreenshotProfiles()) {
                "Screenshot fixture data was changed; refusing to capture enrollment or activity data."
            }
            return
        }
        require(keys.isEmpty() && workstations.isEmpty() && activityLog.isEmpty()) {
            "Screenshot fixture initialization requires an empty app profile and activity log. Existing data was preserved."
        }
        initializeLabCryptoProvider()
        val ed25519 = KeyPairGenerator.getInstance("Ed25519", "BC")
        val ecdsa = KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1")) }

        fun pin(): String {
            val pair = ed25519.generateKeyPair()
            return Base64.encodeToString(Buffer.PlainBuffer().putPublicKey(pair.public).compactData, Base64.NO_WRAP)
        }
        val keys =
            listOf(
                Triple("Work Git", "github.com", "git"),
                Triple("Home NAS", "nas.home", "till"),
                Triple("Lab server", "lab.example.org", "till"),
            ).mapIndexed { index, (name, host, username) ->
                val pair = ecdsa.generateKeyPair()
                ConfigKey(
                    "screenshot-key-$index",
                    name,
                    host,
                    username,
                    pin(),
                    publicKeyLine(pair.public),
                    Base64.encodeToString(pair.private.encoded, Base64.NO_WRAP),
                    KeyOrigin.CONFIG_IMPORT.name,
                )
            }
        val workstation =
            ConfigWorkstation(
                "screenshot-workstation",
                "ThinkPad",
                "workstation.example",
                22,
                "till",
                "/home/till/.007droid/agent.sock",
                pin(),
                setOf(keys.first().id),
            )
        val password = "007droid-debug-screenshot-fixture-v1".toCharArray()
        val bytes = EnrollmentConfigCodec.encode(EnrollmentConfig(keys, listOf(workstation)), password)
        try {
            importConfig(bytes, password)
            check(
                preferences
                    .edit()
                    .putString("debugScreenshotFixtureFingerprint", debugScreenshotProfileFingerprint())
                    .putBoolean("debugScreenshotFixture", true)
                    .commit(),
            ) {
                "Could not persist screenshot fixture state."
            }
        } finally {
            password.fill('\u0000')
            bytes.fill(0)
        }
    }

    private fun hasOnlyDebugScreenshotProfiles(): Boolean {
        val savedFingerprint = preferences.getString("debugScreenshotFixtureFingerprint", null) ?: return false
        return keys.size == 3 &&
            workstations.size == 1 &&
            savedFingerprint == debugScreenshotProfileFingerprint() &&
            activityLog.all { it.timestampMillis > 0 && it.message == DEBUG_SCREENSHOT_STATUS }
    }

    private fun debugScreenshotProfileFingerprint(): String {
        val fields = mutableListOf<String?>()
        keys.sortedBy { it.id }.forEach { key ->
            fields += "key"
            fields += key.id
            fields += key.name
            fields += key.host
            fields += key.username
            fields += key.hostKey
            fields += key.alias
            fields += key.publicLine
            fields += key.storage.name
            fields += key.origin.name
            fields += key.wrappedPrivateKey
            fields += key.wrapIv
            key.hostBindings.forEach { binding ->
                fields += binding.host
                fields += binding.username
                fields += binding.hostKey
            }
        }
        workstations.sortedBy { it.id }.forEach { workstation ->
            fields += "workstation"
            fields += workstation.id
            fields += workstation.name
            fields += workstation.host
            fields += workstation.port.toString()
            fields += workstation.username
            fields += workstation.socket
            fields += workstation.hostKey
            fields += workstation.alias
            fields += workstation.publicLine
            workstation.allowedKeyIds.sorted().forEach { fields += it }
        }
        val canonical =
            fields.joinToString(separator = "") { field ->
                if (field == null) "-1:" else "${field.length}:$field"
            }
        return Base64.encodeToString(
            MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray(Charsets.UTF_8)),
            Base64.NO_WRAP,
        )
    }

    fun createRemoteAddedKey(
        name: String,
        target: VerifiedIdentity,
        targetHostKey: ByteArray,
        pair: KeyPair,
    ): EnrolledKey =
        createExportableKey(
            name,
            target.host,
            target.username,
            ParsedHostKey(targetHostKey, target.fingerprint),
            pair,
            KeyOrigin.REMOTE_SSH_ADD,
        )

    fun createRemoteAddedKey(
        name: String,
        hostBindings: List<KeyDestinationBinding>,
        pair: KeyPair,
    ): EnrolledKey = createExportableKey(name, hostBindings, pair, KeyOrigin.REMOTE_SSH_ADD)

    fun createWorkstation(
        name: String,
        host: String,
        port: Int,
        username: String,
        socket: String,
        pin: ParsedHostKey,
    ): EnrolledWorkstation {
        require(name.isNotBlank() && host.isNotBlank() && username.isNotBlank())
        require(
            name.length <= 120 && host.length <= 253 && username.length <= 120 &&
                !name.any(Char::isISOControl) && host.none { it.isWhitespace() || it.isISOControl() } &&
                username.none { it.isWhitespace() || it.isISOControl() },
        ) {
            "Use a short workstation label, hostname, and SSH username without control characters or whitespace in the host/account."
        }
        require(port in 1..65535)
        require(socket.isBlank() || (socket.startsWith("/") && !socket.any(Char::isISOControl) && socket.toByteArray().size <= 100)) {
            "Use an absolute remote Unix socket path of at most 100 bytes, or leave it blank for the OpenSSH 10.1+ agent directory."
        }
        val safeUser = defaultAgentHomeSegment(username)
        require("/home/$safeUser/.ssh/agent/007droid-0123456789ab.sock".toByteArray().size <= 100) {
            "The default OpenSSH 10.1+ socket path is too long; enter a shorter custom path."
        }
        val id =
            java.util.UUID
                .randomUUID()
                .toString()
        val alias = "007droid.transport.$id"
        val pair = generateKeystoreKey(alias)
        val created =
            EnrolledWorkstation(
                id,
                name.trim(),
                host.trim(),
                port,
                username.trim(),
                socket.trim(),
                encode(pin.blob),
                alias,
                publicKeyLine(pair.public),
                emptySet(),
            )
        workstations = workstations + created
        persist()
        writePublicFiles()
        return created
    }

    /** Exports profile metadata, optionally including software private keys in an encrypted bundle. */
    fun exportConfig(
        passphrase: CharArray? = null,
        includeSoftwarePrivateKeys: Boolean = passphrase != null,
    ): ByteArray =
        EnrollmentConfigCodec.encode(
            EnrollmentConfig(
                keys.map {
                    ConfigKey(
                        id = it.id,
                        name = it.name,
                        host = it.host,
                        username = it.username,
                        hostKey = it.hostKey,
                        publicKey =
                            it
                                .takeIf { key -> includeSoftwarePrivateKeys && key.storage == KeyStorage.SOFTWARE }
                                ?.publicLine
                                .orEmpty(),
                        privateKeyPkcs8 =
                            it
                                .takeIf {
                                    includeSoftwarePrivateKeys && it.storage == KeyStorage.SOFTWARE
                                }?.let { key ->
                                    Base64.encodeToString(
                                        keyPair(key).private.encoded ?: error("Software private key has no encoding."),
                                        Base64.NO_WRAP,
                                    )
                                },
                        origin = it.origin.name,
                        hostBindings = it.hostBindings,
                    )
                },
                workstations.map {
                    ConfigWorkstation(it.id, it.name, it.host, it.port, it.username, it.socket, it.hostKey, it.allowedKeyIds)
                },
            ),
            passphrase,
        )

    /** Validates the full bundle before adding profiles; imported Keystore identities get fresh keys. */
    fun importConfig(
        bytes: ByteArray,
        passphrase: CharArray? = null,
    ) {
        val config = EnrollmentConfigCodec.decode(bytes, passphrase)
        config.keys.forEach { item ->
            val bindings = item.hostBindings ?: listOf(KeyDestinationBinding(item.host, item.username, item.hostKey))
            bindings.forEach { binding ->
                requireSupportedDestinationHostKey(binding.hostKey)
            }
        }
        config.workstations.forEach { parseStoredHostKey(it.hostKey) }

        val generatedAliases = mutableListOf<String>()
        try {
            val idMap =
                config.keys.associate {
                    it.id to
                        java.util.UUID
                            .randomUUID()
                            .toString()
                }
            val importedKeys =
                config.keys.map { item ->
                    val id = idMap.getValue(item.id)
                    val imported =
                        item.privateKeyPkcs8?.let { privateEncoded ->
                            val publicBlob = decodeHostKey(item.publicKey.substringAfter(' '))
                            val public = Buffer.PlainBuffer(publicBlob).readPublicKey()
                            val private =
                                KeyFactory.getInstance("EC").generatePrivate(
                                    PKCS8EncodedKeySpec(Base64.decode(privateEncoded, Base64.DEFAULT)),
                                )
                            KeyPair(public, private)
                        }
                    if (imported == null) {
                        val alias = "007droid.sign.$id"
                        val pair = generateKeystoreKey(alias)
                        generatedAliases += alias
                        EnrolledKey(
                            id = id,
                            name = item.name.trim(),
                            host =
                                (item.hostBindings ?: listOf(KeyDestinationBinding(item.host, item.username, item.hostKey)))
                                    .firstOrNull()
                                    ?.host
                                    .orEmpty(),
                            username =
                                (item.hostBindings ?: listOf(KeyDestinationBinding(item.host, item.username, item.hostKey)))
                                    .firstOrNull()
                                    ?.username
                                    .orEmpty(),
                            hostKey =
                                (item.hostBindings ?: listOf(KeyDestinationBinding(item.host, item.username, item.hostKey)))
                                    .firstOrNull()
                                    ?.hostKey
                                    .orEmpty(),
                            alias = alias,
                            publicLine = publicKeyLine(pair.public),
                            hostBindings = item.hostBindings ?: listOf(KeyDestinationBinding(item.host, item.username, item.hostKey)),
                        )
                    } else {
                        require(publicKeyLine(imported.public) == item.publicKey) { "Software key does not match its public key." }
                        require(KeyType.fromKey(imported.public) == KeyType.ECDSA256)
                        require(keyPairMatches(imported)) { "Software private key does not match its public key." }
                        val (iv, wrapped) =
                            wrapPrivateKey(
                                imported.private.encoded
                                    ?: error("Imported private key has no encoding."),
                            )
                        EnrolledKey(
                            id = id,
                            name = item.name.trim(),
                            host =
                                (item.hostBindings ?: listOf(KeyDestinationBinding(item.host, item.username, item.hostKey)))
                                    .firstOrNull()
                                    ?.host
                                    .orEmpty(),
                            username =
                                (item.hostBindings ?: listOf(KeyDestinationBinding(item.host, item.username, item.hostKey)))
                                    .firstOrNull()
                                    ?.username
                                    .orEmpty(),
                            hostKey =
                                (item.hostBindings ?: listOf(KeyDestinationBinding(item.host, item.username, item.hostKey)))
                                    .firstOrNull()
                                    ?.hostKey
                                    .orEmpty(),
                            alias = null,
                            publicLine = item.publicKey,
                            storage = KeyStorage.SOFTWARE,
                            origin = KeyOrigin.CONFIG_IMPORT,
                            wrappedPrivateKey = encode(wrapped),
                            wrapIv = encode(iv),
                            hostBindings = item.hostBindings ?: listOf(KeyDestinationBinding(item.host, item.username, item.hostKey)),
                        )
                    }
                }
            val importedWorkstations =
                config.workstations.map { item ->
                    val id =
                        java.util.UUID
                            .randomUUID()
                            .toString()
                    val alias = "007droid.transport.$id"
                    val pair = generateKeystoreKey(alias)
                    generatedAliases += alias
                    EnrolledWorkstation(
                        id,
                        item.name.trim(),
                        item.host.trim(),
                        item.port,
                        item.username.trim(),
                        item.socket.trim(),
                        item.hostKey,
                        alias,
                        publicKeyLine(pair.public),
                        item.allowedKeyIds.mapNotNull(idMap::get).toSet(),
                    )
                }
            keys = keys + importedKeys
            workstations = workstations + importedWorkstations
            persist()
            writePublicFiles()
        } catch (failure: Exception) {
            generatedAliases.forEach { alias -> runCatching { deleteAlias(alias) } }
            throw failure
        }
    }

    fun setAllowedKeys(
        workstationId: String,
        ids: Set<String>,
    ) {
        require(ids.all { id -> keys.any { it.id == id } })
        workstations =
            workstations.map {
                if (it.id == workstationId) it.copy(allowedKeyIds = ids) else it
            }
        persist()
    }

    fun setKeyBindings(
        keyId: String,
        bindings: List<KeyDestinationBinding>,
    ) {
        val current = keys.firstOrNull { it.id == keyId } ?: return
        validateKeyBindings(current.name, bindings)
        val first = bindings.firstOrNull()
        keys =
            keys.map {
                if (it.id == keyId) {
                    it.copy(
                        host = first?.host.orEmpty(),
                        username = first?.username.orEmpty(),
                        hostKey = first?.hostKey.orEmpty(),
                        hostBindings = bindings,
                    )
                } else {
                    it
                }
            }
        persist()
    }

    /** Removes the profile and permissions immediately; returns whether alias cleanup completed. */
    fun removeKey(id: String): Boolean {
        val removed = keys.firstOrNull { it.id == id } ?: return cleanupAliases.isEmpty()
        keys = keys.filterNot { it.id == id }
        workstations = workstations.map { it.copy(allowedKeyIds = it.allowedKeyIds - id) }
        removed.alias?.let(cleanupAliases::add)
        persist()
        val clean = retryAliasCleanup()
        removePublicFile("signing-${removed.id}.pub")
        writePublicFiles()
        return clean
    }

    /** Removes the workstation profile; returns whether its transport-key alias cleanup completed. */
    fun removeWorkstation(id: String): Boolean {
        val removed = workstations.firstOrNull { it.id == id } ?: return cleanupAliases.isEmpty()
        workstations = workstations.filterNot { it.id == id }
        cleanupAliases += removed.alias
        persist()
        val clean = retryAliasCleanup()
        removePublicFile("transport-${removed.id}.pub")
        writePublicFiles()
        return clean
    }

    fun retryAliasCleanup(): Boolean {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        cleanupAliases.toList().forEach { alias ->
            runCatching { if (store.containsAlias(alias)) store.deleteEntry(alias) }
                .onSuccess { cleanupAliases.remove(alias) }
        }
        preferences.edit().putStringSet("cleanupAliases", cleanupAliases.toSet()).commit()
        return cleanupAliases.isEmpty()
    }

    val hasSoftwareKeys: Boolean get() = keys.any { it.storage == KeyStorage.SOFTWARE }

    fun keyPair(alias: String): KeyPair {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val privateKey =
            store.getKey(alias, null) as? java.security.PrivateKey
                ?: error("The enrolled private key is unavailable in Android Keystore.")
        val certificate = store.getCertificate(alias) ?: error("The enrolled public key is unavailable.")
        return KeyPair(certificate.publicKey, privateKey)
    }

    fun keyPair(key: EnrolledKey): KeyPair {
        if (key.storage == KeyStorage.KEYSTORE) return keyPair(checkNotNull(key.alias))
        val iv = Base64.decode(checkNotNull(key.wrapIv), Base64.DEFAULT)
        val ciphertext = Base64.decode(checkNotNull(key.wrappedPrivateKey), Base64.DEFAULT)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, wrappingKey(), GCMParameterSpec(128, iv))
        val privateKey = KeyFactory.getInstance("EC").generatePrivate(PKCS8EncodedKeySpec(cipher.doFinal(ciphertext)))
        val public = Buffer.PlainBuffer(Base64.decode(key.publicLine.substringAfter(' '), Base64.DEFAULT)).readPublicKey()
        return KeyPair(public, privateKey)
    }

    private fun deleteAlias(alias: String) {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        store.deleteEntry(alias)
    }

    private fun generateKeystoreKey(alias: String): KeyPair {
        val generator = KeyPairGenerator.getInstance("EC", "AndroidKeyStore")
        generator.initialize(
            KeyGenParameterSpec
                .Builder(
                    alias,
                    KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY,
                ).setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
                .setDigests(KeyProperties.DIGEST_SHA256)
                .setUserAuthenticationRequired(false)
                .build(),
        )
        return generator.generateKeyPair()
    }

    private fun generateSoftwareKey(): KeyPair =
        KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1")) }.generateKeyPair()

    private fun validateKeyBindings(
        name: String,
        bindings: List<KeyDestinationBinding>,
    ) {
        require(name.isNotBlank() && name.length <= 120 && !name.any(Char::isISOControl)) {
            "Use a short key label without control characters."
        }
        require(bindings.size <= 100) { "A key can have at most 100 host bindings." }
        require(bindings.distinct().size == bindings.size) { "A host binding is listed more than once." }
        bindings.forEach { binding ->
            require(
                binding.host.length <= 253 && binding.username.length <= 120 &&
                    binding.host.none { it.isWhitespace() || it.isISOControl() } &&
                    binding.username.none { it.isWhitespace() || it.isISOControl() } &&
                    binding.hostKey.isNotBlank() && binding.hostKey.length <= 4096,
            ) {
                "Use a valid optional hostname and SSH username, and provide a destination host-key pin."
            }
            requireSupportedDestinationHostKey(binding.hostKey)
        }
    }

    private fun keyPairMatches(pair: KeyPair): Boolean =
        runCatching {
            val public = pair.public as? ECPublicKey ?: return false
            val private = pair.private as? ECPrivateKey ?: return false
            val params = public.params
            if (private.params.order != params.order || private.s.signum() <= 0 ||
                private.s >= params.order
            ) {
                return false
            }
            val field = params.curve.field as? ECFieldFp ?: return false
            scalarMultiply(params.generator, private.s, params.curve.a, field.p) == public.w
        }.getOrDefault(false)

    private fun scalarMultiply(
        base: ECPoint,
        scalar: java.math.BigInteger,
        a: java.math.BigInteger,
        p: java.math.BigInteger,
    ): ECPoint? {
        var result: ECPoint? = null
        var addend: ECPoint? = base
        var remaining = scalar
        while (remaining.signum() > 0) {
            if (remaining.testBit(0)) result = addPoints(result, addend, a, p)
            addend = addPoints(addend, addend, a, p)
            remaining = remaining.shiftRight(1)
        }
        return result
    }

    private fun addPoints(
        left: ECPoint?,
        right: ECPoint?,
        a: java.math.BigInteger,
        p: java.math.BigInteger,
    ): ECPoint? {
        if (left == null) return right
        if (right == null) return left
        val x1 = left.affineX
        val y1 = left.affineY
        val x2 = right.affineX
        val y2 = right.affineY
        if (x1 == x2 && (y1 + y2).mod(p) == java.math.BigInteger.ZERO) return null
        val slope =
            if (left == right) {
                if (y1 == java.math.BigInteger.ZERO) return null
                (
                    (java.math.BigInteger.valueOf(3) * x1 * x1 + a) *
                        (java.math.BigInteger.valueOf(2) * y1).modInverse(p)
                ).mod(p)
            } else {
                ((y2 - y1) * (x2 - x1).mod(p).modInverse(p)).mod(p)
            }
        val x3 = (slope * slope - x1 - x2).mod(p)
        val y3 = (slope * (x1 - x3) - y1).mod(p)
        return ECPoint(x3, y3)
    }

    private fun wrapPrivateKey(privateBytes: ByteArray): Pair<ByteArray, ByteArray> {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, wrappingKey())
        return cipher.iv to cipher.doFinal(privateBytes)
    }

    @Synchronized
    private fun wrappingKey(): javax.crypto.SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(KEY_WRAPPING_ALIAS, null) as? javax.crypto.SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance("AES", "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec
                .Builder(
                    KEY_WRAPPING_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build(),
        )
        return generator.generateKey()
    }

    private fun persist() {
        preferences
            .edit()
            .putString(
                "keys",
                JSONArray()
                    .apply {
                        keys.forEach { key ->
                            put(
                                JSONObject()
                                    .put("id", key.id)
                                    .put("name", key.name)
                                    .put("host", key.host)
                                    .put("username", key.username)
                                    .put("hostKey", key.hostKey)
                                    .put("alias", key.alias)
                                    .put("publicLine", key.publicLine)
                                    .put("storage", key.storage.name)
                                    .put("origin", key.origin.name)
                                    .put("wrappedPrivateKey", key.wrappedPrivateKey)
                                    .put("wrapIv", key.wrapIv)
                                    .put(
                                        "hostBindings",
                                        JSONArray().apply {
                                            key.hostBindings.forEach { binding ->
                                                put(
                                                    JSONObject()
                                                        .put("host", binding.host)
                                                        .put("username", binding.username)
                                                        .put("hostKey", binding.hostKey),
                                                )
                                            }
                                        },
                                    ),
                            )
                        }
                        unavailableKeyRecords.forEach(::put)
                    }.toString(),
            ).putString(
                "workstations",
                JSONArray()
                    .apply {
                        workstations.forEach { workstation ->
                            put(
                                JSONObject()
                                    .put("id", workstation.id)
                                    .put("name", workstation.name)
                                    .put("host", workstation.host)
                                    .put("port", workstation.port)
                                    .put("username", workstation.username)
                                    .put("socket", workstation.socket)
                                    .put("hostKey", workstation.hostKey)
                                    .put("alias", workstation.alias)
                                    .put("allowed", JSONArray(workstation.allowedKeyIds.toList())),
                            )
                        }
                    }.toString(),
            ).putStringSet("cleanupAliases", cleanupAliases.toSet())
            .commit()
    }

    private fun readKeys(): List<EnrolledKey> =
        runCatching {
            val array = JSONArray(preferences.getString("keys", "[]"))
            (0 until array.length())
                .mapNotNull { i ->
                    runCatching {
                        val item = array.getJSONObject(i)
                        val storage =
                            runCatching { KeyStorage.valueOf(item.optString("storage", KeyStorage.KEYSTORE.name)) }
                                .getOrDefault(KeyStorage.KEYSTORE)
                        val origin =
                            runCatching { KeyOrigin.valueOf(item.optString("origin", KeyOrigin.LOCAL.name)) }
                                .getOrDefault(KeyOrigin.LOCAL)
                        val hostBindings =
                            if (item.has("hostBindings")) {
                                runCatching {
                                    val bindings = item.getJSONArray("hostBindings")
                                    (0 until bindings.length()).map { index ->
                                        bindings.getJSONObject(index).let { binding ->
                                            KeyDestinationBinding(
                                                binding.getString("host"),
                                                binding.getString("username"),
                                                binding.getString("hostKey"),
                                            )
                                        }
                                    }
                                }.getOrElse { throw IllegalArgumentException("Malformed host bindings") }
                            } else {
                                legacyBindings(item)
                            }
                        EnrolledKey(
                            id = item.getString("id"),
                            name = item.getString("name"),
                            host = hostBindings.firstOrNull()?.host.orEmpty(),
                            username = hostBindings.firstOrNull()?.username.orEmpty(),
                            hostKey = hostBindings.firstOrNull()?.hostKey.orEmpty(),
                            alias = item.optString("alias").takeIf(String::isNotBlank),
                            publicLine = item.optString("publicLine"),
                            storage = storage,
                            origin = origin,
                            wrappedPrivateKey = item.optString("wrappedPrivateKey").takeIf(String::isNotBlank),
                            wrapIv = item.optString("wrapIv").takeIf(String::isNotBlank),
                            hostBindings = hostBindings,
                        ).also { key -> validateKeyBindings(key.name, key.hostBindings) }
                    }.getOrNull()
                }.map { key ->
                    if (key.storage == KeyStorage.KEYSTORE) {
                        key.alias?.let { alias ->
                            key.copy(publicLine = runCatching { publicKeyLine(keyPair(alias).public) }.getOrDefault(""))
                        } ?: key.copy(publicLine = "")
                    } else {
                        runCatching { key.copy(publicLine = publicKeyLine(keyPair(key).public)) }
                            .getOrDefault(key.copy(publicLine = ""))
                    }
                }.filter { it.publicLine.isNotBlank() }
        }.getOrDefault(emptyList())

    private fun legacyBindings(item: JSONObject): List<KeyDestinationBinding> {
        val host = item.optString("host")
        val username = item.optString("username")
        val hostKey = item.optString("hostKey")
        require(host.isNotBlank() && username.isNotBlank() && hostKey.isNotBlank()) {
            "Legacy key profiles must include a host, username, and host-key pin."
        }
        return listOf(KeyDestinationBinding(host, username, hostKey))
    }

    private fun readUnavailableKeyRecords(): List<Any?> =
        runCatching {
            val array = JSONArray(preferences.getString("keys", "[]"))
            val availableIds = keys.map { it.id }.toSet()
            (0 until array.length())
                .filter { index -> array.optJSONObject(index)?.optString("id") !in availableIds }
                .map(array::get)
        }.getOrDefault(emptyList())

    private fun readStoredKeyIds(): Set<String> =
        runCatching {
            val array = JSONArray(preferences.getString("keys", "[]"))
            (0 until array.length())
                .mapNotNull { index ->
                    array.optJSONObject(index)?.optString("id")?.takeIf(String::isNotBlank)
                }.toSet()
        }.getOrDefault(emptySet())

    private fun readActivityLog(): List<EnrollmentActivityEvent> =
        runCatching {
            val array = JSONArray(preferences.getString("activity", "[]"))
            (0 until array.length())
                .mapNotNull { index ->
                    array.optJSONObject(index)?.let { item ->
                        val timestamp = item.optLong("timestampMillis", -1)
                        val message = item.optString("message")
                        if (timestamp > 0 && message.isNotBlank()) EnrollmentActivityEvent(timestamp, message) else null
                    }
                }.take(100)
        }.getOrDefault(emptyList())

    private fun readWorkstations(): List<EnrolledWorkstation> =
        runCatching {
            val array = JSONArray(preferences.getString("workstations", "[]"))
            (0 until array.length())
                .map { i ->
                    val item = array.getJSONObject(i)
                    val allowed = item.optJSONArray("allowed") ?: JSONArray()
                    val ids = (0 until allowed.length()).mapNotNull { allowed.optString(it).takeIf(String::isNotBlank) }.toSet()
                    EnrolledWorkstation(
                        item.getString("id"),
                        item.getString("name"),
                        item.getString("host"),
                        item.getInt("port"),
                        item.getString("username"),
                        item.getString("socket"),
                        item.getString("hostKey"),
                        item.getString("alias"),
                        "",
                        ids,
                    )
                }.map { ws -> ws.copy(publicLine = runCatching { publicKeyLine(keyPair(ws.alias).public) }.getOrDefault("")) }
                .filter { it.publicLine.isNotBlank() }
        }.getOrDefault(emptyList())

    private fun writePublicFiles() {
        val directory = appContext.getExternalFilesDir(null) ?: return
        keys.forEach { key -> directory.resolve("signing-${key.id}.pub").writeText(key.publicLine + "\n") }
        workstations.forEach { ws ->
            directory.resolve("transport-${ws.id}.pub").writeText(ws.publicLine + "\n")
        }
    }

    private fun removePublicFile(name: String) {
        val directory = appContext.getExternalFilesDir(null) ?: return
        directory.resolve(name).takeIf { it.isFile }?.delete()
    }

    private fun encode(blob: ByteArray) = Base64.encodeToString(blob, Base64.NO_WRAP)

    companion object {
        private const val KEY_WRAPPING_ALIAS = "007droid.software-key-wrap.v1"
        private const val DEBUG_SCREENSHOT_STATUS = "Synthetic screenshot profiles loaded. No workstation is connected."
        private const val MIN_RSA_HOST_KEY_BITS = 2048
        private val supportedHostKeyAlgorithms =
            setOf(
                "ssh-ed25519",
                "ecdsa-sha2-nistp256",
                "ecdsa-sha2-nistp384",
                "ecdsa-sha2-nistp521",
                "ssh-rsa",
            )
        private val supportedDestinationHostKeyTypes =
            setOf(KeyType.ED25519, KeyType.ECDSA256, KeyType.ECDSA384, KeyType.ECDSA521, KeyType.RSA)

        private fun requireSupportedDestinationHostKey(encoded: String) {
            val parsed = parseStoredHostKey(encoded)
            val type = KeyType.fromKey(Buffer.PlainBuffer(parsed.blob).readPublicKey())
            require(type in supportedDestinationHostKeyTypes) {
                "Destination pins must use Ed25519, ECDSA P-256/P-384/P-521, or an RSA host key."
            }
        }

        /**
         * Parses a supported OpenSSH host key and derives its SHA-256 fingerprint.
         *
         * Parsing does not establish trust. The caller must independently verify the fingerprint before saving the
         * returned key as a destination binding or workstation pin.
         */
        fun parseHostKey(line: String): ParsedHostKey {
            require(line.length <= 4096) { "The pasted host key is too long." }
            initializeLabCryptoProvider()
            val normalized =
                line.trim().let { input ->
                    if (input.any(Char::isWhitespace)) {
                        input
                    } else {
                        supportedHostKeyAlgorithms
                            .firstNotNullOfOrNull { type ->
                                input
                                    .takeIf { it.startsWith(type) && it.length > type.length }
                                    ?.let { "$type ${it.removePrefix(type)}" }
                            } ?: input
                    }
                }
            val parts = normalized.split(Regex("\\s+"))
            require(parts.size >= 2 && parts[0] in supportedHostKeyAlgorithms) {
                "Paste a supported OpenSSH host public key (Ed25519, ECDSA P-256/P-384/P-521, or RSA)."
            }
            val blob = Base64.decode(parts[1], Base64.DEFAULT)
            val parsed = Buffer.PlainBuffer(blob).readPublicKey()
            require(KeyType.fromKey(parsed).toString() == parts[0]) { "Host-key algorithm does not match its key." }
            if (KeyType.fromKey(parsed) == KeyType.RSA) {
                val modulusBits = (parsed as? RSAPublicKey)?.modulus?.bitLength() ?: 0
                require(modulusBits >= MIN_RSA_HOST_KEY_BITS) {
                    "RSA host keys must be at least $MIN_RSA_HOST_KEY_BITS bits."
                }
            }
            require(publicKeyBlob(parsed).contentEquals(blob)) { "The host key is not canonical OpenSSH data." }
            return ParsedHostKey(
                blob,
                "SHA256:" +
                    Base64.encodeToString(
                        MessageDigest.getInstance("SHA-256").digest(blob),
                        Base64.NO_WRAP or Base64.NO_PADDING,
                    ),
            )
        }

        fun decodeHostKey(encoded: String): ByteArray = Base64.decode(encoded, Base64.DEFAULT)

        /** Parses a stored OpenSSH key blob and derives the same fingerprint used by [parseHostKey]. */
        fun parseStoredHostKey(encoded: String): ParsedHostKey {
            require(encoded.length <= 4096) { "The stored host key is too long." }
            val blob = decodeHostKey(encoded)
            val key = Buffer.PlainBuffer(blob).readPublicKey()
            require(publicKeyBlob(key).contentEquals(blob)) { "Host-key pin is not canonical OpenSSH data." }
            val type = KeyType.fromKey(key)
            return parseHostKey("$type ${Base64.encodeToString(blob, Base64.NO_WRAP)}")
        }

        fun publicKeyLine(key: PublicKey): String = "${KeyType.fromKey(key)} ${Base64.encodeToString(publicKeyBlob(key), Base64.NO_WRAP)}"

        private fun publicKeyBlob(key: PublicKey): ByteArray = Buffer.PlainBuffer().putPublicKey(key).compactData
    }
}

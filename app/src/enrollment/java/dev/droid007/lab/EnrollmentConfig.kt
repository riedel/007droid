package dev.droid007.lab

import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Portable key metadata; [hostBindings] is null only for legacy single-destination data,
 * while an empty list deliberately means the key is unrestricted.
 */
internal data class ConfigKey(
    val id: String,
    val name: String,
    val host: String,
    val username: String,
    val hostKey: String,
    val publicKey: String = "",
    val privateKeyPkcs8: String? = null,
    val origin: String = KeyOrigin.LOCAL.name,
    val hostBindings: List<KeyDestinationBinding>? = null,
)

/** Workstation connection metadata, with signing-key references expressed as config IDs. */
internal data class ConfigWorkstation(
    val id: String,
    val name: String,
    val host: String,
    val port: Int,
    val username: String,
    val socket: String,
    val hostKey: String,
    val allowedKeyIds: Set<String>,
)

/** The key and workstation profiles carried by an enrollment bundle. */
internal data class EnrollmentConfig(
    val keys: List<ConfigKey>,
    val workstations: List<ConfigWorkstation>,
)

/** Non-secret details shown for review before a configuration is imported. */
internal data class ConfigProfilePreview(
    val name: String,
    val host: String,
    val username: String,
    val fingerprint: String,
    val type: String,
)

/**
 * Plaintext JSON contains only public configuration; encrypted bundles may also carry software private keys.
 * Android Keystore private keys remain device-bound and are never included in the bundle.
 *
 * Import/export examples: `EnrollmentConfigTest.plainJsonRoundTripsOnlyConfigurationMetadata`,
 * `EnrollmentConfigTest.softwarePrivateMaterialCanOnlyTravelInsideAnEncryptedBundle`.
 */
internal object EnrollmentConfigCodec {
    private const val FORMAT = "007droid-enrollment"
    private const val VERSION = 1
    private const val ITERATIONS = 210_000
    private const val MAX_BYTES = 1_048_576
    private val aad = "$FORMAT:$VERSION".toByteArray(Charsets.UTF_8)

    /** Encodes metadata as JSON; software private keys require passphrase-protected encryption. */
    fun encode(
        config: EnrollmentConfig,
        passphrase: CharArray? = null,
    ): ByteArray {
        val payload =
            JSONObject()
                .put(
                    "keys",
                    JSONArray().apply {
                        config.keys.forEach { key ->
                            put(
                                JSONObject()
                                    .put("id", key.id)
                                    .put("name", key.name)
                                    .put("host", key.host)
                                    .put("username", key.username)
                                    .put("hostKey", key.hostKey)
                                    .put("publicKey", key.publicKey)
                                    .put("privateKeyPkcs8", key.privateKeyPkcs8)
                                    .put("origin", key.origin)
                                    .put(
                                        "hostBindings",
                                        key.hostBindings?.let { bindings ->
                                            JSONArray().apply {
                                                bindings.forEach { binding ->
                                                    put(
                                                        JSONObject()
                                                            .put("host", binding.host)
                                                            .put("username", binding.username)
                                                            .put("hostKey", binding.hostKey),
                                                    )
                                                }
                                            }
                                        },
                                    ),
                            )
                        }
                    },
                ).put(
                    "workstations",
                    JSONArray().apply {
                        config.workstations.forEach { workstation ->
                            put(
                                JSONObject()
                                    .put("id", workstation.id)
                                    .put("name", workstation.name)
                                    .put("host", workstation.host)
                                    .put("port", workstation.port)
                                    .put("username", workstation.username)
                                    .put("socket", workstation.socket)
                                    .put("hostKey", workstation.hostKey)
                                    .put("allowedKeyIds", JSONArray(workstation.allowedKeyIds.toList())),
                            )
                        }
                    },
                )
        val envelope = JSONObject().put("format", FORMAT).put("version", VERSION)
        if (passphrase == null) {
            require(config.keys.none { it.privateKeyPkcs8 != null }) {
                "A password is required to export software private keys."
            }
            envelope.put("encrypted", false).put("payload", payload)
        } else {
            require(passphrase.size >= 8) { "Use at least 8 characters for the export password." }
            val random = SecureRandom()
            val salt = ByteArray(16).also(random::nextBytes)
            val iv = ByteArray(12).also(random::nextBytes)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, deriveKey(passphrase, salt), GCMParameterSpec(128, iv))
            cipher.updateAAD(aad)
            envelope
                .put("encrypted", true)
                .put("kdf", "PBKDF2WithHmacSHA256")
                .put("iterations", ITERATIONS)
                .put("salt", b64(salt))
                .put("iv", b64(iv))
                .put("ciphertext", b64(cipher.doFinal(payload.toString().toByteArray(Charsets.UTF_8))))
        }
        return envelope.toString(2).toByteArray(Charsets.UTF_8).also {
            require(it.size <= MAX_BYTES) { "The enrollment configuration is too large to export." }
        }
    }

    /** Checks the supported envelope header and reports whether decoding needs a passphrase. */
    fun requiresPassword(bytes: ByteArray): Boolean {
        require(bytes.size in 1..MAX_BYTES) { "Configuration must be smaller than 1 MB." }
        val envelope = JSONObject(bytes.toString(Charsets.UTF_8))
        require(envelope.getString("format") == FORMAT && envelope.getInt("version") == VERSION) {
            "This is not a supported 007droid enrollment configuration."
        }
        return envelope.optBoolean("encrypted")
    }

    /** Decodes and validates an enrollment bundle before any profiles are installed. */
    fun decode(
        bytes: ByteArray,
        passphrase: CharArray? = null,
    ): EnrollmentConfig {
        require(bytes.size in 1..MAX_BYTES) { "Configuration must be smaller than 1 MB." }
        val envelope = JSONObject(bytes.toString(Charsets.UTF_8))
        require(envelope.getString("format") == FORMAT && envelope.getInt("version") == VERSION) {
            "This is not a supported 007droid enrollment configuration."
        }
        val encrypted = envelope.optBoolean("encrypted")
        val payload =
            if (encrypted) {
                require(
                    envelope.getString("kdf") == "PBKDF2WithHmacSHA256" &&
                        envelope.getInt("iterations") == ITERATIONS,
                ) { "Unsupported encrypted configuration." }
                val password = passphrase ?: error("Enter the configuration password.")
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(
                    Cipher.DECRYPT_MODE,
                    deriveKey(password, decode64(envelope.getString("salt"))),
                    GCMParameterSpec(128, decode64(envelope.getString("iv"))),
                )
                cipher.updateAAD(aad)
                val cleartext =
                    try {
                        cipher.doFinal(decode64(envelope.getString("ciphertext")))
                    } catch (_: javax.crypto.AEADBadTagException) {
                        throw IllegalArgumentException("The configuration password is incorrect or the file was changed.")
                    }
                JSONObject(cleartext.toString(Charsets.UTF_8))
            } else {
                envelope.getJSONObject("payload")
            }
        val keysArray = payload.getJSONArray("keys")
        val workstationsArray = payload.getJSONArray("workstations")
        require(keysArray.length() <= 100 && workstationsArray.length() <= 50) {
            "Configuration contains too many profiles."
        }
        val keys =
            (0 until keysArray.length()).map { index ->
                val item = keysArray.getJSONObject(index)
                val hostBindings =
                    if (item.has("hostBindings")) {
                        require(!item.isNull("hostBindings")) {
                            "Key destination bindings must be a JSON array."
                        }
                        val bindings =
                            item.optJSONArray("hostBindings")
                                ?: error("Key destination bindings must be a JSON array.")
                        (0 until bindings.length()).map { bindingIndex ->
                            bindings.getJSONObject(bindingIndex).let { binding ->
                                KeyDestinationBinding(
                                    binding.getString("host"),
                                    binding.getString("username"),
                                    binding.getString("hostKey"),
                                )
                            }
                        }
                    } else {
                        null
                    }
                ConfigKey(
                    id = item.getString("id"),
                    name = item.getString("name"),
                    host = item.optString("host"),
                    username = item.optString("username"),
                    hostKey = item.optString("hostKey"),
                    publicKey = item.optString("publicKey"),
                    privateKeyPkcs8 = item.optString("privateKeyPkcs8").takeIf(String::isNotBlank),
                    origin = item.optString("origin", KeyOrigin.CONFIG_IMPORT.name),
                    hostBindings = hostBindings,
                ).also {
                    if (it.hostBindings == null) {
                        require(it.host.isNotBlank() && it.username.isNotBlank()) {
                            "Legacy SSH key profiles must include a host and username."
                        }
                    }
                    val effectiveBindings = it.hostBindings ?: listOf(KeyDestinationBinding(it.host, it.username, it.hostKey))
                    require(
                        it.id.length <= 100 && it.name.isNotBlank() && it.name.length <= 120 &&
                            !it.name.any(Char::isISOControl) && effectiveBindings.size <= 100 &&
                            effectiveBindings.distinct().size == effectiveBindings.size &&
                            effectiveBindings.all { binding ->
                                binding.host.length <= 253 && binding.username.length <= 120 &&
                                    binding.host.none { char -> char.isWhitespace() || char.isISOControl() } &&
                                    binding.username.none { char -> char.isWhitespace() || char.isISOControl() } &&
                                    binding.hostKey.isNotBlank() && binding.hostKey.length <= 4096
                            },
                    ) {
                        "Invalid SSH key profile."
                    }
                    require(encrypted || it.privateKeyPkcs8 == null) {
                        "Software private keys must be password-protected in configuration files."
                    }
                    if (it.privateKeyPkcs8 != null) {
                        require(it.publicKey.startsWith("ecdsa-sha2-nistp256 ")) {
                            "A software key bundle is missing its ECDSA P-256 public key."
                        }
                    }
                }
            }
        require(keys.map { it.id }.toSet().size == keys.size) { "Configuration has duplicate key IDs." }
        val workstations =
            (0 until workstationsArray.length()).map { index ->
                val item = workstationsArray.getJSONObject(index)
                val allowedArray = item.getJSONArray("allowedKeyIds")
                ConfigWorkstation(
                    item.getString("id"),
                    item.getString("name"),
                    item.getString("host"),
                    item.getInt("port"),
                    item.getString("username"),
                    item.getString("socket"),
                    item.getString("hostKey"),
                    (0 until allowedArray.length()).map { allowedArray.getString(it) }.toSet(),
                ).also {
                    require(
                        it.id.length <= 100 && it.name.isNotBlank() && it.name.length <= 120 &&
                            !it.name.any(Char::isISOControl) &&
                            it.host.isNotBlank() && it.host.length <= 253 && it.port in 1..65535 &&
                            it.username.isNotBlank() && it.username.length <= 120 &&
                            it.host.none { char -> char.isWhitespace() || char.isISOControl() } &&
                            it.username.none { char -> char.isWhitespace() || char.isISOControl() } &&
                            (it.socket.isEmpty() || (it.socket.startsWith("/") && it.socket.toByteArray().size <= 100)) &&
                            !it.socket.any(Char::isISOControl) && it.hostKey.length <= 4096,
                    ) {
                        "Invalid workstation profile."
                    }
                    require(it.allowedKeyIds.size <= 1 && it.allowedKeyIds.all { id -> keys.any { key -> key.id == id } }) {
                        "Each workstation may allow one enrolled key from this configuration."
                    }
                }
            }
        require(workstations.map { it.id }.toSet().size == workstations.size) {
            "Configuration has duplicate workstation IDs."
        }
        return EnrollmentConfig(keys, workstations)
    }

    /** Builds review rows and derives displayed host-key fingerprints from their pins. */
    fun previews(config: EnrollmentConfig): List<ConfigProfilePreview> =
        config.keys.flatMap { key ->
            val bindings = key.hostBindings ?: listOf(KeyDestinationBinding(key.host, key.username, key.hostKey))
            if (bindings.isEmpty()) {
                listOf(
                    ConfigProfilePreview(
                        "Signing key · ${key.name}",
                        "Any destination (unrestricted)",
                        "",
                        "No destination pin",
                        "Signing key",
                    ),
                )
            } else {
                bindings.map { binding ->
                    preview(
                        "Signing key · ${key.name}",
                        binding.host.ifBlank { "Any host" },
                        binding.username.ifBlank { "Any username" },
                        binding.hostKey,
                    )
                }
            }
        } +
            config.workstations.map { workstation ->
                preview("Workstation · ${workstation.name}", workstation.host, workstation.username, workstation.hostKey)
            }

    private fun preview(
        type: String,
        host: String,
        username: String,
        encoded: String,
    ): ConfigProfilePreview {
        val blob = decode64(encoded)
        val parsed =
            EnrollmentStore.parseHostKey(
                "${hostKeyType(blob)} ${Base64.encodeToString(blob, Base64.NO_WRAP)}",
            )
        return ConfigProfilePreview(type, host, username, parsed.fingerprint, type.substringBefore(" · "))
    }

    private fun hostKeyType(blob: ByteArray): String =
        net.schmizz.sshj.common.Buffer
            .PlainBuffer(blob)
            .readString()

    private fun deriveKey(
        passphrase: CharArray,
        salt: ByteArray,
    ): SecretKeySpec {
        require(salt.size == 16) { "Invalid encrypted configuration salt." }
        val spec = PBEKeySpec(passphrase, salt, ITERATIONS, 256)
        return try {
            SecretKeySpec(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded, "AES")
        } finally {
            spec.clearPassword()
        }
    }

    private fun b64(value: ByteArray) = Base64.encodeToString(value, Base64.NO_WRAP)

    private fun decode64(value: String): ByteArray {
        require(value.length <= MAX_BYTES) { "Invalid encrypted configuration." }
        return Base64.decode(value, Base64.DEFAULT)
    }
}

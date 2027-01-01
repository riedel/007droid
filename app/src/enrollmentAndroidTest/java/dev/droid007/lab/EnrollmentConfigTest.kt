package dev.droid007.lab

import org.json.JSONObject
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class EnrollmentConfigTest {
    private val config =
        EnrollmentConfig(
            keys = listOf(ConfigKey("old-key", "Work", "target.example", "alice", "dGVzdC1wdWJsaWMta2V5")),
            workstations =
                listOf(
                    ConfigWorkstation(
                        "old-workstation",
                        "Build host",
                        "workstation.example",
                        2222,
                        "alice",
                        "/home/alice/.007droid/agent.sock",
                        "dGVzdC13b3Jrc3RhdGlvbi1rZXk=",
                        setOf("old-key"),
                    ),
                ),
        )

    @Test
    fun plainJsonRoundTripsOnlyConfigurationMetadata() {
        val encoded = EnrollmentConfigCodec.encode(config)
        val text = encoded.toString(Charsets.UTF_8)
        assertTrue(text.contains("\"encrypted\": false"))
        assertFalse(text.contains("privateKey"))
        val decoded = EnrollmentConfigCodec.decode(encoded)
        assertEqualsConfig(config, decoded)
    }

    @Test
    fun destinationBindingsRoundTripIncludingWildcardAndUnrestrictedProfiles() {
        val bound =
            config.copy(
                keys =
                    listOf(
                        config.keys.single().copy(
                            hostBindings =
                                listOf(
                                    KeyDestinationBinding("git.example", "git", "Z2l0LXBpbg=="),
                                    KeyDestinationBinding("", "", "d2lsZGNhcmQtcGlu"),
                                ),
                        ),
                        ConfigKey(
                            id = "unbound-key",
                            name = "Unrestricted",
                            host = "",
                            username = "",
                            hostKey = "",
                            hostBindings = emptyList(),
                        ),
                    ),
                workstations = listOf(config.workstations.single().copy(socket = "")),
            )
        val decoded = EnrollmentConfigCodec.decode(EnrollmentConfigCodec.encode(bound))

        assertEqualsConfig(bound, decoded)
        assertTrue(
            decoded.keys
                .last()
                .hostBindings!!
                .isEmpty(),
        )
        assertTrue(
            decoded.workstations
                .single()
                .socket
                .isEmpty(),
        )
    }

    @Test
    fun malformedDestinationBindingsAreRejectedRatherThanTreatedAsUnrestricted() {
        val envelope = JSONObject(EnrollmentConfigCodec.encode(config).toString(Charsets.UTF_8))
        envelope
            .getJSONObject("payload")
            .getJSONArray("keys")
            .getJSONObject(0)
            .put("hostBindings", JSONObject())

        assertThrows(IllegalStateException::class.java) {
            EnrollmentConfigCodec.decode(envelope.toString().toByteArray(Charsets.UTF_8))
        }
    }

    @Test
    fun presentNullDestinationBindingsAreRejectedRatherThanTreatedAsLegacy() {
        val envelope = JSONObject(EnrollmentConfigCodec.encode(config).toString(Charsets.UTF_8))
        envelope
            .getJSONObject("payload")
            .getJSONArray("keys")
            .getJSONObject(0)
            .put("hostBindings", JSONObject.NULL)

        assertThrows(IllegalArgumentException::class.java) {
            EnrollmentConfigCodec.decode(envelope.toString().toByteArray(Charsets.UTF_8))
        }
    }

    @Test
    fun legacyKeyWithBlankHostOrUsernameIsRejectedEvenWhenPinExists() {
        val envelope = JSONObject(EnrollmentConfigCodec.encode(config).toString(Charsets.UTF_8))
        val key = envelope.getJSONObject("payload").getJSONArray("keys").getJSONObject(0)
        key.remove("hostBindings")
        key.put("host", "")
        key.put("username", "")

        assertThrows(IllegalArgumentException::class.java) {
            EnrollmentConfigCodec.decode(envelope.toString().toByteArray(Charsets.UTF_8))
        }
    }

    @Test
    fun encryptedJsonRoundTripsAndRejectsWrongPassword() {
        val password = "test-passphrase".toCharArray()
        val encoded = EnrollmentConfigCodec.encode(config, password)
        assertTrue(EnrollmentConfigCodec.requiresPassword(encoded))
        assertEqualsConfig(config, EnrollmentConfigCodec.decode(encoded, "test-passphrase".toCharArray()))
        assertThrows(IllegalArgumentException::class.java) {
            EnrollmentConfigCodec.decode(encoded, "incorrect-password".toCharArray())
        }
    }

    @Test
    fun softwarePrivateMaterialCanOnlyTravelInsideAnEncryptedBundle() {
        val software =
            config.copy(
                keys =
                    listOf(
                        config.keys.single().copy(
                            publicKey = "ecdsa-sha2-nistp256 AAAA",
                            privateKeyPkcs8 = "cHJpdmF0ZQ==",
                            origin = KeyOrigin.REMOTE_SSH_ADD.name,
                        ),
                    ),
            )
        assertThrows(IllegalArgumentException::class.java) { EnrollmentConfigCodec.encode(software) }
        val encoded = EnrollmentConfigCodec.encode(software, "secure-passphrase".toCharArray())
        val json = encoded.toString(Charsets.UTF_8)
        assertFalse(json.contains("cHJpdmF0ZQ=="))
        val decoded = EnrollmentConfigCodec.decode(encoded, "secure-passphrase".toCharArray())
        assertTrue(decoded.keys.single().privateKeyPkcs8 == software.keys.single().privateKeyPkcs8)
        assertThrows(IllegalStateException::class.java) { EnrollmentConfigCodec.decode(encoded) }
    }

    @Test
    fun importRejectsAnAllowlistReferenceToAnUnknownKey() {
        val invalid =
            config.copy(
                workstations = listOf(config.workstations.single().copy(allowedKeyIds = setOf("missing"))),
            )
        val encoded = EnrollmentConfigCodec.encode(invalid)
        assertThrows(IllegalArgumentException::class.java) { EnrollmentConfigCodec.decode(encoded) }
    }

    private fun assertEqualsConfig(
        expected: EnrollmentConfig,
        actual: EnrollmentConfig,
    ) {
        assertTrue(expected.keys == actual.keys)
        assertTrue(expected.workstations == actual.workstations)
    }
}

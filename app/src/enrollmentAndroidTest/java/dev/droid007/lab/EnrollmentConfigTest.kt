package dev.droid007.lab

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

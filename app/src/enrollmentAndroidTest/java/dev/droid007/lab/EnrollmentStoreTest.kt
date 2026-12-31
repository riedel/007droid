package dev.droid007.lab

import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.Signature
import java.util.UUID

class EnrollmentStoreTest {
    @Test
    fun keystoreProfilesPersistAndDeletionRevokesAndRemovesAliases() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefsName = "enrollment-test-${UUID.randomUUID()}"
        val store = EnrollmentStore(context, prefsName)
        initializeLabCryptoProvider()
        val hostPair = KeyPairGenerator.getInstance("Ed25519", "BC").generateKeyPair()
        val pin = EnrollmentStore.parseHostKey(EnrollmentStore.publicKeyLine(hostPair.public))
        var keyAlias: String? = null
        var transportAlias: String? = null
        try {
            val key = store.createKey("Test signing", "target.example", "alice", pin)
            keyAlias = key.alias
            val workstation =
                store.createWorkstation(
                    "Test workstation",
                    "workstation.example",
                    22,
                    "alice",
                    "/home/alice/.agent.sock",
                    pin,
                )
            transportAlias = workstation.alias
            store.setAllowedKeys(workstation.id, setOf(key.id))
            store.recordActivity("Fixture activity event")

            val persisted = EnrollmentStore(context, prefsName)
            assertEquals(key.publicLine, persisted.keys.single().publicLine)
            assertEquals(setOf(persisted.keys.single().id), persisted.workstations.single().allowedKeyIds)
            assertEquals("Fixture activity event", persisted.activityLog.single().message)
            assertNull(persisted.keyPair(checkNotNull(key.alias)).private.encoded)

            assertTrue(persisted.removeKey(key.id))
            assertTrue(
                persisted.workstations
                    .single()
                    .allowedKeyIds
                    .isEmpty(),
            )
            val androidKeyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            assertFalse(androidKeyStore.containsAlias(key.alias))
            assertTrue(persisted.removeWorkstation(workstation.id))
            assertFalse(androidKeyStore.containsAlias(workstation.alias))
            assertTrue(EnrollmentStore(context, prefsName).keys.isEmpty())
        } finally {
            keyAlias?.let { alias ->
                runCatching {
                    KeyStore.getInstance("AndroidKeyStore").apply {
                        load(null)
                        deleteEntry(alias)
                    }
                }
            }
            transportAlias?.let { alias ->
                runCatching {
                    KeyStore.getInstance("AndroidKeyStore").apply {
                        load(null)
                        deleteEntry(alias)
                    }
                }
            }
            context
                .getSharedPreferences(prefsName, 0)
                .edit()
                .clear()
                .commit()
        }
    }

    @Test
    fun exportableSoftwareKeyIsWrappedAndOnlyPortableInPasswordProtectedConfig() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val sourcePrefs = "software-source-${UUID.randomUUID()}"
        val destinationPrefs = "software-destination-${UUID.randomUUID()}"
        initializeLabCryptoProvider()
        val hostPair = KeyPairGenerator.getInstance("Ed25519", "BC").generateKeyPair()
        val pin = EnrollmentStore.parseHostKey(EnrollmentStore.publicKeyLine(hostPair.public))
        val source = EnrollmentStore(context, sourcePrefs)
        val destination = EnrollmentStore(context, destinationPrefs)
        try {
            val key = source.createExportableKey("Portable", "target.example", "alice", pin)
            assertEquals(KeyStorage.SOFTWARE, key.storage)
            val metadataOnly = EnrollmentConfigCodec.decode(source.exportConfig())
            assertNull(metadataOnly.keys.single().privateKeyPkcs8)
            val password = "fixture-password".toCharArray()
            val encoded = source.exportConfig(password, includeSoftwarePrivateKeys = true)
            assertTrue(source.keyPair(key).private.encoded != null)
            destination.importConfig(encoded, password)
            val restored = destination.keys.single()
            assertEquals(key.publicLine, restored.publicLine)
            assertEquals(KeyStorage.SOFTWARE, restored.storage)
            val challenge = "software signing works".toByteArray()
            val signature =
                Signature.getInstance("SHA256withECDSA", "BC").run {
                    initSign(destination.keyPair(restored).private)
                    update(challenge)
                    sign()
                }
            assertTrue(
                Signature.getInstance("SHA256withECDSA", "BC").run {
                    initVerify(destination.keyPair(restored).public)
                    update(challenge)
                    verify(signature)
                },
            )
        } finally {
            source.keys.toList().forEach { source.removeKey(it.id) }
            destination.keys.toList().forEach { destination.removeKey(it.id) }
            context
                .getSharedPreferences(sourcePrefs, 0)
                .edit()
                .clear()
                .commit()
            context
                .getSharedPreferences(destinationPrefs, 0)
                .edit()
                .clear()
                .commit()
        }
    }
}

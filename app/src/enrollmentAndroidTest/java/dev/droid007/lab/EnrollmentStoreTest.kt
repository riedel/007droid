package dev.droid007.lab

import android.security.keystore.KeyInfo
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.Security
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.util.UUID

class EnrollmentStoreTest {
    @Test
    fun legacyKeyProfilesMigrateToOnePinnedDestinationBinding() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefsName = "legacy-binding-migration-${UUID.randomUUID()}"
        val store = EnrollmentStore(context, prefsName)
        try {
            val hostPair = KeyPairGenerator.getInstance("Ed25519").generateKeyPair()
            val pin = EnrollmentStore.parseHostKey(EnrollmentStore.publicKeyLine(hostPair.public))
            val key = store.createKey("Legacy", "git.example", "git", pin)
            val preferences = context.getSharedPreferences(prefsName, 0)
            val savedKeys = JSONArray(preferences.getString("keys", "[]"))
            savedKeys.getJSONObject(0).remove("hostBindings")
            preferences.edit().putString("keys", savedKeys.toString()).commit()

            val migrated = EnrollmentStore(context, prefsName).keys.single()
            assertEquals(
                listOf(KeyDestinationBinding("git.example", "git", key.hostKey)),
                migrated.hostBindings,
            )
        } finally {
            store.keys.toList().forEach { store.removeKey(it.id) }
            context
                .getSharedPreferences(prefsName, 0)
                .edit()
                .clear()
                .commit()
        }
    }

    @Test
    fun malformedHostBindingsRejectProfileWithoutDowngradingOrDeletingRecord() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefsName = "malformed-binding-migration-${UUID.randomUUID()}"
        val store = EnrollmentStore(context, prefsName)
        val previousProviders = Security.getProviders()
        val previousBcProvider = previousProviders.firstOrNull { it.name == "BC" }
        val previousBcPosition = previousProviders.indexOfFirst { it.name == "BC" } + 1
        try {
            store.initializeDebugScreenshotProfiles()
            val key = store.keys.first()
            val preferences = context.getSharedPreferences(prefsName, 0)
            val savedKeys = JSONArray(preferences.getString("keys", "[]"))
            val index = (0 until savedKeys.length()).first { savedKeys.getJSONObject(it).getString("id") == key.id }
            val first =
                JSONObject()
                    .put("host", key.host)
                    .put("username", key.username)
                    .put("hostKey", key.hostKey)
            savedKeys.getJSONObject(index).put(
                "hostBindings",
                JSONArray()
                    .put(first)
                    .put(JSONObject().put("host", "second.example").put("username", "other").put("hostKey", key.hostKey))
                    .put("malformed"),
            )
            preferences.edit().putString("keys", savedKeys.toString()).commit()

            val reopened = EnrollmentStore(context, prefsName)
            assertEquals(2, reopened.keys.size)
            assertFalse(reopened.keys.any { it.id == key.id })
            assertTrue(reopened.hasUnavailableKeyProfiles)
            val preserved =
                JSONArray(preferences.getString("keys", "[]"))
                    .let { array -> (0 until array.length()).map(array::getJSONObject) }
                    .single { it.getString("id") == key.id }
            assertEquals(3, preserved.getJSONArray("hostBindings").length())
        } finally {
            try {
                store.keys.toList().forEach { store.removeKey(it.id) }
                store.workstations.toList().forEach { store.removeWorkstation(it.id) }
                context
                    .getSharedPreferences(prefsName, 0)
                    .edit()
                    .clear()
                    .commit()
            } finally {
                Security.removeProvider("BC")
                previousBcProvider?.let { Security.insertProviderAt(it, previousBcPosition) }
            }
        }
    }

    @Test
    fun blankLegacyBindingRejectsProfileInsteadOfMakingItUnrestricted() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefsName = "blank-legacy-binding-${UUID.randomUUID()}"
        val store = EnrollmentStore(context, prefsName)
        val previousProviders = Security.getProviders()
        val previousBcProvider = previousProviders.firstOrNull { it.name == "BC" }
        val previousBcPosition = previousProviders.indexOfFirst { it.name == "BC" } + 1
        try {
            store.initializeDebugScreenshotProfiles()
            val key = store.keys.first()
            val preferences = context.getSharedPreferences(prefsName, 0)
            val savedKeys = JSONArray(preferences.getString("keys", "[]"))
            val index = (0 until savedKeys.length()).first { savedKeys.getJSONObject(it).getString("id") == key.id }
            savedKeys.getJSONObject(index).remove("hostBindings")
            savedKeys.getJSONObject(index).put("host", "")
            savedKeys.getJSONObject(index).put("username", "")
            preferences.edit().putString("keys", savedKeys.toString()).commit()

            val reopened = EnrollmentStore(context, prefsName)
            assertFalse(reopened.keys.any { it.id == key.id })
            assertTrue(reopened.hasUnavailableKeyProfiles)
            assertEquals(3, JSONArray(preferences.getString("keys", "[]")).length())
        } finally {
            try {
                store.keys.toList().forEach { store.removeKey(it.id) }
                store.workstations.toList().forEach { store.removeWorkstation(it.id) }
                context
                    .getSharedPreferences(prefsName, 0)
                    .edit()
                    .clear()
                    .commit()
            } finally {
                Security.removeProvider("BC")
                previousBcProvider?.let { Security.insertProviderAt(it, previousBcPosition) }
            }
        }
    }

    @Test
    fun invalidPersistedHostKeyBindingRejectsOnlyItsProfile() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefsName = "invalid-binding-profile-${UUID.randomUUID()}"
        val store = EnrollmentStore(context, prefsName)
        val previousProviders = Security.getProviders()
        val previousBcProvider = previousProviders.firstOrNull { it.name == "BC" }
        val previousBcPosition = previousProviders.indexOfFirst { it.name == "BC" } + 1
        try {
            store.initializeDebugScreenshotProfiles()
            val savedKeys = JSONArray(context.getSharedPreferences(prefsName, 0).getString("keys", "[]"))
            val rejectedId = savedKeys.getJSONObject(0).getString("id")
            savedKeys
                .getJSONObject(0)
                .getJSONArray("hostBindings")
                .getJSONObject(0)
                .put("hostKey", "not-base64!")
            context
                .getSharedPreferences(prefsName, 0)
                .edit()
                .putString("keys", savedKeys.toString())
                .commit()

            val reopened = EnrollmentStore(context, prefsName)
            assertEquals(2, reopened.keys.size)
            assertFalse(reopened.keys.any { it.id == rejectedId })
            assertTrue(reopened.hasUnavailableKeyProfiles)
        } finally {
            try {
                store.keys.toList().forEach { store.removeKey(it.id) }
                store.workstations.toList().forEach { store.removeWorkstation(it.id) }
                context
                    .getSharedPreferences(prefsName, 0)
                    .edit()
                    .clear()
                    .commit()
            } finally {
                Security.removeProvider("BC")
                previousBcProvider?.let { Security.insertProviderAt(it, previousBcPosition) }
            }
        }
    }

    @Test
    fun screenshotFixtureInstallsBundledProviderAndCanBeReusedWhileUntouched() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefsName = "screenshot-provider-test-${UUID.randomUUID()}"
        val store = EnrollmentStore(context, prefsName)
        val previousProviders = Security.getProviders()
        val previousBcProvider = previousProviders.firstOrNull { it.name == "BC" }
        val previousBcPosition = previousProviders.indexOfFirst { it.name == "BC" } + 1
        try {
            Security.removeProvider("BC")

            store.initializeDebugScreenshotProfiles()
            assertNotNull(Security.getProvider("BC"))
            assertEquals(3, store.keys.size)
            assertEquals(1, store.workstations.size)

            store.initializeDebugScreenshotProfiles()
            assertEquals(3, store.keys.size)
            assertEquals(1, store.workstations.size)
        } finally {
            try {
                store.keys.toList().forEach { store.removeKey(it.id) }
                store.workstations.toList().forEach { store.removeWorkstation(it.id) }
                context
                    .getSharedPreferences(prefsName, 0)
                    .edit()
                    .clear()
                    .commit()
            } finally {
                Security.removeProvider("BC")
                previousBcProvider?.let { Security.insertProviderAt(it, previousBcPosition) }
                assertEquals(
                    previousBcPosition,
                    Security.getProviders().indexOfFirst { it.name == "BC" } + 1,
                )
            }
        }
    }

    @Test
    fun screenshotFixtureRefusesReuseWhenFixtureKeyMaterialChanges() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefsName = "screenshot-key-tamper-test-${UUID.randomUUID()}"
        val store = EnrollmentStore(context, prefsName)
        try {
            store.initializeDebugScreenshotProfiles()
            val preferences = context.getSharedPreferences(prefsName, 0)
            val keys = JSONArray(preferences.getString("keys", "[]"))
            keys.getJSONObject(0).apply {
                put("hostKey", "changed-host-key-pin")
                getJSONArray("hostBindings").getJSONObject(0).put("hostKey", "changed-host-key-pin")
            }
            preferences.edit().putString("keys", keys.toString()).commit()
            val changedStore = EnrollmentStore(context, prefsName)

            try {
                changedStore.initializeDebugScreenshotProfiles()
                fail("Expected modified fixture key material to be rejected.")
            } catch (_: IllegalArgumentException) {
                assertEquals(2, changedStore.keys.size)
                assertTrue(changedStore.hasUnavailableKeyProfiles)
            }
        } finally {
            store.keys.toList().forEach { store.removeKey(it.id) }
            store.workstations.toList().forEach { store.removeWorkstation(it.id) }
            context
                .getSharedPreferences(prefsName, 0)
                .edit()
                .clear()
                .commit()
        }
    }

    @Test
    fun screenshotFixtureRefusesReuseWhenFixtureWorkstationChanges() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefsName = "screenshot-workstation-tamper-test-${UUID.randomUUID()}"
        val store = EnrollmentStore(context, prefsName)
        try {
            store.initializeDebugScreenshotProfiles()
            val preferences = context.getSharedPreferences(prefsName, 0)
            val workstations = JSONArray(preferences.getString("workstations", "[]"))
            workstations.getJSONObject(0).put("host", "customer.example")
            preferences.edit().putString("workstations", workstations.toString()).commit()
            val changedStore = EnrollmentStore(context, prefsName)

            try {
                changedStore.initializeDebugScreenshotProfiles()
                fail("Expected modified fixture workstation data to be rejected.")
            } catch (_: IllegalArgumentException) {
                assertEquals("customer.example", changedStore.workstations.single().host)
            }
        } finally {
            store.keys.toList().forEach { store.removeKey(it.id) }
            store.workstations.toList().forEach { store.removeWorkstation(it.id) }
            context
                .getSharedPreferences(prefsName, 0)
                .edit()
                .clear()
                .commit()
        }
    }

    @Test
    fun screenshotFixtureRefusesToReuseStoreAfterRealProfileIsAdded() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefsName = "screenshot-profile-mix-test-${UUID.randomUUID()}"
        val store = EnrollmentStore(context, prefsName)
        var softwareKey: EnrolledKey? = null
        try {
            store.initializeDebugScreenshotProfiles()
            val hostPair = KeyPairGenerator.getInstance("Ed25519", "BC").generateKeyPair()
            val pin = EnrollmentStore.parseHostKey(EnrollmentStore.publicKeyLine(hostPair.public))
            val signingPair = KeyPairGenerator.getInstance("EC").generateKeyPair()
            softwareKey = store.createExportableKey("Real account", "customer.example", "alice", pin, signingPair)

            try {
                store.initializeDebugScreenshotProfiles()
                fail("Expected mixed fixture and real profile data to be rejected.")
            } catch (_: IllegalArgumentException) {
                assertEquals(4, store.keys.size)
            }
        } finally {
            softwareKey?.let { store.removeKey(it.id) }
            store.workstations.toList().forEach { store.removeWorkstation(it.id) }
            context
                .getSharedPreferences(prefsName, 0)
                .edit()
                .clear()
                .commit()
        }
    }

    @Test
    fun screenshotFixtureRefusesToReuseStoreAfterRealActivityIsAdded() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefsName = "screenshot-activity-mix-test-${UUID.randomUUID()}"
        val store = EnrollmentStore(context, prefsName)
        try {
            store.initializeDebugScreenshotProfiles()
            store.recordActivity("Connected to customer.example as alice")

            try {
                store.initializeDebugScreenshotProfiles()
                fail("Expected non-fixture activity history to be rejected.")
            } catch (_: IllegalArgumentException) {
                assertEquals("Connected to customer.example as alice", store.activityLog.first().message)
            }
        } finally {
            store.keys.toList().forEach { store.removeKey(it.id) }
            store.workstations.toList().forEach { store.removeWorkstation(it.id) }
            context
                .getSharedPreferences(prefsName, 0)
                .edit()
                .clear()
                .commit()
        }
    }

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
            val persistedPrivateKey = persisted.keyPair(checkNotNull(key.alias)).private
            assertNull(persistedPrivateKey.encoded)
            val keyInfo =
                KeyFactory
                    .getInstance("EC", "AndroidKeyStore")
                    .getKeySpec(persistedPrivateKey, KeyInfo::class.java)
            assertFalse(keyInfo.isUserAuthenticationRequired)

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

    @Test
    fun supportedHostKeyPinsPersistAndRoundTripThroughConfiguration() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val sourcePrefs = "host-pins-source-${UUID.randomUUID()}"
        val destinationPrefs = "host-pins-destination-${UUID.randomUUID()}"
        initializeLabCryptoProvider()

        fun ecPair(curve: String) =
            KeyPairGenerator
                .getInstance("EC", "BC")
                .apply { initialize(ECGenParameterSpec(curve)) }
                .generateKeyPair()
        val hostPairs =
            listOf(
                "Ed25519" to KeyPairGenerator.getInstance("Ed25519", "BC").generateKeyPair(),
                "P-256" to ecPair("secp256r1"),
                "P-384" to ecPair("secp384r1"),
                "P-521" to ecPair("secp521r1"),
                "RSA-2048" to KeyPairGenerator.getInstance("RSA", "BC").apply { initialize(2048) }.generateKeyPair(),
                "RSA-4096" to KeyPairGenerator.getInstance("RSA", "BC").apply { initialize(4096) }.generateKeyPair(),
            )
        val pins =
            hostPairs.map { (name, pair) ->
                name to EnrollmentStore.parseHostKey(EnrollmentStore.publicKeyLine(pair.public))
            }
        val source = EnrollmentStore(context, sourcePrefs)
        val destination = EnrollmentStore(context, destinationPrefs)
        try {
            val keys =
                pins.mapIndexed { index, (name, pin) ->
                    source.createKey("$name destination", "target-$index.example", "alice", pin)
                }
            val configBytes = source.exportConfig()
            val decoded = EnrollmentConfigCodec.decode(configBytes)
            val expectedFingerprints = pins.map { (_, pin) -> pin.fingerprint }
            assertEquals(expectedFingerprints, EnrollmentConfigCodec.previews(decoded).map { it.fingerprint })

            destination.importConfig(configBytes)

            val restored = destination.keys
            assertEquals(keys.map { it.hostBindings }, restored.map { it.hostBindings })
            assertEquals(
                expectedFingerprints,
                restored.map { EnrollmentStore.parseStoredHostKey(it.hostKey).fingerprint },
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

    @Test
    fun rsaHostKeysRequireAtLeast2048Bits() {
        initializeLabCryptoProvider()
        val weakPair = KeyPairGenerator.getInstance("RSA", "BC").apply { initialize(1024) }.generateKeyPair()

        val failure =
            runCatching {
                EnrollmentStore.parseHostKey(EnrollmentStore.publicKeyLine(weakPair.public))
            }.exceptionOrNull()

        assertTrue(failure is IllegalArgumentException)
        assertEquals("RSA host keys must be at least 2048 bits.", failure?.message)
    }
}

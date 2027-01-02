package dev.droid007.lab

import net.schmizz.sshj.DefaultConfig
import net.schmizz.sshj.transport.kex.MLKEM768X25519SHA256
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LabTransportCompatibilityTest {
    @Test
    fun bundledProviderSupportsHybridKeyExchangeAndDefaultConfigPrefersIt() {
        initializeLabCryptoProvider()

        assertTrue("Bundled Bouncy Castle should provide ML-KEM-768", MLKEM768X25519SHA256.isSupported())

        val keyExchanges = DefaultConfig().keyExchangeFactories.map { it.name }
        assertEquals("mlkem768x25519-sha256", keyExchanges.first())
        assertTrue("Default profile should retain classical interoperability", "curve25519-sha256" in keyExchanges)
    }
}

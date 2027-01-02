package dev.droid007.lab

import net.schmizz.sshj.common.Buffer
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.util.Base64

class LabTransportTest {
    private val path = "/run/user/1000/007droid/android.sock"

    @Test
    fun workstationHostKeyPinAcceptsOnlyTheMatchingKey() {
        initializeLabCryptoProvider()
        val enrolledHostKey = KeyPairGenerator.getInstance("Ed25519", "BC").generateKeyPair().public
        val differentHostKey = KeyPairGenerator.getInstance("Ed25519", "BC").generateKeyPair().public
        val sshKeyBlob = Buffer.PlainBuffer().putPublicKey(enrolledHostKey).compactData
        val fingerprint =
            Base64
                .getEncoder()
                .withoutPadding()
                .encodeToString(MessageDigest.getInstance("SHA-256").digest(sshKeyBlob))
        val pin = "SHA256:$fingerprint"
        val verifier = pinnedHostKeyVerifier(pin)

        assertTrue(verifier.verify("workstation-label", 22, enrolledHostKey))
        assertFalse(verifier.verify("workstation-label", 22, differentHostKey))
    }

    @Test
    fun acceptsOnlyTheExpectedPathWithEmptyReservedFieldAndNoTrailingData() {
        assertTrue(isExpectedSocketOpen(open(path), path))
        assertFalse(isExpectedSocketOpen(open("/run/user/1000/007droid/other.sock"), path))
        assertFalse(isExpectedSocketOpen(open(path, reserved = "future"), path))
        assertFalse(isExpectedSocketOpen(open(path).putString("trailing"), path))
        assertFalse(isExpectedSocketOpen(Buffer.PlainBuffer().putString(path), path))
    }

    private fun open(
        path: String,
        reserved: String = "",
    ) = Buffer.PlainBuffer().putString(path).putString(reserved)
}

package dev.droid007.lab

import net.schmizz.sshj.common.Buffer
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LabTransportTest {
    private val path = "/run/user/1000/007droid/android.sock"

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

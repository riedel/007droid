package dev.droid007

import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.snapshots.Snapshot
import org.junit.Assert.assertEquals
import org.junit.Test

class ComposeRuntimeSmokeTest {
    @Test
    fun counterStateUpdatesOnTheJvm() {
        val count = mutableIntStateOf(0)
        assertEquals(0, count.intValue)

        Snapshot.withMutableSnapshot {
            count.intValue++
        }

        assertEquals(1, count.intValue)
    }
}

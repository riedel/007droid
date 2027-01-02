package dev.droid007.lab

import android.content.Context
import android.os.SystemClock
import java.io.File

internal object FacilitatorA11yTraceFactory {
    /** Creates a trace writer scoped to the application files directory. */
    fun create(context: Context): FacilitatorA11yTrace = FileTrace(context.applicationContext)
}

/** Appends allowlisted events only while the debug fixture's enable marker exists. */
private class FileTrace(
    context: Context,
) : FacilitatorA11yTrace {
    private val enabled = File(context.filesDir, ENABLED_FILE)
    private val trace = File(context.filesDir, TRACE_FILE)

    @Synchronized
    override fun record(
        screen: TraceScreen,
        event: TraceEvent,
        focus: TraceFocus?,
    ) {
        if (!enabled.isFile) return
        val line =
            """{"v":1,"wall_ms":${System.currentTimeMillis()},"elapsed_ms":${SystemClock.elapsedRealtime()},"screen":"$screen","event":"$event","focus":${focus?.let {
                "\"$it\""
            } ?: "null"}}"""
        runCatching {
            trace.parentFile?.mkdirs()
            trace.appendText("$line\n", Charsets.UTF_8)
        }
    }

    companion object {
        const val ENABLED_FILE = "facilitator-a11y-trace.enabled"
        const val TRACE_FILE = "facilitator-a11y-trace.ndjson"
    }
}

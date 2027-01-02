package dev.droid007

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.viewModels
import dev.droid007.lab.EnrollmentController

/** Debug-only entry point used by screenshot scripts; it is not declared in release manifests. */
class DebugFixtureInitializer : ComponentActivity() {
    private val enrollment by viewModels<EnrollmentController>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val initialized =
            runCatching {
                when (intent.action) {
                    ACTION_INITIALIZE_DEBUG_DEMO -> enrollment.initializeDebugScreenshotProfiles()
                    ACTION_START_A11Y_TRACE -> startTrace()
                    ACTION_EXPORT_A11Y_TRACE -> exportTrace()
                    ACTION_CLEAR_A11Y_TRACE -> clearTrace()
                    else -> error("Unsupported debug action")
                }
            }.isSuccess
        openFileOutput(RESULT_FILE, MODE_PRIVATE).use { output ->
            output.write((if (initialized) RESULT_SUCCESS else RESULT_FAILURE).toByteArray())
        }
        setResult(if (initialized) RESULT_OK else RESULT_CANCELED)
        finish()
    }

    /** Enables a fresh trace, removing any previously exported copy as well. */
    private fun startTrace() {
        openFileOutput(TRACE_ENABLED_FILE, MODE_PRIVATE).use { }
        openFileOutput(TRACE_FILE, MODE_PRIVATE).use { }
        getExternalFilesDir(TRACE_DIRECTORY)?.resolve(TRACE_FILE)?.delete()
    }

    /** Disables recording before copying the private trace to app-specific external storage. */
    private fun exportTrace() {
        deleteFile(TRACE_ENABLED_FILE)
        val destination =
            getExternalFilesDir(TRACE_DIRECTORY)?.resolve(TRACE_FILE)
                ?: error("No app-specific external files directory")
        destination.parentFile?.mkdirs()
        openFileInput(TRACE_FILE).use { input ->
            destination.outputStream().use { output -> input.copyTo(output) }
        }
    }

    /** Removes both private and exported trace data and verifies that cleanup completed. */
    private fun clearTrace() {
        deleteFile(TRACE_ENABLED_FILE)
        deleteFile(TRACE_FILE)
        val externalTrace =
            getExternalFilesDir(TRACE_DIRECTORY)?.resolve(TRACE_FILE)
                ?: error("No app-specific external files directory")
        externalTrace.delete()
        check(
            !fileList().contains(TRACE_ENABLED_FILE) &&
                !fileList().contains(TRACE_FILE) &&
                !externalTrace.exists(),
        ) { "Could not remove facilitator trace data" }
    }

    companion object {
        const val ACTION_INITIALIZE_DEBUG_DEMO = "dev.droid007.action.INITIALIZE_DEBUG_DEMO"
        const val ACTION_START_A11Y_TRACE = "dev.droid007.action.START_A11Y_TRACE"
        const val ACTION_EXPORT_A11Y_TRACE = "dev.droid007.action.EXPORT_A11Y_TRACE"
        const val ACTION_CLEAR_A11Y_TRACE = "dev.droid007.action.CLEAR_A11Y_TRACE"
        const val RESULT_FILE = "debug-screenshot-fixture-result"
        const val RESULT_SUCCESS = "initialized"
        const val RESULT_FAILURE = "failed"
        private const val TRACE_ENABLED_FILE = "facilitator-a11y-trace.enabled"
        private const val TRACE_FILE = "facilitator-a11y-trace.ndjson"
        private const val TRACE_DIRECTORY = "facilitator-a11y"
    }
}

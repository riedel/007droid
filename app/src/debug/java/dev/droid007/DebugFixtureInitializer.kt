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
            intent.action == ACTION_INITIALIZE_DEBUG_DEMO &&
                runCatching { enrollment.initializeDebugScreenshotProfiles() }.isSuccess
        openFileOutput(RESULT_FILE, MODE_PRIVATE).use { output ->
            output.write((if (initialized) RESULT_SUCCESS else RESULT_FAILURE).toByteArray())
        }
        setResult(if (initialized) RESULT_OK else RESULT_CANCELED)
        finish()
    }

    companion object {
        const val ACTION_INITIALIZE_DEBUG_DEMO = "dev.droid007.action.INITIALIZE_DEBUG_DEMO"
        const val RESULT_FILE = "debug-screenshot-fixture-result"
        const val RESULT_SUCCESS = "initialized"
        const val RESULT_FAILURE = "failed"
    }
}

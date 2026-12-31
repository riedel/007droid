package dev.droid007

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.viewModels
import dev.droid007.lab.EnrollmentController

/** Debug-only entry point used by screenshot scripts; it is not declared in release manifests. */
class DebugFixtureInitializer : ComponentActivity() {
    private val enrollment by viewModels<EnrollmentController>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent.action == ACTION_INITIALIZE_DEBUG_DEMO) {
            runCatching { enrollment.initializeDebugScreenshotProfiles() }
                .onFailure { Toast.makeText(this, it.message, Toast.LENGTH_LONG).show() }
        }
        setResult(RESULT_OK)
        finish()
    }

    companion object {
        const val ACTION_INITIALIZE_DEBUG_DEMO = "dev.droid007.action.INITIALIZE_DEBUG_DEMO"
    }
}

package dev.droid007

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import dev.droid007.approval.AppThemeMode
import dev.droid007.approval.ApprovalScreen
import dev.droid007.approval.ApprovalState
import dev.droid007.approval.ApprovalTheme
import dev.droid007.lab.DialogExplanation
import dev.droid007.lab.EnrolledKey
import dev.droid007.lab.EnrollmentController
import dev.droid007.lab.EnrollmentHome
import dev.droid007.lab.FacilitatorA11yTraceFactory
import dev.droid007.lab.RemoteKeyImportPrompt
import kotlinx.coroutines.delay

/** Hosts enrollment and routes the one live approval request to the foreground UI. */
class MainActivity : ComponentActivity() {
    private val enrollment by viewModels<EnrollmentController>()
    private val facilitatorA11yTrace by lazy { FacilitatorA11yTraceFactory.create(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        actionBar?.hide()
        enableEdgeToEdge()
        setContent {
            var deleting by remember { mutableStateOf<EnrolledKey?>(null) }
            val themePreferences =
                remember {
                    getSharedPreferences("enrollment-ui-v1", MODE_PRIVATE)
                }
            var themeMode by remember {
                mutableStateOf(
                    runCatching {
                        AppThemeMode.valueOf(themePreferences.getString("themeMode", "SYSTEM") ?: "SYSTEM")
                    }.getOrDefault(AppThemeMode.SYSTEM),
                )
            }
            val setThemeMode: (AppThemeMode) -> Unit = { mode ->
                themeMode = mode
                themePreferences.edit().putString("themeMode", mode.name).apply()
            }
            val state = enrollment.approvals.state
            val pending = (state as? ApprovalState.Pending)?.request
            LaunchedEffect(pending?.id) {
                if (pending == null) return@LaunchedEffect
                var remaining = enrollment.approvals.remainingMillis(pending)
                while (remaining > 0) {
                    delay(remaining)
                    remaining = enrollment.approvals.remainingMillis(pending)
                }
                enrollment.approvals.expire(pending.id)
            }
            ApprovalTheme(themeMode = themeMode, onThemeModeChange = setThemeMode) {
                Surface(Modifier.fillMaxSize()) {
                    if (enrollment.pendingRemoteKeyImport != null) {
                        RemoteKeyImportPrompt(enrollment.pendingRemoteKeyImport!!, enrollment::decideRemoteKeyImport)
                    } else if (pending != null) {
                        ApprovalScreen(
                            state,
                            enrollment::decide,
                            "Verified SSH connection",
                            pendingKeyAction = {
                                deleting = enrollment.keyForPendingRequest(pending.identity.keyName)
                            },
                        )
                    } else {
                        EnrollmentHome(enrollment, themeMode, setThemeMode, facilitatorA11yTrace)
                    }
                    deleting?.let { key ->
                        androidx.compose.material3.AlertDialog(
                            onDismissRequest = { deleting = null },
                            title = { androidx.compose.material3.Text("Delete ${key.name} and deny this request?") },
                            text = {
                                DialogExplanation(
                                    "The request will be denied, the key will be disabled and removed from this device, and the workstation tunnel will disconnect. Remove the public key from destination accounts separately.",
                                )
                            },
                            confirmButton = {
                                androidx.compose.material3.TextButton(onClick = {
                                    enrollment.removeKey(key.id)
                                    deleting = null
                                }) { androidx.compose.material3.Text("Delete key") }
                            },
                            dismissButton = {
                                androidx.compose.material3.TextButton(onClick = { deleting = null }) {
                                    androidx.compose.material3.Text("Cancel")
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

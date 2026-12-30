package dev.droid007

import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.droid007.approval.ApprovalDemo
import dev.droid007.approval.ApprovalModel
import dev.droid007.approval.ApprovalScreen
import dev.droid007.approval.ApprovalState
import dev.droid007.approval.approvalDemoNotice
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val approvals by viewModels<ApprovalModel> {
        viewModelFactory { initializer { ApprovalModel(SystemClock::elapsedRealtime) } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state = approvals.state
            val pending = (state as? ApprovalState.Pending)?.request
            LaunchedEffect(pending?.id) {
                if (pending == null) return@LaunchedEffect
                var remaining = approvals.remainingMillis(pending)
                while (remaining > 0) {
                    delay(remaining)
                    remaining = approvals.remainingMillis(pending)
                }
                approvals.expire(pending.id)
            }
            MaterialTheme(colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    ApprovalScreen(state, onDecision = approvals::decide, notice = approvalDemoNotice) {
                        ApprovalDemo(approvals)
                    }
                }
            }
        }
    }
}

package dev.droid007.approval

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.droid007.R

@Composable
internal fun ApprovalScreen(
    state: ApprovalState,
    onDecision: (id: Long, approve: Boolean) -> Unit,
    notice: String? = null,
    demo: @Composable () -> Unit = {},
) {
    val request = (state as? ApprovalState.Pending)?.request
    val scroll = key(request?.id) { rememberScrollState() }
    val status = when (state) {
        ApprovalState.Idle -> R.string.approval_idle
        is ApprovalState.Pending -> R.string.approval_pending
        is ApprovalState.Finished -> when (state.result) {
            ApprovalResult.Approved -> R.string.approval_approved
            ApprovalResult.Denied -> R.string.approval_denied
            ApprovalResult.Expired -> R.string.approval_expired
            ApprovalResult.Cancelled -> R.string.approval_cancelled
        }
    }
    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(R.string.approval_title),
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineMedium,
            )
            if (notice != null) {
                Text(notice, style = MaterialTheme.typography.labelLarge)
            }
            Text(
                stringResource(status),
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.titleMedium,
            )
            if (request != null) {
                VerifiedRequest(request.identity)
                request.reportedCaller?.let { caller ->
                    Text(
                        stringResource(R.string.approval_reported_caller),
                        Modifier.semantics { heading() },
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(caller, style = MaterialTheme.typography.bodyMedium)
                }
            }
            demo()
        }
        if (request != null) {
            // A gesture or accessibility action from the old controls must keep its old request ID.
            key(request.id) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(onClick = { onDecision(request.id, false) }, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.approval_deny))
                    }
                    Button(onClick = { onDecision(request.id, true) }, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.approval_approve), textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

@Composable
private fun VerifiedRequest(identity: VerifiedIdentity) {
    Text(
        stringResource(R.string.approval_verified),
        Modifier.semantics { heading() },
        style = MaterialTheme.typography.titleLarge,
    )
    Text(stringResource(R.string.approval_host, identity.host))
    Text(stringResource(R.string.approval_username, identity.username))
    Text(stringResource(R.string.approval_fingerprint, identity.fingerprint))
    identity.hop?.let { Text(stringResource(R.string.approval_hop, it)) }
}

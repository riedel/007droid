package dev.droid007.approval

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

internal const val SAMPLE_LIFETIME_MILLIS = 20_000L
internal val approvalDemoNotice: String? = "Demo only · no SSH connection"

internal val sampleIdentity = VerifiedIdentity(
    host = "team-build-primary-europe-west-preview.example.test",
    username = "deploy",
    fingerprint = "SHA256:AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA",
)

internal const val SAMPLE_CALLER = "Editor extension on sample workstation"

@Composable
internal fun ApprovalDemo(model: ApprovalModel) {
    val request = (model.state as? ApprovalState.Pending)?.request
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedButton(
            onClick = {
                val identity = if (request?.identity == sampleIdentity) {
                    sampleIdentity.copy(username = "backup-deploy")
                } else {
                    sampleIdentity
                }
                model.receive(identity, SAMPLE_CALLER, SAMPLE_LIFETIME_MILLIS)
            },
        ) {
            Text(if (request == null) "New sample request" else "Replace sample request")
        }
        if (request != null) {
            OutlinedButton(onClick = { model.cancel(request.id) }) {
                Text("Cancel sample request")
            }
        }
    }
}

package dev.droid007.approval

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

internal const val SAMPLE_LIFETIME_MILLIS = 20_000L
internal val approvalDemoNotice: String? = "Demo only · no SSH connection"
internal const val SAMPLE_CALLER = "ThinkPad · OpenCode\nRepository: team/robotics"
internal val sampleIdentity = VerifiedIdentity(
    host = "github.com", username = "git", keyName = "Work Git",
    fingerprint = "SHA256:AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA",
)

private val samples = listOf(
    sampleIdentity to Color(0xFF0064C8),
    sampleIdentity.copy(host = "lab.example.org", username = "till", keyName = "Lab server") to Color(0xFF7533CA),
    sampleIdentity.copy(host = "nas.home", username = "till", keyName = "Home NAS") to Color(0xFF118138),
)

/** Offers local sample prompts only; selecting one does not connect to or sign in to a host. */
@Composable
internal fun ApprovalDemo(model: ApprovalModel) {
    fun preview(identity: VerifiedIdentity) {
        model.receive(identity, SAMPLE_CALLER, SAMPLE_LIFETIME_MILLIS)
    }
    Surface(shape = RoundedCornerShape(14.dp)) {
        Column {
            samples.forEachIndexed { index, (identity, tint) ->
                if (index > 0) HorizontalDivider(Modifier.padding(start = 68.dp))
                Row(
                    Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = "Preview sign-in") {
                        preview(identity)
                    }.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(Modifier.size(42.dp), shape = CircleShape, color = tint) {
                        Box(contentAlignment = Alignment.Center) { Glyph(Mark.Key, Color.White) }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(identity.keyName.orEmpty(), style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold)
                        Text("${identity.username}@${identity.host}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Glyph(Mark.Next, MaterialTheme.colorScheme.onSurfaceVariant, 18.dp)
                }
            }
        }
    }
    Text("Workstations", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold)
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Glyph(Mark.Laptop, MaterialTheme.colorScheme.onSurfaceVariant, 36.dp)
            Column {
                Text("ThinkPad", fontWeight = FontWeight.Bold)
                Text("Simulated connection", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    Button({ preview(sampleIdentity) }, Modifier.fillMaxWidth().heightIn(min = 52.dp),
        shape = RoundedCornerShape(10.dp)) { Text("New sample request") }
}

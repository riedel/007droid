package dev.droid007.lab

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/**
 * UI-only snapshot of NIST's public-key transition timeline.
 *
 * Keep the review date, source, and summaries together so policy updates are easy to apply. This
 * snapshot is informational; the linked NIST page is authoritative and can change independently.
 */
internal object NistCryptoGuidance {
    const val LAST_REVIEWED = "December 30, 2026"
    const val TIMELINE_URL = "https://csrc.nist.gov/projects/crypto-transitions/timelines"

    const val SIGNING_KEYS =
        "NIST status (as of $LAST_REVIEWED): ECDSA P-256 and Ed25519 are deprecated; NIST recommends migrating now. New signatures with these curves are scheduled to be disallowed after December 31, 2027. This app currently signs with ECDSA P-256."

    const val HOST_KEYS =
        "NIST status (as of $LAST_REVIEWED): host signatures using P-256 or Ed25519 are deprecated; new use is scheduled to be disallowed after December 31, 2027. RSA signatures with a 2048-bit or larger modulus and curves P-384 and larger are scheduled to become deprecated after December 31, 2028. This RSA size guidance is about signature strength, not a host-pin parsing requirement: smaller RSA host keys are accepted for interoperability, but may not provide adequate cryptographic strength. This exception applies only to remote host-key pins; newly generated RSA user-signing keys should remain at least 2048 bits. Quantum-vulnerable public-key algorithms are planned to be generally disallowed after December 31, 2032."
}

@Composable
internal fun NistCryptoGuidanceNotice(
    text: String,
    onExternalLinkFailure: () -> Unit,
) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
        TextButton(
            onClick = {
                launchExternalUri(context, android.net.Uri.parse(NistCryptoGuidance.TIMELINE_URL), onExternalLinkFailure)
            },
        ) {
            Text("Check current NIST timeline")
        }
    }
}

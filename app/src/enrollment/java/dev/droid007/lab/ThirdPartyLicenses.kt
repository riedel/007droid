package dev.droid007.lab

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.json.JSONObject

private const val THIRD_PARTY_LICENSE_ASSET = "open_source_licenses.full.json"

internal data class ThirdPartyLicenseText(
    val name: String,
    val url: String?,
    val text: String,
)

internal data class ThirdPartyLicenseNotice(
    val coordinate: String,
    val project: String,
    val version: String?,
    val projectUrl: String?,
    val developers: List<String>,
    val licenses: List<ThirdPartyLicenseText>,
)

internal fun loadThirdPartyLicenseNotices(context: Context): List<ThirdPartyLicenseNotice> {
    val report =
        context.assets.open(THIRD_PARTY_LICENSE_ASSET).bufferedReader().use { reader ->
            JSONObject(reader.readText())
        }
    val licenseTexts = report.getJSONObject("license_texts")
    val dependencies = report.getJSONArray("dependencies")

    return (0 until dependencies.length()).map { index ->
        val dependency = dependencies.getJSONObject(index)
        val rawDevelopers = dependency.optJSONArray("developers")
        val developers =
            rawDevelopers?.let { values ->
                (0 until values.length()).mapNotNull { values.optString(it).takeIf(String::isNotBlank) }
            }.orEmpty()
        val rawLicenses = dependency.getJSONArray("licenses")
        val licenses =
            (0 until rawLicenses.length()).map { licenseIndex ->
                val license = rawLicenses.getJSONObject(licenseIndex)
                val key = license.getString("license_key")
                ThirdPartyLicenseText(
                    name = license.getString("license"),
                    url = license.optNullableString("license_url"),
                    text = licenseTexts.getString(key),
                )
            }

        ThirdPartyLicenseNotice(
            coordinate = dependency.getString("dependency"),
            project = dependency.optNullableString("project") ?: dependency.getString("dependency"),
            version = dependency.optNullableString("version"),
            projectUrl = dependency.optNullableString("url"),
            developers = developers,
            licenses = licenses,
        )
    }
}

private fun JSONObject.optNullableString(name: String): String? =
    optString(name).takeIf { it.isNotBlank() && it != "null" }

@Composable
internal fun ThirdPartyLicensesDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val notices = remember(context) { runCatching { loadThirdPartyLicenseNotices(context) } }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Surface(Modifier.fillMaxSize().safeDrawingPadding().padding(8.dp)) {
            Column(
                Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        "Third-party licences",
                        Modifier.weight(1f).semantics { heading() },
                        style = MaterialTheme.typography.titleLarge,
                    )
                    TextButton(onClick = onDismiss) { Text("Close") }
                }
                when {
                    notices.isFailure -> {
                        Text(
                            "The packaged third-party licence notices could not be loaded.",
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    notices.getOrThrow().isEmpty() -> Text("No third-party dependencies were reported.")
                    else -> {
                        Column(
                            Modifier.weight(1f).verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                "These notices are generated from this APK variant’s resolved runtime dependencies.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            notices.getOrThrow().forEach { notice ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        notice.project + notice.version?.let { " ($it)" }.orEmpty(),
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.semantics { heading() },
                                    )
                                    Text(notice.coordinate, style = MaterialTheme.typography.labelMedium)
                                    notice.projectUrl?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                                    if (notice.developers.isNotEmpty()) {
                                        Text(
                                            "Authors: ${notice.developers.joinToString()}",
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                    notice.licenses.forEach { license ->
                                        Text(license.name, style = MaterialTheme.typography.labelLarge)
                                        license.url?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                                        Text(license.text, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                HorizontalDivider()
                            }
                        }
                    }
                }
            }
        }
    }
}

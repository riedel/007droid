package dev.droid007.lab

import android.content.Context
import android.content.Intent
import android.net.Uri

private const val DOCUMENTATION_URL = "https://github.com/riedel/007droid#readme"
private const val FEEDBACK_URL = "https://github.com/riedel/007droid/issues/new"

internal fun documentationUri(): Uri = Uri.parse(DOCUMENTATION_URL)

internal fun feedbackIssueUri(versionName: String): Uri =
    Uri
        .parse(FEEDBACK_URL)
        .buildUpon()
        .appendQueryParameter("title", "Feedback for 007droid $versionName")
        .appendQueryParameter(
            "body",
            "App version: $versionName\n\nPlease describe the feedback you want to share.\n",
        ).build()

internal fun openExternalUri(
    context: Context,
    uri: Uri,
) {
    context.startActivity(Intent(Intent.ACTION_VIEW, uri))
}

internal fun launchExternalUri(
    context: Context,
    uri: Uri,
    onFailure: () -> Unit,
) {
    runCatching { openExternalUri(context, uri) }.onFailure { onFailure() }
}

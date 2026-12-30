package dev.droid007.approval

import androidx.compose.runtime.Composable

internal val approvalDemoNotice: String? = null

@Composable
internal fun ApprovalDemo(model: ApprovalModel) {
    Panel {
        androidx.compose.material3.Text(androidx.compose.ui.res.stringResource(dev.droid007.R.string.approval_home_title))
        androidx.compose.material3.Text(androidx.compose.ui.res.stringResource(dev.droid007.R.string.approval_home_body))
    }
}

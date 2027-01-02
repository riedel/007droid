package dev.droid007.approval

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.droid007.R

private val blue = Color(0xFF0061BC)
private val toggleTheme = staticCompositionLocalOf<(() -> Unit)?> { null }
private val darkMode @Composable get() = MaterialTheme.colorScheme.background.luminance() < 0.5f

internal enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
    AMOLED("AMOLED"),
}

@Composable
internal fun ApprovalTheme(
    themeMode: AppThemeMode? = null,
    onThemeModeChange: ((AppThemeMode) -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val system = isSystemInDarkTheme()
    var localThemeMode by rememberSaveable { mutableStateOf(AppThemeMode.SYSTEM) }
    val selectedMode = themeMode ?: localThemeMode
    val dark = when (selectedMode) {
        AppThemeMode.SYSTEM -> system
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK, AppThemeMode.AMOLED -> true
    }
    val colors = when (selectedMode) {
        AppThemeMode.LIGHT -> lightColorScheme(
            primary = blue, onPrimary = Color.White,
            background = Color(0xFFEEF5FA), onBackground = Color(0xFF101820),
            surface = Color.White, onSurface = Color(0xFF101820),
            onSurfaceVariant = Color(0xFF506070), outlineVariant = Color(0xFFDCE3EB),
        )
        AppThemeMode.AMOLED -> darkColorScheme(
            primary = Color(0xFF9DCBFF), onPrimary = Color(0xFF062C56),
            background = Color.Black, onBackground = Color(0xFFF4F8FF),
            surface = Color.Black, onSurface = Color(0xFFF4F8FF),
            onSurfaceVariant = Color(0xFFC1CEDD), outlineVariant = Color(0xFF415062),
        )
        AppThemeMode.DARK, AppThemeMode.SYSTEM -> if (dark) darkColorScheme(
            primary = Color(0xFF9DCBFF), onPrimary = Color(0xFF062C56),
            background = Color(0xFF101923), onBackground = Color(0xFFF4F8FF),
            surface = Color(0xFF202E3D), onSurface = Color(0xFFF4F8FF),
            onSurfaceVariant = Color(0xFFC1CEDD), outlineVariant = Color(0xFF415062),
        ) else lightColorScheme(
                primary = blue, onPrimary = Color.White,
                background = Color(0xFFEEF5FA), onBackground = Color(0xFF101820),
                surface = Color.White, onSurface = Color(0xFF101820),
                onSurfaceVariant = Color(0xFF506070), outlineVariant = Color(0xFFDCE3EB),
            )
    }
    val setThemeMode: (AppThemeMode) -> Unit = onThemeModeChange ?: { localThemeMode = it }
    CompositionLocalProvider(
        toggleTheme provides { setThemeMode(if (dark) AppThemeMode.LIGHT else AppThemeMode.DARK) },
    ) {
        MaterialTheme(colorScheme = colors, content = content)
    }
}

/** Renders the active prompt or home state; callbacks carry the request ID to reject stale actions. */
@Composable
internal fun ApprovalScreen(
    state: ApprovalState,
    onDecision: (id: Long, approve: Boolean) -> Unit,
    notice: String? = null,
    lastKeyName: String? = null,
    pendingKeyAction: (() -> Unit)? = null,
    demo: @Composable () -> Unit = {},
) {
    val request = (state as? ApprovalState.Pending)?.request
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                color = when (MaterialTheme.colorScheme.background) {
                    Color.Black -> Color.Black
                    else -> if (darkMode) Color(0xFF073F7D) else blue
                },
                contentColor = Color.White,
            ) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 58.dp).padding(start = 16.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Glyph(Mark.Brand, size = 30.dp)
                    Text(
                        stringResource(R.string.app_name),
                        Modifier.weight(1f).semantics { testTagsAsResourceId = true }
                            .testTag(if (request == null) "home_header" else "pending_approval_header"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    toggleTheme.current?.let { toggle ->
                        val label = stringResource(if (darkMode) R.string.light_mode else R.string.dark_mode)
                        IconButton(toggle, Modifier.semantics { contentDescription = label }) {
                            Glyph(if (darkMode) Mark.Sun else Mark.Moon)
                        }
                    }
                }
            }
            BoxWithConstraints(Modifier.widthIn(max = 540.dp).fillMaxSize()) {
                val scroll = key(request?.id) { rememberScrollState() }
                val compact = maxHeight < (195 * LocalDensity.current.fontScale.coerceAtLeast(1f)).dp
                val announcement = request?.let {
                    stringResource(R.string.approval_review_request, it.id, it.identity.username, it.identity.host)
                }
                Column(Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
                    Column(
                        Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll).padding(vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ScreenHeading(
                            stringResource(if (request == null) R.string.keys else R.string.approval_title),
                            notice,
                            Modifier.semantics {
                                liveRegion = LiveRegionMode.Polite
                                if (announcement != null) stateDescription = announcement
                            },
                        )
                        if (request != null) {
                            VerifiedRequest(request.identity)
                            if (pendingKeyAction != null && request.identity.keyName != null) {
                                OutlinedButton(
                                    onClick = pendingKeyAction,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                ) {
                                    Text(stringResource(R.string.approval_delete_pending_key, request.identity.keyName))
                                }
                            }
                            request.reportedCaller?.let { caller ->
                                Panel {
                                    CardTitle(Mark.Info, stringResource(R.string.approval_reported_caller),
                                        MaterialTheme.colorScheme.onSurfaceVariant)
                                    HorizontalDivider()
                                    Text(caller, style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                            if (compact) key(request.id) { Decisions { onDecision(request.id, it) } }
                        } else {
                            if (state is ApprovalState.Finished) {
                                val status = when (state.result) {
                                    ApprovalResult.Approved -> R.string.approval_approved
                                    ApprovalResult.Denied -> R.string.approval_denied
                                    ApprovalResult.Expired -> R.string.approval_expired
                                    ApprovalResult.Cancelled -> R.string.approval_cancelled
                                }
                                Panel {
                                    Row(Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                                        Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                                        Glyph(Mark.Clock, MaterialTheme.colorScheme.primary)
                                        Column {
                                            Text(stringResource(status), fontWeight = FontWeight.Bold)
                                            lastKeyName?.let {
                                                Text(stringResource(R.string.latest_key, it),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                            }
                            demo()
                        }
                    }
                    if (request != null) {
                        key(request.id) {
                            BackHandler { onDecision(request.id, false) }
                            if (!compact) Decisions { onDecision(request.id, it) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScreenHeading(title: String, notice: String?, modifier: Modifier = Modifier) {
    Column {
        Text(title, modifier.semantics { heading() }, style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold)
        if (notice != null) Text(notice, style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
internal fun CardTitle(mark: Mark, label: String, tint: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Glyph(mark, tint, 26.dp)
        Text(label, Modifier.semantics { heading() }, fontSize = 17.sp, lineHeight = 22.sp,
            fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun VerifiedRequest(identity: VerifiedIdentity) {
    Panel {
        CardTitle(Mark.Verified, stringResource(R.string.approval_verified),
            if (darkMode) Color(0xFF73DB9B) else Color(0xFF19752B))
        Text("${identity.username}@${identity.host}", style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold)
        HorizontalDivider()
        identity.keyName?.let {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Glyph(Mark.Key, MaterialTheme.colorScheme.primary, 19.dp)
                Text(stringResource(R.string.key_label), Modifier.weight(1f))
                Text(it, Modifier.weight(1.3f), fontWeight = FontWeight.Bold)
            }
        }
        Text(stringResource(R.string.approval_fingerprint, identity.fingerprint),
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        identity.hop?.let {
            HorizontalDivider()
            Text(stringResource(R.string.approval_hop, it), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun Decisions(decide: (Boolean) -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    val button = Modifier.fillMaxWidth().heightIn(min = 52.dp)
    val text = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold)
    Column(Modifier.padding(bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Text(stringResource(R.string.approval_safety_note), style = MaterialTheme.typography.bodyMedium)
        Button({ decide(true) }, button, shape = shape) {
            Glyph(Mark.Check)
            Spacer(Modifier.width(10.dp))
            Text(stringResource(R.string.approval_approve), style = text)
        }
        OutlinedButton({ decide(false) }, button, shape = shape,
            border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary)) {
            Glyph(Mark.Close)
            Spacer(Modifier.width(10.dp))
            Text(stringResource(R.string.approval_deny), style = text)
        }
    }
}

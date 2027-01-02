package dev.droid007.lab

import android.view.KeyEvent as AndroidKeyEvent
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Surface
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.RadioButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Switch
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogWindowProvider
import dev.droid007.approval.CardTitle
import dev.droid007.approval.AppThemeMode
import dev.droid007.approval.Glyph
import dev.droid007.approval.Mark
import dev.droid007.approval.Panel
import dev.droid007.BuildConfig
import java.io.ByteArrayOutputStream
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.bouncycastle.util.encoders.Base64

/**
 * Renders enrollment state and delegates durable key/workstation changes to [controller].
 *
 * Configuration imports are previewed and require an explicit fingerprint confirmation before application.
 */
@Composable
internal fun EnrollmentHome(
    controller: EnrollmentController,
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
    facilitatorA11yTrace: FacilitatorA11yTrace,
) {
    val keys = controller.keys
    val workstations = controller.workstations
    var addKey by rememberSaveable { mutableStateOf(false) }
    var addKeyForWorkstationId by rememberSaveable { mutableStateOf<String?>(null) }
    var editingKeyBindings by remember { mutableStateOf<EnrolledKey?>(null) }
    var addWorkstation by rememberSaveable { mutableStateOf(false) }
    var deleteKey by remember { mutableStateOf<EnrolledKey?>(null) }
    var removeWorkstation by remember { mutableStateOf<EnrolledWorkstation?>(null) }
    var pendingConfig by remember { mutableStateOf<ByteArray?>(null) }
    var configPreviews by remember { mutableStateOf<List<ConfigProfilePreview>?>(null) }
    var importPassword by remember { mutableStateOf("") }
    var passwordPrompt by remember { mutableStateOf(false) }
    var passwordProtectedExport by rememberSaveable { mutableStateOf(false) }
    var includeSoftwareKeys by rememberSaveable { mutableStateOf(false) }
    var exportPassword by remember { mutableStateOf("") }
    var exportPrompt by remember { mutableStateOf(false) }
    var configError by remember { mutableStateOf<String?>(null) }
    var externalLinkError by remember { mutableStateOf<String?>(null) }
    var selectedPage by rememberSaveable { mutableStateOf("keys") }
    val traceScreen =
        when (selectedPage) {
            "machines" -> TraceScreen.MACHINES
            "activity" -> TraceScreen.ACTIVITY
            else -> TraceScreen.KEYS
        }
    val addActionLabel = when (selectedPage) {
        "keys" -> "Add SSH key"
        "machines" -> "Add machine"
        else -> null
    }
    var globalMenuExpanded by remember { mutableStateOf(false) }
    var showThirdPartyLicenses by rememberSaveable { mutableStateOf(false) }
    var showFeedbackNotice by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(traceScreen) {
        facilitatorA11yTrace.record(traceScreen, TraceEvent.SCREEN_SHOWN)
    }
    val context = LocalContext.current
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            runCatching {
                val requirePassword = passwordProtectedExport || includeSoftwareKeys
                val password = if (requirePassword) exportPassword.toCharArray() else null
                try {
                    context.contentResolver.openOutputStream(uri)?.use {
                        it.write(controller.exportConfig(password, includeSoftwareKeys))
                    }
                        ?: error("Could not write the configuration file.")
                } finally {
                    password?.fill('\u0000')
                }
            }.onSuccess {
                controller.setNotice(
                    if (includeSoftwareKeys) "Password-protected config exported with software keys."
                    else "Configuration exported without private keys.",
                )
            }
                .onFailure { configError = it.message ?: "Could not export configuration." }
        }
        exportPassword = ""
        passwordProtectedExport = false
        includeSoftwareKeys = false
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    require(total <= 1_048_576) { "Configuration must be smaller than 1 MB." }
                    output.write(buffer, 0, count)
                }
                output.toByteArray()
            }
                ?: error("Could not read the configuration file.")
        }.onSuccess { bytes ->
            runCatching {
                pendingConfig = bytes
                if (EnrollmentConfigCodec.requiresPassword(bytes)) passwordPrompt = true
                else configPreviews = controller.previewConfig(bytes)
            }.onFailure { configError = it.message ?: "Could not read configuration." }
        }.onFailure { configError = it.message ?: "Could not read configuration." }
    }
    val clipboard = LocalClipboardManager.current

    Column(
        Modifier.fillMaxSize().safeDrawingPadding().onPreviewKeyEvent { event ->
            if (event.nativeKeyEvent.action == AndroidKeyEvent.ACTION_UP) {
                when (event.nativeKeyEvent.keyCode) {
                    AndroidKeyEvent.KEYCODE_TAB -> facilitatorA11yTrace.record(traceScreen, TraceEvent.KEY_TAB)
                    AndroidKeyEvent.KEYCODE_ENTER -> facilitatorA11yTrace.record(traceScreen, TraceEvent.KEY_ENTER)
                    AndroidKeyEvent.KEYCODE_BACK -> facilitatorA11yTrace.record(traceScreen, TraceEvent.KEY_BACK)
                }
            }
            false
        },
    ) {
        Surface(
            color = if (themeMode == AppThemeMode.AMOLED) Color.Black else Color(0xFF0061BC),
            contentColor = Color.White,
        ) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 58.dp).padding(start = 16.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Glyph(Mark.Brand, size = 30.dp)
                Column(Modifier.weight(1f)) {
                    Text("007droid", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        when (selectedPage) {
                            "machines" -> "Machines"
                            "activity" -> "Activity"
                            else -> "SSH keys"
                        },
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                IconButton(
                    onClick = { globalMenuExpanded = true },
                    modifier =
                        Modifier.traceFocus(facilitatorA11yTrace, traceScreen, TraceFocus.GLOBAL_MENU)
                            .size(48.dp)
                            .semantics { contentDescription = "Global menu" },
                ) {
                    Text(
                        "⋮",
                        Modifier.clearAndSetSemantics {},
                        style = MaterialTheme.typography.headlineSmall,
                    )
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    .padding(
                        start = 14.dp,
                        top = 12.dp,
                        end = 14.dp,
                        bottom = if (selectedPage == "activity") 12.dp else 88.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (selectedPage) {
                    "machines" -> {
                        PageIntro("Machines", "Manage trusted workstation tunnels and their allowed signing keys.")
                        Panel {
                            CardTitle(Mark.Laptop, "Workstations", MaterialTheme.colorScheme.primary)
                            if (workstations.isEmpty()) {
                                Text("Add server A and configure its remote agent socket path.")
                            }
                            workstations.forEach { workstation ->
                                WorkstationRow(
                                    workstation,
                                    keys,
                                    isConnected = controller.connectedWorkstationId == workstation.id,
                                    isConnecting = controller.connectingWorkstationId == workstation.id,
                                    status = controller.status,
                                    onAllow = { keyId, allow ->
                                        if (allow) {
                                            workstation.allowedKeyIds.filter { it != keyId }
                                                .forEach { controller.updateAllowed(workstation.id, it, false) }
                                        }
                                        controller.updateAllowed(workstation.id, keyId, allow)
                                    },
                                    onConnect = { controller.connect(workstation.id) },
                                    onDisconnect = controller::disconnect,
                                    onCopy = { clipboard.setText(AnnotatedString(workstation.publicLine)) },
                                    onCopyAgentVariable = {
                                        clipboard.setText(AnnotatedString("export SSH_AUTH_SOCK=${workstation.agentSocketPath().shellQuote()}"))
                                    },
                                    onManageKeyBindings = { editingKeyBindings = it },
                                    onAddKey = {
                                        addKeyForWorkstationId = workstation.id
                                        addKey = true
                                    },
                                    onRemove = { removeWorkstation = workstation },
                                )
                            }
                        }
                        Panel {
                            Text(controller.status, style = MaterialTheme.typography.bodyMedium)
                            if (controller.cleanupPending) {
                                Button(
                                    onClick = controller::retryKeyCleanup,
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) { Text("Retry Keystore cleanup") }
                            }
                        }
                    }
                    "activity" -> {
                        PageIntro("Activity", "Recent enrollment, setup, and connection events.")
                        Panel {
                            CardTitle(Mark.Clock, "Recent activity", MaterialTheme.colorScheme.primary)
                            if (controller.activityLog.isEmpty()) {
                                Text("No activity yet. Key and machine changes will appear here.")
                            } else {
                                controller.activityLog.forEach { event ->
                                    Column(
                                        Modifier.fillMaxWidth().padding(vertical = 7.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Text(
                                            DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                                                .format(Date(event.timestampMillis)),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(event.message, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        PageIntro("SSH keys", "Your signing identities and the destinations they are pinned to.")
                        Panel {
                            CardTitle(Mark.Key, "Signing keys", MaterialTheme.colorScheme.primary)
                            Text(
                                "Keystore keys are non-exportable. Software keys are encrypted at rest; including them in a config requires a password.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall,
                            )
                            NistCryptoGuidanceNotice(NistCryptoGuidance.SIGNING_KEYS) {
                                externalLinkError = "Could not open the NIST cryptography timeline."
                            }
                            if (keys.isEmpty()) Text("No signing keys enrolled yet.")
                            keys.forEach { key ->
                                KeyRow(
                                    key,
                                    facilitatorA11yTrace = facilitatorA11yTrace,
                                    onCopy = { clipboard.setText(AnnotatedString(key.publicLine)) },
                                    onManageBindings = { editingKeyBindings = key },
                                    onDelete = { deleteKey = key },
                                )
                            }
                        }
                        if (controller.cleanupPending) {
                            Panel {
                                Text("A deleted Keystore key still needs cleanup.")
                                Button(
                                    onClick = controller::retryKeyCleanup,
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) { Text("Retry Keystore cleanup") }
                            }
                        }
                    }
                }
            }
            if (addActionLabel != null) {
                FloatingActionButton(
                    onClick = {
                        if (selectedPage == "keys") addKey = true
                        else addWorkstation = true
                    },
                modifier = Modifier.traceFocus(facilitatorA11yTrace, traceScreen, TraceFocus.ADD_ACTION)
                    .align(Alignment.BottomEnd).padding(16.dp)
                    .semantics { contentDescription = addActionLabel },
                ) {
                    Glyph(Mark.Add, size = 24.dp)
                }
            }
        }
        NavigationBar(containerColor = MaterialTheme.colorScheme.background) {
            listOf(
                Triple("keys", "SSH keys", Mark.Key),
                Triple("machines", "Machines", Mark.Laptop),
                Triple("activity", "Activity", Mark.Clock),
            ).forEach { (page, label, mark) ->
                NavigationBarItem(
                    selected = selectedPage == page,
                    onClick = { selectedPage = page },
                    modifier =
                        Modifier.traceFocus(
                            facilitatorA11yTrace,
                            traceScreen,
                            when (page) {
                                "machines" -> TraceFocus.TAB_MACHINES
                                "activity" -> TraceFocus.TAB_ACTIVITY
                                else -> TraceFocus.TAB_KEYS
                            },
                        ),
                    icon = { Glyph(mark, size = 22.dp) },
                    label = { Text(label) },
                )
            }
        }
    }

    if (globalMenuExpanded) {
        AlertDialog(
            onDismissRequest = { globalMenuExpanded = false },
            title = {
                Text(
                    "Global menu",
                    Modifier.semantics {
                        contentDescription = "Global menu. Import or export configuration, or choose a color scheme."
                    },
                )
            },
            text = {
                Column(
                    Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    TextButton(
                        onClick = {
                            globalMenuExpanded = false
                            importLauncher.launch(arrayOf("application/json", "text/*"))
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) { Text("Import configuration") }
                    TextButton(
                        onClick = {
                            globalMenuExpanded = false
                            exportPrompt = true
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) { Text("Export configuration") }
                    TextButton(
                        onClick = {
                            globalMenuExpanded = false
                            showThirdPartyLicenses = true
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) { Text("Third-party licences") }
                    TextButton(
                        onClick = {
                            globalMenuExpanded = false
                            launchExternalUri(context, documentationUri()) {
                                externalLinkError = "Could not open the 007droid documentation."
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) { Text("Documentation") }
                    TextButton(
                        onClick = {
                            globalMenuExpanded = false
                            showFeedbackNotice = true
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) { Text("Report feedback") }
                    Text(
                        "Color scheme",
                        Modifier.padding(top = 8.dp).semantics { heading() },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelMedium,
                    )
                    listOf(
                        AppThemeMode.SYSTEM,
                        AppThemeMode.LIGHT,
                        AppThemeMode.DARK,
                        AppThemeMode.AMOLED,
                    ).forEach { mode ->
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                .selectable(
                                    selected = themeMode == mode,
                                    role = Role.RadioButton,
                                    onClick = {
                                        onThemeModeChange(mode)
                                        globalMenuExpanded = false
                                    },
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            RadioButton(selected = themeMode == mode, onClick = null)
                            Text("${mode.label} color scheme")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { globalMenuExpanded = false }) { Text("Close menu") }
            },
        )
    }
    if (showThirdPartyLicenses) {
        ThirdPartyLicensesDialog(onDismiss = { showThirdPartyLicenses = false })
    }
    if (showFeedbackNotice) {
        AlertDialog(
            onDismissRequest = { showFeedbackNotice = false },
            title = { Text("Report feedback") },
            text = {
                Text(
                    "The app will open a GitHub issue form with only the installed app version prefilled. " +
                        "It will not attach device identifiers, keys, hostnames, or logs. GitHub requires sign-in to submit an issue and may associate it with your account.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showFeedbackNotice = false
                        launchExternalUri(context, feedbackIssueUri(BuildConfig.VERSION_NAME)) {
                            externalLinkError = "Could not open the GitHub feedback form."
                        }
                    },
                ) { Text("Continue to GitHub") }
            },
            dismissButton = {
                TextButton(onClick = { showFeedbackNotice = false }) { Text("Cancel") }
            },
        )
    }
    if (addKey) AddKeyDialog(
        onDismiss = {
            addKey = false
            addKeyForWorkstationId = null
        },
        onSave = { name, host, user, pin, exportable, unbound ->
            val created =
                if (unbound) {
                    controller.addUnboundKey(name, exportable)
                } else {
                    controller.addKey(name, host, user, pin, exportable)
                }
            addKeyForWorkstationId?.let { workstationId ->
                val workstation = workstations.firstOrNull { it.id == workstationId }
                if (workstation?.allowedKeyIds.isNullOrEmpty()) {
                    controller.updateAllowed(workstationId, created.id, true)
                }
            }
            addKey = false
            addKeyForWorkstationId = null
        },
        onExternalLinkFailure = { externalLinkError = "Could not open the NIST cryptography timeline." },
    )
    editingKeyBindings?.let { key ->
        KeyBindingsDialog(
            key = keys.firstOrNull { it.id == key.id } ?: key,
            onDismiss = { editingKeyBindings = null },
            onUpdate = { bindings -> controller.updateKeyBindings(key.id, bindings) },
        )
    }
    if (addWorkstation) AddWorkstationDialog(
        onDismiss = { addWorkstation = false },
        onSave = { name, endpoint, user, socket, pin ->
            controller.addWorkstation(name, endpoint, user, socket, pin)
            addWorkstation = false
        },
        onExternalLinkFailure = { externalLinkError = "Could not open the NIST cryptography timeline." },
    )
    deleteKey?.let { key ->
        LaunchedEffect(key.id) {
            facilitatorA11yTrace.record(TraceScreen.KEY_DELETE_DIALOG, TraceEvent.DIALOG_SHOWN)
        }
        AlertDialog(
            modifier =
                Modifier.onPreviewKeyEvent { event ->
                    if (event.nativeKeyEvent.action == AndroidKeyEvent.ACTION_UP) {
                        when (event.nativeKeyEvent.keyCode) {
                            AndroidKeyEvent.KEYCODE_TAB ->
                                facilitatorA11yTrace.record(
                                    TraceScreen.KEY_DELETE_DIALOG,
                                    TraceEvent.KEY_TAB,
                                )
                            AndroidKeyEvent.KEYCODE_ENTER ->
                                facilitatorA11yTrace.record(
                                    TraceScreen.KEY_DELETE_DIALOG,
                                    TraceEvent.KEY_ENTER,
                                )
                        }
                    }
                    false
                },
            properties =
                DialogProperties(
                    dismissOnBackPress = true,
                    dismissOnClickOutside = false,
                ),
            onDismissRequest = {
                facilitatorA11yTrace.record(TraceScreen.KEY_DELETE_DIALOG, TraceEvent.KEY_BACK)
                facilitatorA11yTrace.record(TraceScreen.KEY_DELETE_DIALOG, TraceEvent.DIALOG_DISMISSED)
                deleteKey = null
            },
            title = { Text("Delete ${key.name}?") },
            text = {
                DialogExplanation(
                    "This removes the key from this device and cancels its pending approvals. Remove its public key from destination accounts separately. Existing SSH sessions are unaffected.",
                )
            },
            confirmButton = {
                TextButton(
                    modifier =
                        Modifier.traceFocus(
                            facilitatorA11yTrace,
                            TraceScreen.KEY_DELETE_DIALOG,
                            TraceFocus.DELETE_CONFIRM,
                        ),
                    onClick = {
                        facilitatorA11yTrace.record(TraceScreen.KEY_DELETE_DIALOG, TraceEvent.DELETE_CONFIRMED)
                        controller.removeKey(key.id)
                        deleteKey = null
                    },
                ) {
                    Text("Delete key ${key.name}")
                }
            },
            dismissButton = {
                TextButton(
                    modifier =
                        Modifier.traceFocus(
                            facilitatorA11yTrace,
                            TraceScreen.KEY_DELETE_DIALOG,
                            TraceFocus.DELETE_CANCEL,
                        ),
                    onClick = {
                        facilitatorA11yTrace.record(TraceScreen.KEY_DELETE_DIALOG, TraceEvent.DIALOG_DISMISSED)
                        deleteKey = null
                    },
                ) { Text("Keep key") }
            },
        )
    }
    removeWorkstation?.let { workstation ->
        AlertDialog(
            onDismissRequest = { removeWorkstation = null },
            title = { Text("Remove ${workstation.name}?") },
            text = {
                DialogExplanation(
                    "This disconnects the tunnel, cancels a pending approval, and removes the transport key from this device. It does not remove public keys from the server.",
                )
            },
            confirmButton = {
                TextButton(onClick = { controller.removeWorkstation(workstation.id); removeWorkstation = null }) {
                    Text("Remove ${workstation.name}")
                }
            },
            dismissButton = { TextButton(onClick = { removeWorkstation = null }) { Text("Cancel") } },
        )
    }
    if (exportPrompt) {
        AlertDialog(
            onDismissRequest = {
                exportPrompt = false
                exportPassword = ""
                passwordProtectedExport = false
                includeSoftwareKeys = false
            },
            title = { Text("Export configuration") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Keystore-only private keys and aliases never leave this device.")
                    if (controller.hasSoftwareKeys) {
                        LabeledSwitchRow(
                            "Include software private keys",
                            includeSoftwareKeys,
                            {
                                includeSoftwareKeys = it
                                if (it) passwordProtectedExport = true
                            },
                        )
                    }
                    if (!includeSoftwareKeys) {
                        LabeledSwitchRow(
                            "Password-protect JSON metadata",
                            passwordProtectedExport,
                            { passwordProtectedExport = it },
                        )
                    }
                    if (passwordProtectedExport || includeSoftwareKeys) {
                        Field("Password (8+ characters)", exportPassword, { exportPassword = it }, secret = true)
                    }
                    configError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !(passwordProtectedExport || includeSoftwareKeys) || exportPassword.length >= 8,
                    onClick = {
                        exportPrompt = false
                        exportLauncher.launch("007droid-enrollment.json")
                    },
                ) { Text("Save JSON") }
            },
            dismissButton = {
                TextButton(onClick = {
                    exportPrompt = false
                    exportPassword = ""
                    passwordProtectedExport = false
                    includeSoftwareKeys = false
                }) { Text("Cancel") }
            },
        )
    }
    if (passwordPrompt) {
        AlertDialog(
            onDismissRequest = { passwordPrompt = false; importPassword = ""; pendingConfig = null },
            title = { Text("Unlock configuration") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("The password protects configuration metadata only, not private keys.")
                    Field("Configuration password", importPassword, { importPassword = it }, secret = true)
                    configError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    runCatching {
                        val bytes = checkNotNull(pendingConfig)
                        configPreviews = controller.previewConfig(bytes, importPassword.toCharArray())
                        passwordPrompt = false
                    }.onFailure { configError = it.message ?: "Could not unlock configuration." }
                }) { Text("Continue") }
            },
            dismissButton = { TextButton(onClick = { passwordPrompt = false; importPassword = ""; pendingConfig = null }) { Text("Cancel") } },
        )
    }
    configPreviews?.let { previews ->
        var confirmed by remember(previews) { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { configPreviews = null; pendingConfig = null; importPassword = "" },
            title = { Text("Review imported pins") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Import creates fresh Keystore keys and may restore encrypted software keys. Keystore aliases never transfer. Compare every fingerprint with a trusted source.")
                    previews.forEach { item ->
                        Text("${item.type}: ${item.username}@${item.host}\n${item.fingerprint}",
                            fontWeight = FontWeight.SemiBold)
                    }
                    LabeledCheckboxRow(
                        "I verified every listed fingerprint",
                        confirmed,
                        { confirmed = it },
                    )
                    configError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(enabled = confirmed, onClick = {
                    runCatching {
                        controller.importConfig(
                            checkNotNull(pendingConfig),
                            importPassword.takeIf { it.isNotEmpty() }?.toCharArray(),
                        )
                        configPreviews = null
                        pendingConfig = null
                        importPassword = ""
                        configError = null
                    }.onFailure { configError = it.message ?: "Could not import configuration." }
                }) { Text("Import and generate keys") }
            },
            dismissButton = {
                TextButton(onClick = { configPreviews = null; pendingConfig = null; importPassword = "" }) {
                    Text("Cancel")
                }
            },
        )
    }
    configError?.let { error ->
        if (!exportPrompt && !passwordPrompt && configPreviews == null) {
            AlertDialog(
                onDismissRequest = { configError = null },
                title = { Text("Configuration error") },
                text = { Text(error) },
                confirmButton = { TextButton(onClick = { configError = null }) { Text("OK") } },
            )
        }
    }
    ExternalLinkErrorDialog(
        error = externalLinkError,
        onDismiss = { externalLinkError = null },
    )
}

@Composable
internal fun ExternalLinkErrorDialog(
    error: String?,
    onDismiss: () -> Unit,
) {
    if (error != null) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Could not open link") },
            text = { Text(error) },
            confirmButton = { TextButton(onClick = onDismiss) { Text("OK") } },
        )
    }
}

/** Presents a pending remote key upload and submits the user's decision for that request. */
@Composable
internal fun RemoteKeyImportPrompt(
    request: PendingRemoteKeyImport,
    decide: (Long, Boolean) -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().safeDrawingPadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Add SSH key", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Panel {
            CardTitle(Mark.Key, "Remote ssh-add request", MaterialTheme.colorScheme.primary)
            Text("Key comment: ${request.comment}", fontWeight = FontWeight.SemiBold)
            Text("Public-key fingerprint: ${request.fingerprint}")
            Text("Requested through workstation: ${request.workstationName}")
            Text("Selected key profile destination policy: ${request.destination.username.ifBlank { "Any username" }} @ ${request.destination.host}")
            Text("Live verified destination host-key fingerprint: ${request.destination.fingerprint}")
        }
        Panel {
            Text(
                "The private key was sent to this phone over the pinned SSH tunnel. If accepted, it will be stored as an exportable software key encrypted at rest with an Android Keystore wrapping key. It is not hardware-backed and will not be allowed on any workstation until you select it on Home.",
            )
        }
        Text("Only accept a key upload you started from this workstation.")
        Button(
            onClick = { decide(request.id, true) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        ) { Text("Save software key") }
        OutlinedButton(
            onClick = { decide(request.id, false) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        ) { Text("Deny key upload") }
    }
}

/** Records only a categorical token when focus enters; it does not report focus exits or UI text. */
private fun Modifier.traceFocus(
    trace: FacilitatorA11yTrace,
    screen: TraceScreen,
    token: TraceFocus,
): Modifier =
    onFocusChanged { state ->
        if (state.isFocused) trace.record(screen, TraceEvent.FOCUS_ENTERED, token)
    }

@Composable
private fun PageIntro(title: String, description: String) {
    Column(
        Modifier.testTag("page-pane").semantics { paneTitle = title },
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            title,
            Modifier.testTag("page-heading").semantics { heading() },
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        Text(description, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun KeyRow(
    key: EnrolledKey,
    facilitatorA11yTrace: FacilitatorA11yTrace,
    onCopy: () -> Unit,
    onManageBindings: () -> Unit,
    onDelete: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .traceFocus(facilitatorA11yTrace, TraceScreen.KEYS, TraceFocus.KEY_ROW)
                .combinedClickable(
                    onClick = {
                        menu = !menu
                        facilitatorA11yTrace.record(
                            TraceScreen.KEYS,
                            if (menu) TraceEvent.KEY_ACTIONS_EXPANDED else TraceEvent.KEY_ACTIONS_COLLAPSED,
                        )
                    },
                    onLongClick = onCopy,
                    role = Role.Button,
                    onClickLabel = if (menu) "Hide actions for ${key.name}" else "Show actions for ${key.name}",
                    onLongClickLabel = "Copy public key for ${key.name}",
                )
                .semantics {
                    stateDescription = if (menu) "Actions expanded" else "Actions collapsed"
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Glyph(Mark.Key, MaterialTheme.colorScheme.primary, 24.dp)
            Column(Modifier.weight(1f)) {
                Text(key.name, fontWeight = FontWeight.Bold)
                Text(key.destinationSummary(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    when (key.storage) {
                        KeyStorage.KEYSTORE -> "Keystore · non-exportable"
                        KeyStorage.SOFTWARE -> when (key.origin) {
                            KeyOrigin.REMOTE_SSH_ADD -> "Software · added by remote ssh-add"
                            else -> "Software · exportable, encrypted at rest"
                        }
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                Text(
                    "⋮",
                    Modifier.clearAndSetSemantics {},
                    style = MaterialTheme.typography.titleLarge,
                )
            }
        }
        if (menu) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    modifier =
                        Modifier.traceFocus(facilitatorA11yTrace, TraceScreen.KEYS, TraceFocus.KEY_COPY)
                            .fillMaxWidth().heightIn(min = 48.dp),
                    onClick = {
                        facilitatorA11yTrace.record(TraceScreen.KEYS, TraceEvent.KEY_ACTION_ACTIVATED, TraceFocus.KEY_COPY)
                        menu = false
                        onCopy()
                    },
                ) { Text("Copy public key for ${key.name}") }
                TextButton(
                    modifier =
                        Modifier.traceFocus(facilitatorA11yTrace, TraceScreen.KEYS, TraceFocus.KEY_BINDINGS)
                            .fillMaxWidth().heightIn(min = 48.dp),
                    onClick = {
                        facilitatorA11yTrace.record(
                            TraceScreen.KEYS,
                            TraceEvent.KEY_ACTION_ACTIVATED,
                            TraceFocus.KEY_BINDINGS,
                        )
                        menu = false
                        onManageBindings()
                    },
                ) { Text("Manage destination bindings for ${key.name}") }
                TextButton(
                    modifier =
                        Modifier.traceFocus(facilitatorA11yTrace, TraceScreen.KEYS, TraceFocus.KEY_DELETE)
                            .fillMaxWidth().heightIn(min = 48.dp),
                    onClick = {
                        facilitatorA11yTrace.record(TraceScreen.KEYS, TraceEvent.KEY_ACTION_ACTIVATED, TraceFocus.KEY_DELETE)
                        menu = false
                        onDelete()
                    },
                ) { Text("Delete key ${key.name}") }
            }
        }
        Text("Install this public key on the destination server:",
            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        Text("Add it to the destination account’s ~/.ssh/authorized_keys (restrict is recommended).",
            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        Text(key.bindingSummary(), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        Text(key.publicLine, style = MaterialTheme.typography.bodySmall)
        TextButton(onClick = onCopy) { Text("Copy signing public key for ${key.name}") }
    }
}

@Composable
private fun WorkstationRow(
    workstation: EnrolledWorkstation,
    keys: List<EnrolledKey>,
    isConnected: Boolean,
    isConnecting: Boolean,
    status: String,
    onAllow: (String, Boolean) -> Unit,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onCopy: () -> Unit,
    onCopyAgentVariable: () -> Unit,
    onManageKeyBindings: (EnrolledKey) -> Unit,
    onAddKey: () -> Unit,
    onRemove: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            Modifier.fillMaxWidth().combinedClickable(
                onClick = { menu = !menu },
                onLongClick = { menu = true },
                role = Role.Button,
                onClickLabel = if (menu) "Hide actions for ${workstation.name}" else "Show actions for ${workstation.name}",
                onLongClickLabel = "Show actions for ${workstation.name}",
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Glyph(Mark.Laptop, MaterialTheme.colorScheme.primary, 24.dp)
            Column(Modifier.weight(1f)) {
                Text(workstation.name, fontWeight = FontWeight.Bold)
                Text("${workstation.username}@${workstation.host}:${workstation.port}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Remote agent socket: ${workstation.agentSocketPath()}${if (workstation.socket.isBlank()) " (OpenSSH 10.1+ agent directory)" else ""}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                Text(
                    when {
                        isConnected -> "Connected · socket mount active"
                        isConnecting -> "Connecting · verifying pin and mounting socket"
                        else -> "Disconnected · host key pinned"
                    },
                    color = if (isConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(
                onClick = { menu = !menu },
                modifier = Modifier.size(48.dp).semantics {
                    contentDescription = "Actions for ${workstation.name}"
                    stateDescription = if (menu) "Actions expanded" else "Actions collapsed"
                },
            ) {
                Text(
                    "⋮",
                    Modifier.clearAndSetSemantics {},
                    style = MaterialTheme.typography.titleLarge,
                )
            }
        }
        if (menu) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    enabled = !isConnecting,
                    onClick = { menu = false; if (isConnected) onDisconnect() else onConnect() },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) { Text(if (isConnected) "Disconnect ${workstation.name}" else "Connect ${workstation.name}") }
                TextButton(
                    onClick = { menu = false; onCopyAgentVariable() },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) { Text("Copy SSH_AUTH_SOCK assignment") }
                TextButton(
                    onClick = { menu = false; onCopy() },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) { Text("Copy transport public key for ${workstation.name}") }
                TextButton(
                    onClick = { menu = false; onRemove() },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) { Text("Remove workstation ${workstation.name}") }
            }
        }
        Text("Transport public key for the ${workstation.username} account on server A:",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Install in that account’s ~/.ssh/authorized_keys with restrict,port-forwarding. Server A must allow remote Unix-socket forwarding for this account.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(workstation.publicLine, style = MaterialTheme.typography.bodySmall)
        TextButton(onClick = onCopy) { Text("Copy transport public key for ${workstation.name}") }
        Text("Choose one signing key profile allowed through this socket:")
        keys.forEach { key ->
            LabeledCheckboxRow(
                "Allow ${key.name} (${key.destinationSummary()}) on ${workstation.name}",
                key.id in workstation.allowedKeyIds,
                { onAllow(key.id, it) },
            )
            TextButton(
                onClick = { onManageKeyBindings(key) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) { Text("Manage destinations for ${key.name}") }
        }
        TextButton(onClick = onAddKey, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text("Create key for ${workstation.name}")
        }
        workstation.allowedKeyIds.singleOrNull()?.let { id ->
            keys.firstOrNull { it.id == id }?.let { key ->
                Text("Keep 007droid running. Use the SSH_AUTH_SOCK assignment from this machine’s action menu with a destination listed for ${key.name}.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onConnect, enabled = !isConnected && !isConnecting, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(if (isConnecting) "Connecting…" else if (isConnected) "Connected" else "Connect")
            }
            if (isConnected || isConnecting) {
                OutlinedButton(onClick = onDisconnect, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(if (isConnecting) "Cancel" else "Disconnect")
                }
            }
        }
        Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun AddKeyDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Boolean, Boolean) -> Unit,
    onExternalLinkFailure: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var host by rememberSaveable { mutableStateOf("") }
    var port by rememberSaveable { mutableStateOf("22") }
    var username by rememberSaveable { mutableStateOf("") }
    var hostKey by rememberSaveable { mutableStateOf("") }
    var exportable by rememberSaveable { mutableStateOf(false) }
    var unbound by rememberSaveable { mutableStateOf(false) }
    val pin = remember(hostKey) { runCatching { EnrollmentStore.parseHostKey(hostKey) }.getOrNull() }
    var confirmed by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var discovering by remember { mutableStateOf(false) }
    var candidateKey by remember { mutableStateOf<String?>(null) }
    var candidateEndpoint by remember { mutableStateOf<Pair<String, Int>?>(null) }
    var candidateConfirmed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var discoveryGeneration by remember { mutableStateOf(0) }
    var discoveryJob by remember { mutableStateOf<Job?>(null) }
    fun cancelDiscovery() {
        discoveryGeneration += 1
        discoveryJob?.cancel()
        discoveryJob = null
        discovering = false
    }
    val dismissForm = {
        cancelDiscovery()
        onDismiss()
    }
    FullScreenFormDialog(
        title = "Add SSH key",
        onDismiss = { if (candidateKey == null) dismissForm() },
        actions = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (unbound) {
                    Text(
                        "No host or username restriction is stored. Approvals show the SSH session's fingerprint and username; the hostname is unverified.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FormActionRow(
                    cancelLabel = "Cancel",
                    onCancel = dismissForm,
                    primaryLabel = "Generate key",
                    primaryEnabled = unbound || (pin != null && confirmed),
                    onPrimary = {
                        runCatching { onSave(name, host, username, hostKey, exportable, unbound) }
                            .onFailure { error = it.message ?: "Invalid key details." }
                    },
                )
            }
        },
    ) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Field("Key name", name, { name = it })
                LabeledCheckboxRow(
                    "No destination bindings (unrestricted)",
                    unbound,
                    { unbound = it },
                )
                if (!unbound) {
                    Field("Destination host label (optional)", host, {
                        if (it != host) confirmed = false
                        host = it
                        error = null
                    }, enabled = !discovering)
                    Field("SSH port for host-key discovery", port, {
                        val updated = it.filter(Char::isDigit)
                        if (updated != port) confirmed = false
                        port = updated
                        error = null
                    }, enabled = !discovering)
                    Field("Destination SSH username (optional)", username, { username = it })
                    Field("Trusted destination host public key pin", hostKey, {
                        hostKey = it
                        confirmed = false
                    }, minLines = 2)
                    OutlinedButton(
                        enabled = !discovering && host.isNotBlank(),
                        onClick = {
                            val sshPort = port.toIntOrNull()
                            if (sshPort == null || sshPort !in 1..65535) {
                                error = "SSH port must be between 1 and 65535."
                            } else {
                                discovering = true
                                error = null
                                val request = ++discoveryGeneration
                                discoveryJob = scope.launch {
                                    val probedHost = host.trim()
                                    try {
                                        val discovered = HostKeyDiscovery.discover(probedHost, sshPort)
                                        if (request == discoveryGeneration) {
                                            candidateKey = discovered
                                            candidateEndpoint = probedHost to sshPort
                                            candidateConfirmed = false
                                        }
                                    } catch (cancelled: CancellationException) {
                                        throw cancelled
                                    } catch (failure: Exception) {
                                        if (request == discoveryGeneration) {
                                            error = failure.message ?: "Could not discover the SSH host key."
                                        }
                                    } finally {
                                        if (request == discoveryGeneration) {
                                            discovering = false
                                            discoveryJob = null
                                        }
                                    }
                                }
                            }
                        },
                    ) { Text(if (discovering) "Discovering…" else "Discover host key") }
                }
                LabeledCheckboxRow(
                    "Exportable software key (encrypted at rest)",
                    exportable,
                    { exportable = it },
                )
                if (!unbound) pin?.let {
                    Text("Verify this fingerprint out of band: ${it.fingerprint}",
                        fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    LabeledCheckboxRow(
                        "I verified this destination fingerprint",
                        confirmed,
                        { confirmed = it },
                    )
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                if (!unbound) {
                    Text("Blank host or username means wildcard. Host text is a label; the app enforces the pin and any specified username. Paste a trusted host key or discover it below. Discovery does not authenticate the server; verify its fingerprint independently.")
                    Text("Supported destination host keys: Ed25519, ECDSA P-256/P-384/P-521, or RSA. RSA keys below 2048 bits can be pinned for interoperability, but may not provide adequate cryptographic strength.")
                    NistCryptoGuidanceNotice(NistCryptoGuidance.HOST_KEYS, onExternalLinkFailure)
                }
        }
    }
    candidateKey?.let { candidate ->
        val candidatePin = remember(candidate) {
            runCatching { EnrollmentStore.parseHostKey(candidate) }.getOrNull()
        }
        AlertDialog(
            onDismissRequest = { candidateKey = null },
            title = { Text("Verify discovered host key") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("The key was received from the network and is not authenticated. Compare this fingerprint with a trusted source before accepting it:")
                    Text(candidatePin?.fingerprint ?: "Unsupported or invalid host key", fontWeight = FontWeight.Bold)
                    LabeledCheckboxRow(
                        "I independently verified this fingerprint",
                        candidateConfirmed,
                        { candidateConfirmed = it },
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = candidatePin != null && candidateConfirmed,
                    onClick = {
                        if (candidateEndpoint == (host.trim() to port.toIntOrNull())) {
                            hostKey = candidate
                            confirmed = true
                        } else {
                            error = "The hostname or SSH port changed. Discover the key again."
                        }
                        candidateKey = null
                    },
                ) { Text("Trust and save pin") }
            },
            dismissButton = { TextButton(onClick = { candidateKey = null }) { Text("Cancel") } },
        )
    }
}

/** Collects one pinned destination binding; removing the last existing binding makes the key unrestricted. */
@Composable
private fun KeyBindingsDialog(
    key: EnrolledKey,
    onDismiss: () -> Unit,
    onUpdate: (List<KeyDestinationBinding>) -> Unit,
) {
    var adding by rememberSaveable(key.id) { mutableStateOf(false) }
    var host by rememberSaveable(key.id) { mutableStateOf("") }
    var username by rememberSaveable(key.id) { mutableStateOf("") }
    var hostKey by rememberSaveable(key.id) { mutableStateOf("") }
    var confirmed by rememberSaveable(key.id, hostKey) { mutableStateOf(false) }
    var error by rememberSaveable(key.id) { mutableStateOf<String?>(null) }
    val pin = remember(hostKey) { runCatching { EnrollmentStore.parseHostKey(hostKey) }.getOrNull() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Destinations for ${key.name}") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Each row pins a server host key. Blank host or username means wildcard. Host text is a display label: SSH agent host-bound authentication proves the key and username, not the DNS hostname.")
                if (key.hostBindings.isEmpty()) {
                    Text("No bindings: any destination key and username are allowed. Approval still shows the live host-key fingerprint.")
                }
                key.hostBindings.forEach { binding ->
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            "${binding.username.ifBlank { "Any username" }} @ ${binding.host.ifBlank { "Any host" }}",
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            runCatching { EnrollmentStore.parseStoredHostKey(binding.hostKey).fingerprint }
                                .getOrDefault("Invalid pin"),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        TextButton(
                            onClick = { onUpdate(key.hostBindings - binding) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            Text(
                                if (key.hostBindings.size == 1) {
                                    "Remove final binding and make key unrestricted"
                                } else {
                                    "Remove ${binding.host.ifBlank { "wildcard host" }} binding"
                                },
                            )
                        }
                    }
                }
                if (adding) {
                    Field("Host label (optional; blank = any host)", host, { host = it })
                    Field("SSH username (optional; blank = any username)", username, { username = it })
                    Field("Trusted SSH host public key pin", hostKey, {
                        hostKey = it
                        confirmed = false
                    }, minLines = 2)
                    pin?.let {
                        Text("Verify this fingerprint out of band: ${it.fingerprint}", fontWeight = FontWeight.Bold)
                        LabeledCheckboxRow(
                            "I verified this destination fingerprint",
                            confirmed,
                            { confirmed = it },
                        )
                    }
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                TextButton(
                    onClick = {
                        adding = true
                        error = null
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) { Text("Add pinned destination") }
            }
        },
        confirmButton = {
            TextButton(
                enabled = adding && pin != null && confirmed,
                onClick = {
                    val binding = KeyDestinationBinding(host.trim(), username.trim(), Base64.toBase64String(pin!!.blob))
                    runCatching { onUpdate(key.hostBindings + binding) }
                        .onSuccess { onDismiss() }
                        .onFailure { error = it.message ?: "Invalid destination binding." }
                },
            ) { Text("Save binding") }
        },
        dismissButton = {
            TextButton(onClick = if (adding) {
                { adding = false; host = ""; username = ""; hostKey = ""; confirmed = false; error = null }
            } else {
                onDismiss
            }) { Text(if (adding) "Back" else "Done") }
        },
    )
}

/**
 * Collects workstation details and treats a discovered host key as untrusted until independently confirmed.
 *
 * Dismissing the form cancels any in-flight discovery.
 */
@Composable
internal fun AddWorkstationDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit,
    onExternalLinkFailure: () -> Unit = {},
    discoverHostKey: suspend (String, Int) -> String = { host, port ->
        HostKeyDiscovery.discover(host, port)
    },
) {
    var name by rememberSaveable { mutableStateOf("") }
    var endpoint by rememberSaveable { mutableStateOf("") }
    var username by rememberSaveable { mutableStateOf("") }
    var socket by rememberSaveable { mutableStateOf("") }
    var hostKey by rememberSaveable { mutableStateOf("") }
    val pin = remember(hostKey) { runCatching { EnrollmentStore.parseHostKey(hostKey) }.getOrNull() }
    var confirmed by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var discovering by remember { mutableStateOf(false) }
    var candidateKey by remember { mutableStateOf<String?>(null) }
    var candidateEndpoint by remember { mutableStateOf<Pair<String, Int>?>(null) }
    var candidateConfirmed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var discoveryGeneration by remember { mutableStateOf(0) }
    var discoveryJob by remember { mutableStateOf<Job?>(null) }
    fun cancelDiscovery() {
        discoveryGeneration += 1
        discoveryJob?.cancel()
        discoveryJob = null
        discovering = false
    }
    val dismissForm = {
        cancelDiscovery()
        onDismiss()
    }
    FullScreenFormDialog(
        title = "Add remote connection",
        onDismiss = { if (candidateKey == null) dismissForm() },
        actions = {
            FormActionRow(
                cancelLabel = "Cancel",
                onCancel = dismissForm,
                primaryLabel = "Save workstation",
                primaryEnabled = pin != null && confirmed,
                onPrimary = {
                    runCatching { onSave(name, endpoint, username, socket, hostKey) }
                        .onFailure { error = it.message ?: "Invalid workstation details." }
                },
            )
        },
    ) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Field("Workstation name", name, { name = it })
                Field("Hostname or IP:port", endpoint, {
                    if (it != endpoint) confirmed = false
                    endpoint = it
                    error = null
                })
                Field("Username", username, { username = it })
                Field("Remote agent socket path on workstation A (optional)", socket, { socket = it })
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Host key", style = MaterialTheme.typography.labelLarge)
                    OutlinedButton(
                        modifier = Modifier.semantics {
                            contentDescription = "Retrieve workstation host key"
                        },
                        enabled = !discovering && endpoint.isNotBlank(),
                        onClick = {
                            val parsed = runCatching { parseSshEndpoint(endpoint) }
                            if (parsed.isFailure) {
                                error = parsed.exceptionOrNull()?.message ?: "Invalid SSH endpoint."
                            } else {
                                val (probeHost, probePort) = parsed.getOrThrow()
                                discovering = true
                                error = null
                                val request = ++discoveryGeneration
                                discoveryJob = scope.launch {
                                    try {
                                        val discovered = discoverHostKey(probeHost, probePort)
                                        if (request == discoveryGeneration) {
                                            candidateKey = discovered
                                            candidateEndpoint = probeHost to probePort
                                            candidateConfirmed = false
                                        }
                                    } catch (cancelled: CancellationException) {
                                        throw cancelled
                                    } catch (failure: Exception) {
                                        if (request == discoveryGeneration) {
                                            error = failure.message ?: "Could not discover the workstation host key."
                                        }
                                    } finally {
                                        if (request == discoveryGeneration) {
                                            discovering = false
                                            discoveryJob = null
                                        }
                                    }
                                }
                            }
                        },
                    ) { Text(if (discovering) "Retrieving…" else "Retrieve") }
                }
                Field("Paste public key", hostKey, {
                    if (it != hostKey) confirmed = false
                    hostKey = it
                }, minLines = 2)
                NistCryptoGuidanceNotice(NistCryptoGuidance.HOST_KEYS, onExternalLinkFailure)
                pin?.let {
                    Text("Verify this fingerprint out of band: ${it.fingerprint}",
                        fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    LabeledCheckboxRow(
                        "I verified this workstation fingerprint",
                        confirmed,
                        { confirmed = it },
                    )
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Text("Leave blank to use a unique socket under /home/<username>/.ssh/agent, following OpenSSH 10.1+’s default agent directory. Adjust it for nonstandard home directories. The parent directory must be private.")
                Text("The remote socket path must be absolute and available to the account that runs ssh from server A. Verify the SHA-256 host fingerprint out of band before connecting.")
                Text("On A, create a private parent directory (mode 0700), authorize the transport key with restrict,port-forwarding, and enable AllowStreamLocalForwarding remote. Keep 007droid running while the socket is in use; there is no background tunnel service yet. A stale socket is never removed by the app; clear only this profile’s socket after confirming no tunnel owns it. StreamLocalBindUnlink yes is an optional server policy for reconnecting at the reserved path.")
        }
    }
    candidateKey?.let { candidate ->
        val candidatePin = remember(candidate) {
            runCatching { EnrollmentStore.parseHostKey(candidate) }.getOrNull()
        }
        AlertDialog(
            onDismissRequest = { candidateKey = null },
            title = { Text("Verify discovered host key") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("The key was received from the network and is not authenticated. Compare this fingerprint with a trusted source before accepting it:")
                    Text(candidatePin?.fingerprint ?: "Unsupported or invalid host key", fontWeight = FontWeight.Bold)
                    LabeledCheckboxRow(
                        "I independently verified this fingerprint",
                        candidateConfirmed,
                        { candidateConfirmed = it },
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = candidatePin != null && candidateConfirmed,
                    onClick = {
                        val currentEndpoint = runCatching { parseSshEndpoint(endpoint) }.getOrNull()
                        if (currentEndpoint == candidateEndpoint) {
                            hostKey = candidate
                            confirmed = true
                        } else {
                            error = "The hostname or SSH port changed. Retrieve the key again."
                        }
                        candidateKey = null
                    },
                ) { Text("Trust and save pin") }
            },
            dismissButton = { TextButton(onClick = { candidateKey = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun FullScreenFormDialog(
    title: String,
    onDismiss: () -> Unit,
    actions: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }
        Surface(Modifier.fillMaxSize().safeDrawingPadding()) {
            Column(Modifier.fillMaxSize().imePadding()) {
                Column(Modifier.fillMaxSize().testTag("enrollment-form-content")) {
                    Text(
                        title,
                        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp)
                            .semantics { heading() },
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp)) {
                        content()
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Column {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                                actions()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FormActionRow(
    cancelLabel: String,
    onCancel: () -> Unit,
    primaryLabel: String,
    primaryEnabled: Boolean,
    onPrimary: () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        TextButton(onClick = onCancel) { Text(cancelLabel) }
        TextButton(enabled = primaryEnabled, onClick = onPrimary) { Text(primaryLabel) }
    }
}

@Composable
internal fun DialogExplanation(text: String) {
    Text(
        text,
        Modifier.fillMaxWidth().focusable(),
        style = MaterialTheme.typography.bodyMedium,
    )
}

private fun EnrolledKey.destinationSummary(): String =
    hostBindings.takeIf { it.isNotEmpty() }?.joinToString(", ") { binding ->
        "${binding.username.ifBlank { "*" }}@${binding.host.ifBlank { "*" }}"
    } ?: "Any destination (unrestricted)"

private fun EnrolledKey.bindingSummary(): String =
    if (hostBindings.isEmpty()) {
        "No destination bindings: unrestricted; each approval shows the live host-key fingerprint."
    } else {
        hostBindings.joinToString("; ") { binding ->
            "${binding.username.ifBlank { "any user" }} @ ${binding.host.ifBlank { "any host" }}"
        }
    }

private fun String.shellQuote(): String = "'${replace("'", "'\"'\"'")}'"

@Composable
private fun LabeledCheckboxRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Text(label)
    }
}

@Composable
private fun LabeledSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Switch(checked = checked, onCheckedChange = null)
        Text(label)
    }
}

@Composable
private fun Field(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    minLines: Int = 1,
    secret: Boolean = false,
    enabled: Boolean = true,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        minLines = minLines,
        singleLine = minLines == 1,
        visualTransformation = if (secret) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
    )
}

package dev.droid007.lab

import android.accessibilityservice.AccessibilityService
import android.content.ActivityNotFoundException
import android.content.ContextWrapper
import android.content.Intent
import android.view.KeyEvent
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.droid007.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.net.ServerSocket
import java.security.KeyPairGenerator
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
@OptIn(ExperimentalTestApi::class)
class EnrollmentScreenTest {
    @get:Rule val compose = createAndroidComposeRule<dev.droid007.MainActivity>()

    @Test
    fun workstationFormIncludesEndpointAndRemoteSocketPath() {
        compose.onNodeWithText("Machines").performClick()
        compose.onNodeWithContentDescription("Add machine").assertIsDisplayed().performClick()
        compose.onNodeWithText("Hostname or IP:port").assertIsDisplayed()
        compose.onNodeWithText("Remote agent socket path on workstation A (optional)").assertIsDisplayed()
        compose.onNodeWithText("Paste public key").assertIsDisplayed()
        compose
            .onNodeWithText(NistCryptoGuidance.HOST_KEYS, substring = true)
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun nistGuidanceIsShownForSigningAndHostKeys() {
        compose
            .onNodeWithText("NIST status (as of ${NistCryptoGuidance.LAST_REVIEWED})", substring = true)
            .performScrollTo()
            .assertIsDisplayed()
        compose.onNodeWithText("Check current NIST timeline").performScrollTo().assertIsDisplayed()

        compose.onNodeWithContentDescription("Add SSH key").performClick()
        compose
            .onNodeWithText(NistCryptoGuidance.HOST_KEYS, substring = true)
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun globalMenuContainsConfigActionsAndSelectedScheme() {
        compose.onNodeWithContentDescription("Global menu").performClick()
        val initialScheme =
            listOf("System", "Light", "Dark", "AMOLED").firstOrNull { scheme ->
                runCatching { compose.onNodeWithText("$scheme color scheme").assertIsSelected() }.isSuccess
            } ?: error("No color scheme was selected")
        var restoreScheme = false
        try {
            compose
                .onNodeWithContentDescription("Global menu. Import or export configuration, or choose a color scheme.")
                .assertIsDisplayed()
            compose.onNodeWithText("Import configuration").assertIsDisplayed()
            compose.onNodeWithText("Export configuration").assertIsDisplayed()
            compose.onNodeWithText("Third-party licences").assertIsDisplayed()
            compose.onNodeWithText("Documentation").assertIsDisplayed()
            compose.onNodeWithText("Report feedback").assertIsDisplayed()
            compose.onNodeWithText("System color scheme").assertIsDisplayed()
            compose.onNodeWithText("Dark color scheme").assertIsDisplayed()
            compose.onNodeWithText("AMOLED color scheme").assertIsDisplayed()

            restoreScheme = initialScheme != "Light"
            compose.onNodeWithText("Light color scheme").performClick()
            compose.onNodeWithContentDescription("Global menu").performClick()
            compose.onNodeWithText("Light color scheme").assertIsSelected()
        } finally {
            if (restoreScheme) {
                val restored =
                    runCatching { compose.onNodeWithText("$initialScheme color scheme").performClick() }.isSuccess
                if (!restored) {
                    compose.onNodeWithContentDescription("Global menu").performClick()
                    compose.onNodeWithText("$initialScheme color scheme").performClick()
                }
            }
        }
    }

    @Test
    fun globalMenuOpensBundledThirdPartyLicenseNotices() {
        compose.onNodeWithContentDescription("Global menu").performClick()
        compose.onNodeWithText("Third-party licences").performClick()

        compose.onNodeWithText("Third-party licences").assertIsDisplayed()
        compose.onNodeWithText("com.hierynomus:sshj:0.50.0", substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("org.bouncycastle:bcprov-jdk18on:1.84", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun feedbackFormPrefillsOnlyTheInstalledAppVersion() {
        val uri = feedbackIssueUri(BuildConfig.VERSION_NAME)

        assertEquals("https", uri.scheme)
        assertEquals("github.com", uri.host)
        assertEquals("/riedel/007droid/issues/new", uri.path)
        assertEquals("Feedback for 007droid ${BuildConfig.VERSION_NAME}", uri.getQueryParameter("title"))
        assertEquals(
            "App version: ${BuildConfig.VERSION_NAME}\n\nPlease describe the feedback you want to share.\n",
            uri.getQueryParameter("body"),
        )
        assertFalse(uri.toString().contains("deviceId"))
        assertFalse(uri.toString().contains("hostname"))
    }

    @Test
    fun feedbackMenuExplainsGitHubSignInAndAppDataScope() {
        compose.onNodeWithContentDescription("Global menu").performClick()
        compose.onNodeWithText("Report feedback").performClick()

        compose
            .onNodeWithText(
                "GitHub requires sign-in to submit an issue and may associate it with your account.",
                substring = true,
            ).assertIsDisplayed()
        compose.onNodeWithText("Continue to GitHub").assertIsDisplayed()
    }

    @Test
    fun failedExternalLinkLaunchShowsDismissableLinkError() {
        val failingContext =
            object : ContextWrapper(compose.activity) {
                override fun startActivity(intent: Intent): Unit = throw ActivityNotFoundException("No browser available")
            }
        val errorMessage = "Could not open the 007droid documentation."
        val currentError = mutableStateOf<String?>(null)
        launchExternalUri(failingContext, documentationUri()) {
            currentError.value = errorMessage
        }
        assertEquals(errorMessage, currentError.value)

        compose.activityRule.scenario.onActivity { activity ->
            activity.setContent {
                MaterialTheme {
                    ExternalLinkErrorDialog(
                        error = currentError.value,
                        onDismiss = { currentError.value = null },
                    )
                }
            }
        }

        compose.onNodeWithText("Could not open link").assertIsDisplayed()
        compose.onNodeWithText(errorMessage).assertIsDisplayed()
        compose.onNodeWithText("OK").performClick()
        compose.onNodeWithText("Could not open link").assertDoesNotExist()
    }

    @Test
    fun failedNistTimelineLinkShowsDismissableLinkError() {
        val failingContext =
            object : ContextWrapper(compose.activity) {
                override fun startActivity(intent: Intent): Unit = throw ActivityNotFoundException("No browser available")
            }
        val currentError = mutableStateOf<String?>(null)
        val errorMessage = "Could not open the NIST cryptography timeline."
        compose.activityRule.scenario.onActivity { activity ->
            activity.setContent {
                MaterialTheme {
                    CompositionLocalProvider(LocalContext provides failingContext) {
                        Column {
                            NistCryptoGuidanceNotice(NistCryptoGuidance.HOST_KEYS) {
                                currentError.value = errorMessage
                            }
                            ExternalLinkErrorDialog(
                                error = currentError.value,
                                onDismiss = { currentError.value = null },
                            )
                        }
                    }
                }
            }
        }

        compose.onNodeWithText("Check current NIST timeline").performClick()
        compose.onNodeWithText("Could not open link").assertIsDisplayed()
        compose.onNodeWithText(errorMessage).assertIsDisplayed()
        compose.onNodeWithText("OK").performClick()
        compose.onNodeWithText("Could not open link").assertDoesNotExist()
    }

    @Test
    fun activityTabShowsPersistentEventLog() {
        compose.onNodeWithText("Activity").performClick()
        compose.onNodeWithText("Recent activity").assertIsDisplayed()
    }

    @Test
    fun selectedPageExposesItsTitleAsPaneAndHeading() {
        compose
            .onNodeWithTag("page-pane")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "SSH keys"))
        compose
            .onNodeWithTag("page-heading")
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        compose
            .onNodeWithText("Your signing identities and the destinations they are pinned to.")
            .assertIsDisplayed()

        compose.onNodeWithText("Machines").performClick()
        compose
            .onNodeWithTag("page-pane")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "Machines"))
        compose
            .onNodeWithTag("page-heading")
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
    }

    @Test
    fun keyFormExplainsDestinationPinAndPublicKeySetup() {
        compose.onNodeWithContentDescription("Add SSH key").assertIsDisplayed().performClick()
        compose.onNodeWithText("Destination host label (optional)").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Destination SSH username (optional)").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Trusted destination host public key pin").performScrollTo().assertIsDisplayed()
        compose
            .onNodeWithText("No destination bindings (unrestricted)")
            .performScrollTo()
            .assertIsDisplayed()
            .assertIsOff()
        compose.onNodeWithText("Generate key").assertIsDisplayed()
        compose.onNodeWithText("No destination bindings (unrestricted)").performClick()
        compose
            .onNodeWithText(
                "No host or username restriction is stored. Approvals show the SSH session's fingerprint and username; the hostname is unverified.",
            ).assertIsDisplayed()
    }

    @Test
    fun keyFormActionsCanBeReachedWhileEditingWithKeyboard() {
        compose.onNodeWithContentDescription("Add SSH key").performClick()
        val initialHeight = dialogContentHeight()
        compose.onNodeWithText("Key name").performClick().performTextInput("work key")
        compose.waitUntil(5_000) {
            dialogContentHeight() < initialHeight
        }
        compose.onNodeWithText("Generate key").assertIsDisplayed()
        compose.onNodeWithText("Cancel").assertIsDisplayed()
    }

    @Test
    fun workstationFormActionsCanBeReachedWhileEditingWithKeyboard() {
        compose.onNodeWithText("Machines").performClick()
        compose.onNodeWithContentDescription("Add machine").performClick()
        val initialHeight = dialogContentHeight()
        compose.onNodeWithText("Workstation name").performClick().performTextInput("build host")
        compose.waitUntil(5_000) {
            dialogContentHeight() < initialHeight
        }
        compose.onNodeWithText("Save workstation").assertIsDisplayed()
        compose.onNodeWithText("Cancel").assertIsDisplayed()
    }

    @Test
    fun workstationDiscoveryConfirmationBackClosesNestedDialogBeforeForm() {
        val formOpen = mutableStateOf(true)
        compose.activityRule.scenario.onActivity { activity ->
            activity.setContent {
                MaterialTheme {
                    if (formOpen.value) {
                        AddWorkstationDialog(
                            onDismiss = { formOpen.value = false },
                            onSave = { _, _, _, _, _ -> },
                            discoverHostKey = { _, _ -> testHostKey() },
                        )
                    }
                }
            }
        }

        compose.onNodeWithText("Hostname or IP:port").performClick().performTextInput("workstation.example:2222")
        pressSystemBack()
        compose.onNodeWithContentDescription("Retrieve workstation host key").performScrollTo().performClick()
        compose.onNodeWithText("Verify discovered host key").assertIsDisplayed()
        compose.onNodeWithText("I independently verified this fingerprint").performClick()
        compose.onNodeWithText("Trust and save pin").performClick()
        compose.onNodeWithText("I verified this workstation fingerprint").assertIsOn()

        pressSystemBack()
        compose.waitForIdle()
        compose.onNodeWithText("Add remote connection").assertDoesNotExist()
        compose.runOnIdle { assert(!formOpen.value) }
    }

    @Test
    fun systemBackDismissesNestedHostKeyPromptBeforeWorkstationForm() {
        var dismissCount = 0
        compose.activityRule.scenario.onActivity { activity ->
            activity.setContent {
                MaterialTheme {
                    AddWorkstationDialog(
                        onDismiss = { dismissCount += 1 },
                        onSave = { _, _, _, _, _ -> },
                        discoverHostKey = { _, _ -> testHostKey() },
                    )
                }
            }
        }

        compose.onNodeWithText("Hostname or IP:port").performTextInput("workstation.example:2222")
        compose.onNodeWithContentDescription("Retrieve workstation host key").performScrollTo().performClick()
        compose.onNodeWithText("Verify discovered host key").assertIsDisplayed()

        pressSystemBack()
        compose.waitForIdle()
        val nestedPromptStillOpen =
            runCatching { compose.onNodeWithText("Verify discovered host key").assertIsDisplayed() }.isSuccess
        if (nestedPromptStillOpen) {
            // The first Back hid the IME; the next one should dismiss the nested prompt.
            compose.onNodeWithText("Add remote connection").assertIsDisplayed()
            pressSystemBack()
            compose.waitForIdle()
        }
        compose.onNodeWithText("Verify discovered host key").assertDoesNotExist()
        compose.onNodeWithText("Add remote connection").assertIsDisplayed()
        compose.runOnIdle { assert(dismissCount == 0) }

        repeat(3) {
            val parentStillOpen = compose.runOnIdle { dismissCount == 0 }
            if (parentStillOpen) {
                pressSystemBack()
                compose.waitForIdle()
            }
        }
        compose.runOnIdle { assert(dismissCount == 1) }
    }

    @Test
    fun cancelWorkstationFormCancelsHostKeyDiscovery() {
        val formOpen = mutableStateOf(true)
        val discoveryStarted = mutableStateOf(false)
        val discoveryCancelled = mutableStateOf(false)
        compose.activityRule.scenario.onActivity { activity ->
            activity.setContent {
                MaterialTheme {
                    if (formOpen.value) {
                        AddWorkstationDialog(
                            onDismiss = { formOpen.value = false },
                            onSave = { _, _, _, _, _ -> },
                            discoverHostKey = { _, _ ->
                                discoveryStarted.value = true
                                try {
                                    awaitCancellation()
                                } finally {
                                    discoveryCancelled.value = true
                                }
                            },
                        )
                    }
                }
            }
        }

        compose.onNodeWithText("Hostname or IP:port").performTextInput("workstation.example:2222")
        compose.onNodeWithContentDescription("Retrieve workstation host key").performScrollTo().performClick()
        compose.waitUntil(5_000) { discoveryStarted.value }
        compose.onNodeWithText("Cancel").performClick()
        compose.waitUntil(5_000) { discoveryCancelled.value && !formOpen.value }
        compose.onNodeWithText("Add remote connection").assertDoesNotExist()
    }

    @Test
    fun cancellingHostKeyDiscoveryClosesStalledSocket() =
        runBlocking {
            ServerSocket(0).use { server ->
                val connectionAccepted = CountDownLatch(1)
                val socketClosed = CountDownLatch(1)
                val serverThread =
                    Thread {
                        server.accept().use { client ->
                            connectionAccepted.countDown()
                            client.soTimeout = 5_000
                            runCatching { client.getInputStream().read() }
                            socketClosed.countDown()
                        }
                    }.apply { start() }
                val discovery: Job =
                    launch(Dispatchers.IO) {
                        HostKeyDiscovery.discover("127.0.0.1", server.localPort)
                    }

                try {
                    assert(connectionAccepted.await(5, TimeUnit.SECONDS))
                    discovery.cancelAndJoin()
                    assert(socketClosed.await(2, TimeUnit.SECONDS))
                } finally {
                    discovery.cancel()
                    server.close()
                    serverThread.join(2_000)
                }
            }
        }

    @Test
    fun keyProtectionChoiceIsOneLabeledToggle() {
        compose.onNodeWithContentDescription("Add SSH key").assertIsDisplayed().performClick()
        compose
            .onNodeWithText("Exportable software key (encrypted at rest)")
            .performScrollTo()
            .assertIsDisplayed()
            .assertIsOff()
            .performClick()
            .assertIsOn()
    }

    @Test
    fun keyRetirementCanBeTraversedAndDismissedWithKeyboard() {
        lateinit var keyId: String
        compose.activityRule.scenario.onActivity { activity ->
            keyId =
                ViewModelProvider(activity)[EnrollmentController::class.java]
                    .addUnboundKey("A11yDisposable")
                    .id
        }
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val enabled = File(context.filesDir, "facilitator-a11y-trace.enabled")
        val trace = File(context.filesDir, "facilitator-a11y-trace.ndjson")
        enabled.delete()
        trace.delete()
        enabled.createNewFile()

        try {
            compose.onNodeWithText("A11yDisposable").assertIsDisplayed()
            val rowFocused =
                repeatUntilFocused("A11yDisposable")
            check(rowFocused) { "Tab did not reach the disposable key row" }
            val traceContent = trace.readText()
            check(traceContent.contains("\"event\":\"KEY_TAB\"")) { "Trace did not record Tab input" }
            check(traceContent.contains("\"focus\":\"KEY_ROW\"")) { "Trace did not record key-row focus" }

            pressHardwareKey(KeyEvent.KEYCODE_ENTER)
            val copyFocused =
                repeatUntilFocused("Copy public key for A11yDisposable")
            check(copyFocused) { "Tab did not reach the disposable key copy action" }
            check(
                trace.readText().contains(
                    "\"screen\":\"KEYS\",\"event\":\"FOCUS_ENTERED\",\"focus\":\"KEY_COPY\"",
                ),
            ) {
                "Trace did not record copy-action focus"
            }
            val bindingsFocused =
                repeatUntilFocused("Manage destination bindings for A11yDisposable")
            check(bindingsFocused) { "Tab did not reach the disposable key bindings action" }
            check(
                trace.readText().contains(
                    "\"screen\":\"KEYS\",\"event\":\"FOCUS_ENTERED\",\"focus\":\"KEY_BINDINGS\"",
                ),
            ) {
                "Trace did not record bindings-action focus"
            }
            val deleteFocused =
                repeatUntilFocused("Delete key A11yDisposable")
            check(deleteFocused) { "Tab did not reach the disposable key delete action" }
            pressHardwareKey(KeyEvent.KEYCODE_ENTER)
            compose.onNodeWithText("Delete A11yDisposable?").assertIsDisplayed()
            compose
                .onNodeWithText(
                    "This removes the key from this device and cancels its pending approvals. Remove its public key from destination accounts separately. Existing SSH sessions are unaffected.",
                ).assertIsDisplayed()

            pressHardwareKey(KeyEvent.KEYCODE_BACK)
            compose.onNodeWithText("Delete A11yDisposable?").assertDoesNotExist()
            compose.onNodeWithText("A11yDisposable").assertIsDisplayed()
            val backEvents =
                trace.readText().lineSequence().count {
                    it.contains("\"screen\":\"KEY_DELETE_DIALOG\",\"event\":\"KEY_BACK\"")
                }
            check(backEvents == 1) {
                "Expected one Back event inside the delete confirmation dialog, found $backEvents"
            }
        } finally {
            enabled.delete()
            trace.delete()
            compose.activityRule.scenario.onActivity { activity ->
                ViewModelProvider(activity)[EnrollmentController::class.java].removeKey(keyId)
            }
        }
    }

    @Test
    fun facilitatorTraceContainsOnlyAllowlistedCategoriesAndFocusTokens() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val enabled = File(context.filesDir, "facilitator-a11y-trace.enabled")
        val trace = File(context.filesDir, "facilitator-a11y-trace.ndjson")
        enabled.delete()
        trace.delete()
        try {
            enabled.createNewFile()
            FacilitatorA11yTraceFactory
                .create(context)
                .record(TraceScreen.KEYS, TraceEvent.FOCUS_ENTERED, TraceFocus.KEY_DELETE)
            val lines = trace.readLines()
            val allowlistedEvent =
                Regex(
                    """^\{"v":1,"wall_ms":\d+,"elapsed_ms":\d+,"screen":"KEYS","event":"FOCUS_ENTERED","focus":"KEY_DELETE"\}$""",
                )
            check(lines.size == 1 && allowlistedEvent.matches(lines.single())) {
                "Trace did not match the exact allowlisted event schema"
            }
        } finally {
            enabled.delete()
            trace.delete()
        }
    }

    private fun repeatUntilFocused(label: String): Boolean {
        repeat(24) {
            val focused =
                runCatching { compose.onNodeWithText(label).assertIsFocused() }.isSuccess
            if (focused) return true
            pressHardwareKey(KeyEvent.KEYCODE_TAB)
        }
        return runCatching { compose.onNodeWithText(label).assertIsFocused() }.isSuccess
    }

    private fun pressHardwareKey(keyCode: Int) {
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(keyCode)
        compose.waitForIdle()
    }

    private fun dialogContentHeight() =
        compose.onNodeWithTag("enrollment-form-content").getBoundsInRoot().let {
            it.bottom - it.top
        }
}

private fun testHostKey(): String {
    initializeLabCryptoProvider()
    return EnrollmentStore.publicKeyLine(
        KeyPairGenerator.getInstance("Ed25519", "BC").generateKeyPair().public,
    )
}

private fun pressSystemBack() {
    InstrumentationRegistry
        .getInstrumentation()
        .uiAutomation
        .performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
}

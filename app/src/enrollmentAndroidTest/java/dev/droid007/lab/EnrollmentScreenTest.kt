package dev.droid007.lab

import android.accessibilityservice.AccessibilityService
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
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
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.net.ServerSocket
import java.security.KeyPairGenerator
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class EnrollmentScreenTest {
    @get:Rule val compose = createAndroidComposeRule<dev.droid007.MainActivity>()

    @Test
    fun workstationFormIncludesEndpointAndRemoteSocketPath() {
        compose.onNodeWithText("Machines").performClick()
        compose.onNodeWithContentDescription("Add machine").assertIsDisplayed().performClick()
        compose.onNodeWithText("Hostname or IP:port").assertIsDisplayed()
        compose.onNodeWithText("Remote agent socket path on workstation A (optional)").assertIsDisplayed()
        compose.onNodeWithText("Paste public key").assertIsDisplayed()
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

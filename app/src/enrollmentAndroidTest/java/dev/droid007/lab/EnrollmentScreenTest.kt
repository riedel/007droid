package dev.droid007.lab

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EnrollmentScreenTest {
    @get:Rule val compose = createAndroidComposeRule<EnrollmentActivity>()

    @Test
    fun workstationFormIncludesEndpointAndRemoteSocketPath() {
        compose.onNodeWithText("Machines").performClick()
        compose.onNodeWithText("+ Add machine").performClick()
        compose.onNodeWithText("Hostname or IP:port").assertIsDisplayed()
        compose.onNodeWithText("Remote agent socket path on workstation A").assertIsDisplayed()
        compose.onNodeWithText("Trusted workstation host public key").assertIsDisplayed()
    }

    @Test
    fun globalOverflowMenuContainsConfigActions() {
        compose.onNodeWithContentDescription("Global menu").performClick()
        compose.onNodeWithText("Import configuration").assertIsDisplayed()
        compose.onNodeWithText("Export configuration").assertIsDisplayed()
        compose.onNodeWithText("System").assertIsDisplayed()
        compose.onNodeWithText("Dark").assertIsDisplayed()
        compose.onNodeWithText("AMOLED").assertIsDisplayed()
        compose.onNodeWithText("Light").performClick()
        compose.onNodeWithContentDescription("Global menu").performClick()
        compose.onNodeWithContentDescription("Selected Light color scheme").assertIsDisplayed()
    }

    @Test
    fun activityTabShowsPersistentEventLog() {
        compose.onNodeWithText("Activity").performClick()
        compose.onNodeWithText("Recent activity").assertIsDisplayed()
    }

    @Test
    fun keyFormExplainsDestinationPinAndPublicKeySetup() {
        compose.onNodeWithText("+ Add key").performClick()
        compose.onNodeWithText("Destination hostname").assertIsDisplayed()
        compose.onNodeWithText("Trusted destination host public key").assertIsDisplayed()
        compose.onNodeWithText("Generate key").assertIsDisplayed()
    }
}

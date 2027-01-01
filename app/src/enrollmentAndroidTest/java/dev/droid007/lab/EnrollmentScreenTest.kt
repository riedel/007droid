package dev.droid007.lab

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EnrollmentScreenTest {
    @get:Rule val compose = createAndroidComposeRule<dev.droid007.MainActivity>()

    @Test
    fun workstationFormIncludesEndpointAndRemoteSocketPath() {
        compose.onNodeWithText("Machines").performClick()
        compose.onNodeWithContentDescription("Add machine").assertIsDisplayed().performClick()
        compose.onNodeWithText("Hostname or IP:port").assertIsDisplayed()
        compose.onNodeWithText("Remote agent socket path on workstation A (optional)").assertIsDisplayed()
        compose.onNodeWithText("Trusted workstation host public key").assertIsDisplayed()
    }

    @Test
    fun globalMenuContainsConfigActionsAndSelectedScheme() {
        compose.onNodeWithContentDescription("Global menu").performClick()
        compose.onNodeWithText("Import configuration").assertIsDisplayed()
        compose.onNodeWithText("Export configuration").assertIsDisplayed()
        compose.onNodeWithText("System color scheme").assertIsDisplayed()
        compose.onNodeWithText("Dark color scheme").assertIsDisplayed()
        compose.onNodeWithText("AMOLED color scheme").assertIsDisplayed()
        compose.onNodeWithText("Light color scheme").performClick()
        compose.onNodeWithContentDescription("Global menu").performClick()
        compose.onNodeWithText("Light color scheme").assertIsSelected()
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
        compose.onNodeWithText("Destination host label (optional)").assertIsDisplayed()
        compose.onNodeWithText("Destination SSH username (optional)").assertIsDisplayed()
        compose.onNodeWithText("Trusted destination host public key pin").assertIsDisplayed()
        compose.onNodeWithText("No destination bindings (unrestricted)").assertIsDisplayed().assertIsOff()
        compose.onNodeWithText("Generate key").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun keyFormActionsCanBeReachedWhileEditingWithKeyboard() {
        compose.onNodeWithContentDescription("Add SSH key").performClick()
        compose.onNodeWithText("Key name").performClick().performTextInput("work key")
        compose.onNodeWithText("Generate key").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Cancel").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun workstationFormActionsCanBeReachedWhileEditingWithKeyboard() {
        compose.onNodeWithText("Machines").performClick()
        compose.onNodeWithContentDescription("Add machine").performClick()
        compose.onNodeWithText("Workstation name").performClick().performTextInput("build host")
        compose.onNodeWithText("Save workstation").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Cancel").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun keyProtectionChoiceIsOneLabeledToggle() {
        compose.onNodeWithContentDescription("Add SSH key").assertIsDisplayed().performClick()
        compose
            .onNodeWithText("Exportable software key (encrypted at rest)")
            .assertIsDisplayed()
            .assertIsOff()
            .performClick()
            .assertIsOn()
    }
}

package dev.droid007.approval

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.droid007.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ApprovalScreenTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun doubleTapConsumesTheAction() {
        openSample()
        approve().performTouchInput { doubleClick() }
        compose.onNodeWithText("Approved once").assertIsDisplayed()
        approve().assertDoesNotExist()
        compose.onNodeWithText("Deny").assertDoesNotExist()
    }

    @Test
    fun clickFromPreviousPromptCannotApproveReplacement() {
        openSample()
        val staleApproval = approve().fetchSemanticsNode().config[SemanticsActions.OnClick].action!!
        compose.onNodeWithText("Replace sample request").performScrollTo().performClick()
        val replacement = compose.onNodeWithText("Username: backup-deploy")
        replacement.performScrollTo().assertIsDisplayed()
        compose.runOnIdle { staleApproval() }

        replacement.assertIsDisplayed()
        compose.onNodeWithText("Deny").performClick()
        compose.onNodeWithText("Request denied").assertIsDisplayed()
    }

    @Test
    fun cancellationRemovesActionsAndRejectsLateClick() {
        openSample()
        val staleApproval = approve().fetchSemanticsNode().config[SemanticsActions.OnClick].action!!
        compose.onNodeWithText("Cancel sample request").performScrollTo().performClick()
        compose.runOnIdle { staleApproval() }

        compose.onNodeWithText("Request cancelled").assertIsDisplayed()
        approve().assertDoesNotExist()
    }

    @Test
    fun rotationRetainsThePendingRequest() {
        openSample()
        val activity = compose.activity
        val portrait = activity.resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT
        val target = if (portrait) Configuration.ORIENTATION_LANDSCAPE else Configuration.ORIENTATION_PORTRAIT
        compose.activityRule.scenario.onActivity {
            it.requestedOrientation = if (portrait) {
                ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            } else {
                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }
        }
        compose.waitUntil(7_000) {
            compose.activity.resources.configuration.orientation == target
        }
        approve().performClick()
        compose.onNodeWithText("Approved once").assertIsDisplayed()
    }

    @Test
    fun compactDarkLayoutKeepsDecisionsReachableAtLargeFontSize() {
        val model = ApprovalModel { 0L }
        model.receive(sampleIdentity.copy(username = "long-sample-deployment-user"), SAMPLE_CALLER, 1_000)
        compose.activityRule.scenario.onActivity {
            it.setContent {
                val compactDensity = Density(LocalDensity.current.density, fontScale = 1.5f)
                CompositionLocalProvider(LocalDensity provides compactDensity) {
                    MaterialTheme(colorScheme = darkColorScheme()) {
                        Surface {
                            Box(Modifier.width(320.dp).height(420.dp)) {
                                ApprovalScreen(model.state, model::decide)
                            }
                        }
                    }
                }
            }
        }
        compose.onNodeWithText("Verified SSH identity").assertIsDisplayed()
        saveCompactScreenshot("compact-approval.png")
        compose.onNodeWithText(SAMPLE_CALLER).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Reported caller (unverified)").assertIsDisplayed()
        approve().assertIsDisplayed()
        compose.onNodeWithText("Deny").assertIsDisplayed()
        saveCompactScreenshot("compact-caller.png")
        approve().performClick()
        compose.onNodeWithText("Approved once").assertIsDisplayed()
    }

    private fun saveCompactScreenshot(name: String) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val screenshot = instrumentation.uiAutomation.takeScreenshot()
        val dir = checkNotNull(instrumentation.targetContext.getExternalFilesDir(null))
        dir.resolve(name).outputStream().use {
            check(screenshot.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
        screenshot.recycle()
    }

    private fun openSample() = compose.onNodeWithText("New sample request").performClick()

    private fun approve() = compose.onNodeWithText("Approve once")
}

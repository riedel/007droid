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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.droid007.MainActivity
import dev.droid007.lab.EnrollmentController
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.atomic.AtomicReference

@RunWith(AndroidJUnit4::class)
class ApprovalScreenTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun liveHeadingUpdatesForNewAndReplacementRequests() {
        val model = ApprovalModel { 0L }
        compose.activityRule.scenario.onActivity {
            it.setContent { ApprovalTheme { ApprovalScreen(model.state, model::decide) } }
        }
        val home = compose.onNodeWithText("SSH keys").fetchSemanticsNode()
        assertEquals(LiveRegionMode.Polite, home.config[SemanticsProperties.LiveRegion])

        compose.runOnIdle { model.receive(sampleIdentity, null, 5_000) }
        val pending = compose.onNodeWithText("SSH sign-in").fetchSemanticsNode()
        assertEquals(home.id, pending.id)
        assertEquals(
            "Review request 1 for git at github.com",
            pending.config[SemanticsProperties.StateDescription],
        )

        compose.runOnIdle { model.receive(sampleIdentity, null, 5_000) }
        val replacement = compose.onNodeWithText("SSH sign-in").fetchSemanticsNode()
        assertEquals(home.id, replacement.id)
        assertEquals(LiveRegionMode.Polite, replacement.config[SemanticsProperties.LiveRegion])
        assertEquals(
            "Review request 2 for git at github.com",
            replacement.config[SemanticsProperties.StateDescription],
        )
    }

    @Test
    fun enrollmentCanDeleteTheKeyFromItsPendingRequest() {
        val model = ApprovalModel { 0L }
        model.receive(sampleIdentity, null, 5_000)
        var deleted = false
        compose.activityRule.scenario.onActivity {
            it.setContent {
                ApprovalTheme {
                    ApprovalScreen(model.state, model::decide, pendingKeyAction = { deleted = true })
                }
            }
        }
        compose.onNodeWithText("Delete Work Git and deny this request").assertIsDisplayed().performClick()
        compose.runOnIdle { assert(deleted) }
    }

    @Test
    fun previewSelectedKeyAndDenyWithBack() {
        showApprovalDemo(lastKeyName = "Lab server")
        compose.onNodeWithText("Lab server").performScrollTo().performClick()
        compose.onNodeWithText("till@lab.example.org").assertIsDisplayed()
        compose.onNodeWithText("Verified destination").assertIsDisplayed()
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithText("Request denied").assertIsDisplayed()
        compose.onNodeWithText("Recent activity · Lab server").assertIsDisplayed()
        approve().assertDoesNotExist()
    }

    @Test
    fun doubleTapConsumesTheAction() {
        showApprovalDemo()
        compose.onNodeWithText("Work Git").performScrollTo().performClick()
        approve().performTouchInput { doubleClick() }
        compose.onNodeWithText("Approved once").assertIsDisplayed()
        approve().assertDoesNotExist()
        compose.onNodeWithText("Deny").assertDoesNotExist()
    }

    @Test
    fun clickFromPreviousPromptCannotApproveReplacement() {
        val model = ApprovalModel { 0L }
        model.receive(sampleIdentity, SAMPLE_CALLER, 1_000)
        compose.activityRule.scenario.onActivity {
            it.setContent { MaterialTheme { Surface { ApprovalScreen(model.state, model::decide) } } }
        }
        val staleApproval = approve().fetchSemanticsNode().config[SemanticsActions.OnClick].action!!
        compose.runOnIdle { model.receive(sampleIdentity.copy(username = "backup-deploy"), SAMPLE_CALLER, 1_000) }
        val replacement = compose.onNodeWithText("backup-deploy@${sampleIdentity.host}")
        replacement.performScrollTo().assertIsDisplayed()
        compose.runOnIdle { staleApproval() }

        replacement.assertIsDisplayed()
        compose.onNodeWithText("Deny").performClick()
        compose.onNodeWithText("Request denied").assertIsDisplayed()
    }

    @Test
    fun cancellationRemovesActionsAndRejectsLateClick() {
        val model = ApprovalModel { 0L }
        val requestId = model.receive(sampleIdentity, SAMPLE_CALLER, 1_000)
        compose.activityRule.scenario.onActivity {
            it.setContent { MaterialTheme { Surface { ApprovalScreen(model.state, model::decide) } } }
        }
        val staleApproval = approve().fetchSemanticsNode().config[SemanticsActions.OnClick].action!!
        compose.runOnIdle {
            model.cancel(requestId)
            staleApproval()
        }

        compose.onNodeWithText("Request cancelled").assertIsDisplayed()
        approve().assertDoesNotExist()
    }

    @Test
    fun rotationRetainsThePendingRequest() {
        val approvals = AtomicReference<ApprovalModel>()
        compose.activityRule.scenario.onActivity { activity ->
            approvals.set(ViewModelProvider(activity)[EnrollmentController::class.java].approvals)
        }
        val requestId = compose.runOnIdle { approvals.get().receive(sampleIdentity, SAMPLE_CALLER, 30_000) }
        compose.onNodeWithText("git@github.com").assertIsDisplayed()

        val activity = compose.activity
        val portrait = activity.resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT
        val target = if (portrait) Configuration.ORIENTATION_LANDSCAPE else Configuration.ORIENTATION_PORTRAIT
        compose.activityRule.scenario.onActivity {
            it.requestedOrientation =
                if (portrait) {
                    ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                } else {
                    ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                }
        }
        compose.waitUntil(7_000) {
            compose.activity.resources.configuration.orientation == target
        }
        compose.runOnIdle {
            assertEquals(
                requestId,
                (approvals.get().state as? ApprovalState.Pending)?.request?.id,
            )
        }
        compose.onNodeWithText("SSH sign-in").assertIsDisplayed()
        val destination = compose.onNodeWithText("git@github.com")
        destination.performScrollTo()
        compose.waitForIdle()
        destination.assertIsDisplayed()
        runCatching { approve().performScrollTo() }
        compose.waitForIdle()
        approve().assertIsDisplayed()
    }

    @Test
    fun compactDarkLayoutKeepsDecisionsReachableAtLargeFontSize() {
        val model = ApprovalModel { 0L }
        model.receive(
            sampleIdentity.copy(
                username = "long-sample-deployment-user",
                host = "team-build-primary-europe-west-preview.example.test",
            ),
            SAMPLE_CALLER,
            1_000,
        )
        compose.activityRule.scenario.onActivity {
            it.setContent {
                val compactDensity = Density(LocalDensity.current.density, fontScale = 1.5f)
                CompositionLocalProvider(LocalDensity provides compactDensity) {
                    MaterialTheme(colorScheme = darkColorScheme()) {
                        Surface {
                            Box(Modifier.width(320.dp).height(280.dp)) {
                                ApprovalScreen(model.state, model::decide)
                            }
                        }
                    }
                }
            }
        }
        compose.onNodeWithText("Verified destination").performScrollTo().assertIsDisplayed()
        saveCompactScreenshot("compact-approval.png")
        compose.onNodeWithText(SAMPLE_CALLER).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Reported caller (unverified)").performScrollTo().assertIsDisplayed()
        approve().performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Deny").performScrollTo().assertIsDisplayed()
        saveCompactScreenshot("compact-caller.png")
        approve().performClick()
        compose.onNodeWithText("Approved once").assertIsDisplayed()
    }

    @Test
    fun shortLandscapeLetsUserReadDestinationBeforeScrollingToDecision() {
        val model = ApprovalModel { 0L }
        model.receive(sampleIdentity, SAMPLE_CALLER, 5_000)
        compose.activityRule.scenario.onActivity {
            it.setContent {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 2f)) {
                    ApprovalTheme {
                        Box(Modifier.width(640.dp).height(280.dp)) {
                            ApprovalScreen(model.state, model::decide)
                        }
                    }
                }
            }
        }
        compose.onNodeWithText("git@github.com").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Host key fingerprint:", substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("pending_approval_header").assertIsDisplayed()
        compose.onNodeWithText("Deny").performScrollTo().performClick()
        compose.onNodeWithText("Request denied").assertIsDisplayed()
    }

    @Test
    fun decisionActionsRemainReachableAcrossPhoneViewportsAndLargeText() {
        listOf(
            Triple(393, 873, 1f),
            Triple(360, 700, 1f),
            Triple(360, 700, 1.5f),
            Triple(360, 700, 2f),
        ).forEach { (width, height, fontScale) ->
            val model = ApprovalModel { 0L }
            model.receive(
                sampleIdentity.copy(host = "a-long-but-valid.example.test"),
                SAMPLE_CALLER,
                5_000,
            )
            compose.activityRule.scenario.onActivity {
                it.setContent {
                    CompositionLocalProvider(
                        LocalDensity provides Density(LocalDensity.current.density, fontScale),
                    ) {
                        ApprovalTheme {
                            Surface {
                                Box(Modifier.width(width.dp).height(height.dp)) {
                                    ApprovalScreen(model.state, model::decide)
                                }
                            }
                        }
                    }
                }
            }
            approve().assertIsDisplayed()
            compose.onNodeWithText("Deny").assertIsDisplayed()
            compose.onNodeWithText("Only approve if you started this sign-in.").assertIsDisplayed()
            compose.onNodeWithText("Deny").performClick()
            compose.onNodeWithText("Request denied").assertIsDisplayed()
        }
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

    private fun showApprovalDemo(lastKeyName: String? = null) {
        val model = ApprovalModel { 0L }
        compose.activityRule.scenario.onActivity {
            it.setContent {
                ApprovalTheme {
                    ApprovalScreen(
                        model.state,
                        model::decide,
                        lastKeyName = lastKeyName,
                        demo = { ApprovalDemo(model) },
                    )
                }
            }
        }
    }

    private fun approve() = compose.onNodeWithText("Approve once")
}

package io.github.fellenex.nfclock

import android.Manifest
import android.os.Build
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.fellenex.nfclock._support.AlarmCleanup
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

/** Creating, changing and deleting alarms on screen. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class MainActivityTest {
    private val compose = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(AlarmCleanup()).around(compose)

    @Before
    fun allowNotifications() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.uiAutomation.grantRuntimePermission(
            instrumentation.targetContext.packageName,
            Manifest.permission.POST_NOTIFICATIONS,
        )
    }

    private fun waitFor(text: String) = compose.waitUntilAtLeastOneExists(hasText(text), 5_000)

    @Test
    fun pointsToCreatingTheFirstAlarm() {
        waitFor("You have no alarms yet.")
        compose.onNodeWithText("Create New Alarm").assertIsDisplayed()
    }

    @Test
    fun anAlarmCanBeCreatedSwitchedOffRenamedAndDeleted() {
        waitFor("Create New Alarm")
        compose.onNodeWithText("Create New Alarm").performClick()
        compose.onNodeWithText("With no days selected, it rings every day.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Name (optional)").performScrollTo().performTextInput("Work")
        compose.onNodeWithText("Save Alarm").performClick()
        waitFor("Every day")
        compose.onNodeWithText("Every day").assertIsDisplayed()

        compose.onNode(isToggleable()).performClick()
        waitFor("Off")
        compose.onNode(isToggleable()).assertIsOff()

        compose.onNodeWithText("Work").performClick()
        compose.onNodeWithText("Mon").performScrollTo().performClick()
        compose.onNodeWithText("Rings every week on the days you select.").assertExists()
        compose.onNodeWithText("Save Alarm").performClick()
        waitFor("Mon")

        compose.onNodeWithText("Work").performClick()
        compose.onNodeWithText("Delete").performClick()
        waitFor("Delete this alarm?")
        compose.onNode(hasText("Delete") and hasAnyAncestor(isDialog()))
            .performClick()
        waitFor("You have no alarms yet.")
    }
}

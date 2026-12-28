package io.github.fellenex.nfclock.ringing

import android.Manifest
import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import io.github.fellenex.nfclock._support.AlarmCleanup
import io.github.fellenex.nfclock.domain.alarms.data.AlarmRefusal
import io.github.fellenex.nfclock.domain.alarms.data.AlarmSchedule
import io.github.fellenex.nfclock.domain.alarms.data.AlarmSet
import io.github.fellenex.nfclock.domain.alarms.data.SilencingStyle
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalTime
import java.time.temporal.ChronoUnit

/** An alarm that rings while the phone is asleep. It waits for the start of the next minute, like a real one. */
@RunWith(AndroidJUnit4::class)
class RingingActivityTest {
    @get:Rule
    val cleanup = AlarmCleanup()
    private val engine = cleanup.container.engine
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val device = UiDevice.getInstance(instrumentation)
    private val notificationManager = context.getSystemService(NotificationManager::class.java)

    private val lockScreenWasDisabled = device.executeShellCommand("locksettings get-disabled").trim()

    /** New emulators have no lock screen, and Android 8 cannot tell us so. */
    @Before
    fun turnOnLockScreen() {
        if (lockScreenWasDisabled != "false") device.executeShellCommand("locksettings set-disabled false")
    }

    @Before
    fun allowNotifications() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        instrumentation.uiAutomation.grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
    }

    @After
    fun leaveThePhoneAsItWas() {
        notificationManager.cancelAll()
        device.wakeUp()
        device.executeShellCommand("wm dismiss-keyguard")
        if (lockScreenWasDisabled == "true") device.executeShellCommand("locksettings set-disabled true")
    }

    @Test
    fun ringsOverTheLockScreenUntilStopped() {
        ringWhileAsleep()
        assertTrue(device.isScreenOn)
        assertTrue(context.getSystemService(KeyguardManager::class.java).isKeyguardLocked)
        assertTrue(isPlayingAlarm())
        val status = runBlocking { engine.overview.first() }.sets.single()
        assertEquals(AlarmRefusal.SET_IS_ACTIVE, runBlocking { engine.setEnabled(status.set.id, false) })

        device.findObject(By.text("Stop alarm")).click()
        assertTrue("The screen did not close", device.wait(Until.gone(By.text("Wake up")), 5_000))
        assertNull(runBlocking { engine.overview.first() }.activeSession)
        assertTrue("The sound did not stop", device.wait({ !isPlayingAlarm() }, 5_000))
    }

    @Test
    fun stopsAtTheTimeLimitAndSaysItWasMissed() {
        ringWhileAsleep()

        val limit = cleanup.container.config.domain.alarm.ringFor.toMillis()
        assertTrue("It did not stop", device.wait(Until.gone(By.text("Wake up")), limit + 10_000))
        assertNull(runBlocking { engine.overview.first() }.activeSession)
        assertTrue("The sound did not stop", device.wait({ !isPlayingAlarm() }, 5_000))
        assertTrue("It did not say so", device.wait({ "Missed alarm: Wake up" in notificationTitles() }, 5_000))
    }

    private fun ringWhileAsleep() {
        val start = LocalTime.now().plusMinutes(1).truncatedTo(ChronoUnit.MINUTES)
        val set = AlarmSet(
            id = 0,
            schedule = AlarmSchedule.Classic(start, 10),
            silencing = SilencingStyle.ScreenTap,
            soundIds = listOf(1),
            name = "Wake up",
        )
        device.sleep()
        runBlocking { assertNull(engine.create(set)) }
        assertTrue("The screen did not open", device.wait(Until.hasObject(By.text("Wake up")), 75_000))
    }

    private fun notificationTitles() = notificationManager.activeNotifications
        .map { it.notification.extras.getCharSequence(Notification.EXTRA_TITLE).toString() }

    private fun isPlayingAlarm() = context.getSystemService(AudioManager::class.java)
        .activePlaybackConfigurations.any { it.audioAttributes.usage == AudioAttributes.USAGE_ALARM }
}

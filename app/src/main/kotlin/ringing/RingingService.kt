package io.github.fellenex.nfclock.ringing

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.os.PowerManager
import io.github.fellenex.nfclock.AppContainer
import io.github.fellenex.nfclock.NFClockApplication
import io.github.fellenex.nfclock.domain.alarms.data.RingingAlarm
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/** Plays, vibrates and shows a notification for as long as [ServiceAlarmRinger] has an alarm. */
class RingingService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    /** Much longer than the time between checks, each of which renews it. */
    private val stayAwakeMillis = 5 * 60_000L
    private lateinit var container: AppContainer
    private lateinit var player: AlarmPlayer
    private lateinit var wakeLock: PowerManager.WakeLock
    private var shown: RingingAlarm? = null
    private var notificationId = 1
    private var isFollowing = false
    private var isStopping = false

    override fun onCreate() {
        super.onCreate()
        container = (application as NFClockApplication).container
        player = AlarmPlayer(this, container.config.alarm)
        wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "nfclock:ringing")
            .apply { setReferenceCounted(false) }
    }

    /** Also runs when the user swipes the notification away, which puts it back. */
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!container.ringer.isServiceStarted) {
            // Swiped away just as the alarm ended.
            stopSelf()
            return START_NOT_STICKY
        }
        // Android insists on a notification after every start, even if the alarm has ended in the meantime.
        showNotification(container.ringer.alarm.value)
        if (!isFollowing) {
            isFollowing = true
            scope.launch {
                container.ringer.alarm.collectLatest { alarm -> if (alarm == null) stopRinging() else ring(alarm) }
            }
        }
        // If Android stops the app, the check alarm brings ringing back.
        return START_NOT_STICKY
    }

    /** Runs until the next alarm or check replaces [alarm]. */
    private suspend fun ring(alarm: RingingAlarm) {
        wakeLock.acquire(stayAwakeMillis)
        val before = shown
        if (before?.session != alarm.session || before.alarmNumber != alarm.alarmNumber) {
            // Android opens the ringing screen only for a new notification, not for an updated one.
            notificationId = 3 - notificationId
            showNotification(alarm)
        }
        while (true) {
            player.keepPlaying(alarm)
            if (container.phoneSettingsReader.doesDoNotDisturbSilenceAlarms()) {
                container.ringer.silencedByDoNotDisturb = alarm.session
            }
            // The check alarm does the same, but Android may deliver it late.
            if (container.clockReader.read().now >= alarm.checkAt) container.engine.reconcile()
            delay(1_000)
        }
    }

    private fun showNotification(alarm: RingingAlarm?) {
        startForeground(notificationId, container.ringingNotifications.forService(alarm))
        shown = alarm
    }

    private fun stopRinging() {
        isStopping = true
        container.ringer.isServiceStarted = false
        player.stop()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        // Otherwise a new service may already have been asked for.
        if (!isStopping) container.ringer.isServiceStarted = false
        scope.cancel()
        player.stop()
        wakeLock.release()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

package io.github.fellenex.nfclock.ringing

import android.content.Context
import android.content.Intent
import io.github.fellenex.nfclock.domain.alarms.AlarmRinger
import io.github.fellenex.nfclock.domain.alarms.data.AlarmSession
import io.github.fellenex.nfclock.domain.alarms.data.RingingAlarm
import io.github.fellenex.nfclock.notifications.RingingNotifications
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Rings by running [RingingService], which follows [alarm] and stops itself once that is null.
 *
 * Only used on the main thread, so that starting and stopping cannot cross.
 */
class ServiceAlarmRinger(
    private val context: Context,
    private val notifications: RingingNotifications,
) : AlarmRinger {
    private val current = MutableStateFlow<RingingAlarm?>(null)

    /** What should be ringing now. */
    val alarm: StateFlow<RingingAlarm?> = current.asStateFlow()

    /** From asking Android to start the service until the service has decided to stop. */
    var isServiceStarted = false

    /** The last session that Do Not Disturb kept quiet, for the missed alarm notification. */
    @Volatile
    var silencedByDoNotDisturb: AlarmSession.Key? = null

    override suspend fun ring(alarm: RingingAlarm) = withContext(Dispatchers.Main) {
        current.value = alarm
        if (isServiceStarted) return@withContext
        try {
            context.startForegroundService(Intent(context, RingingService::class.java))
            isServiceStarted = true
            notifications.cancelWithSound()
        } catch (_: IllegalStateException) {
            // Android 12 and later refuse this after an inexact alarm, which is all we get without the permission.
            notifications.showWithSound(alarm)
        }
    }

    override suspend fun stop() = withContext(Dispatchers.Main) {
        current.value = null
        notifications.cancelWithSound()
    }
}

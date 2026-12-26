package io.github.fellenex.nfclock.alarms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import io.github.fellenex.nfclock.NFClockApplication
import kotlinx.coroutines.launch

/** Runs when an alarm that [SystemAlarmScheduler] set is due. */
class AlarmReceiver : BroadcastReceiver() {
    private val handoverMillis = 10_000L

    override fun onReceive(context: Context, intent: Intent) {
        val container = (context.applicationContext as NFClockApplication).container
        // First of all, so that a crash in what follows is put right a minute later.
        container.scheduler.setCheck(container.clockReader.read().now + container.config.alarm.checkEvery)

        // Keeps the phone awake until RingingService does. It ends by itself.
        context.getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "nfclock:alarm")
            .acquire(handoverMillis)
        val result = goAsync()
        container.scope.launch {
            try {
                container.engine.reconcile()
            } finally {
                result.finish()
            }
        }
    }
}

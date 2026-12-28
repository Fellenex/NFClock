package io.github.fellenex.nfclock.system

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.fellenex.nfclock.NFClockApplication
import kotlinx.coroutines.launch

/** Runs when Android announces something that affects alarms, such as a restart. The manifest lists them all. */
class SystemEventReceiver : BroadcastReceiver() {
    private val events = setOf(
        Intent.ACTION_LOCKED_BOOT_COMPLETED,
        Intent.ACTION_BOOT_COMPLETED,
        Intent.ACTION_MY_PACKAGE_REPLACED,
        Intent.ACTION_TIME_CHANGED,
        Intent.ACTION_TIMEZONE_CHANGED,
        AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
    )

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in events) return
        val container = (context.applicationContext as NFClockApplication).container
        val result = goAsync()
        container.scope.launch {
            try {
                container.engine.reconcile(clockWasSet = intent.action == Intent.ACTION_TIME_CHANGED)
            } finally {
                result.finish()
            }
        }
    }
}

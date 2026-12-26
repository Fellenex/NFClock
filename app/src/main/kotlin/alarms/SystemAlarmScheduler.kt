package io.github.fellenex.nfclock.alarms

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import io.github.fellenex.nfclock.MainActivity
import io.github.fellenex.nfclock.domain.alarms.AlarmScheduler
import java.time.Instant

/** Sets alarms with Android's [AlarmManager], which wake [AlarmReceiver]. */
class SystemAlarmScheduler(private val context: Context) : AlarmScheduler {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    override fun setNextRing(at: Instant?) {
        val operation = operation("next_ring")
        when {
            at == null -> alarmManager.cancel(operation)
            canBeExact() -> {
                val openApp = PendingIntent.getActivity(
                    context,
                    0,
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE,
                )
                alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(at.toEpochMilli(), openApp), operation)
            }
            else -> alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at.toEpochMilli(), operation)
        }
    }

    override fun setCheck(at: Instant?) {
        val operation = operation("check")
        when {
            at == null -> alarmManager.cancel(operation)
            canBeExact() ->
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at.toEpochMilli(), operation)
            else -> alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at.toEpochMilli(), operation)
        }
    }

    /** Users can only take this away on Android 12. A late alarm is then better than none. */
    private fun canBeExact() = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    /** Android tells alarms apart by their action, so each action has at most one alarm. */
    private fun operation(action: String): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, AlarmReceiver::class.java).setAction(action).addFlags(Intent.FLAG_RECEIVER_FOREGROUND),
        PendingIntent.FLAG_IMMUTABLE,
    )
}

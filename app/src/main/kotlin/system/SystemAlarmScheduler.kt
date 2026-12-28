package io.github.fellenex.nfclock.system

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import io.github.fellenex.nfclock.MainActivity
import io.github.fellenex.nfclock.domain.alarms.AlarmScheduler
import java.time.Instant

/** Sets alarms with Android's [AlarmManager], which wake [AlarmReceiver]. */
class SystemAlarmScheduler(private val context: Context, private val alarmManager: AlarmManager) : AlarmScheduler {
    /** Names of our own, which only have to differ from each other. Android gives them no meaning. */
    private val nextRing = "next_ring"
    private val check = "check"

    override fun setNextRing(at: Instant?) {
        val operation = operation(nextRing)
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
        val operation = operation(check)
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

package io.github.fellenex.nfclock.alarms

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.text.format.DateFormat
import androidx.core.app.NotificationCompat
import io.github.fellenex.nfclock.MainActivity
import io.github.fellenex.nfclock.R
import io.github.fellenex.nfclock.domain.alarms.AlarmNotifier
import io.github.fellenex.nfclock.domain.alarms.data.AlarmSession
import io.github.fellenex.nfclock.domain.alarms.data.AlarmSet
import io.github.fellenex.nfclock.notifications.NotificationChannels
import io.github.fellenex.nfclock.ringing.ServiceAlarmRinger
import java.util.Date

/** Shows notifications about missed alarms. */
class SystemAlarmNotifier(private val context: Context, private val ringer: ServiceAlarmRinger) : AlarmNotifier {
    override fun showMissed(set: AlarmSet, session: AlarmSession) {
        val due = Date.from(session.alarmDueAt ?: session.scheduledStart)
        val explanation = context.getString(
            when {
                session.state == AlarmSession.State.PASSED -> R.string.missed_never_rang
                ringer.silencedByDoNotDisturb == session.key -> R.string.missed_do_not_disturb
                else -> R.string.missed_not_silenced
            },
            DateFormat.getTimeFormat(context).format(due),
        )
        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, NotificationChannels(context).missed)
            .setSmallIcon(R.drawable.ic_alarm)
            .setContentTitle(
                if (set.name.isEmpty()) context.getString(R.string.missed_title)
                else context.getString(R.string.missed_title_named, set.name),
            )
            .setContentText(explanation)
            .setStyle(NotificationCompat.BigTextStyle().bigText(explanation))
            .setWhen(due.time)
            .setShowWhen(true)
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()
        // The set's id is the tag, so a set has one notification at most.
        context.getSystemService(NotificationManager::class.java).notify("missed:${set.id}", 0, notification)
    }
}

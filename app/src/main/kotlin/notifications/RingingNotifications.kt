package io.github.fellenex.nfclock.notifications

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import io.github.fellenex.nfclock.R
import io.github.fellenex.nfclock.domain.alarms.data.RingingAlarm
import io.github.fellenex.nfclock.ringing.RingingActivity
import io.github.fellenex.nfclock.ringing.RingingService

/** The notifications that open [RingingActivity]. */
class RingingNotifications(
    private val context: Context,
    private val notificationManager: NotificationManager,
    private val channels: NotificationChannels,
) {
    private val withSoundTag = "with_sound"

    /** For [RingingService]. If the user swipes it away, the service is called again. */
    fun forService(alarm: RingingAlarm?): Notification {
        val putBack = PendingIntent.getService(
            context,
            0,
            Intent(context, RingingService::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        return builder(channels.ringing, alarm)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setDeleteIntent(putBack)
            .build()
    }

    /** Rings without [RingingService], by playing the sound over and over. */
    fun showWithSound(alarm: RingingAlarm) {
        val notification = builder(channels.ringingWithSound, alarm).setOnlyAlertOnce(true).build()
        notification.flags = notification.flags or Notification.FLAG_INSISTENT
        notificationManager.notify(withSoundTag, 0, notification)
    }

    fun cancelWithSound() = notificationManager.cancel(withSoundTag, 0)

    private fun builder(channel: String, alarm: RingingAlarm?): NotificationCompat.Builder {
        val openScreen = PendingIntent.getActivity(
            context,
            0,
            Intent(context, RingingActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_alarm)
            .setContentTitle(alarm?.name?.ifEmpty { null } ?: context.getString(R.string.alarm))
            .setContentText(context.getString(R.string.ringing_notification))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setContentIntent(openScreen)
            .setFullScreenIntent(openScreen, true)
    }
}

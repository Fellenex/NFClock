package io.github.fellenex.nfclock.system

import android.app.ActivityManager
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.net.toUri
import io.github.fellenex.nfclock.domain.restrictions.data.AlarmRestriction
import io.github.fellenex.nfclock.domain.restrictions.data.PhoneSettings
import io.github.fellenex.nfclock.notifications.NotificationChannels

/** Reads the phone's settings that alarms depend on, and knows where the user can change them. */
class PhoneSettingsReader(
    private val packageName: String,
    private val notificationManager: NotificationManager,
    private val alarmManager: AlarmManager,
    private val activityManager: ActivityManager,
    private val channels: NotificationChannels,
) {
    fun read() = PhoneSettings(
        notificationsAllowed = notificationManager.areNotificationsEnabled(),
        ringingNotificationsAlert = notificationManager.getNotificationChannel(channels.ringing)
            .importance >= NotificationManager.IMPORTANCE_HIGH,
        exactAlarmsAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms(),
        fullScreenAlertsAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE ||
            notificationManager.canUseFullScreenIntent(),
        batteryUseRestricted = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            activityManager.isBackgroundRestricted,
        doNotDisturbSilencesAlarms = doesDoNotDisturbSilenceAlarms(),
    )

    fun doesDoNotDisturbSilenceAlarms(): Boolean = when (notificationManager.currentInterruptionFilter) {
        NotificationManager.INTERRUPTION_FILTER_NONE -> true
        // Older versions do not say what "priority only" lets through.
        NotificationManager.INTERRUPTION_FILTER_PRIORITY -> Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            (notificationManager.consolidatedNotificationPolicy.priorityCategories and
                NotificationManager.Policy.PRIORITY_CATEGORY_ALARMS) == 0
        else -> false
    }

    /** Opens the page of Android's settings where the user can lift [restriction]. */
    fun settingsFor(restriction: AlarmRestriction): Intent {
        val app = "package:${packageName}".toUri()
        return when (restriction) {
            AlarmRestriction.NOTIFICATIONS_OFF -> Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            AlarmRestriction.RINGING_NOTIFICATIONS_SILENT -> Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                .putExtra(Settings.EXTRA_CHANNEL_ID, channels.ringing)
            AlarmRestriction.EXACT_ALARMS_OFF -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, app)
            } else {
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, app)
            }
            AlarmRestriction.FULL_SCREEN_ALERTS_OFF ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, app)
                } else {
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, app)
                }
            AlarmRestriction.BATTERY_USE_RESTRICTED -> Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, app)
            AlarmRestriction.DO_NOT_DISTURB_SILENCES_ALARMS -> Intent(Settings.ACTION_ZEN_MODE_PRIORITY_SETTINGS)
        }
    }
}

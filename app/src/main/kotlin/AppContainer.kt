package io.github.fellenex.nfclock

import android.app.ActivityManager
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import android.os.PowerManager
import android.os.Vibrator
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import io.github.fellenex.nfclock.domain.alarms.AlarmEngine
import io.github.fellenex.nfclock.domain.alarms.AlarmRules
import io.github.fellenex.nfclock.notifications.NotificationChannels
import io.github.fellenex.nfclock.notifications.RingingNotifications
import io.github.fellenex.nfclock.notifications.SystemAlarmNotifier
import io.github.fellenex.nfclock.ringing.AlarmPlayer
import io.github.fellenex.nfclock.ringing.ServiceAlarmRinger
import io.github.fellenex.nfclock.sounds.SoundRepository
import io.github.fellenex.nfclock.storage.AlarmDatabase
import io.github.fellenex.nfclock.storage.AlarmRepositoryImpl
import io.github.fellenex.nfclock.system.PhoneSettingsReader
import io.github.fellenex.nfclock.system.SystemAlarmScheduler
import io.github.fellenex.nfclock.system.SystemClockReader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Creates the app's classes and connects them.
 *
 * It is the only class that looks up Android's system services. Others are given the ones they use.
 */
class AppContainer(context: Context, val config: AppConfig) {
    private val notificationManager = context.getSystemService(NotificationManager::class.java)
    private val alarmManager = context.getSystemService(AlarmManager::class.java)
    val powerManager: PowerManager = context.getSystemService(PowerManager::class.java)

    /** For work that must finish even if the screen or receiver that started it is gone. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val sounds = SoundRepository(context.packageName)
    private val channels = NotificationChannels(context, notificationManager, sounds)
    val clockReader = SystemClockReader(context.contentResolver)
    val phoneSettingsReader = PhoneSettingsReader(
        packageName = context.packageName,
        notificationManager = notificationManager,
        alarmManager = alarmManager,
        activityManager = context.getSystemService(ActivityManager::class.java),
        channels = channels,
    )
    val ringingNotifications = RingingNotifications(context, notificationManager, channels)
    val alarmPlayer = AlarmPlayer(
        context = context,
        audioManager = context.getSystemService(AudioManager::class.java),
        vibrator = context.getSystemService(Vibrator::class.java),
        sounds = sounds,
        alarmConfig = config.domain.alarm,
        ringingConfig = config.ringing,
    )
    val ringer = ServiceAlarmRinger(context, ringingNotifications)
    val scheduler = SystemAlarmScheduler(context, alarmManager)
    val engine = AlarmEngine(
        rules = AlarmRules(config.domain.alarm),
        repository = AlarmRepositoryImpl(openDatabase(context).alarmDao()),
        scheduler = scheduler,
        ringer = ringer,
        notifier = SystemAlarmNotifier(context, notificationManager, channels, ringer),
        clockReader = clockReader,
    )

    init {
        channels.create()
    }

    /** In device-protected storage, which can be read before the first unlock after a restart. */
    private fun openDatabase(context: Context): AlarmDatabase =
        Room.databaseBuilder<AlarmDatabase>(context.createDeviceProtectedStorageContext(), "alarms.db")
            .setDriver(AndroidSQLiteDriver())
            .build()
}

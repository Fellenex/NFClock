package io.github.fellenex.nfclock

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import io.github.fellenex.nfclock.alarms.AlarmRepositoryImpl
import io.github.fellenex.nfclock.alarms.SystemAlarmNotifier
import io.github.fellenex.nfclock.alarms.SystemAlarmScheduler
import io.github.fellenex.nfclock.clock.SystemClockReader
import io.github.fellenex.nfclock.domain.DomainConfig
import io.github.fellenex.nfclock.domain.alarms.AlarmEngine
import io.github.fellenex.nfclock.domain.alarms.AlarmRules
import io.github.fellenex.nfclock.notifications.NotificationChannels
import io.github.fellenex.nfclock.ringing.RingingNotifications
import io.github.fellenex.nfclock.ringing.ServiceAlarmRinger
import io.github.fellenex.nfclock.storage.AlarmDatabase
import io.github.fellenex.nfclock.warnings.PhoneSettingsReader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Creates the app's classes and connects them. */
class AppContainer(context: Context) {
    val config = DomainConfig()

    /** For work that must finish even if the screen or receiver that started it is gone. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val clockReader = SystemClockReader(context)
    val phoneSettingsReader = PhoneSettingsReader(context)
    val ringingNotifications = RingingNotifications(context)
    val ringer = ServiceAlarmRinger(context, ringingNotifications)
    val scheduler = SystemAlarmScheduler(context)
    val engine = AlarmEngine(
        rules = AlarmRules(config.alarm),
        repository = AlarmRepositoryImpl(openDatabase(context).alarmDao()),
        scheduler = scheduler,
        ringer = ringer,
        notifier = SystemAlarmNotifier(context, ringer),
        clockReader = clockReader,
    )

    init {
        NotificationChannels(context).create()
    }

    /** In device-protected storage, which can be read before the first unlock after a restart. */
    private fun openDatabase(context: Context): AlarmDatabase =
        Room.databaseBuilder<AlarmDatabase>(context.createDeviceProtectedStorageContext(), "alarms.db")
            .setDriver(AndroidSQLiteDriver())
            .build()
}

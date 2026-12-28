package io.github.fellenex.nfclock.storage

import androidx.room3.Database
import androidx.room3.RoomDatabase
import io.github.fellenex.nfclock.storage.data.AlarmSetRow
import io.github.fellenex.nfclock.storage.data.AlarmSetSoundRow
import io.github.fellenex.nfclock.storage.data.AlarmSessionRow
import io.github.fellenex.nfclock.storage.data.LastTrustedClockRow

/** The SQLite database that alarms are kept in. */
@Database(
    entities = [AlarmSetRow::class, AlarmSetSoundRow::class, AlarmSessionRow::class, LastTrustedClockRow::class],
    version = 1,
)
abstract class AlarmDatabase : RoomDatabase() {
    abstract fun alarmDao(): AlarmDao
}

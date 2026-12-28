package io.github.fellenex.nfclock.storage

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import io.github.fellenex.nfclock.storage.data.AlarmSessionRow
import io.github.fellenex.nfclock.storage.data.AlarmSetRow
import io.github.fellenex.nfclock.storage.data.AlarmSetSoundRow
import io.github.fellenex.nfclock.storage.data.AlarmTables
import io.github.fellenex.nfclock.storage.data.LastTrustedClockRow

/** Reads and writes the alarm tables. They are always read and replaced together, so they never disagree. */
@Dao
abstract class AlarmDao {
    @Transaction
    open suspend fun load() = AlarmTables(alarmSets(), sounds(), sessions(), lastTrustedClock())

    @Transaction
    open suspend fun replaceWith(tables: AlarmTables) {
        // Also deletes their sounds and sessions.
        deleteAlarmSets()
        deleteLastTrustedClock()
        insertAlarmSets(tables.alarmSets)
        insertSounds(tables.sounds)
        insertSessions(tables.sessions)
        tables.lastTrustedClock?.let { insertLastTrustedClock(it) }
    }

    @Query("SELECT * FROM alarm_set ORDER BY id")
    protected abstract suspend fun alarmSets(): List<AlarmSetRow>

    @Query("SELECT * FROM alarm_set_sound ORDER BY alarm_set_id, position")
    protected abstract suspend fun sounds(): List<AlarmSetSoundRow>

    @Query("SELECT * FROM session ORDER BY scheduled_start, alarm_set_id")
    protected abstract suspend fun sessions(): List<AlarmSessionRow>

    @Query("SELECT * FROM last_trusted_clock")
    protected abstract suspend fun lastTrustedClock(): LastTrustedClockRow?

    @Query("DELETE FROM alarm_set")
    protected abstract suspend fun deleteAlarmSets()

    @Query("DELETE FROM last_trusted_clock")
    protected abstract suspend fun deleteLastTrustedClock()

    @Insert
    protected abstract suspend fun insertAlarmSets(rows: List<AlarmSetRow>)

    @Insert
    protected abstract suspend fun insertSounds(rows: List<AlarmSetSoundRow>)

    @Insert
    protected abstract suspend fun insertSessions(rows: List<AlarmSessionRow>)

    @Insert
    protected abstract suspend fun insertLastTrustedClock(row: LastTrustedClockRow)
}

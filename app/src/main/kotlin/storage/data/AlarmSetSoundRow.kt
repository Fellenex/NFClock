package io.github.fellenex.nfclock.storage.data

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey

/** One of the sounds of an alarm set. */
@Entity(
    tableName = "alarm_set_sound",
    primaryKeys = ["alarm_set_id", "position"],
    foreignKeys = [
        ForeignKey(
            entity = AlarmSetRow::class,
            parentColumns = ["id"],
            childColumns = ["alarm_set_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class AlarmSetSoundRow(
    @ColumnInfo(name = "alarm_set_id") val alarmSetId: Long,
    /** Counts from 0, in the order they play. */
    val position: Int,
    @ColumnInfo(name = "sound_id") val soundId: Long,
)

package io.github.fellenex.nfclock.storage.data

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import io.github.fellenex.nfclock.domain.alarms.data.AlarmSession
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

/** An [AlarmSession]. Moments are in milliseconds since 1970. */
@Entity(
    tableName = "session",
    primaryKeys = ["alarm_set_id", "scheduled_start"],
    foreignKeys = [
        ForeignKey(
            entity = AlarmSetRow::class,
            parentColumns = ["id"],
            childColumns = ["alarm_set_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class AlarmSessionRow(
    @ColumnInfo(name = "alarm_set_id") val alarmSetId: Long,
    /** Such as 2027-03-03. */
    val date: String,
    @ColumnInfo(name = "scheduled_start") val scheduledStart: Long,
    val state: AlarmSession.State,
    @ColumnInfo(name = "first_alarm_at") val firstAlarmAt: Long?,
    @ColumnInfo(name = "alarm_number") val alarmNumber: Int,
    @ColumnInfo(name = "alarm_due_at") val alarmDueAt: Long?,
    @ColumnInfo(name = "snoozed_until") val snoozedUntil: Long?,
    @ColumnInfo(name = "ended_at") val endedAt: Long?,
    /** In milliseconds. */
    @ColumnInfo(name = "clock_offset") val clockOffset: Long,
    @ColumnInfo(name = "boot_count") val bootCount: Int,
) {
    constructor(session: AlarmSession) : this(
        alarmSetId = session.alarmSetId,
        date = session.date.toString(),
        scheduledStart = session.scheduledStart.toEpochMilli(),
        state = session.state,
        firstAlarmAt = session.firstAlarmAt?.toEpochMilli(),
        alarmNumber = session.alarmNumber,
        alarmDueAt = session.alarmDueAt?.toEpochMilli(),
        snoozedUntil = session.snoozedUntil?.toEpochMilli(),
        endedAt = session.endedAt?.toEpochMilli(),
        clockOffset = session.clockOffset.toMillis(),
        bootCount = session.bootCount,
    )

    fun toAlarmSession() = AlarmSession(
        alarmSetId = alarmSetId,
        date = LocalDate.parse(date),
        scheduledStart = Instant.ofEpochMilli(scheduledStart),
        state = state,
        firstAlarmAt = firstAlarmAt?.let(Instant::ofEpochMilli),
        alarmNumber = alarmNumber,
        alarmDueAt = alarmDueAt?.let(Instant::ofEpochMilli),
        snoozedUntil = snoozedUntil?.let(Instant::ofEpochMilli),
        endedAt = endedAt?.let(Instant::ofEpochMilli),
        clockOffset = Duration.ofMillis(clockOffset),
        bootCount = bootCount,
    )
}

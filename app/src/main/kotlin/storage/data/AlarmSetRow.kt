package io.github.fellenex.nfclock.storage.data

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import io.github.fellenex.nfclock.domain.alarms.data.AlarmSchedule
import io.github.fellenex.nfclock.domain.alarms.data.AlarmSet
import io.github.fellenex.nfclock.domain.alarms.data.SilencingStyle
import io.github.fellenex.nfclock.domain.mathPuzzles.data.PuzzleLevel
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime

/** An [AlarmSet], apart from its sounds. Moments are in milliseconds since 1970. */
@Entity(tableName = "alarm_set")
data class AlarmSetRow(
    @PrimaryKey val id: Long,
    val name: String,
    val enabled: Boolean,
    @ColumnInfo(name = "active_from") val activeFrom: Long,
    val mode: Mode,
    /** Such as 07:00. */
    @ColumnInfo(name = "start_time") val startTime: String,
    /** Marathon only. */
    @ColumnInfo(name = "end_time") val endTime: String?,
    @ColumnInfo(name = "interval_minutes") val intervalMinutes: Int,
    /** Such as MONDAY,FRIDAY. Empty means every day. */
    val days: String,
    val vibrate: Boolean,
    @ColumnInfo(name = "silencing_style") val silencingStyle: Style,
    /** Math puzzle only. */
    @ColumnInfo(name = "puzzle_level") val puzzleLevel: PuzzleLevel?,
    /** NFC tap only. */
    @ColumnInfo(name = "tag_id") val tagId: Long?,
) {
    constructor(set: AlarmSet) : this(
        id = set.id,
        name = set.name,
        enabled = set.enabled,
        activeFrom = set.activeFrom.toEpochMilli(),
        mode = when (set.schedule) {
            is AlarmSchedule.Classic -> Mode.CLASSIC
            is AlarmSchedule.Marathon -> Mode.MARATHON
        },
        startTime = set.schedule.start.toString(),
        endTime = (set.schedule as? AlarmSchedule.Marathon)?.end?.toString(),
        intervalMinutes = set.schedule.intervalMinutes,
        days = set.days.sorted().joinToString(","),
        vibrate = set.vibrate,
        silencingStyle = when (set.silencing) {
            SilencingStyle.ScreenTap -> Style.SCREEN_TAP
            is SilencingStyle.MathPuzzle -> Style.MATH_PUZZLE
            is SilencingStyle.NfcTap -> Style.NFC_TAP
        },
        puzzleLevel = (set.silencing as? SilencingStyle.MathPuzzle)?.level,
        tagId = (set.silencing as? SilencingStyle.NfcTap)?.tagId,
    )

    fun toAlarmSet(soundIds: List<Long>): AlarmSet {
        val start = LocalTime.parse(startTime)
        return AlarmSet(
            id = id,
            schedule = when (mode) {
                Mode.CLASSIC -> AlarmSchedule.Classic(start, intervalMinutes)
                Mode.MARATHON -> AlarmSchedule.Marathon(start, LocalTime.parse(endTime!!), intervalMinutes)
            },
            silencing = when (silencingStyle) {
                Style.SCREEN_TAP -> SilencingStyle.ScreenTap
                Style.MATH_PUZZLE -> SilencingStyle.MathPuzzle(puzzleLevel!!)
                Style.NFC_TAP -> SilencingStyle.NfcTap(tagId!!)
            },
            soundIds = soundIds,
            name = name,
            days = days.split(",").filter { it.isNotEmpty() }.map(DayOfWeek::valueOf).toSet(),
            vibrate = vibrate,
            enabled = enabled,
            activeFrom = Instant.ofEpochMilli(activeFrom),
        )
    }

    /** The kinds of [AlarmSchedule]. */
    enum class Mode { CLASSIC, MARATHON }

    /** The kinds of [SilencingStyle]. */
    enum class Style { SCREEN_TAP, MATH_PUZZLE, NFC_TAP }
}

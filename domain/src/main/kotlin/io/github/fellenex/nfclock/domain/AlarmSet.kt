package io.github.fellenex.nfclock.domain

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime

const val DEFAULT_SNOOZE_MINUTES = 10

private const val MINUTES_PER_DAY = 24 * 60

data class AlarmSet(
    /** Also gives the order of creation, which decides which set rings if two start together. */
    val id: Long,
    val schedule: Schedule,
    val silencing: SilencingStyle,
    /** In the order they play. */
    val soundIds: List<Long>,
    val name: String = "",
    /** Empty means every day. */
    val days: Set<DayOfWeek> = emptySet(),
    val vibrate: Boolean = true,
    val enabled: Boolean = true,
    /** Start times before this are ignored. Set by [AlarmRules.save]. */
    val activeFrom: Instant = Instant.EPOCH,
) {
    /** @param alarmNumber counts from 1 in each session. */
    fun soundIdFor(alarmNumber: Int): Long = soundIds[(alarmNumber - 1) % soundIds.size]

    fun problems(): Set<Problem> = buildSet {
        val schedule = schedule
        if (schedule.intervalMinutes < 1) add(Problem.INTERVAL_TOO_SHORT)
        if (schedule is Schedule.Marathon) {
            if (schedule.start == schedule.end) {
                add(Problem.END_SAME_AS_START)
            } else if (schedule.intervalMinutes > schedule.lengthMinutes) {
                add(Problem.INTERVAL_TOO_LONG)
            }
        }
        if (soundIds.isEmpty()) add(Problem.NO_SOUND)
    }

    enum class Problem { INTERVAL_TOO_SHORT, INTERVAL_TOO_LONG, END_SAME_AS_START, NO_SOUND }
}

sealed interface Schedule {
    val start: LocalTime

    /** The snooze interval in Classic, the gap between alarms in Marathon. */
    val intervalMinutes: Int

    /** How many alarms follow the first one. */
    val laterAlarms: Int

    data class Classic(
        override val start: LocalTime,
        override val intervalMinutes: Int = DEFAULT_SNOOZE_MINUTES,
    ) : Schedule {
        override val laterAlarms get() = 0
    }

    data class Marathon(
        override val start: LocalTime,
        /** On the next day if it is earlier than [start]. */
        val end: LocalTime,
        override val intervalMinutes: Int,
    ) : Schedule {
        val lengthMinutes: Int
            get() = Math.floorMod(end.toSecondOfDay() / 60 - start.toSecondOfDay() / 60, MINUTES_PER_DAY)

        override val laterAlarms get() = lengthMinutes / intervalMinutes
    }
}

sealed interface SilencingStyle {
    data object ScreenTap : SilencingStyle
    data class MathPuzzle(val level: PuzzleLevel = PuzzleLevel.MEDIUM) : SilencingStyle
    data class NfcTap(val tagId: Long) : SilencingStyle
}

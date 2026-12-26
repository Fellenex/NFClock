package io.github.fellenex.nfclock.domain.alarms.data

import java.time.Duration
import java.time.LocalTime

private const val MINUTES_PER_DAY = 24 * 60

/** When an alarm set rings on a day it is due. */
sealed interface AlarmSchedule {
    val start: LocalTime

    /** The snooze interval in Classic, the gap between alarms in Marathon. */
    val intervalMinutes: Int

    val interval: Duration get() = Duration.ofMinutes(intervalMinutes.toLong())

    /** How many alarms follow the first one. */
    val laterAlarms: Int

    /** Rings once, and again after each snooze. */
    data class Classic(
        override val start: LocalTime,
        override val intervalMinutes: Int,
    ) : AlarmSchedule {
        override val laterAlarms get() = 0
    }

    /** Rings again and again from [start] to [end]. It cannot be snoozed. */
    data class Marathon(
        override val start: LocalTime,
        /** On the next day if it is earlier than [start]. */
        val end: LocalTime,
        override val intervalMinutes: Int,
    ) : AlarmSchedule {
        val lengthMinutes: Int
            get() = Math.floorMod(end.toSecondOfDay() / 60 - start.toSecondOfDay() / 60, MINUTES_PER_DAY)

        override val laterAlarms get() = lengthMinutes / intervalMinutes
    }
}

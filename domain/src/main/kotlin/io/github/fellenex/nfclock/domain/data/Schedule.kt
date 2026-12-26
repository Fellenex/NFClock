package io.github.fellenex.nfclock.domain.data

import java.time.LocalTime

private const val MINUTES_PER_DAY = 24 * 60

sealed interface Schedule {
    val start: LocalTime

    /** The snooze interval in Classic, the gap between alarms in Marathon. */
    val intervalMinutes: Int

    /** How many alarms follow the first one. */
    val laterAlarms: Int

    data class Classic(
        override val start: LocalTime,
        override val intervalMinutes: Int,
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

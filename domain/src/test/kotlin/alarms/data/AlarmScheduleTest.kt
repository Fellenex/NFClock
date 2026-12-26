package io.github.fellenex.nfclock.domain.alarms.data

import io.github.fellenex.nfclock.domain._support.classic
import io.github.fellenex.nfclock.domain._support.marathon
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments.argumentSet
import org.junit.jupiter.params.provider.MethodSource
import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

/** How many alarms a schedule has, and how far apart they are. */
class AlarmScheduleTest {
    @Test
    fun `the Classic constructor takes its values in the expected order`() {
        val byName = AlarmSchedule.Classic(
            start = LocalTime.of(7, 0),
            intervalMinutes = 10,
        )
        val byPosition = AlarmSchedule.Classic(
            LocalTime.of(7, 0),
            10,
        )
        assertEquals(byName, byPosition)
    }

    @Test
    fun `the Marathon constructor takes its values in the expected order`() {
        val byName = AlarmSchedule.Marathon(
            start = LocalTime.of(8, 0),
            end = LocalTime.of(9, 0),
            intervalMinutes = 15,
        )
        val byPosition = AlarmSchedule.Marathon(
            LocalTime.of(8, 0),
            LocalTime.of(9, 0),
            15,
        )
        assertEquals(byName, byPosition)
    }

    @ParameterizedTest
    @MethodSource("alarmTimes")
    fun `alarm times from the domain model`(schedule: AlarmSchedule, expected: List<String>) {
        val times = (0..schedule.laterAlarms).map {
            schedule.start.plusMinutes(it.toLong() * schedule.intervalMinutes).toString()
        }
        assertEquals(expected, times)
    }

    private companion object {
        /** Schedule, and when its alarms ring. */
        @JvmStatic
        fun alarmTimes() = listOf(
            argumentSet("classic", classic(1, "07:00").schedule, listOf("07:00")),
            argumentSet(
                "marathon that ends on an alarm",
                marathon(1, "08:00", "09:00", every = 15).schedule,
                listOf("08:00", "08:15", "08:30", "08:45", "09:00"),
            ),
            argumentSet(
                "marathon that ends between alarms",
                marathon(1, "08:00", "09:00", every = 25).schedule,
                listOf("08:00", "08:25", "08:50"),
            ),
            argumentSet(
                "marathon past midnight",
                marathon(1, "23:50", "00:10", every = 10).schedule,
                listOf("23:50", "00:00", "00:10"),
            ),
        )
    }
}

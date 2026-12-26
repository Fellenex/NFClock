package io.github.fellenex.nfclock.domain

import io.github.fellenex.nfclock.domain._support.classic
import io.github.fellenex.nfclock.domain._support.marathon
import io.github.fellenex.nfclock.domain.data.AlarmSet
import io.github.fellenex.nfclock.domain.data.AlarmSet.Problem
import io.github.fellenex.nfclock.domain.data.DomainConfig
import io.github.fellenex.nfclock.domain.data.PuzzleLevel
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments.argumentSet
import org.junit.jupiter.params.provider.MethodSource

/** What an alarm set works out about itself: its alarm times, its sounds and what is wrong with it. */
class AlarmSetTest {
    @ParameterizedTest
    @MethodSource("alarmTimes")
    fun `alarm times from the domain model`(set: AlarmSet, expected: List<String>) {
        val schedule = set.schedule
        val times = (0..schedule.laterAlarms).map {
            schedule.start.plusMinutes(it.toLong() * schedule.intervalMinutes).toString()
        }
        assertEquals(expected, times)
    }

    @ParameterizedTest
    @MethodSource("problems")
    fun `problems name the field that is wrong`(set: AlarmSet, expected: Set<Problem>) {
        assertEquals(expected, set.problems())
    }

    @Test
    fun `sounds play in order and then start again`() {
        val set = classic(1, "07:00").copy(soundIds = listOf(10, 20))
        assertEquals(listOf<Long>(10, 20, 10, 20, 10), (1..5).map(set::soundIdFor))
    }

    @Test
    fun `snooze and puzzle defaults`() {
        assertEquals(10, DomainConfig().alarm.defaultSnoozeMinutes)
        assertEquals(PuzzleLevel.MEDIUM, DomainConfig().puzzle.defaultLevel)
    }

    private companion object {
        /** Alarm set, and when its alarms ring. */
        @JvmStatic
        fun alarmTimes() = listOf(
            argumentSet("classic", classic(1, "07:00"), listOf("07:00")),
            argumentSet(
                "marathon that ends on an alarm",
                marathon(1, "08:00", "09:00", every = 15),
                listOf("08:00", "08:15", "08:30", "08:45", "09:00"),
            ),
            argumentSet(
                "marathon that ends between alarms",
                marathon(1, "08:00", "09:00", every = 25),
                listOf("08:00", "08:25", "08:50"),
            ),
            argumentSet(
                "marathon past midnight",
                marathon(1, "23:50", "00:10", every = 10),
                listOf("23:50", "00:00", "00:10"),
            ),
        )

        /** Alarm set, and what is wrong with it. */
        @JvmStatic
        fun problems() = listOf(
            argumentSet("valid classic", classic(1, "07:00"), emptySet<Problem>()),
            argumentSet("longest interval allowed", marathon(1, "08:00", "09:00", every = 60), emptySet<Problem>()),
            argumentSet("no snooze interval", classic(1, "07:00", snooze = 0), setOf(Problem.INTERVAL_TOO_SHORT)),
            argumentSet("interval too long", marathon(1, "08:00", "09:00", every = 61), setOf(Problem.INTERVAL_TOO_LONG)),
            argumentSet("ends when it starts", marathon(1, "08:00", "08:00", every = 5), setOf(Problem.END_SAME_AS_START)),
            argumentSet(
                "two problems at once",
                marathon(1, "08:00", "09:00", every = 0).copy(soundIds = emptyList()),
                setOf(Problem.INTERVAL_TOO_SHORT, Problem.NO_SOUND),
            ),
        )
    }
}

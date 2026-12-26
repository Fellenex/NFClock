package io.github.fellenex.nfclock.domain

import io.github.fellenex.nfclock.domain.AlarmSet.Problem
import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

class AlarmSetTest {
    private fun alarmTimes(schedule: Schedule) = (0..schedule.laterAlarms).map {
        schedule.start.plusMinutes(it.toLong() * schedule.intervalMinutes).toString()
    }

    @Test
    fun `alarm times from the domain model`() {
        assertEquals(listOf("07:00"), alarmTimes(classic(1, "07:00").schedule))
        assertEquals(
            listOf("08:00", "08:15", "08:30", "08:45", "09:00"),
            alarmTimes(marathon(1, "08:00", "09:00", every = 15).schedule),
        )
        assertEquals(listOf("08:00", "08:25", "08:50"), alarmTimes(marathon(1, "08:00", "09:00", every = 25).schedule))
        assertEquals(listOf("23:50", "00:00", "00:10"), alarmTimes(marathon(1, "23:50", "00:10", every = 10).schedule))
    }

    @Test
    fun `sounds play in order and then start again`() {
        val set = classic(1, "07:00").copy(soundIds = listOf(10, 20))
        assertEquals(listOf<Long>(10, 20, 10, 20, 10), (1..5).map(set::soundIdFor))
    }

    @Test
    fun `snooze and puzzle defaults`() {
        assertEquals(10, Schedule.Classic(LocalTime.of(7, 0)).intervalMinutes)
        assertEquals(PuzzleLevel.MEDIUM, SilencingStyle.MathPuzzle().level)
    }

    @Test
    fun `problems name the field that is wrong`() {
        assertEquals(emptySet(), classic(1, "07:00").problems())
        assertEquals(emptySet(), marathon(1, "08:00", "09:00", every = 60).problems())
        assertEquals(setOf(Problem.INTERVAL_TOO_SHORT), classic(1, "07:00", snooze = 0).problems())
        assertEquals(setOf(Problem.INTERVAL_TOO_LONG), marathon(1, "08:00", "09:00", every = 61).problems())
        assertEquals(setOf(Problem.END_SAME_AS_START), marathon(1, "08:00", "08:00", every = 5).problems())
        assertEquals(
            setOf(Problem.INTERVAL_TOO_SHORT, Problem.NO_SOUND),
            marathon(1, "08:00", "09:00", every = 0).copy(soundIds = emptyList()).problems(),
        )
    }
}

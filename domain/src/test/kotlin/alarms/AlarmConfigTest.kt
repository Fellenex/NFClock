package io.github.fellenex.nfclock.domain.alarms

import io.github.fellenex.nfclock.domain._support.hours
import io.github.fellenex.nfclock.domain._support.minutes
import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** The default times, and the ones that are refused. */
class AlarmConfigTest {
    @Test
    fun `the constructor takes its values in the expected order`() {
        val byName = AlarmConfig(
            ringFor = 1.minutes,
            skipWindow = 2.minutes,
            defaultSnoozeMinutes = 3,
            checkEvery = 4.minutes,
            clockTolerance = 5.minutes,
            sameStartWithin = 6.minutes,
            keepSessionsFor = 240.hours,
            volumeDuringCall = 0.5f,
            bundledSoundId = 7,
            defaultStart = LocalTime.of(8, 0),
        )
        val byPosition = AlarmConfig(
            1.minutes,
            2.minutes,
            3,
            4.minutes,
            5.minutes,
            6.minutes,
            240.hours,
            0.5f,
            7,
            LocalTime.of(8, 0),
        )
        assertEquals(byName, byPosition)
    }

    @Test
    fun `a new classic alarm snoozes for 10 minutes`() {
        assertEquals(10, AlarmConfig().defaultSnoozeMinutes)
    }

    @Test
    fun `a config that could never work is refused`() {
        assertFailsWith<IllegalArgumentException> { AlarmConfig(checkEvery = 0.minutes) }
        assertFailsWith<IllegalArgumentException> { AlarmConfig(keepSessionsFor = 168.hours) }
    }
}

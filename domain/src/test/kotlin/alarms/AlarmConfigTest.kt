package io.github.fellenex.nfclock.domain.alarms

import io.github.fellenex.nfclock.domain._support.hours
import io.github.fellenex.nfclock.domain._support.minutes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** The default times, and the ones that are refused. */
class AlarmConfigTest {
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

package io.github.fellenex.nfclock.domain.alarms.data

import io.github.fellenex.nfclock.domain._support.classic
import io.github.fellenex.nfclock.domain._support.minutes
import io.github.fellenex.nfclock.domain.clock.PhoneClock
import java.time.Instant
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Which day an alarm set next starts on. */
class AlarmSetStatusTest {
    private val set = classic(1, "07:00")

    /** 23:30 on 2 March in Toronto, and already 3 March in UTC. */
    private val clock =
        PhoneClock(Instant.parse("2027-03-03T04:30:00Z"), 5.minutes, bootCount = 1, zone = ZoneId.of("America/Toronto"))

    @Test
    fun `the constructor takes its values in the expected order`() {
        assertEquals(AlarmSetStatus(set = set, nextStart = clock.now), AlarmSetStatus(set, clock.now))
    }

    @Test
    fun `days are counted by the calendar in the phone's time zone`() {
        fun daysUntil(time: String) = AlarmSetStatus(set, Instant.parse(time)).daysUntilNextStart(clock)
        assertEquals(0, daysUntil("2027-03-03T04:59:00Z"))
        assertEquals(1, daysUntil("2027-03-03T05:00:00Z"))
        assertEquals(7, daysUntil("2027-03-09T12:00:00Z"))
    }

    @Test
    fun `a set that is off has no next day`() {
        assertNull(AlarmSetStatus(set, nextStart = null).daysUntilNextStart(clock))
    }
}

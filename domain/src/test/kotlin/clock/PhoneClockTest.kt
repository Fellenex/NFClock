package io.github.fellenex.nfclock.domain.clock

import io.github.fellenex.nfclock.domain._support.hours
import io.github.fellenex.nfclock.domain._support.minutes
import java.time.Instant
import java.time.ZoneOffset.UTC
import kotlin.test.Test
import kotlin.test.assertEquals

/** Telling a clock that was changed from time passing. */
class PhoneClockTest {
    private val clock = PhoneClock(Instant.parse("2027-03-03T07:00:00Z"), sinceBoot = 5.minutes, bootCount = 1, zone = UTC)

    @Test
    fun `the constructor takes its values in the expected order`() {
        val byName = PhoneClock(
            now = Instant.parse("2027-03-03T07:00:00Z"),
            sinceBoot = 1.minutes,
            bootCount = 2,
            zone = UTC,
        )
        val byPosition = PhoneClock(
            Instant.parse("2027-03-03T07:00:00Z"),
            1.minutes,
            2,
            UTC,
        )
        assertEquals(byName, byPosition)
    }

    @Test
    fun `the offset stays the same as time passes`() {
        val later = clock.copy(now = clock.now + 1.hours, sinceBoot = clock.sinceBoot + 1.hours)
        assertEquals(clock.offset, later.offset)
    }

    @Test
    fun `the offset moves by as much as the clock is changed`() {
        assertEquals(1.hours, clock.copy(now = clock.now + 1.hours).offset - clock.offset)
    }
}

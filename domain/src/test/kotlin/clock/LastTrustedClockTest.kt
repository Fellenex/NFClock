package io.github.fellenex.nfclock.domain.clock

import io.github.fellenex.nfclock.domain._support.minutes
import java.time.Instant
import java.time.ZoneOffset.UTC
import kotlin.test.Test
import kotlin.test.assertEquals

/** Notices when its properties are reordered. */
class LastTrustedClockTest {
    @Test
    fun `the constructor takes its values in the expected order`() {
        val byName = LastTrustedClock(
            time = Instant.parse("2027-03-03T07:00:00Z"),
            clockOffset = 1.minutes,
            bootCount = 2,
            zone = UTC,
        )
        val byPosition = LastTrustedClock(
            Instant.parse("2027-03-03T07:00:00Z"),
            1.minutes,
            2,
            UTC,
        )
        assertEquals(byName, byPosition)
    }
}

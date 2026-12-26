package io.github.fellenex.nfclock.domain.alarms.data

import java.time.Instant
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

/** Notices when its properties are reordered. */
class AlarmStartTest {
    @Test
    fun `the constructor takes its values in the expected order`() {
        val byName = AlarmStart(
            date = LocalDate.parse("2027-03-03"),
            at = Instant.parse("2027-03-03T07:00:00Z"),
        )
        val byPosition = AlarmStart(
            LocalDate.parse("2027-03-03"),
            Instant.parse("2027-03-03T07:00:00Z"),
        )
        assertEquals(byName, byPosition)
    }
}

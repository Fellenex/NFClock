package io.github.fellenex.nfclock.storage.data

import kotlin.test.Test
import kotlin.test.assertEquals

/** Notices when its properties are reordered. */
class LastTrustedClockRowTest {
    @Test
    fun `the constructor takes its values in the expected order`() {
        val byName = LastTrustedClockRow(
            time = 1,
            clockOffset = 2,
            bootCount = 3,
            timeZone = "UTC",
        )
        val byPosition = LastTrustedClockRow(
            1,
            2,
            3,
            "UTC",
        )
        assertEquals(byName, byPosition)
    }
}

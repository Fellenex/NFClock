package io.github.fellenex.nfclock.domain.alarms.data

import kotlin.test.Test
import kotlin.test.assertEquals

/** Notices when a reason is added, removed or renamed. */
class AlarmRefusalTest {
    @Test
    fun `these are all the reasons`() {
        val expected = listOf(
            "SESSION_NOT_CURRENT", "NOT_ALLOWED", "SET_IS_ACTIVE", "WOULD_TAKE_OVER", "INVALID_SET", "UNKNOWN_SET",
        )
        assertEquals(expected, AlarmRefusal.entries.map { it.name })
    }
}

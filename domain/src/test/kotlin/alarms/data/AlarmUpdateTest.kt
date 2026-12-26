package io.github.fellenex.nfclock.domain.alarms.data

import io.github.fellenex.nfclock.domain.alarms.data.AlarmSession.State
import java.time.Instant
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

/** Notices when its properties are reordered. */
class AlarmUpdateTest {
    @Test
    fun `the constructor takes its values in the expected order`() {
        val missed = AlarmSession(1, LocalDate.parse("2027-03-03"), Instant.parse("2027-03-03T07:00:00Z"), State.MISSED)
        val byName = AlarmUpdate(
            state = AlarmState(sessions = listOf(missed)),
            missed = listOf(missed),
            refusal = AlarmRefusal.NOT_ALLOWED,
        )
        val byPosition = AlarmUpdate(
            AlarmState(sessions = listOf(missed)),
            listOf(missed),
            AlarmRefusal.NOT_ALLOWED,
        )
        assertEquals(byName, byPosition)
    }
}

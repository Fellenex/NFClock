package io.github.fellenex.nfclock.domain.alarms.data

import io.github.fellenex.nfclock.domain._support.classic
import java.time.Instant
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** What screens are told about alarms. */
class AlarmOverviewTest {
    private val sets = listOf(AlarmSetStatus(classic(1, "07:00"), null), AlarmSetStatus(classic(2, "08:00"), null))
    private val session =
        AlarmSession(2, LocalDate.of(2027, 3, 3), Instant.EPOCH, AlarmSession.State.RINGING)

    @Test
    fun `the constructor takes its values in the expected order`() {
        assertEquals(AlarmOverview(sets = sets, activeSession = session), AlarmOverview(sets, session))
    }

    @Test
    fun `the active set is the one the session belongs to`() {
        assertEquals(sets[1].set, AlarmOverview(sets, session).activeSet)
        assertNull(AlarmOverview(sets, activeSession = null).activeSet)
    }
}

package io.github.fellenex.nfclock.domain.alarms.data

import io.github.fellenex.nfclock.domain._support.classic
import io.github.fellenex.nfclock.domain._support.minutes
import io.github.fellenex.nfclock.domain.alarms.data.AlarmSession.State
import io.github.fellenex.nfclock.domain.clock.LastTrustedClock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset.UTC
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Finding things in the state. */
class AlarmStateTest {
    private val silenced = AlarmSession(1, LocalDate.parse("2027-03-02"), Instant.parse("2027-03-02T07:00:00Z"), State.SILENCED)
    private val ringing = AlarmSession(1, LocalDate.parse("2027-03-03"), Instant.parse("2027-03-03T07:00:00Z"), State.RINGING)

    @Test
    fun `the constructor takes its values in the expected order`() {
        val lastTrustedClock = LastTrustedClock(Instant.parse("2027-03-03T07:00:00Z"), 1.minutes, 2, UTC)
        val byName = AlarmState(
            sets = listOf(classic(1, "07:00")),
            sessions = listOf(ringing),
            lastTrustedClock = lastTrustedClock,
        )
        val byPosition = AlarmState(
            listOf(classic(1, "07:00")),
            listOf(ringing),
            lastTrustedClock,
        )
        assertEquals(byName, byPosition)
    }

    @Test
    fun `the active session is the one that has not ended`() {
        assertEquals(ringing, AlarmState(sessions = listOf(silenced, ringing)).activeSession)
        assertNull(AlarmState(sessions = listOf(silenced)).activeSession)
    }

    @Test
    fun `a set is found by its id`() {
        val state = AlarmState(sets = listOf(classic(1, "07:00"), classic(2, "08:00")))
        assertEquals(classic(2, "08:00"), state.set(2))
        assertNull(state.set(3))
    }
}

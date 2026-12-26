package io.github.fellenex.nfclock.domain.alarms.data

import io.github.fellenex.nfclock.domain._support.minutes
import io.github.fellenex.nfclock.domain.alarms.data.AlarmSession.State
import java.time.Instant
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/** Which sessions are active, and how they are told apart. */
class AlarmSessionTest {
    private val session = AlarmSession(
        alarmSetId = 1,
        date = LocalDate.parse("2027-03-03"),
        scheduledStart = Instant.parse("2027-03-03T07:00:00Z"),
        state = State.RINGING,
    )

    @Test
    fun `the constructor takes its values in the expected order`() {
        val byName = AlarmSession(
            alarmSetId = 1,
            date = LocalDate.parse("2027-03-03"),
            scheduledStart = Instant.parse("2027-03-03T07:00:00Z"),
            state = State.SNOOZED,
            firstAlarmAt = Instant.parse("2027-03-03T07:01:00Z"),
            alarmNumber = 2,
            alarmDueAt = Instant.parse("2027-03-03T07:02:00Z"),
            snoozedUntil = Instant.parse("2027-03-03T07:03:00Z"),
            endedAt = Instant.parse("2027-03-03T07:04:00Z"),
            clockOffset = 5.minutes,
            bootCount = 6,
        )
        val byPosition = AlarmSession(
            1,
            LocalDate.parse("2027-03-03"),
            Instant.parse("2027-03-03T07:00:00Z"),
            State.SNOOZED,
            Instant.parse("2027-03-03T07:01:00Z"),
            2,
            Instant.parse("2027-03-03T07:02:00Z"),
            Instant.parse("2027-03-03T07:03:00Z"),
            Instant.parse("2027-03-03T07:04:00Z"),
            5.minutes,
            6,
        )
        assertEquals(byName, byPosition)
    }

    @Test
    fun `the Key constructor takes its values in the expected order`() {
        val byName = AlarmSession.Key(
            alarmSetId = 1,
            scheduledStart = Instant.parse("2027-03-03T07:00:00Z"),
        )
        val byPosition = AlarmSession.Key(
            1,
            Instant.parse("2027-03-03T07:00:00Z"),
        )
        assertEquals(byName, byPosition)
    }

    @Test
    fun `these are all the states`() {
        val expected = listOf(
            "RINGING", "SNOOZED", "SILENCED", "EMERGENCY_STOPPED", "SKIPPED", "SUPERSEDED", "MISSED", "PASSED",
        )
        assertEquals(expected, State.entries.map { it.name })
    }

    @Test
    fun `only ringing and snoozed sessions are active`() {
        assertEquals(listOf(State.RINGING, State.SNOOZED), State.entries.filter { session.copy(state = it).isActive })
    }

    @Test
    fun `a session keeps its key while it changes`() {
        assertEquals(session.key, session.copy(state = State.SILENCED, alarmNumber = 2).key)
    }

    @Test
    fun `two starts on the same date have different keys`() {
        val repeated = session.copy(scheduledStart = Instant.parse("2027-03-04T06:00:00Z"))
        assertNotEquals(session.key, repeated.key)
    }
}

package io.github.fellenex.nfclock.storage.data

import io.github.fellenex.nfclock.domain.alarms.data.AlarmSchedule
import io.github.fellenex.nfclock.domain.alarms.data.AlarmSession
import io.github.fellenex.nfclock.domain.alarms.data.AlarmSet
import io.github.fellenex.nfclock.domain.alarms.data.AlarmState
import io.github.fellenex.nfclock.domain.alarms.data.SilencingStyle
import io.github.fellenex.nfclock.domain.clock.LastTrustedClock
import io.github.fellenex.nfclock.domain.mathPuzzles.data.PuzzleLevel
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals

/** Everything about alarms survives being turned into rows and back. */
class AlarmTablesTest {
    private val classic = AlarmSet(
        id = 1,
        schedule = AlarmSchedule.Classic(LocalTime.of(7, 0), 10),
        silencing = SilencingStyle.ScreenTap,
        soundIds = listOf(1),
    )
    private val marathon = AlarmSet(
        id = 2,
        schedule = AlarmSchedule.Marathon(LocalTime.of(23, 50), LocalTime.of(0, 10), 5),
        silencing = SilencingStyle.MathPuzzle(PuzzleLevel.entries.last()),
        soundIds = listOf(3, 1, 3),
        name = "Late",
        days = setOf(DayOfWeek.SUNDAY, DayOfWeek.MONDAY),
        vibrate = false,
        enabled = false,
        activeFrom = Instant.ofEpochMilli(1_800_000_000_123),
    )
    private val withTag = classic.copy(id = 3, silencing = SilencingStyle.NfcTap(tagId = 4))

    private fun assertSurvives(state: AlarmState) = assertEquals(state, AlarmTables(state).toState())

    @Test
    fun `nothing at all`() = assertSurvives(AlarmState())

    @Test
    fun `alarm sets of every kind`() = assertSurvives(AlarmState(listOf(classic, marathon, withTag)))

    @Test
    fun `sessions in every state`() = assertSurvives(
        AlarmState(
            listOf(classic),
            AlarmSession.State.entries.map {
                AlarmSession(1, LocalDate.of(2027, 3, 3), Instant.ofEpochMilli(it.ordinal.toLong()), it)
            },
        ),
    )

    @Test
    fun `every value of a session and the clock`() = assertSurvives(
        AlarmState(
            listOf(classic),
            listOf(
                AlarmSession(
                    alarmSetId = 1,
                    date = LocalDate.of(2027, 3, 3),
                    scheduledStart = Instant.ofEpochMilli(1),
                    state = AlarmSession.State.SNOOZED,
                    firstAlarmAt = Instant.ofEpochMilli(2),
                    alarmNumber = 3,
                    alarmDueAt = Instant.ofEpochMilli(4),
                    snoozedUntil = Instant.ofEpochMilli(5),
                    endedAt = Instant.ofEpochMilli(6),
                    clockOffset = Duration.ofMillis(7),
                    bootCount = 8,
                ),
            ),
            LastTrustedClock(Instant.ofEpochMilli(9), Duration.ofMillis(10), 11, ZoneId.of("America/Toronto")),
        ),
    )
}

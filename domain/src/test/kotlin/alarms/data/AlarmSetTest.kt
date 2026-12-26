package io.github.fellenex.nfclock.domain.alarms.data

import io.github.fellenex.nfclock.domain._support.classic
import io.github.fellenex.nfclock.domain._support.marathon
import io.github.fellenex.nfclock.domain.alarms.data.AlarmSet.Problem
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments.argumentSet
import org.junit.jupiter.params.provider.MethodSource
import java.time.DayOfWeek.WEDNESDAY
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset.UTC
import kotlin.test.Test
import kotlin.test.assertEquals

/** When an alarm set starts, which sound it plays and what is wrong with it. */
class AlarmSetTest {
    private val weekly = classic(1, "07:00", days = setOf(WEDNESDAY))

    @Test
    fun `the constructor takes its values in the expected order`() {
        val byName = AlarmSet(
            id = 1,
            schedule = AlarmSchedule.Classic(LocalTime.of(7, 0), 10),
            silencing = SilencingStyle.ScreenTap,
            soundIds = listOf(2),
            name = "Work",
            days = setOf(WEDNESDAY),
            vibrate = true,
            enabled = false,
            activeFrom = Instant.parse("2027-03-03T07:00:00Z"),
        )
        val byPosition = AlarmSet(
            1,
            AlarmSchedule.Classic(LocalTime.of(7, 0), 10),
            SilencingStyle.ScreenTap,
            listOf(2),
            "Work",
            setOf(WEDNESDAY),
            true,
            false,
            Instant.parse("2027-03-03T07:00:00Z"),
        )
        assertEquals(byName, byPosition)
    }

    @ParameterizedTest
    @MethodSource("daylightSavingStarts")
    fun `a start on the day the clocks change`(start: String, date: String, expected: String) {
        val actual = classic(1, start).startOn(LocalDate.parse(date), ZoneId.of("America/Toronto"))
        assertEquals(AlarmStart(LocalDate.parse(date), Instant.parse(expected)), actual)
    }

    @ParameterizedTest
    @MethodSource("latestStarts")
    fun `the latest start of a weekly set`(now: String, expected: String) {
        assertEquals(Instant.parse(expected), weekly.latestStart(Instant.parse(now), UTC)?.at)
    }

    @Test
    fun `the next starts of a weekly set cover two weeks`() {
        val starts = weekly.startsFrom(Instant.parse("2027-03-03T07:00:00Z"), UTC).map { it.date.toString() }.toList()
        assertEquals(listOf("2027-03-03", "2027-03-10", "2027-03-17"), starts)
    }

    @Test
    fun `these are all the problems`() {
        val expected = listOf("INTERVAL_TOO_SHORT", "INTERVAL_TOO_LONG", "END_SAME_AS_START", "NO_SOUND")
        assertEquals(expected, Problem.entries.map { it.name })
    }

    @ParameterizedTest
    @MethodSource("problems")
    fun `problems name the field that is wrong`(set: AlarmSet, expected: Set<Problem>) {
        assertEquals(expected, set.problems())
    }

    @Test
    fun `sounds play in order and then start again`() {
        val set = classic(1, "07:00").copy(soundIds = listOf(10, 20))
        assertEquals(listOf<Long>(10, 20, 10, 20, 10), (1..5).map(set::soundIdFor))
    }

    private companion object {
        /** When the set starts, the date, and the moment that should be. */
        @JvmStatic
        fun daylightSavingStarts() = listOf(
            argumentSet("a time that does not exist moves forward", "02:30", "2027-03-14", "2027-03-14T07:30:00Z"),
            argumentSet("a time that comes round twice is the first", "01:30", "2027-11-07", "2027-11-07T05:30:00Z"),
        )

        /** The time now, and when the set last started. */
        @JvmStatic
        fun latestStarts() = listOf(
            argumentSet("at the start", "2027-03-03T07:00:00Z", "2027-03-03T07:00:00Z"),
            argumentSet("just before it, a week ago", "2027-03-03T06:59:59Z", "2027-02-24T07:00:00Z"),
        )

        /** Alarm set, and what is wrong with it. */
        @JvmStatic
        fun problems() = listOf(
            argumentSet("valid classic", classic(1, "07:00"), emptySet<Problem>()),
            argumentSet("longest interval allowed", marathon(1, "08:00", "09:00", every = 60), emptySet<Problem>()),
            argumentSet("no snooze interval", classic(1, "07:00", snooze = 0), setOf(Problem.INTERVAL_TOO_SHORT)),
            argumentSet("interval too long", marathon(1, "08:00", "09:00", every = 61), setOf(Problem.INTERVAL_TOO_LONG)),
            argumentSet("ends when it starts", marathon(1, "08:00", "08:00", every = 5), setOf(Problem.END_SAME_AS_START)),
            argumentSet(
                "two problems at once",
                marathon(1, "08:00", "09:00", every = 0).copy(soundIds = emptyList()),
                setOf(Problem.INTERVAL_TOO_SHORT, Problem.NO_SOUND),
            ),
        )
    }
}

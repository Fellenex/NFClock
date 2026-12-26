package io.github.fellenex.nfclock.domain

import io.github.fellenex.nfclock.domain._support.Phone
import io.github.fellenex.nfclock.domain._support.classic
import io.github.fellenex.nfclock.domain._support.marathon
import io.github.fellenex.nfclock.domain._support.minutes
import io.github.fellenex.nfclock.domain._support.seconds
import io.github.fellenex.nfclock.domain.data.AlarmRefusal
import io.github.fellenex.nfclock.domain.data.AlarmSet
import io.github.fellenex.nfclock.domain.data.SilencingStyle
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments.argumentSet
import org.junit.jupiter.params.provider.MethodSource

/** Sessions, snoozing, silencing and overlaps, on a phone whose clock behaves. */
class RingingTest {
    private val nfc = SilencingStyle.NfcTap(tagId = 1)
    private val phone = Phone("03-02 21:00") // a Tuesday

    @ParameterizedTest
    @MethodSource("unansweredSets", "overlappingSets")
    fun `sets that nobody responds to`(sets: List<AlarmSet>, until: String, expectedLog: List<String>) {
        sets.forEach(phone::save)
        phone.runUntil(until)
        assertEquals(expectedLog, phone.log)
    }

    @Test
    fun `marathon example from the domain model`() {
        val set = marathon(1, "08:00", "09:00", every = 15, silencing = nfc).copy(soundIds = listOf(10, 20))
        phone.save(set)
        phone.runUntil("03-03 08:00")
        assertEquals(10, set.soundIdFor(phone.active!!.alarmNumber))
        phone.runUntil("03-03 08:15")
        assertEquals(20, set.soundIdFor(phone.active!!.alarmNumber))
        phone.runUntil("03-03 08:22")
        phone.silence()
        phone.runUntil("03-04 08:00")
        phone.assertLog(
            "03-03 08:00 A rings",
            "03-03 08:15 A rings alarm 2",
            "03-03 08:22 A silenced",
            "03-04 08:00 A rings",
        )
    }

    @Test
    fun `classic example from the domain model`() {
        phone.save(classic(1, "07:00"))
        phone.runUntil("03-03 07:02")
        phone.snooze()
        phone.runUntil("03-03 07:13")
        phone.snooze()
        phone.runUntil("03-03 12:00")
        phone.assertLog(
            "03-03 07:00 A rings",
            "03-03 07:02 A snoozed",
            "03-03 07:12 A rings alarm 2",
            "03-03 07:13 A snoozed",
            "03-03 07:23 A rings alarm 3",
            "03-03 07:33 A missed",
        )
    }

    @Test
    fun `a snoozed alarm can be silenced`() {
        phone.save(classic(1, "07:00"))
        phone.runUntil("03-03 07:01")
        phone.snooze()
        phone.silence()
        phone.runUntil("03-03 12:00")
        phone.assertLog("03-03 07:00 A rings", "03-03 07:01 A snoozed", "03-03 07:01 A silenced")
    }

    @Test
    fun `a marathon cannot be snoozed`() {
        phone.save(marathon(1, "07:00", "08:00", every = 30))
        phone.runUntil("03-03 07:01")
        phone.snooze()
        assertEquals(AlarmRefusal.NOT_ALLOWED, phone.lastRefusal)
        phone.assertLog("03-03 07:00 A rings")
    }

    @Test
    fun `only a ringing NFC alarm has an emergency stop`() {
        phone.save(classic(1, "07:00", silencing = nfc))
        phone.save(classic(2, "09:00"))
        phone.runUntil("03-03 07:01")
        phone.snooze()
        phone.emergencyStop()
        assertEquals(AlarmRefusal.NOT_ALLOWED, phone.lastRefusal)
        phone.runUntil("03-03 07:12")
        phone.emergencyStop()
        assertNull(phone.lastRefusal)
        phone.runUntil("03-03 09:01")
        phone.emergencyStop()
        assertEquals(AlarmRefusal.NOT_ALLOWED, phone.lastRefusal)
        phone.assertLog(
            "03-03 07:00 A rings",
            "03-03 07:01 A snoozed",
            "03-03 07:11 A rings alarm 2",
            "03-03 07:12 A emergency_stopped",
            "03-03 09:00 B rings",
        )
    }

    @Test
    fun `a snoozed alarm and then a chain of three`() {
        phone.save(classic(1, "07:00"))
        phone.save(marathon(2, "07:05", "07:35", every = 10))
        phone.save(marathon(3, "07:30", "08:30", every = 30))
        phone.runUntil("03-03 07:02")
        phone.snooze()
        phone.runUntil("03-03 07:31")
        phone.assertLog(
            "03-03 07:00 A rings",
            "03-03 07:02 A snoozed",
            "03-03 07:05 A superseded",
            "03-03 07:05 B rings",
            "03-03 07:15 B rings alarm 2",
            "03-03 07:25 B rings alarm 3",
            "03-03 07:30 B superseded",
            "03-03 07:30 C rings",
        )
    }

    @Test
    fun `a tap meant for one alarm does not silence the one that took over`() {
        phone.save(marathon(1, "07:00", "08:00", every = 30))
        phone.save(marathon(2, "07:30", "08:30", every = 30, silencing = nfc))
        phone.runUntil("03-03 07:29")
        val shownOnScreen = phone.active!!
        phone.passUnnoticed(1.minutes)
        phone.silence(shownOnScreen)
        assertEquals(AlarmRefusal.SESSION_NOT_CURRENT, phone.lastRefusal)
        phone.assertLog("03-03 07:00 A rings", "03-03 07:30 A superseded", "03-03 07:30 B rings")
    }

    @Test
    fun `catching up again changes nothing`() {
        phone.save(classic(1, "07:00"))
        phone.runUntil("03-03 07:01")
        val before = phone.state
        phone.catchUp()
        phone.catchUp()
        assertEquals(before, phone.state)
    }

    @Test
    fun `ringing is checked every minute and at the time limit`() {
        phone.save(classic(1, "07:00"))
        assertNull(phone.rules.nextCheck(phone.state, phone.clock))
        phone.runUntil("03-03 07:00")
        assertEquals(phone.instant("03-03 07:01"), phone.rules.nextCheck(phone.state, phone.clock))
        phone.runFor(9.minutes + 30.seconds)
        assertEquals(phone.instant("03-03 07:10"), phone.rules.nextCheck(phone.state, phone.clock))
    }

    @Test
    fun `old sessions are cleaned up`() {
        phone.save(classic(1, "07:00"))
        phone.runUntil("05-02 21:00")
        assertEquals(14, phone.state.sessions.size)
    }

    /** Alarm sets, when to stop, and what the user would notice. */
    private companion object {
        @JvmStatic
        fun unansweredSets() = listOf(
            argumentSet(
                "a marathon ends 10 minutes after its last alarm",
                listOf(marathon(1, "23:50", "00:10", every = 10)),
                "03-03 12:00",
                listOf(
                    "03-02 23:50 A rings",
                    "03-03 00:00 A rings alarm 2",
                    "03-03 00:10 A rings alarm 3",
                    "03-03 00:20 A missed",
                ),
            ),
            argumentSet(
                "a set rings only on its days",
                listOf(classic(1, "07:00", days = setOf(MONDAY, FRIDAY))),
                "03-12 12:00",
                listOf(
                    "03-05 07:00 A rings",
                    "03-05 07:10 A missed",
                    "03-08 07:00 A rings",
                    "03-08 07:10 A missed",
                    "03-12 07:00 A rings",
                    "03-12 07:10 A missed",
                ),
            ),
            argumentSet(
                "a set almost a day long runs into its own next day",
                listOf(marathon(1, "08:00", "07:59", every = 600)),
                "03-04 08:01",
                listOf(
                    "03-03 08:00 A rings",
                    "03-03 18:00 A rings alarm 2",
                    "03-04 04:00 A rings alarm 3",
                    "03-04 04:10 A missed",
                    "03-04 08:00 A rings",
                ),
            ),
        )

        @JvmStatic
        fun overlappingSets() = listOf(
            argumentSet(
                "a set that runs later takes over",
                listOf(marathon(1, "07:00", "08:00", every = 15), marathon(2, "07:30", "08:30", every = 15)),
                "03-03 07:46",
                listOf(
                    "03-03 07:00 A rings",
                    "03-03 07:15 A rings alarm 2",
                    "03-03 07:30 A superseded",
                    "03-03 07:30 B rings",
                    "03-03 07:45 B rings alarm 2",
                ),
            ),
            argumentSet(
                "a set that would finish sooner does not ring",
                listOf(marathon(1, "07:00", "08:00", every = 60), classic(2, "07:30")),
                "03-03 12:00",
                listOf("03-03 07:00 A rings", "03-03 08:00 A rings alarm 2", "03-03 08:10 A missed"),
            ),
            argumentSet(
                "on a tie the set already ringing continues",
                listOf(marathon(1, "07:30", "08:00", every = 30), marathon(2, "07:00", "08:00", every = 60)),
                "03-03 07:59",
                listOf("03-03 07:00 B rings"),
            ),
            argumentSet(
                "two sets that start and finish together ring in order of creation",
                listOf(classic(1, "07:00"), classic(2, "07:00")),
                "03-03 07:05",
                listOf("03-03 07:00 A rings"),
            ),
        )
    }
}

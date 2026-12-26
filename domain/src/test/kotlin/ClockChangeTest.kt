package io.github.fellenex.nfclock.domain

import io.github.fellenex.nfclock.domain._support.Phone
import io.github.fellenex.nfclock.domain._support.classic
import io.github.fellenex.nfclock.domain._support.marathon
import io.github.fellenex.nfclock.domain._support.minutes
import io.github.fellenex.nfclock.domain._support.seconds
import io.github.fellenex.nfclock.domain.data.AlarmSet
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments.argumentSet
import org.junit.jupiter.params.provider.MethodSource

/** Restarts, travel, daylight saving and clocks that are wrong. */
class ClockChangeTest {
    private val phone = Phone("03-02 21:00")
    private val set = classic(1, "07:00")

    // Restarts

    @ParameterizedTest
    @MethodSource("restarts")
    fun `alarms around a restart`(
        sets: List<AlarmSet>,
        offAt: String,
        onAt: String,
        until: String,
        expectedLog: List<String>,
    ) {
        sets.forEach(phone::save)
        phone.runUntil(offAt)
        phone.turnOff()
        phone.runUntil(onAt)
        phone.turnOn()
        phone.runUntil(until)
        assertEquals(expectedLog, phone.log)
    }

    @Test
    fun `a snooze that ended while the phone was off is missed`() {
        phone.save(set)
        phone.runUntil("03-03 07:01")
        phone.snooze()
        phone.turnOff()
        phone.runUntil("03-03 08:00")
        phone.turnOn()
        phone.assertLog("03-03 07:00 A rings", "03-03 07:01 A snoozed", "03-03 08:00 A missed")
    }

    // Daylight saving, in Toronto: forward on 14 March 2027 at 02:00, back on 7 November at 02:00

    @ParameterizedTest
    @MethodSource("daylightSavingChanges")
    fun `alarms around a daylight saving change`(
        set: AlarmSet,
        savedAt: String,
        expectedStart: String,
        until: String,
        expectedLog: List<String>,
    ) {
        val phone = Phone(savedAt, "America/Toronto")
        phone.save(set)
        phone.runUntil(until)
        assertEquals(expectedLog, phone.log)
        assertEquals(phone.instant(expectedStart), phone.state.sessions.single().scheduledStart)
    }

    // Travel

    @ParameterizedTest
    @MethodSource("wrongTimeZones")
    fun `a wrong time zone that is corrected does not cancel an alarm`(
        wrongAt: String,
        correctedAt: String,
        until: String,
        expectedLog: List<String>,
    ) {
        val phone = Phone("03-02 21:00", "Europe/Lisbon")
        phone.save(set)
        phone.runUntil(wrongAt)
        phone.moveTo("Europe/Madrid")
        phone.runUntil(correctedAt)
        phone.moveTo("Europe/Lisbon")
        phone.runUntil(until)
        assertEquals(expectedLog, phone.log)
    }

    @ParameterizedTest
    @MethodSource("flights")
    fun `a flight after silencing an alarm`(
        from: String,
        to: String,
        leaveAt: String,
        until: String,
        expectedLog: List<String>,
    ) {
        val phone = Phone("03-02 21:00", from)
        phone.save(set)
        phone.runUntil("03-03 07:01")
        phone.silence()
        phone.runUntil(leaveAt)
        phone.moveTo(to)
        phone.runUntil(until)
        assertEquals(expectedLog, phone.log)
    }

    @Test
    fun `a time zone change does not disturb a marathon in progress`() {
        phone.save(marathon(1, "08:00", "09:00", every = 30))
        phone.runUntil("03-03 08:20")
        phone.moveTo("Europe/Madrid")
        phone.runUntil("03-03 12:00")
        phone.assertLog(
            "03-03 08:00 A rings",
            "03-03 09:30 A rings alarm 2",
            "03-03 10:00 A rings alarm 3",
            "03-03 10:10 A missed",
        )
    }

    @Test
    fun `an alarm that was overlapped in the wrong time zone still rings in the right one`() {
        val phone = Phone("03-02 21:00", "Europe/Lisbon")
        phone.save(marathon(1, "06:30", "07:30", every = 60))
        phone.save(classic(2, "07:00"))
        phone.runUntil("03-03 06:05")
        phone.moveTo("Europe/Madrid")
        phone.silence()
        phone.moveTo("Europe/Lisbon")
        phone.runUntil("03-03 07:01")
        phone.assertLog("03-03 07:05 A rings", "03-03 07:05 A silenced", "03-03 07:00 B rings")
    }

    @Test
    fun `an overnight flight west with the phone off`() {
        val phone = Phone("03-02 21:00", "Australia/Sydney")
        phone.save(classic(1, "06:30"))
        phone.turnOff()
        phone.runUntil("03-03 07:00")
        phone.turnOn()
        phone.moveTo("Asia/Singapore")
        phone.runUntil("03-03 06:30")
        phone.assertLog("03-03 07:00 A never rang", "03-03 06:30 A rings")
    }

    // Clock changes while the phone is on

    @ParameterizedTest
    @MethodSource("clockChanges")
    fun `alarms around clock changes`(
        set: AlarmSet,
        savedAt: String,
        changes: List<Pair<String, String>>,
        until: String,
        expectedLog: List<String>,
    ) {
        phone.runUntil(savedAt)
        phone.save(set)
        for ((at, newTime) in changes) {
            phone.runUntil(at)
            phone.setClock(newTime)
        }
        phone.runUntil(until)
        assertEquals(expectedLog, phone.log)
    }

    @Test
    fun `a snooze lasts as long when the clock changes`() {
        phone.save(set)
        phone.runUntil("03-03 07:01")
        phone.snooze()
        phone.setClock("03-03 09:00")
        phone.runUntil("03-03 09:10")
        phone.assertLog("03-03 07:00 A rings", "03-03 07:01 A snoozed", "03-03 09:10 A rings alarm 2")
    }

    @Test
    fun `an alarm silenced on a fast clock rings again at the real time`() {
        phone.save(set)
        phone.runUntil("03-03 05:00")
        phone.setClock("03-03 07:00")
        phone.silence()
        phone.setClock("03-03 05:02")
        phone.runUntil("03-03 07:01")
        phone.assertLog("03-03 07:00 A rings", "03-03 07:00 A silenced", "03-03 07:00 A rings")
    }

    @Test
    fun `a skip made on a fast clock does not cancel the real alarm`() {
        phone.save(set)
        phone.setClock("03-04 05:00")
        phone.skip(set, phone.instant("03-04 07:00"))
        phone.setClock("03-02 21:01")
        phone.runUntil("03-04 07:01")
        phone.assertLog("03-03 07:00 A rings", "03-03 07:10 A missed", "03-04 07:00 A rings")
    }

    @Test
    fun `a clock set back to before a set was saved records nothing as missed`() {
        phone.runUntil("03-03 10:00")
        phone.save(set)
        phone.setClock("03-03 09:00")
        assertEquals(emptyList(), phone.state.sessions)
    }

    @Test
    fun `an ordinary second of drift does not move an alarm`() {
        phone.save(marathon(1, "07:00", "08:00", every = 30))
        phone.runUntil("03-03 07:05")
        val drifted = phone.clock.copy(now = phone.now + 1.seconds)
        assertEquals(phone.active!!.firstAlarmAt, phone.rules.catchUp(phone.state, drifted).state.activeSession!!.firstAlarmAt)
    }

    // Clocks that are wrong after a restart

    @Test
    fun `a battery that dies during a marathon`() {
        phone.save(marathon(1, "07:00", "08:00", every = 15))
        phone.save(classic(2, "12:00"))
        phone.runUntil("03-03 07:05")
        phone.turnOff()
        phone.runUntil("03-03 07:20")
        phone.turnOn(clockSays = "01-05 00:00")
        phone.runFor(1.minutes)
        phone.setClock("03-03 07:21")
        phone.runUntil("03-03 12:01")
        phone.assertLog(
            "03-03 07:00 A rings",
            "03-03 07:21 A rings alarm 2",
            "03-03 07:30 A rings alarm 3",
            "03-03 07:45 A rings alarm 4",
            "03-03 08:00 A rings alarm 5",
            "03-03 08:10 A missed",
            "03-03 12:00 B rings",
        )
    }

    @Test
    fun `ringing on an untrusted clock ends 10 minutes after the restart`() {
        phone.save(marathon(1, "07:00", "08:00", every = 15))
        phone.runUntil("03-03 07:05")
        phone.turnOff()
        phone.turnOn(clockSays = "01-05 00:00", startUp = 30.seconds)
        phone.runFor(20.minutes)
        phone.assertLog("03-03 07:00 A rings", "01-05 00:09 A missed")
    }

    @Test
    fun `a snooze from before the battery died is honoured once the clock is right`() {
        phone.save(set)
        phone.runUntil("03-03 07:01")
        phone.snooze()
        phone.turnOff()
        phone.runUntil("03-03 07:04")
        phone.turnOn(clockSays = "01-05 00:00")
        phone.runFor(1.minutes)
        phone.setClock("03-03 07:05")
        phone.runUntil("03-03 07:11")
        phone.assertLog(
            "03-03 07:00 A rings",
            "03-03 07:01 A snoozed",
            "01-05 00:00 A rings",
            "03-03 07:05 A snoozed",
            "03-03 07:11 A rings alarm 2",
        )
    }

    @Test
    fun `an alarm snoozed on an untrusted clock rings when the snooze ends`() {
        phone.save(set)
        phone.runUntil("03-03 07:05")
        phone.turnOff()
        phone.turnOn(clockSays = "01-05 00:00")
        phone.runFor(1.minutes)
        phone.snooze()
        phone.runFor(2.minutes)
        phone.setClock("03-03 07:11")
        phone.runUntil("03-03 07:19")
        phone.assertLog(
            "03-03 07:00 A rings",
            "01-05 00:01 A snoozed",
            "03-03 07:19 A rings alarm 2",
        )
    }

    @Test
    fun `an alarm that was silenced stays quiet after the battery dies`() {
        phone.save(marathon(1, "07:00", "08:00", every = 15))
        phone.runUntil("03-03 07:05")
        phone.silence()
        phone.turnOff()
        phone.runUntil("03-03 07:20")
        phone.turnOn(clockSays = "01-05 00:00")
        phone.setClock("03-03 07:20")
        phone.runUntil("03-03 12:00")
        phone.assertLog("03-03 07:00 A rings", "03-03 07:05 A silenced")
    }

    @Test
    fun `an alarm that was silenced stays quiet if the clock is slightly slow after a restart`() {
        phone.save(set)
        phone.runUntil("03-03 07:05")
        phone.silence()
        phone.runUntil("03-03 07:08")
        phone.turnOff()
        phone.turnOn(clockSays = "03-03 07:06")
        phone.runUntil("03-03 12:00")
        phone.assertLog("03-03 07:00 A rings", "03-03 07:05 A silenced")
    }

    @Test
    fun `a fast clock that is corrected during a restart does not cancel an alarm`() {
        phone.save(set)
        phone.setClock("03-03 20:00")
        phone.turnOff()
        phone.turnOn(clockSays = "03-02 22:00")
        phone.runUntil("03-03 07:01")
        phone.assertLog("03-03 07:00 A rings")
    }

    @Test
    fun `setting the clock after a restart undoes what a fast clock did`() {
        phone.save(set)
        phone.runUntil("03-03 05:00")
        phone.setClock("03-03 07:00")
        phone.silence()
        phone.turnOff()
        phone.turnOn(clockSays = "03-03 04:00")
        phone.setClock("03-03 05:02")
        phone.runUntil("03-03 07:01")
        phone.assertLog("03-03 07:00 A rings", "03-03 07:00 A silenced", "03-03 07:00 A rings")
    }

    @Test
    fun `alarms ring on an untrusted clock`() {
        phone.save(set)
        phone.turnOff()
        phone.turnOn(clockSays = "01-05 06:00")
        phone.runUntil("01-05 07:11")
        phone.assertLog("01-05 07:00 A rings", "01-05 07:10 A missed")
    }

    @Test
    fun `an alarm missed while the battery was dead is reported once the clock is right`() {
        phone.save(set)
        phone.turnOff()
        phone.runUntil("03-03 09:00")
        phone.turnOn(clockSays = "01-05 00:00")
        phone.setClock("03-03 09:01")
        phone.assertLog("03-03 09:01 A never rang")
    }

    private companion object {
        /** Alarm sets, when the phone goes off and on, when to stop, and what the user would notice. */
        @JvmStatic
        fun restarts() = listOf(
            argumentSet(
                "an alarm in progress resumes",
                listOf(marathon(1, "07:00", "08:00", every = 15)),
                "03-03 07:05",
                "03-03 07:20",
                "03-03 07:30",
                listOf("03-03 07:00 A rings", "03-03 07:20 A rings alarm 2", "03-03 07:30 A rings alarm 3"),
            ),
            argumentSet(
                "a phone that starts late rings until the original limit",
                listOf(classic(1, "07:00")),
                "03-02 21:00",
                "03-03 07:06",
                "03-03 12:00",
                listOf("03-03 07:06 A rings", "03-03 07:10 A missed"),
            ),
            argumentSet(
                "an alarm that passed while the phone was off is reported",
                listOf(classic(1, "07:00")),
                "03-02 21:00",
                "03-03 09:00",
                "03-03 09:00",
                listOf("03-03 09:00 A never rang"),
            ),
            argumentSet(
                "the set that started earlier wins a tie",
                listOf(marathon(1, "07:30", "08:00", every = 30), marathon(2, "07:00", "08:00", every = 30)),
                "03-02 21:00",
                "03-03 07:40",
                "03-03 07:40",
                listOf("03-03 07:40 B rings alarm 2"),
            ),
        )

        /** Alarm set, when it is saved, when it should start, when to stop, and what the user would notice. */
        @JvmStatic
        fun daylightSavingChanges() = listOf(
            argumentSet(
                "a start time that does not exist moves with the clocks",
                classic(1, "02:30"),
                "03-13 12:00",
                "03-14 03:30",
                "03-14 03:30",
                listOf("03-14 03:30 A rings"),
            ),
            argumentSet(
                "a start time that comes round twice rings the first time only",
                classic(1, "01:30"),
                "11-06 12:00",
                "11-07 01:30",
                "11-07 12:00",
                listOf("11-07 01:30 A rings", "11-07 01:40 A missed"),
            ),
            argumentSet(
                "a change during a marathon does not add or remove alarms",
                marathon(1, "01:00", "04:00", every = 60),
                "03-13 12:00",
                "03-14 01:00",
                "03-14 12:00",
                listOf(
                    "03-14 01:00 A rings",
                    "03-14 03:00 A rings alarm 2",
                    "03-14 04:00 A rings alarm 3",
                    "03-14 05:00 A rings alarm 4",
                    "03-14 05:10 A missed",
                ),
            ),
        )

        /**
         * When a phone in Lisbon picks up Madrid's time zone, when that is corrected (in Madrid's time),
         * when to stop, and what the user would notice.
         */
        @JvmStatic
        fun wrongTimeZones() = listOf(
            argumentSet(
                "before the alarm",
                "03-03 06:30",
                "03-03 07:40",
                "03-03 07:01",
                listOf("03-03 07:00 A rings"),
            ),
            argumentSet(
                "inside its window",
                "03-03 06:30",
                "03-03 08:05",
                "03-03 07:05",
                listOf("03-03 07:05 A rings"),
            ),
            argumentSet(
                "after sleeping through it in the wrong zone",
                "03-03 06:05",
                "03-03 07:30",
                "03-03 07:01",
                listOf("03-03 07:05 A rings", "03-03 07:10 A missed", "03-03 07:00 A rings"),
            ),
        )

        /** From, to, when the phone changes zone, when to stop in the new zone, and what the user would notice. */
        @JvmStatic
        fun flights() = listOf(
            argumentSet(
                "flying west does not repeat it",
                "UTC",
                "Atlantic/Azores",
                "03-03 07:01",
                "03-03 12:00",
                listOf("03-03 07:00 A rings", "03-03 07:01 A silenced"),
            ),
            argumentSet(
                "crossing the date line rings again on the repeated date",
                "Pacific/Auckland",
                "Pacific/Honolulu",
                "03-03 18:30",
                "03-03 07:00",
                listOf("03-03 07:00 A rings", "03-03 07:01 A silenced", "03-03 07:00 A rings"),
            ),
            argumentSet(
                "one start is not rung twice by zones a whole day apart",
                "Pacific/Auckland",
                "Pacific/Pago_Pago",
                "03-03 07:01",
                "03-02 12:00",
                listOf("03-03 07:00 A rings", "03-03 07:01 A silenced"),
            ),
        )

        /** Alarm set, when it is saved, each clock change, when to stop, and what the user would notice. */
        @JvmStatic
        fun clockChanges() = listOf(
            argumentSet(
                "forward a day and back does not cancel an alarm",
                classic(1, "07:00"),
                "03-03 21:00",
                listOf("03-03 21:00" to "03-04 22:00", "03-04 22:05" to "03-03 22:05"),
                "03-04 07:00",
                listOf("03-04 07:00 A rings"),
            ),
            argumentSet(
                "forward does not end an alarm",
                classic(1, "07:00"),
                "03-02 21:00",
                listOf("03-03 07:01" to "03-03 07:16"),
                "03-03 12:00",
                listOf("03-03 07:00 A rings", "03-03 07:25 A missed"),
            ),
            argumentSet(
                "back during a marathon does not repeat it",
                marathon(1, "08:00", "09:00", every = 30),
                "03-02 21:00",
                listOf("03-03 08:20" to "03-03 07:20"),
                "03-03 12:00",
                listOf(
                    "03-03 08:00 A rings",
                    "03-03 07:30 A rings alarm 2",
                    "03-03 08:00 A rings alarm 3",
                    "03-03 08:10 A missed",
                ),
            ),
            argumentSet(
                "back and forward again does not ring a set saved partway through",
                marathon(1, "08:00", "11:00", every = 60),
                "03-03 10:00",
                listOf("03-03 10:00" to "03-03 07:00", "03-03 07:05" to "03-03 10:05"),
                "03-03 23:00",
                emptyList<String>(),
            ),
        )
    }
}

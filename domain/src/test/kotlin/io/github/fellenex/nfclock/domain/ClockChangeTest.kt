package io.github.fellenex.nfclock.domain

import io.github.fellenex.nfclock.domain._support.Phone
import io.github.fellenex.nfclock.domain._support.assertLog
import io.github.fellenex.nfclock.domain._support.classic
import io.github.fellenex.nfclock.domain._support.marathon
import io.github.fellenex.nfclock.domain._support.minutes
import io.github.fellenex.nfclock.domain._support.seconds
import io.github.fellenex.nfclock.domain.data.AlarmSet
import kotlin.test.Test
import kotlin.test.assertEquals

/** Restarts, travel, daylight saving and clocks that are wrong. */
class ClockChangeTest {
    private fun phoneWith(vararg sets: AlarmSet, at: String = "03-02 21:00", zone: String = "UTC") =
        Phone(at, zone).apply { sets.forEach(::save) }

    // Restarts

    @Test
    fun `an alarm in progress resumes after a restart`() {
        val phone = phoneWith(marathon(1, "07:00", "08:00", every = 15))
        phone.runUntil("03-03 07:05")
        phone.turnOff()
        phone.runUntil("03-03 07:20")
        phone.turnOn()
        phone.runUntil("03-03 07:30")
        phone.assertLog("03-03 07:00 A rings", "03-03 07:20 A rings alarm 2", "03-03 07:30 A rings alarm 3")
    }

    @Test
    fun `a phone that starts late rings until the original limit`() {
        val phone = phoneWith(classic(1, "07:00"))
        phone.turnOff()
        phone.runUntil("03-03 07:06")
        phone.turnOn()
        phone.runUntil("03-03 12:00")
        phone.assertLog("03-03 07:06 A rings", "03-03 07:10 A missed")
    }

    @Test
    fun `an alarm that passed while the phone was off is reported`() {
        val phone = phoneWith(classic(1, "07:00"))
        phone.turnOff()
        phone.runUntil("03-03 09:00")
        phone.turnOn()
        phone.assertLog("03-03 09:00 A never rang")
    }

    @Test
    fun `a snooze that ended while the phone was off is missed`() {
        val phone = phoneWith(classic(1, "07:00"))
        phone.runUntil("03-03 07:01")
        phone.snooze()
        phone.turnOff()
        phone.runUntil("03-03 08:00")
        phone.turnOn()
        phone.assertLog("03-03 07:00 A rings", "03-03 07:01 A snoozed", "03-03 08:00 A missed")
    }

    @Test
    fun `after a restart the set that started earlier wins a tie`() {
        val phone = phoneWith(marathon(1, "07:30", "08:00", every = 30), marathon(2, "07:00", "08:00", every = 30))
        phone.turnOff()
        phone.runUntil("03-03 07:40")
        phone.turnOn()
        phone.assertLog("03-03 07:40 B rings alarm 2")
    }

    // Daylight saving, in Toronto: forward on 14 March 2027 at 02:00, back on 7 November at 02:00

    @Test
    fun `a start time that does not exist moves with the clocks`() {
        val phone = phoneWith(classic(1, "02:30"), at = "03-13 12:00", zone = "America/Toronto")
        phone.runUntil("03-14 03:30")
        phone.assertLog("03-14 03:30 A rings")
    }

    @Test
    fun `a start time that comes round twice rings the first time only`() {
        val phone = phoneWith(classic(1, "01:30"), at = "11-06 12:00", zone = "America/Toronto")
        phone.runUntil("11-07 12:00")
        phone.assertLog("11-07 01:30 A rings", "11-07 01:40 A missed")
        assertEquals(phone.instant("11-07 01:30"), phone.state.sessions.single().scheduledStart)
    }

    @Test
    fun `a daylight saving change does not add or remove alarms`() {
        val phone = phoneWith(marathon(1, "01:00", "04:00", every = 60), at = "03-13 12:00", zone = "America/Toronto")
        phone.runUntil("03-14 12:00")
        phone.assertLog(
            "03-14 01:00 A rings",
            "03-14 03:00 A rings alarm 2",
            "03-14 04:00 A rings alarm 3",
            "03-14 05:00 A rings alarm 4",
            "03-14 05:10 A missed",
        )
    }

    // Travel

    @Test
    fun `a time zone change does not disturb a marathon in progress`() {
        val phone = phoneWith(marathon(1, "08:00", "09:00", every = 30))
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
    fun `briefly picking up a neighbouring time zone does not cancel an alarm`() {
        val phone = phoneWith(classic(1, "07:00"), zone = "Europe/Lisbon")
        phone.runUntil("03-03 06:30")
        phone.moveTo("Europe/Madrid")
        phone.runUntil("03-03 07:40")
        phone.moveTo("Europe/Lisbon")
        phone.runUntil("03-03 07:01")
        phone.assertLog("03-03 07:00 A rings")
    }

    @Test
    fun `an alarm still rings if the time zone is corrected inside its window`() {
        val phone = phoneWith(classic(1, "07:00"), zone = "Europe/Lisbon")
        phone.runUntil("03-03 06:30")
        phone.moveTo("Europe/Madrid")
        phone.runUntil("03-03 08:05")
        phone.moveTo("Europe/Lisbon")
        phone.assertLog("03-03 07:05 A rings")
    }

    @Test
    fun `sleeping through an alarm in the wrong time zone does not cancel the real one`() {
        val phone = phoneWith(classic(1, "07:00"), zone = "Europe/Lisbon")
        phone.runUntil("03-03 06:05")
        phone.moveTo("Europe/Madrid")
        phone.runUntil("03-03 07:30")
        phone.moveTo("Europe/Lisbon")
        phone.runUntil("03-03 07:01")
        phone.assertLog("03-03 07:05 A rings", "03-03 07:10 A missed", "03-03 07:00 A rings")
    }

    @Test
    fun `an alarm that was overlapped in the wrong time zone still rings in the right one`() {
        val phone = phoneWith(marathon(1, "06:30", "07:30", every = 60), classic(2, "07:00"), zone = "Europe/Lisbon")
        phone.runUntil("03-03 06:05")
        phone.moveTo("Europe/Madrid")
        phone.silence()
        phone.moveTo("Europe/Lisbon")
        phone.runUntil("03-03 07:01")
        phone.assertLog("03-03 07:05 A rings", "03-03 07:05 A silenced", "03-03 07:00 B rings")
    }

    @Test
    fun `flying west does not repeat an alarm that was silenced`() {
        val phone = phoneWith(classic(1, "07:00"))
        phone.runUntil("03-03 07:01")
        phone.silence()
        phone.moveTo("Atlantic/Azores")
        phone.runUntil("03-03 12:00")
        phone.assertLog("03-03 07:00 A rings", "03-03 07:01 A silenced")
    }

    @Test
    fun `crossing the date line rings again on the repeated date`() {
        val phone = phoneWith(classic(1, "07:00"), zone = "Pacific/Auckland")
        phone.runUntil("03-03 07:01")
        phone.silence()
        phone.runUntil("03-03 18:30")
        phone.moveTo("Pacific/Honolulu")
        phone.runUntil("03-03 07:00")
        phone.assertLog("03-03 07:00 A rings", "03-03 07:01 A silenced", "03-03 07:00 A rings")
    }

    @Test
    fun `one start is not rung twice by zones a whole day apart`() {
        val phone = phoneWith(classic(1, "07:00"), zone = "Pacific/Auckland")
        phone.runUntil("03-03 07:01")
        phone.silence()
        phone.moveTo("Pacific/Pago_Pago")
        phone.runUntil("03-02 12:00")
        phone.assertLog("03-03 07:00 A rings", "03-03 07:01 A silenced")
    }

    @Test
    fun `an overnight flight west with the phone off`() {
        val phone = phoneWith(classic(1, "06:30"), zone = "Australia/Sydney")
        phone.turnOff()
        phone.runUntil("03-03 07:00")
        phone.turnOn()
        phone.moveTo("Asia/Singapore")
        phone.runUntil("03-03 06:30")
        phone.assertLog("03-03 07:00 A never rang", "03-03 06:30 A rings")
    }

    // Clock changes while the phone is on

    @Test
    fun `setting the clock forward a day and back does not cancel an alarm`() {
        val phone = phoneWith(classic(1, "07:00"), at = "03-03 21:00")
        phone.setClock("03-04 22:00")
        phone.runUntil("03-04 22:05")
        phone.setClock("03-03 22:05")
        phone.runUntil("03-04 07:00")
        phone.assertLog("03-04 07:00 A rings")
    }

    @Test
    fun `setting the clock forward does not end an alarm`() {
        val phone = phoneWith(classic(1, "07:00"))
        phone.runUntil("03-03 07:01")
        phone.setClock("03-03 07:16")
        phone.runUntil("03-03 12:00")
        phone.assertLog("03-03 07:00 A rings", "03-03 07:25 A missed")
    }

    @Test
    fun `a snooze lasts as long when the clock changes`() {
        val phone = phoneWith(classic(1, "07:00"))
        phone.runUntil("03-03 07:01")
        phone.snooze()
        phone.setClock("03-03 09:00")
        phone.runUntil("03-03 09:10")
        phone.assertLog("03-03 07:00 A rings", "03-03 07:01 A snoozed", "03-03 09:10 A rings alarm 2")
    }

    @Test
    fun `setting the clock back during a marathon does not repeat it`() {
        val phone = phoneWith(marathon(1, "08:00", "09:00", every = 30))
        phone.runUntil("03-03 08:20")
        phone.setClock("03-03 07:20")
        phone.runUntil("03-03 12:00")
        phone.assertLog(
            "03-03 08:00 A rings",
            "03-03 07:30 A rings alarm 2",
            "03-03 08:00 A rings alarm 3",
            "03-03 08:10 A missed",
        )
    }

    @Test
    fun `a clock that slips back and is corrected does not ring a set saved partway through`() {
        val phone = phoneWith(marathon(1, "08:00", "11:00", every = 60), at = "03-03 10:00")
        phone.setClock("03-03 07:00")
        phone.runUntil("03-03 07:05")
        phone.setClock("03-03 10:05")
        phone.runUntil("03-03 23:00")
        phone.assertLog()
    }

    @Test
    fun `an alarm silenced on a fast clock rings again at the real time`() {
        val phone = phoneWith(classic(1, "07:00"))
        phone.runUntil("03-03 05:00")
        phone.setClock("03-03 07:00")
        phone.silence()
        phone.setClock("03-03 05:02")
        phone.runUntil("03-03 07:01")
        phone.assertLog("03-03 07:00 A rings", "03-03 07:00 A silenced", "03-03 07:00 A rings")
    }

    @Test
    fun `a skip made on a fast clock does not cancel the real alarm`() {
        val set = classic(1, "07:00")
        val phone = phoneWith(set)
        phone.setClock("03-04 05:00")
        phone.skip(set, phone.instant("03-04 07:00"))
        phone.setClock("03-02 21:01")
        phone.runUntil("03-04 07:01")
        phone.assertLog("03-03 07:00 A rings", "03-03 07:10 A missed", "03-04 07:00 A rings")
    }

    @Test
    fun `a clock set back to before a set was saved records nothing as missed`() {
        val phone = phoneWith(classic(1, "07:00"), at = "03-03 10:00")
        phone.setClock("03-03 09:00")
        assertEquals(emptyList(), phone.state.sessions)
    }

    @Test
    fun `an ordinary second of drift does not move an alarm`() {
        val phone = phoneWith(marathon(1, "07:00", "08:00", every = 30))
        phone.runUntil("03-03 07:05")
        val drifted = phone.clock.copy(now = phone.now + 1.seconds)
        assertEquals(phone.active!!.firstAlarmAt, phone.rules.catchUp(phone.state, drifted).state.activeSession!!.firstAlarmAt)
    }

    // Clocks that are wrong after a restart

    @Test
    fun `a battery that dies during a marathon`() {
        val phone = phoneWith(marathon(1, "07:00", "08:00", every = 15), classic(2, "12:00"), at = "06-02 21:00")
        phone.runUntil("06-03 07:05")
        phone.turnOff()
        phone.runUntil("06-03 07:20")
        phone.turnOn(clockSays = "01-05 00:00")
        phone.runFor(1.minutes)
        phone.setClock("06-03 07:21")
        phone.runUntil("06-03 12:01")
        phone.assertLog(
            "06-03 07:00 A rings",
            "06-03 07:21 A rings alarm 2",
            "06-03 07:30 A rings alarm 3",
            "06-03 07:45 A rings alarm 4",
            "06-03 08:00 A rings alarm 5",
            "06-03 08:10 A missed",
            "06-03 12:00 B rings",
        )
    }

    @Test
    fun `ringing on an untrusted clock ends 10 minutes after the restart`() {
        val phone = phoneWith(marathon(1, "07:00", "08:00", every = 15), at = "06-02 21:00")
        phone.runUntil("06-03 07:05")
        phone.turnOff()
        phone.turnOn(clockSays = "01-05 00:00", startUp = 30.seconds)
        phone.runFor(20.minutes)
        phone.assertLog("06-03 07:00 A rings", "01-05 00:09 A missed")
    }

    @Test
    fun `a snooze from before the battery died is honoured once the clock is right`() {
        val phone = phoneWith(classic(1, "07:00"), at = "06-02 21:00")
        phone.runUntil("06-03 07:01")
        phone.snooze()
        phone.turnOff()
        phone.runUntil("06-03 07:04")
        phone.turnOn(clockSays = "01-05 00:00")
        phone.runFor(1.minutes)
        phone.setClock("06-03 07:05")
        phone.runUntil("06-03 07:11")
        phone.assertLog(
            "06-03 07:00 A rings",
            "06-03 07:01 A snoozed",
            "01-05 00:00 A rings",
            "06-03 07:05 A snoozed",
            "06-03 07:11 A rings alarm 2",
        )
    }

    @Test
    fun `an alarm snoozed on an untrusted clock rings when the snooze ends`() {
        val phone = phoneWith(classic(1, "07:00"), at = "06-02 21:00")
        phone.runUntil("06-03 07:05")
        phone.turnOff()
        phone.turnOn(clockSays = "01-05 00:00")
        phone.runFor(1.minutes)
        phone.snooze()
        phone.runFor(2.minutes)
        phone.setClock("06-03 07:11")
        phone.runUntil("06-03 07:19")
        phone.assertLog(
            "06-03 07:00 A rings",
            "01-05 00:01 A snoozed",
            "06-03 07:19 A rings alarm 2",
        )
    }

    @Test
    fun `an alarm that was silenced stays quiet after the battery dies`() {
        val phone = phoneWith(marathon(1, "07:00", "08:00", every = 15), at = "06-02 21:00")
        phone.runUntil("06-03 07:05")
        phone.silence()
        phone.turnOff()
        phone.runUntil("06-03 07:20")
        phone.turnOn(clockSays = "01-05 00:00")
        phone.setClock("06-03 07:20")
        phone.runUntil("06-03 12:00")
        phone.assertLog("06-03 07:00 A rings", "06-03 07:05 A silenced")
    }

    @Test
    fun `an alarm that was silenced stays quiet if the clock is slightly slow after a restart`() {
        val phone = phoneWith(classic(1, "07:00"))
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
        val phone = phoneWith(classic(1, "07:00"), at = "03-02 12:00")
        phone.setClock("03-03 20:00")
        phone.turnOff()
        phone.turnOn(clockSays = "03-02 21:00")
        phone.runUntil("03-03 07:01")
        phone.assertLog("03-03 07:00 A rings")
    }

    @Test
    fun `setting the clock after a restart undoes what a fast clock did`() {
        val phone = phoneWith(classic(1, "07:00"))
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
        val phone = phoneWith(classic(1, "07:00"), at = "06-02 21:00")
        phone.turnOff()
        phone.turnOn(clockSays = "01-05 06:00")
        phone.runUntil("01-05 07:11")
        phone.assertLog("01-05 07:00 A rings", "01-05 07:10 A missed")
    }

    @Test
    fun `an alarm missed while the battery was dead is reported once the clock is right`() {
        val phone = phoneWith(classic(1, "07:00"), at = "06-02 21:00")
        phone.turnOff()
        phone.runUntil("06-03 09:00")
        phone.turnOn(clockSays = "01-05 00:00")
        phone.setClock("06-03 09:01")
        phone.assertLog("06-03 09:01 A never rang")
    }
}

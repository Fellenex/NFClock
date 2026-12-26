package io.github.fellenex.nfclock.domain.alarms

import io.github.fellenex.nfclock.domain._support.Phone
import io.github.fellenex.nfclock.domain._support.classic
import io.github.fellenex.nfclock.domain._support.marathon
import io.github.fellenex.nfclock.domain._support.minutes
import io.github.fellenex.nfclock.domain._support.seconds
import io.github.fellenex.nfclock.domain.alarms.data.AlarmRefusal
import io.github.fellenex.nfclock.domain.alarms.data.AlarmSession.State
import io.github.fellenex.nfclock.domain.alarms.data.AlarmSet
import io.github.fellenex.nfclock.domain.alarms.data.SilencingStyle
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments.ArgumentSet
import org.junit.jupiter.params.provider.Arguments.argumentSet
import org.junit.jupiter.params.provider.MethodSource
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.TUESDAY
import java.time.DayOfWeek.WEDNESDAY
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** What a phone does with its alarms, shown as timelines. */
class AlarmRulesTest {
    private val phone = Phone("03-02 21:00") // a Tuesday
    private val set = classic(1, "07:00")
    private val nfc = SilencingStyle.NfcTap(tagId = 1)

    /** Its alarms ring for 30 seconds, and can be skipped from 5 minutes before. */
    private val quickPhone =
        Phone("03-02 21:00", rules = AlarmRules(AlarmConfig(ringFor = 30.seconds, skipWindow = 5.minutes)))

    // Ringing, snoozing, silencing and overlaps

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
        phone.save(set)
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
    fun `reaching the time limit leaves one missed alarm notification`() {
        phone.save(set)
        phone.runUntil("03-03 07:09")
        assertEquals(emptyList(), phone.notifiedAsMissed)
        phone.runUntil("03-03 12:00")
        assertEquals(State.MISSED, phone.notifiedAsMissed.single().state)
    }

    @Test
    fun `a snoozed alarm can be silenced`() {
        phone.save(set)
        phone.runUntil("03-03 07:01")
        phone.snooze()
        phone.silence()
        phone.runUntil("03-03 12:00")
        phone.assertLog("03-03 07:00 A rings", "03-03 07:01 A snoozed", "03-03 07:01 A silenced")
    }

    @Test
    fun `a snoozed alarm cannot be snoozed again until it rings`() {
        phone.save(set)
        phone.runUntil("03-03 07:01")
        phone.snooze()
        phone.runUntil("03-03 07:05")
        phone.snooze()
        assertEquals(AlarmRefusal.NOT_ALLOWED, phone.lastRefusal)
        phone.runUntil("03-03 07:11")
        phone.assertLog("03-03 07:00 A rings", "03-03 07:01 A snoozed", "03-03 07:11 A rings alarm 2")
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
    fun `an emergency stop only ends that day`() {
        phone.save(classic(1, "07:00", silencing = nfc))
        phone.runUntil("03-03 07:01")
        phone.emergencyStop()
        phone.runUntil("03-04 07:00")
        phone.assertLog("03-03 07:00 A rings", "03-03 07:01 A emergency_stopped", "03-04 07:00 A rings")
    }

    @Test
    fun `losing an overlap only ends that day`() {
        phone.save(marathon(1, "07:00", "08:00", every = 60, days = setOf(WEDNESDAY)))
        phone.save(classic(2, "07:30"))
        phone.runUntil("03-04 07:30")
        phone.assertLog(
            "03-03 07:00 A rings",
            "03-03 08:00 A rings alarm 2",
            "03-03 08:10 A missed",
            "03-04 07:30 B rings",
        )
    }

    @Test
    fun `a set that runs past midnight belongs to the day it starts`() {
        phone.save(marathon(1, "23:50", "00:10", every = 10, days = setOf(TUESDAY)))
        phone.runUntil("03-03 00:05")
        phone.silence()
        phone.runUntil("03-09 23:50")
        phone.assertLog(
            "03-02 23:50 A rings",
            "03-03 00:00 A rings alarm 2",
            "03-03 00:05 A silenced",
            "03-09 23:50 A rings",
        )
    }

    @Test
    fun `an overlap with a snoozed alarm counts its next ring`() {
        phone.save(set)
        phone.save(classic(2, "07:11"))
        phone.runUntil("03-03 07:02")
        phone.snooze()
        phone.runUntil("03-03 07:13")
        phone.assertLog("03-03 07:00 A rings", "03-03 07:02 A snoozed", "03-03 07:12 A rings alarm 2")
    }

    @Test
    fun `a snoozed alarm and then a chain of three`() {
        phone.save(set)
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
        phone.save(set)
        phone.runUntil("03-03 07:01")
        val before = phone.state
        phone.catchUp()
        phone.catchUp()
        assertEquals(before, phone.state)
    }

    @Test
    fun `ringing is checked every minute and at the time limit`() {
        phone.save(set)
        assertNull(phone.rules.nextCheck(phone.state, phone.clock))
        phone.runUntil("03-03 07:00")
        assertEquals(phone.instant("03-03 07:01"), phone.rules.nextCheck(phone.state, phone.clock))
        phone.runFor(9.minutes + 30.seconds)
        assertEquals(phone.instant("03-03 07:10"), phone.rules.nextCheck(phone.state, phone.clock))
    }

    @Test
    fun `old sessions are cleaned up`() {
        phone.save(set)
        phone.runUntil("05-02 21:00")
        assertEquals(14, phone.state.sessions.size)
    }

    // Creating, changing, deleting and skipping

    @ParameterizedTest
    @MethodSource("setsSavedWhileRinging")
    fun `a set that would take over from a ringing one is refused`(
        ringing: AlarmSet,
        now: String,
        other: AlarmSet,
        expected: AlarmRefusal?,
    ) {
        phone.save(ringing)
        phone.runUntil(now)
        phone.save(other)
        assertEquals(expected, phone.lastRefusal)
        assertEquals(if (expected == null) 2 else 1, phone.state.sets.size)
    }

    @Test
    fun `switching on a set that would take over is refused`() {
        val longer = marathon(2, "07:03", "09:00", every = 30)
        phone.save(marathon(1, "07:00", "08:00", every = 30))
        phone.save(longer.copy(enabled = false))
        phone.runUntil("03-03 07:01")
        phone.save(longer)
        assertEquals(AlarmRefusal.WOULD_TAKE_OVER, phone.lastRefusal)
    }

    @Test
    fun `saving partway through the window does not ring today`() {
        phone.runUntil("03-03 08:30")
        phone.save(marathon(1, "08:00", "09:00", every = 30))
        phone.runUntil("03-04 08:00")
        phone.assertLog("03-04 08:00 A rings")
    }

    @Test
    fun `a set moved to later today still rings today`() {
        phone.save(set)
        phone.runUntil("03-03 07:01")
        phone.silence()
        phone.save(classic(1, "09:00"))
        phone.runUntil("03-03 09:00")
        phone.assertLog("03-03 07:00 A rings", "03-03 07:01 A silenced", "03-03 09:00 A rings")
    }

    @Test
    fun `renaming keeps a skip but switching off and on undoes it`() {
        phone.save(set)
        phone.runUntil("03-03 06:00")
        phone.skip(set, phone.instant("03-03 07:00"))
        phone.save(set.copy(name = "Work"))
        assertEquals(phone.instant("03-04 07:00"), phone.rules.nextStart(phone.state, phone.state.sets.single(), phone.clock))
        phone.save(set.copy(enabled = false))
        phone.save(set.copy(enabled = true))
        assertEquals(phone.instant("03-03 07:00"), phone.rules.nextStart(phone.state, phone.state.sets.single(), phone.clock))
    }

    @Test
    fun `changing the days undoes a skip`() {
        phone.save(set)
        phone.runUntil("03-03 06:00")
        phone.skip(set, phone.instant("03-03 07:00"))
        phone.save(set.copy(days = setOf(WEDNESDAY)))
        phone.runUntil("03-03 07:00")
        phone.assertLog("03-03 07:00 A rings")
    }

    @Test
    fun `a set that is off does not ring`() {
        phone.save(set.copy(enabled = false))
        assertNull(phone.rules.nextRing(phone.state, phone.clock))
        phone.runUntil("03-04 12:00")
        phone.assertLog()
    }

    @Test
    fun `a ringing or snoozed set cannot be changed or deleted`() {
        phone.save(set)
        phone.runUntil("03-03 07:01")
        phone.save(set.copy(enabled = false))
        assertEquals(AlarmRefusal.SET_IS_ACTIVE, phone.lastRefusal)
        phone.snooze()
        phone.delete(set)
        assertEquals(AlarmRefusal.SET_IS_ACTIVE, phone.lastRefusal)
        phone.assertLog("03-03 07:00 A rings", "03-03 07:01 A snoozed")
    }

    @Test
    fun `saving at the start minute does not cancel today`() {
        val set = classic(1, "08:00")
        phone.save(set)
        phone.runUntil("03-03 07:59")
        phone.passUnnoticed(1.minutes)
        phone.save(set.copy(name = "Too late", days = setOf(WEDNESDAY)))
        assertEquals(AlarmRefusal.SET_IS_ACTIVE, phone.lastRefusal)
        phone.assertLog("03-03 08:00 A rings")
    }

    @Test
    fun `an invalid set is refused`() {
        phone.save(marathon(1, "07:00", "08:00", every = 0))
        assertEquals(AlarmRefusal.INVALID_SET, phone.lastRefusal)
        assertEquals(emptyList(), phone.state.sets)
    }

    @Test
    fun `deleting removes the set and its sessions`() {
        phone.save(set)
        phone.runUntil("03-03 12:00")
        phone.delete(set)
        assertEquals(emptyList(), phone.state.sets)
        assertEquals(emptyList(), phone.state.sessions)
    }

    @Test
    fun `a skip lasts one day`() {
        phone.save(set)
        phone.runUntil("03-03 03:00")
        phone.skip(set, phone.instant("03-03 07:00"))
        assertNull(phone.lastRefusal)
        phone.runUntil("03-04 07:00")
        phone.assertLog("03-04 07:00 A rings")
    }

    @ParameterizedTest
    @MethodSource("weeklySkips")
    fun `a weekly set that was skipped next rings a week later`(start: String, skippedAt: String) {
        val set = classic(1, start, days = setOf(WEDNESDAY))
        phone.save(set)
        phone.runUntil(skippedAt)
        phone.skip(set, phone.instant("03-03 $start"))
        phone.runUntil("03-10 $start")
        phone.assertLog("03-10 $start A rings")
    }

    @Test
    fun `skipping is only possible from 4 hours before`() {
        phone.save(set)
        phone.runUntil("03-03 02:59")
        phone.skip(set, phone.instant("03-03 07:00"))
        assertEquals(AlarmRefusal.NOT_ALLOWED, phone.lastRefusal)
    }

    @Test
    fun `a skip that arrives just after the start does not skip tomorrow`() {
        val set = classic(1, "08:00")
        phone.save(set)
        phone.runUntil("03-03 07:59")
        phone.passUnnoticed(61.seconds)
        phone.skip(set, phone.instant("03-03 08:00"))
        assertEquals(AlarmRefusal.SESSION_NOT_CURRENT, phone.lastRefusal)
        phone.runUntil("03-04 08:00")
        phone.assertLog("03-03 08:00 A rings", "03-03 08:10 A missed", "03-04 08:00 A rings")
    }

    @Test
    fun `skipping a deleted set is refused`() {
        phone.save(set)
        phone.runUntil("03-03 06:00")
        phone.delete(set)
        phone.skip(set, phone.instant("03-03 07:00"))
        assertEquals(AlarmRefusal.UNKNOWN_SET, phone.lastRefusal)
    }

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
    fun `an alarm missed on an untrusted clock leaves one notification`() {
        phone.save(set)
        phone.runUntil("03-03 07:01")
        phone.turnOff()
        phone.turnOn(clockSays = "01-05 00:00")
        phone.runFor(20.minutes)
        assertEquals(State.MISSED, phone.notifiedAsMissed.single().state)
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

    // Shorter times, as used when testing on a phone

    @ParameterizedTest
    @MethodSource("lastAlarms")
    fun `the last alarm is missed after the shorter time`(set: AlarmSet, lastAlarmAt: String, alarmNumber: Int) {
        quickPhone.save(set)
        quickPhone.runUntil(lastAlarmAt)
        assertEquals(alarmNumber, quickPhone.active?.alarmNumber)
        assertEquals(quickPhone.now + 30.seconds, quickPhone.rules.nextCheck(quickPhone.state, quickPhone.clock))
        quickPhone.runFor(29.seconds)
        assertEquals(State.RINGING, quickPhone.active?.state)
        quickPhone.runFor(1.seconds)
        assertNull(quickPhone.active)
        assertEquals(State.MISSED, quickPhone.state.sessions.single().state)
    }

    @Test
    fun `skipping opens later with a shorter window`() {
        quickPhone.save(set)
        quickPhone.runUntil("03-03 06:54")
        quickPhone.skip(set, quickPhone.instant("03-03 07:00"))
        assertEquals(AlarmRefusal.NOT_ALLOWED, quickPhone.lastRefusal)
        quickPhone.runUntil("03-03 06:55")
        quickPhone.skip(set, quickPhone.instant("03-03 07:00"))
        assertNull(quickPhone.lastRefusal)
    }

    @Test
    fun `an alarm rings for the shorter time after a restart with the wrong clock`() {
        quickPhone.save(set)
        quickPhone.runUntil("03-03 07:00")
        quickPhone.turnOff()
        quickPhone.turnOn(clockSays = "01-01 00:00", startUp = 10.seconds)
        assertEquals(quickPhone.now + 20.seconds, quickPhone.rules.nextCheck(quickPhone.state, quickPhone.clock))
        quickPhone.runFor(19.seconds)
        assertEquals(State.RINGING, quickPhone.active?.state)
        quickPhone.runFor(1.seconds)
        assertNull(quickPhone.active)
    }

    @Test
    fun `setting the clock back undoes a skip that would now be too early`() {
        quickPhone.save(set)
        quickPhone.runUntil("03-03 06:55")
        quickPhone.skip(set, quickPhone.instant("03-03 07:00"))
        quickPhone.setClock("03-03 06:50")
        quickPhone.runUntil("03-03 07:00")
        assertEquals(State.RINGING, quickPhone.active?.state)
    }

    private companion object {
        /** Alarm sets, when to stop, and what the user would notice. */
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

        /** Alarm sets, when to stop, and what the user would notice. */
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

        /** The set that is ringing, the time, the set to save, and why it is refused. */
        @JvmStatic
        fun setsSavedWhileRinging(): List<ArgumentSet> {
            val ringing = marathon(1, "07:00", "08:00", every = 30, silencing = SilencingStyle.NfcTap(1))
            val longer = marathon(2, "07:03", "09:00", every = 30)
            return listOf(
                argumentSet("runs later", ringing, "03-03 07:01", longer, AlarmRefusal.WOULD_TAKE_OVER),
                argumentSet("runs later but is off", ringing, "03-03 07:01", longer.copy(enabled = false), null),
                argumentSet("finishes sooner", ringing, "03-03 07:01", classic(2, "07:30"), null),
                argumentSet("starts afterwards", ringing, "03-03 07:01", classic(2, "09:00"), null),
                argumentSet(
                    "runs later, across midnight",
                    marathon(1, "23:00", "01:00", every = 30),
                    "03-02 23:05",
                    marathon(2, "00:30", "02:00", every = 30),
                    AlarmRefusal.WOULD_TAKE_OVER,
                ),
            )
        }

        /** When the set starts, and when it is skipped. */
        @JvmStatic
        fun weeklySkips() = listOf(
            argumentSet("on the day", "07:00", "03-03 06:00"),
            argumentSet("the evening before, so it next rings 8 days later", "01:00", "03-02 22:00"),
        )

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

        /** Alarm set, when its last alarm is due, and that alarm's number. */
        @JvmStatic
        fun lastAlarms() = listOf(
            argumentSet("classic", classic(1, "07:00"), "03-03 07:00", 1),
            argumentSet("marathon", marathon(1, "08:00", "08:10", every = 5), "03-03 08:10", 3),
        )
    }
}

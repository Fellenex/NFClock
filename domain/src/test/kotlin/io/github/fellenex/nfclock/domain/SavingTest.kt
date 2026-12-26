package io.github.fellenex.nfclock.domain

import io.github.fellenex.nfclock.domain._support.Phone
import io.github.fellenex.nfclock.domain._support.assertLog
import io.github.fellenex.nfclock.domain._support.classic
import io.github.fellenex.nfclock.domain._support.hours
import io.github.fellenex.nfclock.domain._support.marathon
import io.github.fellenex.nfclock.domain._support.minutes
import io.github.fellenex.nfclock.domain._support.seconds
import io.github.fellenex.nfclock.domain.data.Refusal
import io.github.fellenex.nfclock.domain.data.SilencingStyle
import java.time.DayOfWeek.WEDNESDAY
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Creating, changing, deleting and skipping. */
class SavingTest {
    @Test
    fun `saving partway through the window does not ring today`() {
        val phone = Phone("03-03 08:30")
        phone.save(marathon(1, "08:00", "09:00", every = 30))
        phone.runUntil("03-04 08:00")
        phone.assertLog("03-04 08:00 A rings")
    }

    @Test
    fun `a set moved to later today still rings today`() {
        val phone = Phone("03-02 21:00")
        phone.save(classic(1, "07:00"))
        phone.runUntil("03-03 07:01")
        phone.silence()
        phone.save(classic(1, "09:00"))
        phone.runUntil("03-03 09:00")
        phone.assertLog("03-03 07:00 A rings", "03-03 07:01 A silenced", "03-03 09:00 A rings")
    }

    @Test
    fun `renaming keeps a skip but switching off and on undoes it`() {
        val set = classic(1, "07:00")
        val phone = Phone("03-02 21:00")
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
    fun `a set that is off does not ring`() {
        val phone = Phone("03-02 21:00")
        phone.save(classic(1, "07:00").copy(enabled = false))
        assertNull(phone.rules.nextRing(phone.state, phone.clock))
        phone.runUntil("03-04 12:00")
        phone.assertLog()
    }

    @Test
    fun `a ringing or snoozed set cannot be changed or deleted`() {
        val set = classic(1, "07:00")
        val phone = Phone("03-02 21:00")
        phone.save(set)
        phone.runUntil("03-03 07:01")
        phone.save(set.copy(enabled = false))
        assertEquals(Refusal.SET_IS_ACTIVE, phone.lastRefusal)
        phone.snooze()
        phone.delete(set)
        assertEquals(Refusal.SET_IS_ACTIVE, phone.lastRefusal)
        phone.assertLog("03-03 07:00 A rings", "03-03 07:01 A snoozed")
    }

    @Test
    fun `saving at the start minute does not cancel today`() {
        val set = classic(1, "08:00")
        val phone = Phone("03-02 21:00")
        phone.save(set)
        phone.runUntil("03-03 07:59")
        phone.passUnnoticed(1.minutes)
        phone.save(set.copy(name = "Too late", days = setOf(WEDNESDAY)))
        assertEquals(Refusal.SET_IS_ACTIVE, phone.lastRefusal)
        phone.assertLog("03-03 08:00 A rings")
    }

    @Test
    fun `a set that would take over from a ringing one is refused`() {
        val phone = Phone("03-02 21:00")
        phone.save(marathon(1, "07:00", "08:00", every = 30, silencing = SilencingStyle.NfcTap(1)))
        phone.runUntil("03-03 07:01")
        phone.save(marathon(2, "07:03", "09:00", every = 30))
        assertEquals(Refusal.WOULD_TAKE_OVER, phone.lastRefusal)
        assertEquals(1, phone.state.sets.size)
        phone.save(marathon(2, "07:03", "09:00", every = 30).copy(enabled = false))
        assertNull(phone.lastRefusal)
        phone.save(marathon(2, "07:03", "09:00", every = 30))
        assertEquals(Refusal.WOULD_TAKE_OVER, phone.lastRefusal)
        phone.save(classic(3, "07:30"))
        assertNull(phone.lastRefusal)
        phone.save(classic(4, "09:00"))
        assertNull(phone.lastRefusal)
    }

    @Test
    fun `a decoy that crosses midnight is refused too`() {
        val phone = Phone("03-02 21:00")
        phone.save(marathon(1, "23:00", "01:00", every = 30))
        phone.runUntil("03-02 23:05")
        phone.save(marathon(2, "00:30", "02:00", every = 30))
        assertEquals(Refusal.WOULD_TAKE_OVER, phone.lastRefusal)
    }

    @Test
    fun `an invalid set is refused`() {
        val phone = Phone("03-02 21:00")
        phone.save(marathon(1, "07:00", "08:00", every = 0))
        assertEquals(Refusal.INVALID_SET, phone.lastRefusal)
        assertEquals(emptyList(), phone.state.sets)
    }

    @Test
    fun `deleting removes the set and its sessions`() {
        val set = classic(1, "07:00")
        val phone = Phone("03-02 21:00")
        phone.save(set)
        phone.runUntil("03-03 12:00")
        phone.delete(set)
        assertEquals(emptyList(), phone.state.sets)
        assertEquals(emptyList(), phone.state.sessions)
    }

    @Test
    fun `a skip lasts one day`() {
        val set = classic(1, "07:00")
        val phone = Phone("03-02 21:00")
        phone.save(set)
        phone.runUntil("03-03 03:00")
        phone.skip(set, phone.instant("03-03 07:00"))
        assertNull(phone.lastRefusal)
        phone.runUntil("03-04 07:00")
        phone.assertLog("03-04 07:00 A rings")
    }

    @Test
    fun `a weekly set that was skipped next rings a week later`() {
        val set = classic(1, "07:00", days = setOf(WEDNESDAY))
        val phone = Phone("03-02 21:00")
        phone.save(set)
        phone.runUntil("03-03 06:00")
        phone.skip(set, phone.instant("03-03 07:00"))
        phone.runUntil("03-10 07:00")
        phone.assertLog("03-10 07:00 A rings")
    }

    @Test
    fun `skipping is only possible from 4 hours before`() {
        val set = classic(1, "07:00")
        val phone = Phone("03-02 21:00")
        phone.save(set)
        phone.runUntil("03-03 02:59")
        phone.skip(set, phone.instant("03-03 07:00"))
        assertEquals(Refusal.NOT_ALLOWED, phone.lastRefusal)
    }

    @Test
    fun `a skip that arrives just after the start does not skip tomorrow`() {
        val set = classic(1, "08:00")
        val phone = Phone("03-02 21:00")
        phone.save(set)
        phone.runUntil("03-03 07:59")
        phone.passUnnoticed(61.seconds)
        phone.skip(set, phone.instant("03-03 08:00"))
        assertEquals(Refusal.SESSION_NOT_CURRENT, phone.lastRefusal)
        phone.runUntil("03-04 08:00")
        phone.assertLog("03-03 08:00 A rings", "03-03 08:10 A missed", "03-04 08:00 A rings")
    }
}

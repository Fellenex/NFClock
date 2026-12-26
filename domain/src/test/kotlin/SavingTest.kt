package io.github.fellenex.nfclock.domain

import io.github.fellenex.nfclock.domain._support.Phone
import io.github.fellenex.nfclock.domain._support.classic
import io.github.fellenex.nfclock.domain._support.hours
import io.github.fellenex.nfclock.domain._support.marathon
import io.github.fellenex.nfclock.domain._support.minutes
import io.github.fellenex.nfclock.domain._support.seconds
import io.github.fellenex.nfclock.domain.data.AlarmRefusal
import io.github.fellenex.nfclock.domain.data.AlarmSet
import io.github.fellenex.nfclock.domain.data.SilencingStyle
import java.time.DayOfWeek.WEDNESDAY
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments.ArgumentSet
import org.junit.jupiter.params.provider.Arguments.argumentSet
import org.junit.jupiter.params.provider.MethodSource

/** Creating, changing, deleting and skipping. */
class SavingTest {
    private val phone = Phone("03-02 21:00")
    private val set = classic(1, "07:00")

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

    private companion object {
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
    }
}

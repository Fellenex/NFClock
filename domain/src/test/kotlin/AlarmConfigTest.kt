package io.github.fellenex.nfclock.domain

import io.github.fellenex.nfclock.domain._support.Phone
import io.github.fellenex.nfclock.domain._support.classic
import io.github.fellenex.nfclock.domain._support.hours
import io.github.fellenex.nfclock.domain._support.marathon
import io.github.fellenex.nfclock.domain._support.minutes
import io.github.fellenex.nfclock.domain._support.seconds
import io.github.fellenex.nfclock.domain.data.AlarmConfig
import io.github.fellenex.nfclock.domain.data.AlarmRefusal
import io.github.fellenex.nfclock.domain.data.AlarmSession.State
import io.github.fellenex.nfclock.domain.data.AlarmSet
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments.argumentSet
import org.junit.jupiter.params.provider.MethodSource

/** Shorter times, as used when testing on a phone. Every other test uses the real ones. */
class AlarmConfigTest {
    private val config = AlarmConfig(ringFor = 30.seconds, skipWindow = 5.minutes)
    private val phone = Phone("03-02 21:00", rules = AlarmRules(config))
    private val set = classic(1, "07:00")

    @ParameterizedTest
    @MethodSource("lastAlarms")
    fun `the last alarm is missed after the shorter time`(set: AlarmSet, lastAlarmAt: String, alarmNumber: Int) {
        phone.save(set)
        phone.runUntil(lastAlarmAt)
        assertEquals(alarmNumber, phone.active?.alarmNumber)
        assertEquals(phone.now + 30.seconds, phone.rules.nextCheck(phone.state, phone.clock))
        phone.runFor(29.seconds)
        assertEquals(State.RINGING, phone.active?.state)
        phone.runFor(1.seconds)
        assertNull(phone.active)
        assertEquals(State.MISSED, phone.state.sessions.single().state)
    }

    @Test
    fun `skipping opens later with a shorter window`() {
        phone.save(set)
        phone.runUntil("03-03 06:54")
        phone.skip(set, phone.instant("03-03 07:00"))
        assertEquals(AlarmRefusal.NOT_ALLOWED, phone.lastRefusal)
        phone.runUntil("03-03 06:55")
        phone.skip(set, phone.instant("03-03 07:00"))
        assertNull(phone.lastRefusal)
    }

    @Test
    fun `an alarm rings for the shorter time after a restart with the wrong clock`() {
        phone.save(set)
        phone.runUntil("03-03 07:00")
        phone.turnOff()
        phone.turnOn(clockSays = "01-01 00:00", startUp = 10.seconds)
        assertEquals(phone.now + 20.seconds, phone.rules.nextCheck(phone.state, phone.clock))
        phone.runFor(19.seconds)
        assertEquals(State.RINGING, phone.active?.state)
        phone.runFor(1.seconds)
        assertNull(phone.active)
    }

    @Test
    fun `setting the clock back undoes a skip that would now be too early`() {
        phone.save(set)
        phone.runUntil("03-03 06:55")
        phone.skip(set, phone.instant("03-03 07:00"))
        phone.setClock("03-03 06:50")
        phone.runUntil("03-03 07:00")
        assertEquals(State.RINGING, phone.active?.state)
    }

    @Test
    fun `a config that could never work is refused`() {
        assertFailsWith<IllegalArgumentException> { AlarmConfig(checkEvery = 0.minutes) }
        assertFailsWith<IllegalArgumentException> { AlarmConfig(keepSessionsFor = 168.hours) }
    }

    private companion object {
        /** Alarm set, when its last alarm is due, and that alarm's number. */
        @JvmStatic
        fun lastAlarms() = listOf(
            argumentSet("classic", classic(1, "07:00"), "03-03 07:00", 1),
            argumentSet("marathon", marathon(1, "08:00", "08:10", every = 5), "03-03 08:10", 3),
        )
    }
}

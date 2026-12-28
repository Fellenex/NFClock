package io.github.fellenex.nfclock.domain.alarms

import io.github.fellenex.nfclock.domain._support.FakeAndroid
import io.github.fellenex.nfclock.domain._support.classic
import io.github.fellenex.nfclock.domain._support.hours
import io.github.fellenex.nfclock.domain._support.marathon
import io.github.fellenex.nfclock.domain._support.minutes
import io.github.fellenex.nfclock.domain.alarms.data.AlarmRefusal
import io.github.fellenex.nfclock.domain.alarms.data.AlarmSession
import io.github.fellenex.nfclock.domain.alarms.data.AlarmSession.State
import io.github.fellenex.nfclock.domain.alarms.data.RingingAlarm
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull

/** What the engine has the phone do. The rules themselves are tested in [AlarmRulesTest]. */
class AlarmEngineTest {
    private val android = FakeAndroid("2027-03-03T06:00:00Z")
    private var engine = newEngine()
    private val set = classic(0, "07:00").copy(name = "Work")
    private val sevenOClock = Instant.parse("2027-03-03T07:00:00Z")

    /** As after the app was stopped: only what was stored is left. */
    private fun newEngine() = AlarmEngine(AlarmRules(), android, android, android, android, android)

    private suspend fun createAndRing() {
        engine.create(set)
        android.pass(1.hours)
        engine.reconcile()
    }

    @Test
    fun `a new alarm set is stored and its alarm is set`() = runTest {
        assertNull(engine.create(set))
        assertEquals("Work", android.stored.sets.single().name)
        assertEquals(sevenOClock, android.nextRing)
        assertNull(android.check)
        assertNull(android.ringing)
    }

    @Test
    fun `new alarm sets get ids in order`() = runTest {
        engine.create(set)
        engine.create(set.copy(id = 1))
        engine.delete(1)
        engine.create(set)
        assertEquals(listOf(2L, 3L), android.stored.sets.map { it.id })
    }

    @Test
    fun `an alarm that is due rings`() = runTest {
        createAndRing()
        val expected = RingingAlarm(
            AlarmSession.Key(1, sevenOClock),
            alarmNumber = 1,
            name = "Work",
            soundId = 1,
            vibrate = true,
            checkAt = sevenOClock + 1.minutes,
        )
        assertEquals(expected, android.ringing)
        assertEquals(sevenOClock + 1.minutes, android.check)
        assertEquals(sevenOClock + 24.hours, android.nextRing)
    }

    @Test
    fun `each alarm of a marathon has the next sound`() = runTest {
        engine.create(marathon(0, "07:00", "08:00", every = 15).copy(soundIds = listOf(10, 20)))
        android.pass(75.minutes)
        engine.reconcile()
        assertEquals(2, android.ringing?.alarmNumber)
        assertEquals(20, android.ringing?.soundId)
    }

    @Test
    fun `silencing stops the ringing and the checks`() = runTest {
        createAndRing()
        assertNull(engine.silence(android.ringing!!.session))
        assertNull(android.ringing)
        assertNull(android.check)
        assertEquals(State.SILENCED, android.stored.sessions.single().state)
    }

    @Test
    fun `a request for a session that is over is refused`() = runTest {
        createAndRing()
        val session = android.ringing!!.session
        engine.silence(session)
        assertEquals(AlarmRefusal.SESSION_NOT_CURRENT, engine.silence(session))
    }

    @Test
    fun `a ringing set cannot be changed, switched off or deleted`() = runTest {
        createAndRing()
        val ringing = android.stored.sets.single()
        assertEquals(AlarmRefusal.SET_IS_ACTIVE, engine.change(ringing.copy(name = "Later")))
        assertEquals(AlarmRefusal.SET_IS_ACTIVE, engine.setEnabled(1, false))
        assertEquals(AlarmRefusal.SET_IS_ACTIVE, engine.delete(1))
        assertEquals(ringing, android.stored.sets.single())
        assertEquals("Work", android.ringing?.name)
    }

    @Test
    fun `a set that would take over cannot be created while another rings`() = runTest {
        createAndRing()
        assertEquals(AlarmRefusal.WOULD_TAKE_OVER, engine.create(classic(0, "07:05")))
        assertEquals(1, android.stored.sets.size)
    }

    @Test
    fun `switching a set off cancels its alarm`() = runTest {
        engine.create(set)
        assertNull(engine.setEnabled(1, false))
        assertNull(android.nextRing)
        assertFalse(android.stored.sets.single().enabled)
    }

    @Test
    fun `changing a set that was deleted does not bring it back`() = runTest {
        engine.create(set)
        val created = android.stored.sets.single()
        engine.delete(1)
        assertEquals(AlarmRefusal.UNKNOWN_SET, engine.change(created))
        assertEquals(emptyList(), android.stored.sets)
    }

    @Test
    fun `an unanswered alarm stops at the time limit with one notification`() = runTest {
        createAndRing()
        android.pass(10.minutes)
        engine.reconcile()
        engine.reconcile()
        assertNull(android.ringing)
        val (missedSet, session) = android.missed.single()
        assertEquals("Work", missedSet.name)
        assertEquals(State.MISSED, session.state)
    }

    @Test
    fun `alarms are set before ringing starts`() = runTest {
        createAndRing()
        android.calls.clear()
        engine.reconcile()
        assertEquals(listOf("save", "set next ring", "set check", "ring"), android.calls)
    }

    @Test
    fun `if ringing cannot start, the check is still set and tries again`() = runTest {
        engine.create(set)
        android.pass(1.hours)
        android.canRing = false
        assertFailsWith<IllegalStateException> { engine.reconcile() }
        assertEquals(sevenOClock + 1.minutes, android.check)
        android.canRing = true
        android.pass(1.minutes)
        engine.reconcile()
        assertEquals("Work", android.ringing?.name)
    }

    @Test
    fun `an alarm rings and stays silenced while storage is full`() = runTest {
        engine.create(set)
        android.storageIsFull = true
        android.pass(1.hours)
        engine.reconcile()
        engine.silence(android.ringing!!.session)
        android.pass(1.minutes)
        engine.reconcile()
        assertNull(android.ringing)

        android.storageIsFull = false
        engine.reconcile()
        assertEquals(State.SILENCED, android.stored.sessions.single().state)
    }

    @Test
    fun `ringing carries on after the app was stopped`() = runTest {
        createAndRing()
        android.pass(1.minutes)
        engine = newEngine()
        engine.reconcile()
        assertEquals(sevenOClock, android.ringing?.session?.scheduledStart)
    }

    @Test
    fun `the stored state is only loaded once`() = runTest {
        listOf(async { engine.reconcile() }, async { engine.create(set) }, async { engine.create(set) }).awaitAll()
        assertEquals(1, android.loads)
        assertEquals(2, android.stored.sets.size)
    }

    @Test
    fun `putting the clock forward does not end an alarm early`() = runTest {
        createAndRing()
        android.moveClock(30.minutes)
        engine.reconcile(clockWasSet = true)
        assertEquals("Work", android.ringing?.name)
        assertEquals(emptyList(), android.missed)
    }

    @Test
    fun `screens are told about every change`() = runTest {
        engine.create(set)
        assertEquals(sevenOClock, engine.overview.first().sets.single().nextStart)
        assertNull(engine.overview.first().activeSession)

        android.pass(1.hours)
        engine.reconcile()
        val ringing = engine.overview.first()
        assertEquals("Work", ringing.activeSet?.name)
        assertEquals(sevenOClock + 24.hours, ringing.sets.single().nextStart)

        engine.silence(ringing.activeSession!!.key)
        assertNull(engine.overview.first().activeSession)
    }
}

package io.github.fellenex.nfclock.domain._support

import io.github.fellenex.nfclock.domain.alarms.AlarmNotifier
import io.github.fellenex.nfclock.domain.alarms.AlarmRepository
import io.github.fellenex.nfclock.domain.alarms.AlarmRinger
import io.github.fellenex.nfclock.domain.alarms.AlarmScheduler
import io.github.fellenex.nfclock.domain.alarms.data.AlarmSession
import io.github.fellenex.nfclock.domain.alarms.data.AlarmSet
import io.github.fellenex.nfclock.domain.alarms.data.AlarmState
import io.github.fellenex.nfclock.domain.alarms.data.RingingAlarm
import io.github.fellenex.nfclock.domain.clock.ClockReader
import io.github.fellenex.nfclock.domain.clock.PhoneClock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset.UTC

/** Stands in for all five things that the engine needs from Android. [calls] lists what the engine did, in order. */
class FakeAndroid(time: String) : AlarmRepository, AlarmScheduler, AlarmRinger, AlarmNotifier, ClockReader {
    private var clock = PhoneClock(Instant.parse(time), sinceBoot = 5.hours, bootCount = 1, zone = UTC)
    val calls = mutableListOf<String>()
    var stored = AlarmState()
    var loads = 0
        private set
    var storageIsFull = false
    var canRing = true

    var nextRing: Instant? = null
        private set
    var check: Instant? = null
        private set
    var ringing: RingingAlarm? = null
        private set
    val missed = mutableListOf<Pair<AlarmSet, AlarmSession>>()

    fun pass(duration: Duration) {
        clock = clock.copy(now = clock.now + duration, sinceBoot = clock.sinceBoot + duration)
    }

    /** Changes the clock without any time passing. */
    fun moveClock(change: Duration) {
        clock = clock.copy(now = clock.now + change)
    }

    override fun read() = clock

    override suspend fun load(): AlarmState {
        loads++
        return stored
    }

    override suspend fun save(state: AlarmState) {
        calls += "save"
        if (storageIsFull) error("Storage is full")
        stored = state
    }

    override fun setNextRing(at: Instant?) {
        calls += "set next ring"
        nextRing = at
    }

    override fun setCheck(at: Instant?) {
        calls += "set check"
        check = at
    }

    override suspend fun ring(alarm: RingingAlarm) {
        calls += "ring"
        if (!canRing) error("The service cannot start")
        ringing = alarm
    }

    override suspend fun stop() {
        calls += "stop"
        ringing = null
    }

    override fun showMissed(set: AlarmSet, session: AlarmSession) {
        calls += "show missed"
        missed += set to session
    }
}

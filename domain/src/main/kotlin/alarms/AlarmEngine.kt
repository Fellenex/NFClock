package io.github.fellenex.nfclock.domain.alarms

import io.github.fellenex.nfclock.domain.alarms.data.AlarmOverview
import io.github.fellenex.nfclock.domain.alarms.data.AlarmRefusal
import io.github.fellenex.nfclock.domain.alarms.data.AlarmSession
import io.github.fellenex.nfclock.domain.alarms.data.AlarmSession.State
import io.github.fellenex.nfclock.domain.alarms.data.AlarmSet
import io.github.fellenex.nfclock.domain.alarms.data.AlarmSetStatus
import io.github.fellenex.nfclock.domain.alarms.data.AlarmState
import io.github.fellenex.nfclock.domain.alarms.data.AlarmUpdate
import io.github.fellenex.nfclock.domain.alarms.data.RingingAlarm
import io.github.fellenex.nfclock.domain.clock.ClockReader
import io.github.fellenex.nfclock.domain.clock.PhoneClock
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Runs [AlarmRules] and has the phone carry out the result. Everything that reads or changes alarms goes
 * through here, one request at a time.
 *
 * A request from the user returns why it was refused, or null if it was done.
 */
class AlarmEngine(
    private val rules: AlarmRules,
    private val repository: AlarmRepository,
    private val scheduler: AlarmScheduler,
    private val ringer: AlarmRinger,
    private val notifier: AlarmNotifier,
    private val clockReader: ClockReader,
) {
    private val oneAtATime = Mutex()

    /** Newer than what is stored if a save has failed. Null until the first request. */
    private var state: AlarmState? = null
    private val latestOverview = MutableStateFlow<AlarmOverview?>(null)

    /** Has no value until the first request. */
    val overview: Flow<AlarmOverview> = latestOverview.filterNotNull()

    /**
     * Compares what should be happening now with what is, and puts any difference right.
     *
     * @param clockWasSet true when Android has just reported that the clock was changed
     */
    suspend fun reconcile(clockWasSet: Boolean = false) {
        handle { state, clock -> rules.catchUp(state, clock, clockWasSet) }
    }

    /** Creates an alarm set. The id it has is replaced with a new one. */
    suspend fun create(set: AlarmSet): AlarmRefusal? = handle { state, clock ->
        rules.save(state, clock, set.copy(id = (state.sets.maxOfOrNull { it.id } ?: 0) + 1))
    }

    suspend fun change(set: AlarmSet): AlarmRefusal? = edit(set.id) { set }

    suspend fun setEnabled(alarmSetId: Long, enabled: Boolean): AlarmRefusal? =
        edit(alarmSetId) { it.copy(enabled = enabled) }

    suspend fun delete(alarmSetId: Long): AlarmRefusal? =
        handle { state, clock -> rules.delete(state, clock, alarmSetId) }

    suspend fun silence(session: AlarmSession.Key): AlarmRefusal? =
        handle { state, clock -> rules.silence(state, clock, session) }

    /** Saves what [edited] makes of the stored alarm set. */
    private suspend fun edit(alarmSetId: Long, edited: (AlarmSet) -> AlarmSet) = handle { state, clock ->
        val old = state.set(alarmSetId)
        if (old == null) {
            rules.catchUp(state, clock).copy(refusal = AlarmRefusal.UNKNOWN_SET)
        } else {
            rules.save(state, clock, edited(old))
        }
    }

    private suspend fun handle(request: (AlarmState, PhoneClock) -> AlarmUpdate): AlarmRefusal? =
        oneAtATime.withLock {
            // Closing the screen that asked must not leave a request half done.
            withContext(NonCancellable) {
                val clock = clockReader.read()
                val update = request(state ?: repository.load(), clock)
                state = update.state
                carryOut(update, clock)
                update.refusal
            }
        }

    private suspend fun carryOut(update: AlarmUpdate, clock: PhoneClock) {
        val state = update.state
        try {
            repository.save(state)
        } catch (_: Exception) {
            // Storage may be full. The alarm still has to ring, and the next request saves everything again.
        }
        // Before ringing, so that a failure to ring cannot lose them.
        val nextCheck = rules.nextCheck(state, clock)
        scheduler.setNextRing(rules.nextRing(state, clock))
        scheduler.setCheck(nextCheck)
        latestOverview.value = AlarmOverview(
            state.sets.map { AlarmSetStatus(it, rules.nextStart(state, it, clock)) },
            state.activeSession,
        )

        val session = state.activeSession?.takeIf { it.state == State.RINGING }
        if (session == null || nextCheck == null) {
            ringer.stop()
        } else {
            val set = state.set(session.alarmSetId)!!
            ringer.ring(
                RingingAlarm(
                    session = session.key,
                    alarmNumber = session.alarmNumber,
                    name = set.name,
                    soundId = set.soundIdFor(session.alarmNumber),
                    vibrate = set.vibrate,
                    checkAt = nextCheck,
                ),
            )
        }
        update.missed.forEach { notifier.showMissed(state.set(it.alarmSetId)!!, it) }
    }
}

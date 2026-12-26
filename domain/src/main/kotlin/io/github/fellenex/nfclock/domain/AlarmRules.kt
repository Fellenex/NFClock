package io.github.fellenex.nfclock.domain

import io.github.fellenex.nfclock.domain.Session.State
import java.time.Duration
import java.time.Instant

/** The new state after catching up or a request, which the caller must save and act on even if the request was refused. */
data class Update(
    val state: AlarmState,
    /** Sessions that need a "missed alarm" notification. */
    val missed: List<Session> = emptyList(),
    val refusal: Refusal? = null,
)

enum class Refusal {
    /** The session the request was for has ended, or another has taken over. */
    SESSION_NOT_CURRENT,

    /** The session is current, but does not allow this. For example, Marathon alarms cannot be snoozed. */
    NOT_ALLOWED,

    /** The alarm set is ringing or snoozed, so it cannot be changed. */
    SET_IS_ACTIVE,

    /** The alarm set would take over from the one that is ringing or snoozed. */
    WOULD_TAKE_OVER,

    /** See [AlarmSet.problems]. */
    INVALID_SET,

    UNKNOWN_SET,
}

/** The released app uses the defaults. Shorter ones save waiting when testing on a phone. */
data class AlarmLimits(
    /** How long the last alarm of a session rings if nobody responds. */
    val ringFor: Duration = Duration.ofMinutes(10),
    /** How long before its start a set can be skipped. */
    val skipWindow: Duration = Duration.ofHours(4),
)

/** The rules in docs/domain-model.md and docs/technical-design.md, as functions of the stored state and the clock. */
class AlarmRules(private val limits: AlarmLimits = AlarmLimits()) {
    /**
     * Works out what should be happening now. Calling it again at the same moment changes nothing.
     *
     * @param clockWasSet true when Android has just reported that the clock was changed
     */
    fun catchUp(state: AlarmState, clock: PhoneClock, clockWasSet: Boolean = false): Update {
        val last = state.lastTrustedClock
        val restarted = last != null && last.bootCount != clock.bootCount
        val movedBackInRestart = restarted && clock.now < last.time
        if (movedBackInRestart && !clockWasSet) return catchUpWithUntrustedClock(state, clock)

        val clockChange = if (last == null || restarted) Duration.ZERO else clockChange(last.clockOffset, clock)
        val changed = !clockChange.isZero || (last != null && last.zone != clock.zone)

        val missed = mutableListOf<Session>()
        var sessions = state.sessions.map { session ->
            if (!session.isActive) return@map session
            session.adjustedTo(clock).advanced(state.scheduleOf(session), clock.now)
                .also { if (it.state == State.MISSED) missed += it }
        }
        if (changed || restarted) {
            val movedBack = clockChange.isNegative || movedBackInRestart
            sessions = sessions.filterNot { !it.isActive && it.isLeftByWrongClock(state, clock, movedBack) }
        }
        sessions = sessions.filter { it.isActive || it.scheduledStart > clock.now - KEEP_SESSIONS_FOR }

        val due = state.sets.mapNotNull { it.dueStart(sessions, clock) }
        for ((set, start) in due.inStartOrder()) {
            // A clock behind activeFrom was set back since the save, so an old window means nothing.
            if (start.at + set.schedule.window <= clock.now) {
                if (clock.now < set.activeFrom) continue
                val passed = set.unrungSession(start, State.PASSED, clock)
                sessions = sessions + passed
                if (!changed) missed += passed
            } else {
                sessions = sessions.withDue(state, set, start, clock)
            }
        }
        val lastTrustedClock = LastTrustedClock(clock.now, clock.offset, clock.bootCount, clock.zone)
        return Update(state.copy(sessions = sessions, lastTrustedClock = lastTrustedClock), missed)
    }

    /**
     * For a phone that restarted with its clock behind the last one trusted, usually because the battery died.
     * Alarms still ring, but nothing is decided that a corrected clock could prove wrong.
     */
    private fun catchUpWithUntrustedClock(state: AlarmState, clock: PhoneClock): Update {
        val missed = mutableListOf<Session>()
        var sessions = state.sessions.map { session ->
            when {
                !session.isActive -> session
                session.bootCount == clock.bootCount ->
                    session.adjustedTo(clock).advanced(state.scheduleOf(session), clock.now)
                clock.sinceBoot >= limits.ringFor -> session.ended(State.MISSED, clock.now)
                // Keeps its times, including the end of a snooze, for when the clock is right.
                else -> session.copy(state = State.RINGING)
            }.also { if (session.isActive && it.state == State.MISSED) missed += it }
        }
        if (sessions.none { it.isActive && it.bootCount != clock.bootCount }) {
            // A session that ended later than the clock now says ended on a wrong clock, so it blocks nothing.
            val blocking = sessions.filter { it.isActive || it.endedAt!! <= clock.now }
            val due = state.sets.mapNotNull { it.dueStart(blocking, clock) }
            for ((set, start) in due.inStartOrder()) {
                if (start.at + set.schedule.window <= clock.now) continue
                sessions = sessions.filterNot { !it.isActive && it.isSameRunAs(set, start) }
                    .withDue(state, set, start, clock)
            }
        }
        return Update(state.copy(sessions = sessions), missed)
    }

    fun silence(state: AlarmState, clock: PhoneClock, session: Session.Key): Update =
        onSession(state, clock, session) { it.ended(State.SILENCED, clock.now) }

    fun emergencyStop(state: AlarmState, clock: PhoneClock, session: Session.Key): Update =
        onSession(state, clock, session) {
            val usesTag = state.set(it.alarmSetId)?.silencing is SilencingStyle.NfcTap
            if (usesTag && it.state == State.RINGING) it.ended(State.EMERGENCY_STOPPED, clock.now) else null
        }

    fun snooze(state: AlarmState, clock: PhoneClock, session: Session.Key): Update =
        onSession(state, clock, session) {
            val schedule = state.scheduleOf(it)
            if (schedule !is Schedule.Classic || it.state != State.RINGING) return@onSession null
            it.copy(
                state = State.SNOOZED,
                snoozedUntil = clock.now + schedule.interval,
                clockOffset = clock.offset,
                bootCount = clock.bootCount,
            )
        }

    /** Skips the next run of a set. [start] is the start time the user was shown. */
    fun skip(state: AlarmState, clock: PhoneClock, alarmSetId: Long, start: Instant): Update {
        val caughtUp = catchUp(state, clock)
        val set = caughtUp.state.set(alarmSetId) ?: return caughtUp.copy(refusal = Refusal.UNKNOWN_SET)
        val next = nextStartOf(caughtUp.state, set, clock)
        if (next?.at != start) return caughtUp.copy(refusal = Refusal.SESSION_NOT_CURRENT)
        if (!canSkip(start, clock)) return caughtUp.copy(refusal = Refusal.NOT_ALLOWED)
        val skipped = set.unrungSession(next, State.SKIPPED, clock)
        return caughtUp.copy(state = caughtUp.state.copy(sessions = caughtUp.state.sessions + skipped))
    }

    fun canSkip(start: Instant, clock: PhoneClock): Boolean =
        start > clock.now && start <= clock.now + limits.skipWindow

    /**
     * Creates or replaces an alarm set. Also used to switch one on or off.
     *
     * A new set needs an id higher than any before it.
     */
    fun save(state: AlarmState, clock: PhoneClock, set: AlarmSet): Update {
        val caughtUp = catchUp(state, clock)
        val active = caughtUp.state.activeSession
        val refusal = when {
            set.problems().isNotEmpty() -> Refusal.INVALID_SET
            active?.alarmSetId == set.id -> Refusal.SET_IS_ACTIVE
            active != null && set.wouldTakeOver(active, caughtUp.state, clock) -> Refusal.WOULD_TAKE_OVER
            else -> null
        }
        if (refusal != null) return caughtUp.copy(refusal = refusal)

        val old = caughtUp.state.set(set.id)
        val startsAfresh = old == null || old.schedule != set.schedule || old.days != set.days ||
            (set.enabled && !old.enabled)
        val saved = set.copy(activeFrom = if (startsAfresh) clock.now else old.activeFrom)
        val changed = caughtUp.state.copy(
            sets = if (old == null) caughtUp.state.sets + saved else caughtUp.state.sets.map { if (it.id == set.id) saved else it },
            sessions = caughtUp.state.sessions.filterNot { startsAfresh && it.alarmSetId == set.id },
        )
        return caughtUp.followedBy(catchUp(changed, clock))
    }

    fun delete(state: AlarmState, clock: PhoneClock, alarmSetId: Long): Update {
        val caughtUp = catchUp(state, clock)
        if (caughtUp.state.activeSession?.alarmSetId == alarmSetId) return caughtUp.copy(refusal = Refusal.SET_IS_ACTIVE)
        return caughtUp.copy(
            state = caughtUp.state.copy(
                sets = caughtUp.state.sets.filterNot { it.id == alarmSetId },
                sessions = caughtUp.state.sessions.filterNot { it.alarmSetId == alarmSetId },
            ),
        )
    }

    /** When a set will next start, leaving out a run that was skipped. Null if it is off. */
    fun nextStart(state: AlarmState, set: AlarmSet, clock: PhoneClock): Instant? = nextStartOf(state, set, clock)?.at

    /** When [catchUp] must next run for something to start ringing. Expects a state that has just caught up. */
    fun nextRing(state: AlarmState, clock: PhoneClock): Instant? {
        val session = state.activeSession?.takeUnless { it.isWaitingForClock(state, clock) }
        val nextInSession = session?.let {
            val schedule = state.scheduleOf(it)
            when {
                it.state == State.SNOOZED -> it.snoozedUntil
                it.alarmNumber <= schedule.laterAlarms -> it.alarmDueAt!! + schedule.interval
                else -> null
            }
        }
        return (state.sets.map { nextStart(state, it, clock) } + nextInSession).filterNotNull().minOrNull()
    }

    /** While ringing, when [catchUp] must next run to bring ringing back after a crash, or to end it. */
    fun nextCheck(state: AlarmState, clock: PhoneClock): Instant? {
        val session = state.activeSession?.takeIf { it.state == State.RINGING } ?: return null
        val limit = when {
            session.isWaitingForClock(state, clock) -> clock.now + (limits.ringFor - clock.sinceBoot)
            else -> session.finish(state.scheduleOf(session))
        }
        return minOf(limit, clock.now + CHECK_EVERY)
    }

    private fun onSession(
        state: AlarmState,
        clock: PhoneClock,
        key: Session.Key,
        change: (Session) -> Session?,
    ): Update {
        val caughtUp = catchUp(state, clock)
        val current = caughtUp.state.activeSession
        if (current?.key != key) return caughtUp.copy(refusal = Refusal.SESSION_NOT_CURRENT)
        val changed = change(current) ?: return caughtUp.copy(refusal = Refusal.NOT_ALLOWED)
        val sessions = caughtUp.state.sessions.map { if (it === current) changed else it }
        // Another set may have been waiting behind the one that ended.
        return caughtUp.followedBy(catchUp(caughtUp.state.copy(sessions = sessions), clock))
    }

    private fun Update.followedBy(next: Update) = next.copy(missed = missed + next.missed)

    private fun AlarmState.scheduleOf(session: Session): Schedule = set(session.alarmSetId)!!.schedule

    /** From the first alarm to the end of the last one, if nobody responds. */
    private val Schedule.window: Duration get() = interval.multipliedBy(laterAlarms.toLong()) + limits.ringFor

    /** When a session would end if nobody responded. */
    private fun Session.finish(schedule: Schedule): Instant = when (schedule) {
        is Schedule.Marathon -> firstAlarmAt!! + schedule.window
        is Schedule.Classic -> (if (state == State.SNOOZED) snoozedUntil!! else alarmDueAt!!) + limits.ringFor
    }

    private fun clockChange(before: Duration, clock: PhoneClock): Duration =
        (clock.offset - before).takeIf { it.abs() >= CLOCK_TOLERANCE } ?: Duration.ZERO

    /** Sessions run on elapsed time, so their times move with the clock. */
    private fun Session.adjustedTo(clock: PhoneClock): Session {
        val change = if (bootCount == clock.bootCount) clockChange(clockOffset, clock) else Duration.ZERO
        return copy(
            firstAlarmAt = firstAlarmAt?.plus(change),
            alarmDueAt = alarmDueAt?.plus(change),
            snoozedUntil = snoozedUntil?.plus(change),
            clockOffset = clock.offset,
            bootCount = clock.bootCount,
        )
    }

    private fun Session.advanced(schedule: Schedule, now: Instant): Session {
        if (snoozedUntil != null && snoozedUntil > now) return copy(state = State.SNOOZED)
        var session = this
        if (snoozedUntil != null) {
            session = copy(
                state = State.RINGING,
                alarmNumber = alarmNumber + 1,
                alarmDueAt = snoozedUntil,
                snoozedUntil = null,
            )
        } else if (schedule is Schedule.Marathon) {
            val intervals = Duration.between(firstAlarmAt!!, now).dividedBy(schedule.interval)
            val later = intervals.coerceIn(0, schedule.laterAlarms.toLong())
            session = copy(alarmNumber = later.toInt() + 1, alarmDueAt = firstAlarmAt + schedule.interval.multipliedBy(later))
        }
        return if (session.finish(schedule) <= now) session.ended(State.MISSED, now) else session
    }

    private fun Session.ended(how: State, now: Instant) = copy(state = how, snoozedUntil = null, endedAt = now)

    /** Whether a finished session would wrongly stop a run that is still to come. */
    private fun Session.isLeftByWrongClock(state: AlarmState, clock: PhoneClock, movedBack: Boolean): Boolean {
        val set = state.set(alarmSetId) ?: return true
        val start = set.startOn(date, clock.zone).at
        val isAhead = start > clock.now
        return when {
            this.state == State.PASSED -> start + set.schedule.window > clock.now
            this.state == State.SKIPPED -> movedBack && start > clock.now + limits.skipWindow
            this.state == State.MISSED -> isAhead
            this.state == State.SUPERSEDED && firstAlarmAt == null -> isAhead
            // Flying west puts the start ahead too, but must not repeat an alarm the user has silenced.
            else -> movedBack && isAhead
        }
    }

    private fun Session.isSameRunAs(set: AlarmSet, start: Start): Boolean = alarmSetId == set.id &&
        (scheduledStart == start.at ||
            (date == start.date && Duration.between(scheduledStart, start.at).abs() <= SAME_START_WITHIN))

    private fun AlarmSet.dueStart(sessions: List<Session>, clock: PhoneClock): Pair<AlarmSet, Start>? {
        if (!enabled) return null
        val start = latestStart(clock.now, clock.zone) ?: return null
        if (start.at < activeFrom && activeFrom <= clock.now) return null
        if (sessions.any { it.isSameRunAs(this, start) }) return null
        return this to start
    }

    private fun List<Pair<AlarmSet, Start>>.inStartOrder() =
        sortedWith(compareBy({ (_, start) -> start.at }, { (set, _) -> set.id }))

    /** Starts [set], or lets the session in progress continue if it runs at least as late. */
    private fun List<Session>.withDue(state: AlarmState, set: AlarmSet, start: Start, clock: PhoneClock): List<Session> {
        val active = find { it.isActive }
        if (active != null && start.at + set.schedule.window <= active.finish(state.scheduleOf(active))) {
            return this + set.unrungSession(start, State.SUPERSEDED, clock)
        }
        val started = Session(
            alarmSetId = set.id,
            date = start.date,
            scheduledStart = start.at,
            state = State.RINGING,
            firstAlarmAt = start.at,
            alarmDueAt = start.at,
            clockOffset = clock.offset,
            bootCount = clock.bootCount,
        )
        return map { if (it === active) it.ended(State.SUPERSEDED, clock.now) else it } +
            started.advanced(set.schedule, clock.now)
    }

    private fun AlarmSet.unrungSession(start: Start, state: State, clock: PhoneClock) = Session(
        alarmSetId = id,
        date = start.date,
        scheduledStart = start.at,
        state = state,
        endedAt = clock.now,
    )

    private fun nextStartOf(state: AlarmState, set: AlarmSet, clock: PhoneClock): Start? {
        if (!set.enabled) return null
        val trusted = state.isClockTrusted(clock)
        return set.startsFrom(clock.now, clock.zone).firstOrNull { start ->
            start.at > clock.now && state.sessions.none {
                // Matches what catchUpWithUntrustedClock will decide when the start comes.
                it.isSameRunAs(set, start) && (trusted || it.isActive || it.endedAt!! <= start.at)
            }
        }
    }

    private fun AlarmSet.wouldTakeOver(active: Session, state: AlarmState, clock: PhoneClock): Boolean {
        if (!enabled) return false
        val activeFinish = active.finish(state.scheduleOf(active))
        return startsFrom(clock.now, clock.zone)
            .takeWhile { it.at < activeFinish }
            .any { it.at + schedule.window > activeFinish }
    }

    /** Ringing since before a restart, on a clock that is not trusted yet. */
    private fun Session.isWaitingForClock(state: AlarmState, clock: PhoneClock) =
        bootCount != clock.bootCount && !state.isClockTrusted(clock)

    /** Only catching up on a trusted clock updates [AlarmState.lastTrustedClock]. Expects a state that has just caught up. */
    private fun AlarmState.isClockTrusted(clock: PhoneClock) = lastTrustedClock?.bootCount == clock.bootCount

    private companion object {
        /** Clock differences smaller than this are drift, not a change. */
        val CLOCK_TOLERANCE: Duration = Duration.ofSeconds(2)

        /** Flying across the date line repeats a date with its starts almost a day apart. Ordinary travel does not. */
        val SAME_START_WITHIN: Duration = Duration.ofHours(12)

        /** Longer than the week that [latestStart] can look back. */
        val KEEP_SESSIONS_FOR: Duration = Duration.ofDays(14)

        val CHECK_EVERY: Duration = Duration.ofMinutes(1)
    }
}

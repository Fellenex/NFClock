package io.github.fellenex.nfclock.domain

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** One run of an alarm set. */
data class Session(
    val alarmSetId: Long,
    /** The day the set starts. */
    val date: LocalDate,
    /** Never changes, even if the clock does. */
    val scheduledStart: Instant,
    val state: State,
    /** Later alarms are fixed intervals after this. Null if the session never rang. */
    val firstAlarmAt: Instant? = null,
    /** Counts from 1. */
    val alarmNumber: Int = 1,
    /** When the current alarm was due, even if the phone started ringing later. */
    val alarmDueAt: Instant? = null,
    val snoozedUntil: Instant? = null,
    val endedAt: Instant? = null,
    /** As they were when the session was last updated, to notice clock changes. */
    val clockOffset: Duration = Duration.ZERO,
    val bootCount: Int = 0,
) {
    val key get() = Key(alarmSetId, scheduledStart)
    val isActive get() = state == State.RINGING || state == State.SNOOZED

    data class Key(val alarmSetId: Long, val scheduledStart: Instant)

    enum class State {
        RINGING,
        SNOOZED,
        SILENCED,
        EMERGENCY_STOPPED,
        SKIPPED,
        SUPERSEDED,

        /** Rang until the time limit. */
        MISSED,

        /** The whole window went by without ringing, for example because the phone was off. */
        PASSED,
    }
}

/** What the phone's clocks say at one moment. */
data class PhoneClock(
    val now: Instant,
    val sinceBoot: Duration,
    /** Goes up by one each time the phone starts. */
    val bootCount: Int,
    val zone: ZoneId,
) {
    /** Changes only when the clock is changed, because [now] and [sinceBoot] otherwise advance together. */
    val offset: Duration get() = Duration.between(Instant.EPOCH, now) - sinceBoot
}

/** The clock when the rules last ran, unless it was wrong after a restart. */
data class LastTrustedClock(
    val time: Instant,
    val clockOffset: Duration,
    val bootCount: Int,
    val zone: ZoneId,
)

/** Everything the rules need to know, and everything they can change. */
data class AlarmState(
    val sets: List<AlarmSet> = emptyList(),
    val sessions: List<Session> = emptyList(),
    val lastTrustedClock: LastTrustedClock? = null,
) {
    val activeSession: Session? get() = sessions.find { it.isActive }

    fun set(id: Long): AlarmSet? = sets.find { it.id == id }
}

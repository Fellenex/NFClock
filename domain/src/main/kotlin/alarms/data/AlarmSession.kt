package io.github.fellenex.nfclock.domain.alarms.data

import java.time.Duration
import java.time.Instant
import java.time.LocalDate

/** One run of an alarm set. */
data class AlarmSession(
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

    /** Tells sessions apart. A date is not enough, because it can come round twice for a traveller. */
    data class Key(val alarmSetId: Long, val scheduledStart: Instant)

    /** [RINGING] and [SNOOZED] are active. All the others are final. */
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

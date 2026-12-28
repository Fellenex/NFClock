package io.github.fellenex.nfclock.domain.alarms.data

import io.github.fellenex.nfclock.domain.clock.PhoneClock
import java.time.Instant
import java.time.temporal.ChronoUnit

/** An alarm set, and when it next starts. */
data class AlarmSetStatus(
    val set: AlarmSet,
    /** Null if the set is off. */
    val nextStart: Instant?,
) {
    /** 0 if the next start is today, 1 if it is tomorrow, and so on. */
    fun daysUntilNextStart(clock: PhoneClock): Long? = nextStart?.let {
        ChronoUnit.DAYS.between(clock.now.atZone(clock.zone).toLocalDate(), it.atZone(clock.zone).toLocalDate())
    }
}

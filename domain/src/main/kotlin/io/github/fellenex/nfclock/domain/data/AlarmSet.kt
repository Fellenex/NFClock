package io.github.fellenex.nfclock.domain.data

import java.time.DayOfWeek
import java.time.Instant

data class AlarmSet(
    /** Also gives the order of creation, which decides which set rings if two start together. */
    val id: Long,
    val schedule: Schedule,
    val silencing: SilencingStyle,
    /** In the order they play. */
    val soundIds: List<Long>,
    val name: String = "",
    /** Empty means every day. */
    val days: Set<DayOfWeek> = emptySet(),
    val vibrate: Boolean = true,
    val enabled: Boolean = true,
    /** Start times before this are ignored. Set by `AlarmRules.save`. */
    val activeFrom: Instant = Instant.EPOCH,
) {
    /** @param alarmNumber counts from 1 in each session. */
    fun soundIdFor(alarmNumber: Int): Long = soundIds[(alarmNumber - 1) % soundIds.size]

    fun problems(): Set<Problem> = buildSet {
        val schedule = schedule
        if (schedule.intervalMinutes < 1) add(Problem.INTERVAL_TOO_SHORT)
        if (schedule is Schedule.Marathon) {
            if (schedule.start == schedule.end) {
                add(Problem.END_SAME_AS_START)
            } else if (schedule.intervalMinutes > schedule.lengthMinutes) {
                add(Problem.INTERVAL_TOO_LONG)
            }
        }
        if (soundIds.isEmpty()) add(Problem.NO_SOUND)
    }

    enum class Problem { INTERVAL_TOO_SHORT, INTERVAL_TOO_LONG, END_SAME_AS_START, NO_SOUND }
}

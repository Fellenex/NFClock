package io.github.fellenex.nfclock.domain.alarms.data

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** One alarm as the user sets it up: when it rings, how it sounds and how it is silenced. */
data class AlarmSet(
    /** Also gives the order of creation, which decides which set rings if two start together. */
    val id: Long,
    val schedule: AlarmSchedule,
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

    /**
     * If the clocks go forward over the start time, java.time moves it by the same amount.
     * If the time comes round twice, it uses the first.
     */
    fun startOn(date: LocalDate, zone: ZoneId): AlarmStart =
        AlarmStart(date, date.atTime(schedule.start).atZone(zone).toInstant())

    /** The latest start that is not after [now]. */
    fun latestStart(now: Instant, zone: ZoneId): AlarmStart? {
        val today = now.atZone(zone).toLocalDate()
        // A set on one weekday may have started a full week ago.
        return (0L..7L).asSequence()
            .map { today.minusDays(it) }
            .filter(::runsOn)
            .map { startOn(it, zone) }
            .firstOrNull { it.at <= now }
    }

    /** Starts from [from] on, soonest first, for the next two weeks. That is enough to find one after a weekly set is skipped. */
    fun startsFrom(from: Instant, zone: ZoneId): Sequence<AlarmStart> {
        val today = from.atZone(zone).toLocalDate()
        return (0L..14L).asSequence()
            .map { today.plusDays(it) }
            .filter(::runsOn)
            .map { startOn(it, zone) }
            .filter { it.at >= from }
    }

    private fun runsOn(date: LocalDate) = days.isEmpty() || date.dayOfWeek in days

    fun problems(): Set<Problem> = buildSet {
        val schedule = schedule
        if (schedule.intervalMinutes < 1) add(Problem.INTERVAL_TOO_SHORT)
        if (schedule is AlarmSchedule.Marathon) {
            if (schedule.start == schedule.end) {
                add(Problem.END_SAME_AS_START)
            } else if (schedule.intervalMinutes > schedule.lengthMinutes) {
                add(Problem.INTERVAL_TOO_LONG)
            }
        }
        if (soundIds.isEmpty()) add(Problem.NO_SOUND)
    }

    /** What is wrong with a set that cannot be saved. */
    enum class Problem { INTERVAL_TOO_SHORT, INTERVAL_TOO_LONG, END_SAME_AS_START, NO_SOUND }
}

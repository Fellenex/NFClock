package io.github.fellenex.nfclock.domain

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** How long the last alarm of a session rings if nobody responds. */
val TIME_LIMIT: Duration = Duration.ofMinutes(10)

internal val Schedule.interval: Duration get() = Duration.ofMinutes(intervalMinutes.toLong())

/** From the first alarm to the end of the last one, if nobody responds. */
internal val Schedule.window: Duration get() = interval.multipliedBy(laterAlarms.toLong()) + TIME_LIMIT

internal data class Start(val date: LocalDate, val at: Instant)

/**
 * If the clocks go forward over the start time, java.time moves it by the same amount.
 * If the time comes round twice, it uses the first.
 */
internal fun AlarmSet.startOn(date: LocalDate, zone: ZoneId) =
    Start(date, date.atTime(schedule.start).atZone(zone).toInstant())

internal fun AlarmSet.runsOn(date: LocalDate) = days.isEmpty() || date.dayOfWeek in days

/** The latest start that is not after [now]. */
internal fun AlarmSet.latestStart(now: Instant, zone: ZoneId): Start? {
    val today = now.atZone(zone).toLocalDate()
    // A set on one weekday may have started a full week ago.
    return (0L..7L).asSequence()
        .map { today.minusDays(it) }
        .filter(::runsOn)
        .map { startOn(it, zone) }
        .firstOrNull { it.at <= now }
}

/** Starts from [from] on, soonest first, for the next two weeks. That is enough to find one after a weekly set is skipped. */
internal fun AlarmSet.startsFrom(from: Instant, zone: ZoneId): Sequence<Start> {
    val today = from.atZone(zone).toLocalDate()
    return (0L..14L).asSequence()
        .map { today.plusDays(it) }
        .filter(::runsOn)
        .map { startOn(it, zone) }
        .filter { it.at >= from }
}

/** When a session would end if nobody responded. */
internal fun Session.finish(schedule: Schedule): Instant = when (schedule) {
    is Schedule.Marathon -> firstAlarmAt!! + schedule.window
    is Schedule.Classic -> (if (state == Session.State.SNOOZED) snoozedUntil!! else alarmDueAt!!) + TIME_LIMIT
}

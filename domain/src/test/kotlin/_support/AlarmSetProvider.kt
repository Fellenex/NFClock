package io.github.fellenex.nfclock.domain._support

import io.github.fellenex.nfclock.domain.data.AlarmSchedule
import io.github.fellenex.nfclock.domain.data.AlarmSet
import io.github.fellenex.nfclock.domain.data.SilencingStyle
import java.time.DayOfWeek
import java.time.LocalTime

/** Set 1 is called A in the log, set 2 is B, and so on. */
fun classic(
    id: Long,
    start: String,
    snooze: Int = 10,
    days: Set<DayOfWeek> = emptySet(),
    silencing: SilencingStyle = SilencingStyle.ScreenTap,
) = AlarmSet(id, AlarmSchedule.Classic(LocalTime.parse(start), snooze), silencing, soundIds = listOf(1), days = days)

fun marathon(
    id: Long,
    start: String,
    end: String,
    every: Int,
    days: Set<DayOfWeek> = emptySet(),
    silencing: SilencingStyle = SilencingStyle.ScreenTap,
) = AlarmSet(
    id,
    AlarmSchedule.Marathon(LocalTime.parse(start), LocalTime.parse(end), every),
    silencing,
    soundIds = listOf(1),
    days = days,
)

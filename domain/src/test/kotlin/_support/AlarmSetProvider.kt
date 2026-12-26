package io.github.fellenex.nfclock.domain._support

import io.github.fellenex.nfclock.domain.alarms.data.AlarmSchedule
import io.github.fellenex.nfclock.domain.alarms.data.AlarmSet
import io.github.fellenex.nfclock.domain.alarms.data.SilencingStyle
import java.time.DayOfWeek
import java.time.LocalTime
import kotlin.random.Random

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

/** Any valid set. Its times are multiples of five minutes. */
fun randomAlarmSet(id: Long, random: Random): AlarmSet {
    fun time() = LocalTime.of(random.nextInt(24), random.nextInt(12) * 5)
    val start = time()
    val end = time()
    val schedule = if (random.nextBoolean() || start == end) {
        AlarmSchedule.Classic(start, random.nextInt(1, 30))
    } else {
        val length = AlarmSchedule.Marathon(start, end, 1).lengthMinutes
        AlarmSchedule.Marathon(start, end, random.nextInt(1, 120).coerceAtMost(length))
    }
    val days = if (random.nextInt(3) == 0) DayOfWeek.entries.shuffled(random).take(random.nextInt(1, 5)).toSet() else emptySet()
    return AlarmSet(id, schedule, SilencingStyle.ScreenTap, listOf(1), days = days)
}

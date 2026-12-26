package io.github.fellenex.nfclock.domain._support

import io.github.fellenex.nfclock.domain.alarms.data.AlarmSession
import io.github.fellenex.nfclock.domain.alarms.data.AlarmSession.State
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Works out separately, five minutes at a time, when each set should start,
 * and compares that with when the phone started it.
 */
class AlarmStartChecker(private val phone: Phone) {
    private val from = phone.now
    private val startedAt = mutableMapOf<AlarmSession.Key, Instant>()
    private val neverRang = mutableListOf<AlarmSession>()
    private val skipped = mutableSetOf<AlarmSession.Key>()
    private val alreadyKnown = phone.state.sessions.map { it.key }.toSet()

    init {
        phone.afterUpdate = {
            phone.state.sessions.forEach {
                when (it.state) {
                    State.PASSED -> neverRang += it
                    State.SKIPPED -> skipped += it.key
                    else -> if (it.key !in alreadyKnown) startedAt.putIfAbsent(it.key, phone.now)
                }
            }
        }
    }

    fun checkUntil(end: Instant) {
        assertEquals(emptyList(), neverRang.filter { it.key !in alreadyKnown }, "Alarms that never rang")
        val expected = phone.state.sets.flatMap { set ->
            // All start times and zone offsets here are multiples of five minutes.
            generateSequence(from.plusSeconds(300 - from.epochSecond % 300)) { it.plusSeconds(300) }
                .takeWhile { it <= end }
                .filter { time ->
                    val local = time.atZone(phone.zone)
                    local.toLocalTime() == set.schedule.start && (set.days.isEmpty() || local.dayOfWeek in set.days)
                }
                .map { AlarmSession.Key(set.id, it) }
        }.toSet() - skipped
        assertTrue(expected.isNotEmpty() || phone.state.sets.all { it.days.isNotEmpty() })
        assertEquals(expected.associateWith { it.scheduledStart }, startedAt.toMap())
    }
}

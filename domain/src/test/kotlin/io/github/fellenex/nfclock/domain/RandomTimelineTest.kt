package io.github.fellenex.nfclock.domain

import io.github.fellenex.nfclock.domain._support.Phone
import io.github.fellenex.nfclock.domain._support.hours
import io.github.fellenex.nfclock.domain._support.minutes
import io.github.fellenex.nfclock.domain._support.seconds
import io.github.fellenex.nfclock.domain.data.AlarmConfig
import io.github.fellenex.nfclock.domain.data.AlarmSet
import io.github.fellenex.nfclock.domain.data.Schedule
import io.github.fellenex.nfclock.domain.data.Session
import io.github.fellenex.nfclock.domain.data.Session.State
import io.github.fellenex.nfclock.domain.data.SilencingStyle
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

/** Looks for combinations nobody thought of. Each timeline is repeatable from its seed. */
class RandomTimelineTest {
    @Test
    fun `every alarm rings on time when nothing goes wrong`() = timelines(400) { random ->
        val phone = randomPhone(random)
        val oracle = Oracle(phone)
        repeat(60) {
            phone.runFor(random.nextInt(1, 300).minutes)
            useNormally(phone, random)
        }
        oracle.checkUntil(phone.now)
    }

    @Test
    fun `no fault leaves an alarm stuck, repeated or lost for good`() = timelines(600) { random ->
        val phone = randomPhone(random)
        var ringingSince: Pair<Session.Key, Duration>? = null
        // Rises only while the phone is on. After a restart with the wrong clock, an alarm may ring for 10 minutes more.
        var timeOn = Duration.ZERO
        repeat(60) {
            val step = random.nextInt(1, 300).minutes
            phone.runFor(step)
            if (phone.isOn) {
                timeOn += step
                useNormally(phone, random)
                phone.catchUp()
                val before = phone.state
                phone.catchUp()
                assertEquals(before, phone.state, "Catching up twice changed something")

                val ringing = phone.active?.takeIf { it.state == State.RINGING }
                val schedule = ringing?.let { phone.state.set(it.alarmSetId)!!.schedule }
                if (ringing == null || ringing.key != ringingSince?.first) {
                    ringingSince = ringing?.let { it.key to timeOn }
                } else {
                    val fromFirstToLast = schedule!!.interval.multipliedBy(schedule.laterAlarms.toLong())
                    val longest = fromFirstToLast + AlarmConfig().ringFor.multipliedBy(phone.clock.bootCount.toLong())
                    assertTrue(timeOn - ringingSince.second <= longest, "Stuck: $ringing")
                }
            }
            breakSomething(phone, random)
        }

        // Once the clock is right again, everything works within a day.
        if (!phone.isOn) phone.turnOn()
        phone.moveTo("Europe/Madrid")
        phone.setClock("10-01 12:00")
        phone.active?.let(phone::silence)
        phone.runFor(24.hours)
        val oracle = Oracle(phone)
        phone.runFor(Duration.ofDays(8))
        oracle.checkUntil(phone.now)
    }

    /**
     * Works out separately, five minutes at a time, when each set should start,
     * and compares that with when the phone started it.
     */
    private class Oracle(private val phone: Phone) {
        private val from = phone.now
        private val startedAt = mutableMapOf<Session.Key, Instant>()
        private val neverRang = mutableListOf<Session>()
        private val skipped = mutableSetOf<Session.Key>()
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
                    .map { Session.Key(set.id, it) }
            }.toSet() - skipped
            assertTrue(expected.isNotEmpty() || phone.state.sets.all { it.days.isNotEmpty() })
            assertEquals(expected.associateWith { it.scheduledStart }, startedAt.toMap())
        }
    }

    private fun timelines(count: Int, run: (Random) -> Unit) {
        (0 until count).toList().parallelStream().forEach { seed ->
            try {
                run(Random(seed))
            } catch (e: Throwable) {
                fail("Seed $seed: ${e.message}", e)
            }
        }
    }

    private fun randomPhone(random: Random): Phone {
        val phone = Phone("05-%02d 12:00".format(random.nextInt(1, 10)), ZONES.random(random))
        repeat(random.nextInt(1, 5)) { phone.save(randomSet(it + 1L, random)) }
        return phone
    }

    private fun randomSet(id: Long, random: Random): AlarmSet {
        fun time() = LocalTime.of(random.nextInt(24), random.nextInt(12) * 5)
        val start = time()
        val end = time()
        val schedule = if (random.nextBoolean() || start == end) {
            Schedule.Classic(start, random.nextInt(1, 30))
        } else {
            val length = Schedule.Marathon(start, end, 1).lengthMinutes
            Schedule.Marathon(start, end, random.nextInt(1, 120).coerceAtMost(length))
        }
        val days = if (random.nextInt(3) == 0) DayOfWeek.entries.shuffled(random).take(random.nextInt(1, 5)).toSet() else emptySet()
        return AlarmSet(id, schedule, SilencingStyle.ScreenTap, listOf(1), days = days)
    }

    private fun useNormally(phone: Phone, random: Random) {
        val active = phone.active
        when (random.nextInt(6)) {
            0, 1 -> if (active != null) phone.silence()
            2, 3 -> if (active != null) phone.snooze()
            4 -> {
                val set = phone.state.sets.random(random)
                phone.rules.nextStart(phone.state, set, phone.clock)?.let { phone.skip(set, it) }
            }
        }
    }

    private fun breakSomething(phone: Phone, random: Random) {
        when (random.nextInt(12)) {
            0 -> if (phone.isOn) phone.moveTo(ZONES.random(random))
            1 -> if (phone.isOn) phone.moveClock(CLOCK_CHANGES.random(random))
            2 -> if (phone.isOn) phone.turnOff()
            3 -> if (!phone.isOn) phone.turnOn()
            4 -> if (!phone.isOn) phone.turnOn(clockSays = "01-05 00:00")
        }
    }

    private companion object {
        val ZONES = listOf(
            "UTC", "Europe/Madrid", "America/Toronto", "Pacific/Auckland", "Pacific/Honolulu", "Asia/Kolkata",
        )
        val CLOCK_CHANGES = listOf((-24).hours, (-2).hours, (-1).hours, (-30).seconds, 30.seconds, 1.hours, 2.hours, 24.hours)
    }
}

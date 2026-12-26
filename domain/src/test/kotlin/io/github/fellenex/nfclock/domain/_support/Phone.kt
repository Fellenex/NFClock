package io.github.fellenex.nfclock.domain._support

import io.github.fellenex.nfclock.domain.AlarmRules
import io.github.fellenex.nfclock.domain.data.AlarmSet
import io.github.fellenex.nfclock.domain.data.AlarmState
import io.github.fellenex.nfclock.domain.data.PhoneClock
import io.github.fellenex.nfclock.domain.data.Refusal
import io.github.fellenex.nfclock.domain.data.Schedule
import io.github.fellenex.nfclock.domain.data.Session
import io.github.fellenex.nfclock.domain.data.Session.State
import io.github.fellenex.nfclock.domain.data.SilencingStyle
import io.github.fellenex.nfclock.domain.data.Update
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * A pretend phone. It runs the rules only when the real app would: when an alarm that the rules asked for
 * fires, when the user does something, and when the phone restarts or its clock changes.
 *
 * Times are written like "03-02 21:00", in 2027. [log] holds what the user would notice.
 */
class Phone(time: String, zone: String = "UTC", val rules: AlarmRules = AlarmRules()) {
    var zone: ZoneId = ZoneId.of(zone)
        private set
    private var sinceBoot = Duration.ofMinutes(5)
    private var bootCount = 1
    private var offset = Duration.between(Instant.EPOCH, instant(time)) - sinceBoot
    var isOn = true
        private set

    var state = AlarmState()
        private set
    val log = mutableListOf<String>()
    var lastRefusal: Refusal? = null
        private set

    /** Called after every run of the rules. */
    var afterUpdate: () -> Unit = {}

    val clock get() = PhoneClock(Instant.EPOCH + offset + sinceBoot, sinceBoot, bootCount, zone)
    val now get() = clock.now
    val active get() = state.activeSession

    fun instant(time: String): Instant =
        LocalDateTime.parse("2027-${time.replace(' ', 'T')}").atZone(zone).toInstant()

    fun save(set: AlarmSet) = apply(rules.save(state, clock, set))
    fun delete(set: AlarmSet) = apply(rules.delete(state, clock, set.id))
    fun skip(set: AlarmSet, start: Instant) = apply(rules.skip(state, clock, set.id, start))
    fun silence(session: Session = active!!) = apply(rules.silence(state, clock, session.key))
    fun emergencyStop(session: Session = active!!) = apply(rules.emergencyStop(state, clock, session.key))
    fun snooze(session: Session = active!!) = apply(rules.snooze(state, clock, session.key))
    fun catchUp(clockWasSet: Boolean = false) = apply(rules.catchUp(state, clock, clockWasSet))

    fun runUntil(time: String) = runFor(Duration.between(now, instant(time)))

    fun runFor(duration: Duration) {
        require(!duration.isNegative) { "Cannot run backwards" }
        val end = sinceBoot + duration
        while (isOn) {
            val wake = listOfNotNull(rules.nextRing(state, clock), rules.nextCheck(state, clock)).minOrNull() ?: break
            assertTrue(wake > now, "The next wake-up, $wake, is not after $now")
            val wakeSinceBoot = sinceBoot + Duration.between(now, wake)
            if (wakeSinceBoot > end) break
            sinceBoot = wakeSinceBoot
            catchUp()
        }
        sinceBoot = end
    }

    /** Time passes, but an alarm that is due has not reached the app yet. */
    fun passUnnoticed(duration: Duration) {
        sinceBoot += duration
    }

    fun setClock(time: String) = moveClock(Duration.between(now, instant(time)))

    fun moveClock(change: Duration) {
        offset += change
        if (isOn) catchUp(clockWasSet = true)
    }

    fun moveTo(zone: String) {
        this.zone = ZoneId.of(zone)
        if (isOn) catchUp()
    }

    fun turnOff() {
        isOn = false
    }

    /** @param clockSays what the clock shows once the phone has started, if that is wrong or newly corrected */
    fun turnOn(clockSays: String? = null, startUp: Duration = Duration.ofSeconds(30)) {
        val time = clockSays?.let(::instant) ?: now
        bootCount++
        sinceBoot = startUp
        offset = Duration.between(Instant.EPOCH, time) - sinceBoot
        isOn = true
        catchUp()
    }

    private fun apply(update: Update) {
        val before = state
        state = update.state
        lastRefusal = update.refusal
        describe(before, update).forEach { log += "${now.atZone(zone).format(LOG_TIME)} $it" }
        if (state.sessions.count { it.isActive } > 1) error("More than one active session: ${state.sessions}")
        afterUpdate()
    }

    private fun describe(before: AlarmState, update: Update) = buildList {
        val old = before.activeSession
        val new = update.state.activeSession
        if (old != null && old.key != new?.key) {
            val ended = update.state.sessions.find { it.key == old.key }
            add("${nameOf(old)} ${ended?.state?.name?.lowercase() ?: "removed"}")
        }
        update.missed.filter { it.state == State.PASSED }.forEach { add("${nameOf(it)} never rang") }
        if (new != null) {
            val number = if (new.alarmNumber > 1) " alarm ${new.alarmNumber}" else ""
            when {
                new.state == State.SNOOZED -> if (old?.state != State.SNOOZED) add("${nameOf(new)} snoozed")
                old?.key != new.key -> add("${nameOf(new)} rings$number")
                old.state != State.RINGING || old.alarmNumber != new.alarmNumber -> add("${nameOf(new)} rings$number")
            }
        }
    }

    private fun nameOf(session: Session) = "ABCDEFGH"[session.alarmSetId.toInt() - 1]

    private companion object {
        val LOG_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("MM-dd HH:mm")
    }
}

fun Phone.assertLog(vararg expected: String) = assertEquals(expected.toList(), log.toList())

/** Set 1 is called A in the log, set 2 is B, and so on. */
fun classic(
    id: Long,
    start: String,
    snooze: Int = 10,
    days: Set<DayOfWeek> = emptySet(),
    silencing: SilencingStyle = SilencingStyle.ScreenTap,
) = AlarmSet(id, Schedule.Classic(LocalTime.parse(start), snooze), silencing, soundIds = listOf(1), days = days)

fun marathon(
    id: Long,
    start: String,
    end: String,
    every: Int,
    days: Set<DayOfWeek> = emptySet(),
    silencing: SilencingStyle = SilencingStyle.ScreenTap,
) = AlarmSet(
    id,
    Schedule.Marathon(LocalTime.parse(start), LocalTime.parse(end), every),
    silencing,
    soundIds = listOf(1),
    days = days,
)

val Int.minutes: Duration get() = Duration.ofMinutes(toLong())
val Int.seconds: Duration get() = Duration.ofSeconds(toLong())
val Int.hours: Duration get() = Duration.ofHours(toLong())

package io.github.fellenex.nfclock.domain.alarms

import java.time.Instant

/** Has the phone wake the app. Setting either alarm replaces the one before it, and null cancels it. */
interface AlarmScheduler {
    /** For the next time something starts ringing. */
    fun setNextRing(at: Instant?)

    /** For checking that an alarm is still ringing. */
    fun setCheck(at: Instant?)
}

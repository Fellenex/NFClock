package io.github.fellenex.nfclock.domain.alarms

import io.github.fellenex.nfclock.domain.alarms.data.RingingAlarm

/** Makes the phone ring. */
interface AlarmRinger {
    /** Also called while [alarm] is already ringing, which must not start its sound again. */
    suspend fun ring(alarm: RingingAlarm)

    /** Also called when nothing is ringing. */
    suspend fun stop()
}

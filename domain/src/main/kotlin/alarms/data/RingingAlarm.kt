package io.github.fellenex.nfclock.domain.alarms.data

import io.github.fellenex.nfclock.domain.alarms.AlarmConfig
import java.time.Instant

/** What the phone needs to know to ring. */
data class RingingAlarm(
    val session: AlarmSession.Key,
    /** Goes up when the next alarm of the session takes over, which has its own sound. */
    val alarmNumber: Int,
    val name: String,
    val soundId: Long,
    val vibrate: Boolean,
    /** When to run `AlarmEngine.reconcile` again. It is never later than the time limit. */
    val checkAt: Instant,
) {
    /** From 0 to 1, as a part of the phone's alarm volume. */
    fun volume(inCall: Boolean, config: AlarmConfig): Float = if (inCall) config.volumeDuringCall else 1f

    /** An alarm is easy to miss during a call, so it then vibrates even if the user turned that off. */
    fun shouldVibrate(inCall: Boolean): Boolean = vibrate || inCall
}

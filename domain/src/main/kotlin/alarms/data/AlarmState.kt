package io.github.fellenex.nfclock.domain.alarms.data

import io.github.fellenex.nfclock.domain.clock.LastTrustedClock

/** Everything the rules need to know, and everything they can change. */
data class AlarmState(
    val sets: List<AlarmSet> = emptyList(),
    val sessions: List<AlarmSession> = emptyList(),
    val lastTrustedClock: LastTrustedClock? = null,
) {
    val activeSession: AlarmSession? get() = sessions.find { it.isActive }

    fun set(id: Long): AlarmSet? = sets.find { it.id == id }
}

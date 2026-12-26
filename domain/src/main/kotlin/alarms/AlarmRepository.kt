package io.github.fellenex.nfclock.domain.alarms

import io.github.fellenex.nfclock.domain.alarms.data.AlarmState

/** Keeps alarm sets, sessions and the last trusted clock. Only [AlarmEngine] uses it. */
interface AlarmRepository {
    suspend fun load(): AlarmState

    /** Replaces everything that was saved before. If it fails, what was there stays. */
    suspend fun save(state: AlarmState)
}

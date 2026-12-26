package io.github.fellenex.nfclock.domain.alarms.data

/** The new state after catching up or a request, which the caller must save and act on even if the request was refused. */
data class AlarmUpdate(
    val state: AlarmState,
    /** Sessions that need a "missed alarm" notification. */
    val missed: List<AlarmSession> = emptyList(),
    val refusal: AlarmRefusal? = null,
)

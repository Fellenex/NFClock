package io.github.fellenex.nfclock.domain.alarms.data

/** Everything that screens show about alarms. */
data class AlarmOverview(
    /** In the order they were created. */
    val sets: List<AlarmSetStatus>,
    /** The session that is ringing or snoozed. */
    val activeSession: AlarmSession?,
) {
    val activeSet: AlarmSet? get() = sets.find { it.set.id == activeSession?.alarmSetId }?.set
}

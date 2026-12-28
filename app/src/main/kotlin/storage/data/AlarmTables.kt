package io.github.fellenex.nfclock.storage.data

import io.github.fellenex.nfclock.domain.alarms.data.AlarmState

/** Everything in the alarm tables, which is an [AlarmState] in the form the database keeps it. */
data class AlarmTables(
    val alarmSets: List<AlarmSetRow>,
    val sounds: List<AlarmSetSoundRow>,
    val sessions: List<AlarmSessionRow>,
    val lastTrustedClock: LastTrustedClockRow?,
) {
    constructor(state: AlarmState) : this(
        alarmSets = state.sets.map(::AlarmSetRow),
        sounds = state.sets.flatMap { set ->
            set.soundIds.mapIndexed { position, soundId -> AlarmSetSoundRow(set.id, position, soundId) }
        },
        sessions = state.sessions.map(::AlarmSessionRow),
        lastTrustedClock = state.lastTrustedClock?.let(::LastTrustedClockRow),
    )

    fun toState(): AlarmState {
        val soundIds = sounds.sortedBy { it.position }.groupBy({ it.alarmSetId }, { it.soundId })
        return AlarmState(
            sets = alarmSets.map { it.toAlarmSet(soundIds[it.id].orEmpty()) },
            sessions = sessions.map { it.toAlarmSession() },
            lastTrustedClock = lastTrustedClock?.toLastTrustedClock(),
        )
    }
}

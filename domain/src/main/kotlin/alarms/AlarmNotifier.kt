package io.github.fellenex.nfclock.domain.alarms

import io.github.fellenex.nfclock.domain.alarms.data.AlarmSession
import io.github.fellenex.nfclock.domain.alarms.data.AlarmSet

/** Tells the user about alarms that are over. */
interface AlarmNotifier {
    fun showMissed(set: AlarmSet, session: AlarmSession)
}
